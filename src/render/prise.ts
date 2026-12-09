/**
 * La prise : mise en scène des captures (titre qui nomme la prise, onde de choc sur la case,
 * « +N » qui s'envole, médaillon du grenier qui bondit, secousse sur les grosses prises).
 * Fonctions pures, testées dans tests/unit/prise.test.ts.
 */

export interface Prise {
  /** Nombre de cases prises dans le coup. */
  cases: number;
  /** Graines gagnées au total. */
  graines: number;
}

/** Titre qui nomme la prise, du plus simple au plus rare. */
export function titrePrise(p: Prise): string {
  if (p.cases >= 4 || p.graines >= 10) return 'Razzia !';
  if (p.cases === 3) return 'Triple prise !';
  if (p.cases === 2) return 'Double prise !';
  return 'Prise !';
}

/** Ampleur de la prise, de 1 à 4 : règle la taille du titre, l'onde et la secousse. */
export function ampleur(p: Prise): 1 | 2 | 3 | 4 {
  if (p.cases >= 4 || p.graines >= 10) return 4;
  if (p.cases === 3 || p.graines >= 7) return 3;
  if (p.cases === 2 || p.graines >= 4) return 2;
  return 1;
}

export const ONDE_MS = 520;

/** Onde de choc sur une case prise : rayon (en multiple du rayon de case) et opacité. */
export function onde(t: number, force: number): { rayon: number; alpha: number } {
  const k = Math.min(1, Math.max(0, t / ONDE_MS));
  const e = 1 - Math.pow(1 - k, 3);
  return { rayon: 1 + e * (0.5 + 0.18 * force), alpha: (1 - k) * 0.9 };
}

export const SECOUSSE_MS = 280;

/** Décalage du plateau (px) pendant une secousse ; nul pour les petites prises. */
export function secousse(t: number, force: number): { x: number; y: number } {
  if (force < 3 || t < 0 || t >= SECOUSSE_MS) return { x: 0, y: 0 };
  const amp = (force === 4 ? 6 : 3.5) * (1 - t / SECOUSSE_MS);
  return { x: Math.sin(t / 18) * amp, y: Math.cos(t / 23) * amp * 0.6 };
}

export const BOND_MS = 360;

/** Échelle du médaillon d'un grenier quand une graine y tombe : bond rapide puis retour. */
export function bond(t: number): number {
  if (t < 0 || t >= BOND_MS) return 1;
  const k = t / BOND_MS;
  return 1 + 0.32 * Math.sin(Math.PI * k) * (1 - k * 0.5);
}

export const ENVOL_MS = 900;

/** « +N » qui s'élève de la case prise vers le grenier : progression (0 à 1), échelle, opacité. */
export function envol(t: number): { k: number; echelle: number; alpha: number } {
  const k = Math.min(1, Math.max(0, t / ENVOL_MS));
  const pop = k < 0.18 ? 0.6 + (k / 0.18) * 0.6 : 1.2 - Math.min(0.2, (k - 0.18) * 0.5);
  return { k: 1 - Math.pow(1 - k, 2), echelle: pop, alpha: k < 0.75 ? 1 : 1 - (k - 0.75) / 0.25 };
}
