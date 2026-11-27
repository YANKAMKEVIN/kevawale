/**
 * Règles de l'awalé (variante abapa, la plus répandue en compétition).
 *
 * Plateau : 12 cases. Les cases 0..5 appartiennent au joueur 0 (Sud, de gauche à droite),
 * les cases 6..11 au joueur 1 (Nord, de droite à gauche vu du Sud). On sème dans le sens
 * croissant des indices (sens inverse des aiguilles d'une montre vu du Sud).
 *
 * - On prend toutes les graines d'une de ses cases et on les sème une à une dans les cases
 *   suivantes, en sautant la case de départ si l'on en fait le tour (12 graines ou plus).
 * - Si la dernière graine tombe chez l'adversaire et porte la case à 2 ou 3, on la capture,
 *   puis on remonte : chaque case précédente adverse à 2 ou 3 est capturée aussi.
 * - Grand chelem : une capture qui viderait tout le camp adverse n'a pas lieu (le coup reste jouable).
 * - Il faut nourrir : si l'adversaire n'a plus de graines, on doit jouer un coup qui lui en donne.
 *   Si c'est impossible, la partie s'arrête et l'on ramasse les graines de son camp.
 * - Plus de 24 graines capturées : victoire. 24 partout : partie nulle.
 */

export type Player = 0 | 1;
export const PITS = 12;
export const PITS_PER_SIDE = 6;
export const SEEDS_PER_PIT = 4;
export const TOTAL_SEEDS = PITS * SEEDS_PER_PIT;
export const WIN_SCORE = TOTAL_SEEDS / 2 + 1; // 25

/** Au-delà de ce nombre de demi-coups sans capture, la partie est déclarée bloquée. */
export const STALL_LIMIT = 100;

export interface GameState {
  readonly pits: readonly number[];
  readonly scores: readonly [number, number];
  readonly turn: Player;
  /** Demi-coups joués depuis la dernière capture. */
  readonly quiet: number;
  readonly ply: number;
}

export type EndReason = 'score' | 'famine' | 'bloque' | 'abandon';

export interface Outcome {
  readonly over: true;
  readonly winner: Player | null;
  readonly reason: EndReason;
}

/** Ce qu'un coup a produit, utile pour l'animation et l'interface. */
export interface MoveResult {
  readonly state: GameState;
  readonly from: number;
  /** Les cases touchées, dans l'ordre, une entrée par graine semée. */
  readonly path: readonly number[];
  /** Cases capturées (dans l'ordre de ramassage) et nombre de graines prises dans chacune. */
  readonly captures: readonly { pit: number; seeds: number }[];
  /** Vrai si une capture a été annulée par la règle du grand chelem. */
  readonly grandSlam: boolean;
  /** Graines ramassées en fin de partie (famine ou blocage), par joueur. */
  readonly sweep: readonly [number, number] | null;
  readonly outcome: Outcome | null;
}

export const other = (p: Player): Player => (p === 0 ? 1 : 0);
export const owner = (pit: number): Player => (pit < PITS_PER_SIDE ? 0 : 1);
export const sideOf = (p: Player): readonly number[] => (p === 0 ? [0, 1, 2, 3, 4, 5] : [6, 7, 8, 9, 10, 11]);

export function initialState(starter: Player = 0): GameState {
  return { pits: new Array<number>(PITS).fill(SEEDS_PER_PIT), scores: [0, 0], turn: starter, quiet: 0, ply: 0 };
}

export function seedsOnSide(pits: readonly number[], p: Player): number {
  const base = p * PITS_PER_SIDE;
  let n = 0;
  for (let i = base; i < base + PITS_PER_SIDE; i++) n += pits[i] ?? 0;
  return n;
}

/** Résultat brut du semis, sans validation de légalité. Partagé par l'IA (rapide) et le jeu. */
export interface SowResult {
  pits: number[];
  last: number;
  path: number[];
  captured: { pit: number; seeds: number }[];
  gain: number;
  grandSlam: boolean;
}

export function sow(pits: readonly number[], from: number, withPath = true): SowResult {
  const next = pits.slice();
  let seeds = next[from] ?? 0;
  next[from] = 0;
  const path: number[] = [];
  let i = from;
  while (seeds > 0) {
    i = (i + 1) % PITS;
    if (i === from) continue;
    next[i] = (next[i] ?? 0) + 1;
    if (withPath) path.push(i);
    seeds--;
  }
  const mover = owner(from);
  const captured: { pit: number; seeds: number }[] = [];
  let gain = 0;
  let grandSlam = false;
  if (owner(i) !== mover) {
    let j = i;
    while (owner(j) !== mover && (next[j] === 2 || next[j] === 3)) {
      captured.push({ pit: j, seeds: next[j] ?? 0 });
      gain += next[j] ?? 0;
      j--;
      if (j < 0) break;
    }
    if (gain > 0) {
      const opp = other(mover);
      if (gain === seedsOnSide(next, opp)) {
        grandSlam = true;
        captured.length = 0;
        gain = 0;
      } else {
        for (const c of captured) next[c.pit] = 0;
      }
    }
  }
  return { pits: next, last: i, path, captured, gain, grandSlam };
}

/** Coups légaux pour le joueur au trait (obligation de nourrir comprise). */
export function legalMoves(state: GameState): number[] {
  const p = state.turn;
  const oppEmpty = seedsOnSide(state.pits, other(p)) === 0;
  const moves: number[] = [];
  for (const pit of sideOf(p)) {
    const n = state.pits[pit] ?? 0;
    if (n === 0) continue;
    if (oppEmpty && !feeds(pit, n)) continue;
    moves.push(pit);
  }
  return moves;
}

/** Vrai si semer n graines depuis `pit` en dépose au moins une dans le camp adverse. */
export function feeds(pit: number, n: number): boolean {
  const local = pit % PITS_PER_SIDE;
  return local + n >= PITS_PER_SIDE;
}

export function isLegal(state: GameState, pit: number): boolean {
  return legalMoves(state).includes(pit);
}

/** Fin de partie déterminée à partir de l'état (score, famine, blocage). */
export function evaluateEnd(state: GameState): { outcome: Outcome; sweep: [number, number] } | null {
  const [s0, s1] = state.scores;
  if (s0 >= WIN_SCORE) return { outcome: { over: true, winner: 0, reason: 'score' }, sweep: [0, 0] };
  if (s1 >= WIN_SCORE) return { outcome: { over: true, winner: 1, reason: 'score' }, sweep: [0, 0] };
  if (legalMoves(state).length === 0) {
    // Famine : le joueur au trait ne peut pas nourrir (ou n'a rien) — chacun ramasse son camp.
    return finish(state, 'famine');
  }
  if (state.quiet >= STALL_LIMIT) return finish(state, 'bloque');
  if (s0 === TOTAL_SEEDS / 2 && s1 === TOTAL_SEEDS / 2) return { outcome: { over: true, winner: null, reason: 'score' }, sweep: [0, 0] };
  return null;
}

function finish(state: GameState, reason: EndReason): { outcome: Outcome; sweep: [number, number] } {
  const sweep: [number, number] = [seedsOnSide(state.pits, 0), seedsOnSide(state.pits, 1)];
  const a = state.scores[0] + sweep[0];
  const b = state.scores[1] + sweep[1];
  const winner: Player | null = a > b ? 0 : b > a ? 1 : null;
  return { outcome: { over: true, winner, reason }, sweep };
}

/** Joue un coup légal et renvoie le nouvel état avec tout le détail. Lève une erreur si illégal. */
export function play(state: GameState, pit: number): MoveResult {
  if (!isLegal(state, pit)) throw new Error(`Coup illégal : case ${pit}`);
  const r = sow(state.pits, pit);
  const scores: [number, number] = [state.scores[0], state.scores[1]];
  scores[state.turn] += r.gain;
  let next: GameState = {
    pits: r.pits,
    scores,
    turn: other(state.turn),
    quiet: r.gain > 0 ? 0 : state.quiet + 1,
    ply: state.ply + 1,
  };
  const end = evaluateEnd(next);
  let sweep: [number, number] | null = null;
  if (end && (end.outcome.reason === 'famine' || end.outcome.reason === 'bloque')) {
    sweep = end.sweep;
    next = { ...next, pits: new Array<number>(PITS).fill(0), scores: [scores[0] + sweep[0], scores[1] + sweep[1]] };
  }
  return { state: next, from: pit, path: r.path, captures: r.captured, grandSlam: r.grandSlam, sweep, outcome: end?.outcome ?? null };
}

/** Somme de contrôle : aucune graine ne doit apparaître ni disparaître. */
export function conserved(state: GameState): boolean {
  const onBoard = state.pits.reduce((a, b) => a + b, 0);
  return onBoard + state.scores[0] + state.scores[1] === TOTAL_SEEDS && state.pits.every((n) => n >= 0 && Number.isInteger(n));
}

/** Prévisualisation d'un coup pour l'interface (sans le jouer). */
export function preview(state: GameState, pit: number): { last: number; gain: number; grandSlam: boolean; captured: number[] } | null {
  if (!isLegal(state, pit)) return null;
  const r = sow(state.pits, pit, false);
  return { last: r.last, gain: r.gain, grandSlam: r.grandSlam, captured: r.captured.map((c) => c.pit) };
}

/** Clé compacte d'une position (pour tables de transposition et détection de répétition). */
export function positionKey(state: GameState): string {
  return `${state.turn}|${state.pits.join(',')}|${state.scores[0]},${state.scores[1]}`;
}

/** Valide une position arbitraire (sauvegarde, tests). */
export function isValidState(x: unknown): x is GameState {
  if (!x || typeof x !== 'object') return false;
  const s = x as Partial<GameState>;
  if (!Array.isArray(s.pits) || s.pits.length !== PITS) return false;
  if (!Array.isArray(s.scores) || s.scores.length !== 2) return false;
  if (s.turn !== 0 && s.turn !== 1) return false;
  if (typeof s.quiet !== 'number' || typeof s.ply !== 'number') return false;
  const all = [...s.pits, ...s.scores];
  if (!all.every((n) => typeof n === 'number' && Number.isInteger(n) && n >= 0)) return false;
  return conserved(s as GameState);
}
