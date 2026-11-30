/**
 * Mise en scène de la fin de partie : scores qui défilent, pluie de graines d'or à la victoire,
 * étoiles qui tombent une à une avec un son et une vibration.
 * Les calculs (courbe du compteur, graines) sont purs et testés ; le dessin est léger (≤ 90 graines, ~3 s).
 */

/** Valeur affichée par un compteur à l'instant t (0 → 1), courbe « ease-out » : vite au début, se pose à la fin. */
export function countAt(t: number, to: number): number {
  const k = Math.min(1, Math.max(0, t));
  return Math.round(to * (1 - Math.pow(1 - k, 3)));
}

export interface FallingSeed {
  x: number;
  y: number;
  vy: number;
  vx: number;
  rot: number;
  spin: number;
  size: number;
  hue: 0 | 1 | 2 | 3;
}

/** Graines de départ, au-dessus de l'écran, réparties sur toute la largeur (rng injectable pour les tests). */
export function spawnSeeds(n: number, w: number, h: number, rng: () => number = Math.random): FallingSeed[] {
  const unit = Math.max(6, Math.min(w, h) * 0.018);
  return Array.from({ length: n }, (_, i) => ({
    x: ((i + rng()) / n) * w,
    y: -unit * 2 - rng() * h * 0.9,
    vx: (rng() - 0.5) * unit * 0.12,
    vy: unit * (0.35 + rng() * 0.35),
    rot: rng() * Math.PI * 2,
    spin: (rng() - 0.5) * 0.18,
    size: unit * (0.8 + rng() * 0.6),
    hue: Math.floor(rng() * 4) as FallingSeed['hue'],
  }));
}

/** Avance d'une image (dt en images de 60 Hz) ; légère gravité. */
export function stepSeeds(seeds: FallingSeed[], dt: number): void {
  for (const s of seeds) {
    s.vy += 0.02 * s.size * dt;
    s.x += s.vx * dt;
    s.y += s.vy * dt;
    s.rot += s.spin * dt;
  }
}

const COLORS: readonly [string, string][] = [
  ['#fff0bf', '#c9962f'],
  ['#e9b46a', '#8a4f1c'],
  ['#d9d2c4', '#6f6a60'],
  ['#c77a4a', '#5e2a12'],
];

export const reducedMotion = (): boolean => typeof matchMedia === 'function' && matchMedia('(prefers-reduced-motion: reduce)').matches;

/** Pluie de graines d'or derrière la fenêtre de résultat. Se retire seule. */
export function seedRain(host: HTMLElement, count = 80, durationMs = 3200): void {
  if (reducedMotion()) return;
  const canvas = document.createElement('canvas');
  canvas.className = 'seed-rain';
  canvas.setAttribute('aria-hidden', 'true');
  host.prepend(canvas);
  const dpr = Math.min(2, window.devicePixelRatio || 1);
  const w = host.clientWidth || window.innerWidth;
  const h = host.clientHeight || window.innerHeight;
  canvas.width = Math.round(w * dpr);
  canvas.height = Math.round(h * dpr);
  const g = canvas.getContext('2d');
  if (!g) return canvas.remove();
  g.scale(dpr, dpr);
  const seeds = spawnSeeds(count, w, h);
  const t0 = performance.now();
  let last = t0;
  const frame = (now: number): void => {
    const dt = Math.min(3, (now - last) / 16.67);
    last = now;
    stepSeeds(seeds, dt);
    const age = now - t0;
    g.clearRect(0, 0, w, h);
    g.globalAlpha = age > durationMs - 600 ? Math.max(0, (durationMs - age) / 600) : 1;
    for (const s of seeds) {
      if (s.y > h + s.size * 2) continue;
      const [light, dark] = COLORS[s.hue] as [string, string];
      g.save();
      g.translate(s.x, s.y);
      g.rotate(s.rot);
      const grad = g.createRadialGradient(-s.size * 0.3, -s.size * 0.3, s.size * 0.1, 0, 0, s.size);
      grad.addColorStop(0, light);
      grad.addColorStop(1, dark);
      g.fillStyle = grad;
      g.beginPath();
      g.ellipse(0, 0, s.size, s.size * 0.72, 0, 0, Math.PI * 2);
      g.fill();
      g.restore();
    }
    if (age < durationMs && canvas.isConnected) requestAnimationFrame(frame);
    else canvas.remove();
  };
  requestAnimationFrame(frame);
}

/** Fait défiler les nombres marqués data-count de 0 jusqu'à leur valeur. */
export function countUp(root: HTMLElement, durationMs = 900): void {
  const els = [...root.querySelectorAll<HTMLElement>('[data-count]')];
  if (reducedMotion() || durationMs <= 0) return;
  const t0 = performance.now();
  const tick = (now: number): void => {
    const t = (now - t0) / durationMs;
    for (const el of els) el.textContent = String(countAt(t, Number(el.dataset.count)));
    if (t < 1 && root.isConnected) requestAnimationFrame(tick);
  };
  for (const el of els) el.textContent = '0';
  requestAnimationFrame(tick);
}
