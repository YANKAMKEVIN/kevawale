import type { Circle, Layout, Rect } from './layout';

/** Palette de la direction artistique : ébène, or bruni, terre cuite, indigo, ivoire. */
export const PALETTE = {
  ebony: '#170d08',
  woodDark: '#2c170c',
  wood: '#4a2814',
  woodLight: '#7a4a26',
  gold: '#d4a64a',
  goldLight: '#f3d98e',
  terracotta: '#c45a32',
  indigo: '#2b3a67',
  ivory: '#f5e9cf',
};

const SEED_COLORS: readonly [string, string, string][] = [
  // [reflet, teinte, ombre]
  ['#ffe2a8', '#c8862e', '#5a3510'],
  ['#fff0bf', '#d9a441', '#6b4a12'],
  ['#f2b98a', '#8a4b24', '#3a1a08'],
  ['#d8d0c4', '#6e655b', '#2a2520'],
  ['#fff6d2', '#e3bd5f', '#7a5a18'],
];

export function roundRect(ctx: CanvasRenderingContext2D, r: Rect, radius: number): void {
  const rr = Math.min(radius, r.w / 2, r.h / 2);
  ctx.beginPath();
  ctx.moveTo(r.x + rr, r.y);
  ctx.arcTo(r.x + r.w, r.y, r.x + r.w, r.y + r.h, rr);
  ctx.arcTo(r.x + r.w, r.y + r.h, r.x, r.y + r.h, rr);
  ctx.arcTo(r.x, r.y + r.h, r.x, r.y, rr);
  ctx.arcTo(r.x, r.y, r.x + r.w, r.y, rr);
  ctx.closePath();
}

/** Sprites de graines pré-rendus (un par teinte) : brillance laquée, reflet spéculaire. */
export function makeSeedSprites(seedR: number, dpr: number): HTMLCanvasElement[] {
  const size = Math.ceil(seedR * 2.6 * dpr);
  return SEED_COLORS.map(([hi, base, lo]) => {
    const c = document.createElement('canvas');
    c.width = c.height = Math.max(4, size);
    const g = c.getContext('2d');
    if (!g) return c;
    g.scale(dpr, dpr);
    const cx = (size / dpr) / 2;
    const rx = seedR * 1.12;
    const ry = seedR * 0.9;
    const grad = g.createRadialGradient(cx - rx * 0.35, cx - ry * 0.45, seedR * 0.1, cx, cx, rx * 1.1);
    grad.addColorStop(0, hi);
    grad.addColorStop(0.35, base);
    grad.addColorStop(1, lo);
    g.fillStyle = grad;
    g.beginPath();
    g.ellipse(cx, cx, rx, ry, 0, 0, Math.PI * 2);
    g.fill();
    // Hile de la graine : petite marque sombre.
    g.fillStyle = 'rgba(30,15,5,0.35)';
    g.beginPath();
    g.ellipse(cx + rx * 0.55, cx + ry * 0.1, rx * 0.12, ry * 0.22, 0.3, 0, Math.PI * 2);
    g.fill();
    // Reflet spéculaire.
    g.fillStyle = 'rgba(255,255,255,0.75)';
    g.beginPath();
    g.ellipse(cx - rx * 0.35, cx - ry * 0.42, rx * 0.28, ry * 0.16, -0.4, 0, Math.PI * 2);
    g.fill();
    return c;
  });
}

/** Grain de bois procédural (si la texture peinte n'est pas encore chargée). */
function paintWood(ctx: CanvasRenderingContext2D, r: Rect, vertical: boolean): void {
  const base = ctx.createLinearGradient(r.x, r.y, r.x + r.w, r.y + r.h);
  base.addColorStop(0, '#3d200f');
  base.addColorStop(0.5, PALETTE.wood);
  base.addColorStop(1, '#2a150a');
  ctx.fillStyle = base;
  ctx.fillRect(r.x, r.y, r.w, r.h);
  const len = vertical ? r.h : r.w;
  const across = vertical ? r.w : r.h;
  const lines = Math.ceil(across / 3);
  for (let i = 0; i < lines; i++) {
    const t = i / lines;
    const off = t * across;
    const phase = Math.sin(i * 1.7) * 3;
    ctx.strokeStyle = i % 7 === 0 ? 'rgba(220,160,90,0.10)' : i % 3 === 0 ? 'rgba(10,4,0,0.22)' : 'rgba(140,80,40,0.10)';
    ctx.lineWidth = i % 5 === 0 ? 1.6 : 0.8;
    ctx.beginPath();
    for (let s = 0; s <= len; s += 12) {
      const wob = Math.sin(s / (60 + (i % 11) * 9) + phase) * (4 + (i % 4)) + Math.sin(s / 17 + i) * 0.6;
      const a = s;
      const b = off + wob;
      if (vertical) {
        if (s === 0) ctx.moveTo(r.x + b, r.y + a);
        else ctx.lineTo(r.x + b, r.y + a);
      } else if (s === 0) ctx.moveTo(r.x + a, r.y + b);
      else ctx.lineTo(r.x + a, r.y + b);
    }
    ctx.stroke();
  }
}

function paintBowl(ctx: CanvasRenderingContext2D, x: number, y: number, rx: number, ry: number, radius: number | null): void {
  const shape = () => {
    if (radius === null) {
      ctx.beginPath();
      ctx.ellipse(x, y, rx, ry, 0, 0, Math.PI * 2);
    } else roundRect(ctx, { x: x - rx, y: y - ry, w: rx * 2, h: ry * 2 }, radius);
  };
  // Lèvre claire autour du creux.
  ctx.save();
  ctx.shadowColor = 'rgba(255,210,150,0.25)';
  ctx.shadowOffsetY = 1.5;
  shape();
  const lip = ctx.createLinearGradient(x, y - ry, x, y + ry);
  lip.addColorStop(0, 'rgba(10,4,0,0.9)');
  lip.addColorStop(1, 'rgba(120,70,35,0.9)');
  ctx.fillStyle = lip;
  ctx.fill();
  ctx.restore();
  // Creux : dégradé radial décentré (lumière en haut à gauche).
  ctx.save();
  shape();
  ctx.clip();
  const g = ctx.createRadialGradient(x + rx * 0.25, y + ry * 0.3, Math.min(rx, ry) * 0.1, x, y, Math.max(rx, ry) * 1.05);
  g.addColorStop(0, '#5a321a');
  g.addColorStop(0.6, '#2e170b');
  g.addColorStop(1, '#0e0603');
  ctx.fillStyle = g;
  ctx.fillRect(x - rx, y - ry, rx * 2, ry * 2);
  // Ombre portée intérieure en haut.
  ctx.strokeStyle = 'rgba(0,0,0,0.55)';
  ctx.lineWidth = Math.min(rx, ry) * 0.35;
  ctx.beginPath();
  if (radius === null) ctx.ellipse(x, y - ry * 0.12, rx * 1.08, ry * 1.08, 0, Math.PI * 1.05, Math.PI * 1.95);
  ctx.stroke();
  ctx.restore();
  // Filet d'or.
  shape();
  ctx.strokeStyle = 'rgba(212,166,74,0.55)';
  ctx.lineWidth = 1.2;
  ctx.stroke();
}

/** Motif en triangles (inspiré des étoffes ndop et des sculptures) le long d'un segment. */
function triangleBand(ctx: CanvasRenderingContext2D, x0: number, y0: number, x1: number, y1: number, size: number): void {
  const len = Math.hypot(x1 - x0, y1 - y0);
  const n = Math.max(2, Math.floor(len / (size * 1.6)));
  const ux = (x1 - x0) / len;
  const uy = (y1 - y0) / len;
  const nx = -uy;
  const ny = ux;
  for (let i = 0; i < n; i++) {
    const t = (i + 0.5) / n;
    const cx = x0 + (x1 - x0) * t;
    const cy = y0 + (y1 - y0) * t;
    const flip = i % 2 === 0 ? 1 : -1;
    ctx.fillStyle = i % 2 === 0 ? 'rgba(212,166,74,0.55)' : 'rgba(196,90,50,0.45)';
    ctx.beginPath();
    ctx.moveTo(cx - ux * size * 0.6 - nx * size * 0.4 * flip, cy - uy * size * 0.6 - ny * size * 0.4 * flip);
    ctx.lineTo(cx + ux * size * 0.6 - nx * size * 0.4 * flip, cy + uy * size * 0.6 - ny * size * 0.4 * flip);
    ctx.lineTo(cx + nx * size * 0.45 * flip, cy + ny * size * 0.45 * flip);
    ctx.closePath();
    ctx.fill();
  }
}

/** Peint la couche statique du plateau (bois, creux, incrustations). */
export function paintBoard(ctx: CanvasRenderingContext2D, l: Layout, wood: CanvasImageSource | null): void {
  const b = l.board;
  ctx.save();
  ctx.shadowColor = 'rgba(0,0,0,0.6)';
  ctx.shadowBlur = l.cell * 0.6;
  ctx.shadowOffsetY = l.cell * 0.18;
  roundRect(ctx, b, b.radius);
  ctx.fillStyle = PALETTE.woodDark;
  ctx.fill();
  ctx.restore();

  ctx.save();
  roundRect(ctx, b, b.radius);
  ctx.clip();
  if (wood) {
    const pat = ctx.createPattern(wood, 'repeat');
    if (pat) {
      ctx.fillStyle = pat;
      ctx.fillRect(b.x, b.y, b.w, b.h);
    }
    ctx.fillStyle = 'rgba(40,18,6,0.25)';
    ctx.fillRect(b.x, b.y, b.w, b.h);
  } else paintWood(ctx, b, l.portrait);
  // Vernis : lumière chaude en haut, assombrissement sur les bords.
  const sheen = ctx.createLinearGradient(b.x, b.y, b.x + b.w * 0.3, b.y + b.h);
  sheen.addColorStop(0, 'rgba(255,220,170,0.16)');
  sheen.addColorStop(0.5, 'rgba(255,220,170,0.02)');
  sheen.addColorStop(1, 'rgba(0,0,0,0.25)');
  ctx.fillStyle = sheen;
  ctx.fillRect(b.x, b.y, b.w, b.h);
  const vig = ctx.createRadialGradient(b.x + b.w / 2, b.y + b.h / 2, Math.min(b.w, b.h) * 0.3, b.x + b.w / 2, b.y + b.h / 2, Math.max(b.w, b.h) * 0.7);
  vig.addColorStop(0, 'rgba(0,0,0,0)');
  vig.addColorStop(1, 'rgba(0,0,0,0.35)');
  ctx.fillStyle = vig;
  ctx.fillRect(b.x, b.y, b.w, b.h);
  ctx.restore();

  // Biseau et double filet d'or.
  roundRect(ctx, b, b.radius);
  ctx.strokeStyle = 'rgba(255,220,160,0.25)';
  ctx.lineWidth = 2;
  ctx.stroke();
  const inset = l.cell * 0.12;
  roundRect(ctx, { x: b.x + inset, y: b.y + inset, w: b.w - inset * 2, h: b.h - inset * 2 }, b.radius - inset);
  ctx.strokeStyle = 'rgba(212,166,74,0.7)';
  ctx.lineWidth = 1.5;
  ctx.stroke();

  // Bande centrale de motifs entre les deux rangées.
  const p0 = l.pits[0] as Circle;
  const p5 = l.pits[5] as Circle;
  const p6 = l.pits[11] as Circle;
  const size = l.cell * 0.13;
  if (!l.portrait) {
    const y = (p0.y + p6.y) / 2;
    triangleBand(ctx, p0.x - p0.r, y, p5.x + p5.r, y, size);
  } else {
    const x = (p0.x + p6.x) / 2;
    triangleBand(ctx, x, p0.y + p0.r, x, p5.y - p5.r, size);
  }

  for (const p of l.pits) paintBowl(ctx, p.x, p.y, p.r, p.r, null);
  for (const s of l.stores) paintBowl(ctx, s.x + s.w / 2, s.y + s.h / 2, s.w / 2, s.h / 2, Math.min(s.w, s.h) / 2);
}
