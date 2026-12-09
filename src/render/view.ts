import type { GameState, MoveResult, Player } from '../core/rules';
import { computeLayout, hitPit } from './layout';
import type { Layout } from './layout';
import { PALETTE, makeSeedSprites, paintBoard, roundRect } from './paint';
import { SeedField } from './seeds';
import { BOND_MS, ampleur, bond } from './prise';
import { ScenePrise } from './scene-prise';
import type { SeedEvent, Timing } from './seeds';

interface Particle {
  x: number;
  y: number;
  vx: number;
  vy: number;
  life: number;
  max: number;
  size: number;
}

export interface PreviewInfo {
  last: number;
  captured: number[];
  gain: number;
  grandSlam: boolean;
}

/** Vue du plateau : canvas, couches, graines animées, saisie au doigt / à la souris / au clavier. */
export class BoardView {
  readonly canvas: HTMLCanvasElement;
  private readonly ctx: CanvasRenderingContext2D;
  private layout: Layout;
  private dpr = 1;
  private staticLayer: HTMLCanvasElement | null = null;
  private sprites: HTMLCanvasElement[] = [];
  private wood: HTMLImageElement | null = null;
  readonly field: SeedField;
  private particles: Particle[] = [];
  private raf = 0;
  private dirty = true;
  private legal: number[] = [];
  private hover = -1;
  private pressed = -1;
  private focus = -1;
  private lastFrom = -1;
  private lastPath: number[] = [];
  private flash = new Map<number, number>();
  private hintPit = -1;
  private hintUntil = 0;
  private guide = -1;
  // La prise : ondes sur les cases prises, « +N » qui s'envolent, bonds des greniers, secousse.
  private readonly scene = new ScenePrise();
  private bonds: [number, number] = [-1e9, -1e9];
  private vus: [number, number] = [0, 0];
  /** Mouvement réduit : pas de secousse (les autres effets restent brefs). */
  reduced = false;
  insets = { top: 0, bottom: 0 };
  onPick: ((pit: number) => void) | null = null;
  onEvent: ((e: SeedEvent) => void) | null = null;
  previewFn: ((pit: number) => PreviewInfo | null) | null = null;
  /** Numéros de case pour chaque camp, affichés pour l'accessibilité. */
  showCounts = true;

  constructor(parent: HTMLElement, state: GameState) {
    this.canvas = document.createElement('canvas');
    this.canvas.className = 'board-canvas';
    this.canvas.setAttribute('role', 'application');
    this.canvas.setAttribute('aria-label', 'Plateau d’awalé');
    this.canvas.tabIndex = 0;
    parent.appendChild(this.canvas);
    const ctx = this.canvas.getContext('2d');
    if (!ctx) throw new Error('Canvas 2D indisponible');
    this.ctx = ctx;
    this.field = new SeedField(state);
    this.layout = computeLayout(1, 1);
    this.bindInput();
    this.resize();
    window.addEventListener('resize', this.onResize);
    this.loop();
  }

  setWood(img: HTMLImageElement): void {
    this.wood = img;
    this.staticLayer = null;
    this.dirty = true;
  }

  private onResize = (): void => this.resize();

  resize(): void {
    const rect = this.canvas.getBoundingClientRect();
    const w = Math.max(1, rect.width || window.innerWidth);
    const h = Math.max(1, rect.height || window.innerHeight);
    // Plafonné à 2 : au-delà, le coût de remplissage explose sur mobile sans gain visible.
    this.dpr = Math.min(2, window.devicePixelRatio || 1);
    this.canvas.width = Math.round(w * this.dpr);
    this.canvas.height = Math.round(h * this.dpr);
    this.layout = computeLayout(w, h, this.insets);
    this.staticLayer = null;
    this.sprites = makeSeedSprites(this.layout.seedR, this.dpr);
    this.dirty = true;
  }

  get currentLayout(): Layout {
    return this.layout;
  }

  reset(state: GameState): void {
    this.field.reset(state);
    this.lastFrom = -1;
    this.lastPath = [];
    this.particles = [];
    this.scene.reset();
    this.vus = [this.field.count(12), this.field.count(13)];
    this.dirty = true;
  }

  setLegal(pits: number[]): void {
    this.legal = pits;
    if (!pits.includes(this.focus)) this.focus = -1;
    this.dirty = true;
  }

  showHint(pit: number): void {
    this.hintPit = pit;
    this.hintUntil = performance.now() + 2600;
    this.dirty = true;
  }

  async playMove(r: MoveResult, mover: Player, t: Timing): Promise<void> {
    this.lastFrom = r.from;
    this.lastPath = r.path.slice();
    this.hover = this.pressed = -1;
    this.hintPit = -1;
    this.dirty = true;
    this.vus = [this.field.count(12), this.field.count(13)];
    this.scene.force = ampleur({ cases: r.captures.length, graines: r.captures.reduce((a, c) => a + c.seeds, 0) });
    await this.field.animate(r, mover, performance.now(), t);
    this.dirty = true;
  }

  /** Mise en place animée d'une partie neuve (graines versées depuis les greniers). */
  async playSetup(step: number, flight: number): Promise<void> {
    this.hover = this.pressed = -1;
    this.dirty = true;
    await this.field.setup(performance.now(), step, flight);
    this.dirty = true;
  }

  /** Position d'une case à l'écran (px CSS, repère du canvas). */
  pitCenter(pit: number): { x: number; y: number; r: number } | null {
    const p = this.layout.pits[pit];
    return p ? { x: p.x, y: p.y, r: p.r } : null;
  }

  /** Montre l'aperçu d'une case comme si le doigt la survolait (main fantôme). */
  setGuide(pit: number): void {
    this.guide = pit;
    this.dirty = true;
  }

  private handleEvent(e: SeedEvent): void {
    if (e.kind === 'capture') {
      const now = performance.now();
      this.flash.set(e.pit, now);
      this.scene.prise(e.pit, e.seeds, e.chain, now);
      const p = this.layout.pits[e.pit];
      if (p) this.burst(p.x, p.y, 14 + e.seeds * 4);
    } else if (e.kind === 'store') {
      const s = this.layout.stores[e.player];
      this.burst(s.x + s.w / 2, s.y + s.h / 2, 26);
    }
    this.onEvent?.(e);
  }

  private burst(x: number, y: number, n: number): void {
    const c = this.layout.cell;
    for (let i = 0; i < n; i++) {
      const a = Math.random() * Math.PI * 2;
      const v = (0.4 + Math.random()) * c * 0.03;
      this.particles.push({ x, y, vx: Math.cos(a) * v, vy: Math.sin(a) * v - c * 0.01, life: 0, max: 40 + Math.random() * 30, size: c * (0.02 + Math.random() * 0.03) });
    }
    if (this.particles.length > 300) this.particles.splice(0, this.particles.length - 300);
  }

  private bindInput(): void {
    const pos = (e: PointerEvent) => {
      const r = this.canvas.getBoundingClientRect();
      return hitPit(this.layout, e.clientX - r.left, e.clientY - r.top);
    };
    this.canvas.addEventListener('pointermove', (e) => {
      const p = pos(e);
      if (p !== this.hover) {
        this.hover = p;
        this.dirty = true;
      }
      this.canvas.style.cursor = this.legal.includes(p) ? 'pointer' : 'default';
    });
    this.canvas.addEventListener('pointerleave', () => {
      this.hover = -1;
      this.pressed = -1;
      this.dirty = true;
    });
    this.canvas.addEventListener('pointerdown', (e) => {
      this.pressed = pos(e);
      this.hover = this.pressed;
      this.dirty = true;
    });
    this.canvas.addEventListener('pointerup', (e) => {
      const p = pos(e);
      const ok = p >= 0 && p === this.pressed && this.legal.includes(p);
      this.pressed = -1;
      if (e.pointerType !== 'mouse') this.hover = -1;
      this.dirty = true;
      if (ok) this.onPick?.(p);
    });
    this.canvas.addEventListener('keydown', (e) => {
      if (!this.legal.length) return;
      const order = this.legal.slice().sort((a, b) => a - b);
      const idx = order.indexOf(this.focus);
      if (e.key === 'ArrowRight' || e.key === 'ArrowUp') this.focus = order[(idx + 1) % order.length] ?? -1;
      else if (e.key === 'ArrowLeft' || e.key === 'ArrowDown') this.focus = order[(idx - 1 + order.length) % order.length] ?? -1;
      else if ((e.key === 'Enter' || e.key === ' ') && this.focus >= 0) {
        e.preventDefault();
        this.onPick?.(this.focus);
        return;
      } else if (/^[1-6]$/.test(e.key)) {
        const local = Number(e.key) - 1;
        const pit = order.find((p) => p % 6 === local);
        if (pit !== undefined) this.onPick?.(pit);
        return;
      } else return;
      e.preventDefault();
      this.hover = this.focus;
      this.dirty = true;
    });
  }

  private loop = (): void => {
    this.raf = requestAnimationFrame(this.loop);
    const now = performance.now();
    this.field.update(now, (e) => this.handleEvent(e));
    const effets = this.scene.active(now) || now - Math.max(...this.bonds) < BOND_MS;
    const active = this.field.animating || effets || this.particles.length > 0 || this.flash.size > 0 || this.legal.length > 0 || now < this.hintUntil;
    if (!active && !this.dirty) return;
    this.dirty = false;
    this.draw(now);
  };

  destroy(): void {
    cancelAnimationFrame(this.raf);
    window.removeEventListener('resize', this.onResize);
    this.canvas.remove();
  }

  private draw(now: number): void {
    const { ctx, layout: l } = this;
    ctx.setTransform(this.dpr, 0, 0, this.dpr, 0, 0);
    ctx.clearRect(0, 0, l.w, l.h);
    const choc = this.reduced ? { x: 0, y: 0 } : this.scene.choc(now);
    ctx.setTransform(this.dpr, 0, 0, this.dpr, choc.x * this.dpr, choc.y * this.dpr);
    if (!this.staticLayer) {
      const c = document.createElement('canvas');
      c.width = this.canvas.width;
      c.height = this.canvas.height;
      const g = c.getContext('2d');
      if (g) {
        g.setTransform(this.dpr, 0, 0, this.dpr, 0, 0);
        paintBoard(g, l, this.wood);
      }
      this.staticLayer = c;
    }
    ctx.drawImage(this.staticLayer, 0, 0, l.w, l.h);
    this.drawHighlights(now);
    this.drawSeeds(now);
    this.drawLabels(now);
    this.drawParticles();
    this.scene.draw(this.ctx, this.layout, now);
  }

  private drawHighlights(now: number): void {
    const { ctx, layout: l } = this;
    const pulse = 0.5 + 0.5 * Math.sin(now / 420);
    // Cases jouables : halo doré qui respire.
    for (const i of this.legal) {
      const p = l.pits[i];
      if (!p) continue;
      ctx.strokeStyle = `rgba(243,217,142,${0.25 + pulse * 0.25})`;
      ctx.lineWidth = 2;
      ctx.beginPath();
      ctx.arc(p.x, p.y, p.r + 4, 0, Math.PI * 2);
      ctx.stroke();
    }
    // Dernier coup : origine marquée et chemin discret.
    if (this.lastFrom >= 0 && !this.field.animating) {
      const p = l.pits[this.lastFrom];
      if (p) {
        ctx.fillStyle = 'rgba(245,233,207,0.7)';
        ctx.beginPath();
        ctx.arc(p.x, p.y, l.cell * 0.05, 0, Math.PI * 2);
        ctx.fill();
      }
      const last = this.lastPath[this.lastPath.length - 1];
      const q = last !== undefined ? l.pits[last] : undefined;
      if (q) {
        ctx.strokeStyle = 'rgba(245,233,207,0.35)';
        ctx.setLineDash([4, 5]);
        ctx.lineWidth = 1.5;
        ctx.beginPath();
        ctx.arc(q.x, q.y, q.r + 7, 0, Math.PI * 2);
        ctx.stroke();
        ctx.setLineDash([]);
      }
    }
    // Survol / appui : case choisie et aperçu (arrivée, captures).
    const sel = this.pressed >= 0 ? this.pressed : this.hover >= 0 ? this.hover : this.guide;
    if (sel >= 0 && this.legal.includes(sel)) {
      const p = l.pits[sel];
      if (p) {
        ctx.fillStyle = 'rgba(243,217,142,0.12)';
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2);
        ctx.fill();
        ctx.strokeStyle = PALETTE.goldLight;
        ctx.lineWidth = 3;
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.r + 4, 0, Math.PI * 2);
        ctx.stroke();
      }
      const pv = this.previewFn?.(sel);
      if (pv) {
        const q = l.pits[pv.last];
        if (q) {
          ctx.strokeStyle = 'rgba(245,233,207,0.9)';
          ctx.setLineDash([6, 4]);
          ctx.lineWidth = 2;
          ctx.beginPath();
          ctx.arc(q.x, q.y, q.r + 6, 0, Math.PI * 2);
          ctx.stroke();
          ctx.setLineDash([]);
        }
        for (const c of pv.captured) {
          const cp = l.pits[c];
          if (!cp) continue;
          const g = ctx.createRadialGradient(cp.x, cp.y, cp.r * 0.2, cp.x, cp.y, cp.r * 1.3);
          g.addColorStop(0, 'rgba(196,90,50,0)');
          g.addColorStop(1, `rgba(230,120,60,${0.35 + pulse * 0.3})`);
          ctx.fillStyle = g;
          ctx.beginPath();
          ctx.arc(cp.x, cp.y, cp.r * 1.3, 0, Math.PI * 2);
          ctx.fill();
        }
      }
    }
    if (this.hintPit >= 0 && now < this.hintUntil) {
      const p = l.pits[this.hintPit];
      if (p) {
        const k = (now % 900) / 900;
        ctx.strokeStyle = `rgba(120,220,170,${1 - k})`;
        ctx.lineWidth = 3;
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.r + 4 + k * l.cell * 0.25, 0, Math.PI * 2);
        ctx.stroke();
      }
    }
    // Éclat sur une case capturée.
    for (const [pit, t0] of this.flash) {
      const k = (now - t0) / 600;
      if (k >= 1) {
        this.flash.delete(pit);
        continue;
      }
      const p = l.pits[pit];
      if (!p) continue;
      ctx.fillStyle = `rgba(243,217,142,${0.5 * (1 - k)})`;
      ctx.beginPath();
      ctx.arc(p.x, p.y, p.r * (1 + k * 0.4), 0, Math.PI * 2);
      ctx.fill();
    }
  }

  private drawSeeds(now: number): void {
    const { ctx, layout: l } = this;
    const placed = this.field.seeds.map((s) => ({ s, p: this.field.position(l, s, now) }));
    placed.sort((a, b) => a.p.z - b.p.z);
    const size = l.seedR * 2.6;
    for (const { s, p } of placed) {
      // Ombre au sol, plus diffuse quand la graine vole.
      ctx.fillStyle = `rgba(0,0,0,${0.45 - Math.min(0.3, p.z / (l.cell * 1.5))})`;
      ctx.beginPath();
      ctx.ellipse(p.x + l.seedR * 0.25, p.y + l.seedR * 0.45, l.seedR * (1 + p.z / l.cell), l.seedR * 0.6 * (1 + p.z / l.cell), 0, 0, Math.PI * 2);
      ctx.fill();
      const sprite = this.sprites[s.variant];
      if (!sprite) continue;
      const scale = 1 + p.z / (l.cell * 2.5);
      ctx.save();
      ctx.translate(p.x, p.y - p.z);
      ctx.rotate(s.rot);
      ctx.drawImage(sprite, (-size / 2) * scale, (-size / 2) * scale, size * scale, size * scale);
      ctx.restore();
    }
  }

  private drawLabels(now: number): void {
    if (!this.showCounts) return;
    const { ctx, layout: l } = this;
    const fs = Math.max(11, l.cell * 0.2);
    ctx.font = `700 ${fs}px Nunito, system-ui, sans-serif`;
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    l.labels.forEach((pos, i) => {
      const n = this.field.animating ? this.field.landed(i, now) : this.field.count(i);
      const w = fs * (n >= 10 ? 1.9 : 1.5);
      ctx.fillStyle = 'rgba(15,8,4,0.55)';
      roundRect(ctx, { x: pos.x - w / 2, y: pos.y - fs * 0.7, w, h: fs * 1.4 }, fs * 0.7);
      ctx.fill();
      ctx.fillStyle = n === 0 ? 'rgba(245,233,207,0.35)' : PALETTE.ivory;
      ctx.fillText(String(n), pos.x, pos.y + 1);
    });
    // Totaux des greniers : médaillon posé sur le rebord extérieur, pour ne pas cacher les graines.
    const big = Math.max(16, l.cell * 0.3);
    ctx.font = `800 ${big}px Nunito, system-ui, sans-serif`;
    l.stores.forEach((s, j) => {
      const i = j as Player;
      const n = this.field.animating ? this.field.landed(12 + i, now) : this.field.count(12 + i);
      if (n > this.vus[i]) this.bonds[i] = now;
      this.vus[i] = n;
      const cx = s.x + s.w / 2;
      let cy = s.y + s.h / 2;
      if (l.portrait) cy = i === 0 ? s.y + s.h + big * 0.15 : s.y - big * 0.15;
      else cy = i === 0 ? s.y + s.h + big * 0.1 : s.y - big * 0.1;
      const k = bond(now - this.bonds[i]);
      const rad = big * 0.95 * k;
      if (k > 1) {
        ctx.fillStyle = `rgba(255,214,120,${(k - 1) * 1.6})`;
        ctx.beginPath();
        ctx.arc(cx, cy, rad * 1.45, 0, Math.PI * 2);
        ctx.fill();
      }
      const g = ctx.createLinearGradient(cx, cy - rad, cx, cy + rad);
      g.addColorStop(0, '#f6dc94');
      g.addColorStop(0.55, '#d4a64a');
      g.addColorStop(1, '#8f6420');
      ctx.fillStyle = 'rgba(0,0,0,0.45)';
      ctx.beginPath();
      ctx.arc(cx, cy + 2, rad, 0, Math.PI * 2);
      ctx.fill();
      ctx.fillStyle = g;
      ctx.beginPath();
      ctx.arc(cx, cy, rad, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = 'rgba(255,240,200,0.8)';
      ctx.lineWidth = 1.2;
      ctx.stroke();
      ctx.fillStyle = '#2a1608';
      ctx.font = `800 ${big * k}px Nunito, system-ui, sans-serif`;
      ctx.fillText(String(n), cx, cy + big * 0.04);
      ctx.font = `800 ${big}px Nunito, system-ui, sans-serif`;
    });
  }

  private drawParticles(): void {
    const { ctx } = this;
    for (let i = this.particles.length - 1; i >= 0; i--) {
      const p = this.particles[i] as Particle;
      p.life++;
      p.x += p.vx;
      p.y += p.vy;
      p.vy += 0.05;
      p.vx *= 0.97;
      const k = 1 - p.life / p.max;
      if (k <= 0) {
        this.particles.splice(i, 1);
        continue;
      }
      ctx.fillStyle = `rgba(243,217,142,${k})`;
      ctx.beginPath();
      ctx.arc(p.x, p.y, p.size * k + 0.5, 0, Math.PI * 2);
      ctx.fill();
    }
  }
}
