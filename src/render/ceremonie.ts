import type { GameState } from '../core/rules';

/** Une graine de la mise en place : case d'arrivée, grenier d'où elle part, rang dans la distribution. */
export interface Semaille {
  pit: number;
  store: 12 | 13;
  index: number;
}

/** Durées de la mise en place (ms) : intervalle entre deux graines et durée de vol. */
export const MISE_EN_PLACE = { pas: 24, vol: 320 } as const;

/** Vrai si le plateau est celui d'une partie neuve (aucune graine jouée ni prise). */
export function plateauNeuf(st: GameState): boolean {
  return st.scores[0] === 0 && st.scores[1] === 0 && st.pits.every((n) => n === st.pits[0]) && (st.pits[0] ?? 0) > 0;
}

/**
 * Ordre de distribution des graines au début d'une partie, comme on le fait à la main :
 * un tour de plateau par graine, chaque camp servant sa case et la case d'en face en même temps.
 * Les cases du Sud (0..5) sont servies par le grenier Sud (12), celles du Nord par le grenier Nord (13).
 */
export function ordreMiseEnPlace(counts: readonly number[]): Semaille[] {
  const out: Semaille[] = [];
  const tours = Math.max(0, ...counts.slice(0, 12));
  for (let r = 0; r < tours; r++) {
    for (let i = 0; i < 6; i++) {
      for (const pit of [i, 11 - i]) {
        if ((counts[pit] ?? 0) > r) out.push({ pit, store: pit < 6 ? 12 : 13, index: out.length });
      }
    }
  }
  return out;
}

/** Durée totale de la mise en place pour n graines. */
export function dureeMiseEnPlace(n: number, pas: number = MISE_EN_PLACE.pas, vol: number = MISE_EN_PLACE.vol): number {
  return n <= 0 ? 0 : (n - 1) * pas + vol;
}

/**
 * Case montrée par la main fantôme au tout premier coup : celle qui prend le plus,
 * à défaut la plus à droite (la semaille part aussitôt chez l'adversaire, ce qui se voit bien).
 */
export function caseGuide(legal: readonly number[], gainOf: (pit: number) => number): number {
  let best = -1;
  let bestGain = -1;
  for (const pit of legal) {
    const g = gainOf(pit);
    if (g > bestGain || (g === bestGain && pit > best)) {
      best = pit;
      bestGain = g;
    }
  }
  return best;
}
