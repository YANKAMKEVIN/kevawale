import { owner } from '../core/rules';
import type { Player } from '../core/rules';
import type { Layout } from './layout';
import { ENVOL_MS, ONDE_MS, SECOUSSE_MS, envol, onde, secousse } from './prise';

/** Effets de la prise dessinés sur le plateau : ondes de choc, « +N » qui s'envolent, secousse. */
export class ScenePrise {
  private ondes: { pit: number; t0: number; force: number }[] = [];
  private envols: { pit: number; store: Player; n: number; t0: number }[] = [];
  private secousseT0 = -1e9;
  /** Ampleur de la prise du coup en cours (1 à 4). */
  force = 1;

  /** Une case vient d'être prise. */
  prise(pit: number, seeds: number, chain: number, now: number): void {
    this.ondes.push({ pit, t0: now, force: this.force });
    // La case prise est chez l'adversaire : les graines vont au grenier de l'autre camp.
    this.envols.push({ pit, store: owner(pit) === 0 ? 1 : 0, n: seeds, t0: now });
    if (chain === 0) this.secousseT0 = now;
  }

  active(now: number): boolean {
    return this.ondes.length > 0 || this.envols.length > 0 || now - this.secousseT0 < SECOUSSE_MS;
  }

  /** Décalage du plateau pour la secousse en cours. */
  choc(now: number): { x: number; y: number } {
    return secousse(now - this.secousseT0, this.force);
  }

  reset(): void {
    this.ondes = [];
    this.envols = [];
    this.secousseT0 = -1e9;
  }

  /** Ondes de choc sur les cases prises et « +N » qui montent vers le grenier. */
  draw(ctx: CanvasRenderingContext2D, l: Layout, now: number): void {
    this.ondes = this.ondes.filter((o) => now - o.t0 < ONDE_MS);
    for (const o of this.ondes) {
      const p = l.pits[o.pit];
      if (!p) continue;
      const w = onde(now - o.t0, o.force);
      ctx.strokeStyle = `rgba(255,214,120,${w.alpha})`;
      ctx.lineWidth = 2 + o.force;
      ctx.beginPath();
      ctx.arc(p.x, p.y, p.r * w.rayon, 0, Math.PI * 2);
      ctx.stroke();
      const w2 = onde(now - o.t0 - 110, o.force);
      if (now - o.t0 > 110) {
        ctx.strokeStyle = `rgba(255,240,200,${w2.alpha * 0.6})`;
        ctx.lineWidth = 1.5;
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.r * w2.rayon, 0, Math.PI * 2);
        ctx.stroke();
      }
    }
    this.envols = this.envols.filter((v) => now - v.t0 < ENVOL_MS);
    const fs = Math.max(18, l.cell * 0.34);
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    for (const v of this.envols) {
      const p = l.pits[v.pit];
      const s = l.stores[v.store];
      if (!p || !s) continue;
      const e = envol(now - v.t0);
      const x = p.x + (s.x + s.w / 2 - p.x) * e.k * 0.55;
      const y = p.y - p.r * 0.9 + (s.y + s.h / 2 - p.y) * e.k * 0.55;
      ctx.save();
      ctx.globalAlpha = e.alpha;
      ctx.translate(x, y);
      ctx.scale(e.echelle, e.echelle);
      ctx.font = `800 ${fs}px Nunito, system-ui, sans-serif`;
      ctx.lineWidth = 4;
      ctx.strokeStyle = 'rgba(42,22,8,0.9)';
      ctx.strokeText(`+${v.n}`, 0, 0);
      ctx.fillStyle = v.store === 0 ? '#ffd97a' : '#f3a27a';
      ctx.fillText(`+${v.n}`, 0, 0);
      ctx.restore();
    }
  }

}
