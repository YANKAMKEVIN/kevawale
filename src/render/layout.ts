/**
 * Géométrie du plateau selon la taille de l'écran. Pur et testable.
 * - Paysage : deux rangées horizontales, greniers à gauche (Nord) et à droite (Sud).
 * - Portrait : deux colonnes (Sud à droite, sème vers le haut), greniers en haut (Nord) et en bas (Sud).
 */

export interface Circle {
  x: number;
  y: number;
  r: number;
}
export interface Rect {
  x: number;
  y: number;
  w: number;
  h: number;
}

export interface Layout {
  w: number;
  h: number;
  portrait: boolean;
  cell: number;
  board: Rect & { radius: number };
  pits: Circle[];
  /** stores[0] : grenier Sud (joueur), stores[1] : grenier Nord. */
  stores: [Rect, Rect];
  seedR: number;
  /** Position des étiquettes de compte, une par case. */
  labels: { x: number; y: number }[];
}

export function computeLayout(w: number, h: number, insets: { top: number; bottom: number } = { top: 0, bottom: 0 }): Layout {
  const availH = Math.max(100, h - insets.top - insets.bottom);
  const cy = insets.top + availH / 2;
  const cx = w / 2;
  const portrait = w < availH * 0.95;
  const pits: Circle[] = [];
  const labels: { x: number; y: number }[] = [];
  let cell: number;
  let board: Layout['board'];
  let stores: [Rect, Rect];

  if (!portrait) {
    cell = Math.min((w * 0.96) / 8.5, (availH * 0.94) / 3.1);
    const r = cell * 0.41;
    for (let i = 0; i < 6; i++) {
      pits.push({ x: cx + (i - 2.5) * cell, y: cy + cell * 0.6, r });
      labels.push({ x: cx + (i - 2.5) * cell, y: cy + cell * 0.6 + r + cell * 0.2 });
    }
    for (let k = 0; k < 6; k++) {
      pits.push({ x: cx + (2.5 - k) * cell, y: cy - cell * 0.6, r });
      labels.push({ x: cx + (2.5 - k) * cell, y: cy - cell * 0.6 - r - cell * 0.2 });
    }
    const sw = cell * 0.95;
    const sh = cell * 2.05;
    stores = [
      { x: cx + 3.62 * cell - sw / 2, y: cy - sh / 2, w: sw, h: sh },
      { x: cx - 3.62 * cell - sw / 2, y: cy - sh / 2, w: sw, h: sh },
    ];
    const bw = cell * 8.4;
    const bh = cell * 2.95;
    board = { x: cx - bw / 2, y: cy - bh / 2, w: bw, h: bh, radius: cell * 0.55 };
  } else {
    cell = Math.min((w * 0.94) / 3.1, (availH * 0.96) / 8.5);
    const r = cell * 0.41;
    for (let i = 0; i < 6; i++) {
      pits.push({ x: cx + cell * 0.6, y: cy + (2.5 - i) * cell, r });
      labels.push({ x: cx + cell * 0.6 + r + cell * 0.2, y: cy + (2.5 - i) * cell });
    }
    for (let k = 0; k < 6; k++) {
      pits.push({ x: cx - cell * 0.6, y: cy + (k - 2.5) * cell, r });
      labels.push({ x: cx - cell * 0.6 - r - cell * 0.2, y: cy + (k - 2.5) * cell });
    }
    const sw = cell * 2.05;
    const sh = cell * 0.95;
    stores = [
      { x: cx - sw / 2, y: cy + 3.62 * cell - sh / 2, w: sw, h: sh },
      { x: cx - sw / 2, y: cy - 3.62 * cell - sh / 2, w: sw, h: sh },
    ];
    const bw = cell * 2.95;
    const bh = cell * 8.4;
    board = { x: cx - bw / 2, y: cy - bh / 2, w: bw, h: bh, radius: cell * 0.55 };
  }
  return { w, h, portrait, cell, board, pits, stores, seedR: cell * 0.095, labels };
}

/** Case touchée par un point (tolérance généreuse pour le doigt), ou -1. */
export function hitPit(l: Layout, x: number, y: number): number {
  let best = -1;
  let bestD = Infinity;
  for (let i = 0; i < l.pits.length; i++) {
    const p = l.pits[i] as Circle;
    const d = Math.hypot(x - p.x, y - p.y);
    if (d <= p.r * 1.25 && d < bestD) {
      best = i;
      bestD = d;
    }
  }
  return best;
}

const GOLDEN = Math.PI * (3 - Math.sqrt(5));

/** Position de la k-ième graine dans une case (phyllotaxie : stable quand on en ajoute). */
export function slotInPit(c: Circle, k: number, seedR: number): { x: number; y: number } {
  const step = seedR * 1.25;
  const maxR = c.r - seedR * 1.3;
  let rad = step * Math.sqrt(k + 0.35);
  // Au-delà du bord, on repart au centre avec un décalage : les graines s'empilent.
  const ring = Math.floor(rad / Math.max(1, maxR));
  if (ring > 0) rad = (rad % Math.max(1, maxR)) * 0.9 + seedR * 0.4;
  const a = k * GOLDEN + ring * 0.9;
  return { x: c.x + Math.cos(a) * rad, y: c.y + Math.sin(a) * rad };
}

/** Position de la k-ième graine dans un grenier (répartition pseudo-aléatoire stable). */
export function slotInStore(r: Rect, k: number, seedR: number): { x: number; y: number } {
  const pad = seedR * 2;
  const h1 = Math.sin(k * 12.9898 + 4.1) * 43758.5453;
  const h2 = Math.sin(k * 78.233 + 1.7) * 12345.6789;
  const fx = h1 - Math.floor(h1);
  const fy = h2 - Math.floor(h2);
  return { x: r.x + pad + fx * (r.w - pad * 2), y: r.y + pad + fy * (r.h - pad * 2) };
}
