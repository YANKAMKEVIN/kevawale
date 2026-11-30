import { legalMoves, other, seedsOnSide, sow, WIN_SCORE, PITS_PER_SIDE } from '../core/rules';
import type { GameState, Player } from '../core/rules';
import { mulberry32 } from '../core/rng';

/** Réglages d'un adversaire artificiel. */
export interface AiProfile {
  /** Profondeur maximale (demi-coups). */
  depth: number;
  /** Budget de temps en ms pour l'approfondissement itératif (0 = profondeur fixe). */
  timeMs: number;
  /** Bruit ajouté aux évaluations à la racine (en graines). Rend l'adversaire humain. */
  noise: number;
  /** Probabilité de jouer un coup au hasard (bévue). */
  blunder: number;
  /** Style : poids des graines dans son propre camp (réserve). */
  hoard: number;
  /** Style : poids de la vulnérabilité adverse (cases à 1 ou 2 graines). */
  pressure: number;
}

export interface SearchResult {
  move: number;
  score: number;
  depth: number;
  nodes: number;
  /** Évaluation de chaque coup à la racine (même ordre que legalMoves). */
  ranked: { move: number; score: number }[];
}

const MATE = 10_000;

interface Node {
  pits: number[];
  s: [number, number];
  turn: Player;
}

interface Entry {
  depth: number;
  value: number;
  flag: 0 | 1 | 2; // 0 exact, 1 borne basse, 2 borne haute
  best: number;
}

/** Évaluation statique du point de vue du joueur `p`. */
export function evaluate(n: Node, p: Player, prof: Pick<AiProfile, 'hoard' | 'pressure'>): number {
  const q = other(p);
  let v = (n.s[p] - n.s[q]) * 10;
  const mine = seedsOnSide(n.pits, p);
  const theirs = seedsOnSide(n.pits, q);
  v += (mine - theirs) * prof.hoard;
  // Cases adverses fragiles (1 ou 2 graines) : cibles futures. Les miennes : faiblesses.
  let weakQ = 0;
  let weakP = 0;
  for (let i = 0; i < PITS_PER_SIDE; i++) {
    const a = n.pits[p * PITS_PER_SIDE + i] ?? 0;
    const b = n.pits[q * PITS_PER_SIDE + i] ?? 0;
    if (a === 1 || a === 2) weakP++;
    if (b === 1 || b === 2) weakQ++;
    // Une grosse case (kroo) permet un tour complet et une rafle.
    if (a >= 12) v += 3 * prof.hoard;
    if (b >= 12) v -= 3 * prof.hoard;
  }
  v += (weakQ - weakP) * prof.pressure;
  return v;
}

function terminal(n: Node): number | null {
  if (n.s[0] >= WIN_SCORE) return n.turn === 0 ? MATE : -MATE;
  if (n.s[1] >= WIN_SCORE) return n.turn === 1 ? MATE : -MATE;
  return null;
}

function movesFor(n: Node): number[] {
  return legalMoves({ pits: n.pits, scores: n.s, turn: n.turn, quiet: 0, ply: 0 });
}

function child(n: Node, move: number): Node {
  const r = sow(n.pits, move, false);
  const s: [number, number] = [n.s[0], n.s[1]];
  s[n.turn] += r.gain;
  return { pits: r.pits, s, turn: other(n.turn) };
}

/** Valeur finale quand le joueur au trait ne peut plus jouer (famine) : chacun ramasse son camp. */
function famineValue(n: Node): number {
  const a = n.s[n.turn] + seedsOnSide(n.pits, n.turn);
  const b = n.s[other(n.turn)] + seedsOnSide(n.pits, other(n.turn));
  if (a === b) return 0;
  return a > b ? MATE / 2 + (a - b) : -MATE / 2 - (b - a);
}

class Searcher {
  nodes = 0;
  readonly tt = new Map<string, Entry>();
  private deadline = Infinity;
  aborted = false;

  constructor(private readonly prof: AiProfile) {}

  setDeadline(t: number): void {
    this.deadline = t;
  }

  negamax(n: Node, depth: number, alpha: number, beta: number, ply: number): number {
    this.nodes++;
    if ((this.nodes & 1023) === 0 && performance.now() > this.deadline) this.aborted = true;
    if (this.aborted) return 0;
    const t = terminal(n);
    if (t !== null) return t > 0 ? t - ply : t + ply;
    const moves = movesFor(n);
    if (moves.length === 0) return famineValue(n);
    if (depth <= 0) return evaluate(n, n.turn, this.prof);

    const key = `${n.turn}${n.pits.join('.')}:${n.s[0]}:${n.s[1]}`;
    const e = this.tt.get(key);
    const alpha0 = alpha;
    if (e && e.depth >= depth) {
      if (e.flag === 0) return e.value;
      if (e.flag === 1) alpha = Math.max(alpha, e.value);
      else beta = Math.min(beta, e.value);
      if (alpha >= beta) return e.value;
    }
    // Ordre des coups : meilleur coup connu, puis captures, puis le reste.
    const ordered = order(n, moves, e?.best);
    let best = -Infinity;
    let bestMove = ordered[0] ?? -1;
    for (const m of ordered) {
      const v = -this.negamax(child(n, m), depth - 1, -beta, -alpha, ply + 1);
      if (this.aborted) return 0;
      if (v > best) {
        best = v;
        bestMove = m;
      }
      if (v > alpha) alpha = v;
      if (alpha >= beta) break;
    }
    const flag: Entry['flag'] = best <= alpha0 ? 2 : best >= beta ? 1 : 0;
    if (this.tt.size > 400_000) this.tt.clear();
    this.tt.set(key, { depth, value: best, flag, best: bestMove });
    return best;
  }
}

function order(n: Node, moves: number[], hint: number | undefined): number[] {
  const scored = moves.map((m) => {
    const r = sow(n.pits, m, false);
    return { m, k: (m === hint ? 1000 : 0) + r.gain * 10 + (n.pits[m] ?? 0) * 0.01 };
  });
  scored.sort((a, b) => b.k - a.k);
  return scored.map((x) => x.m);
}

/** Cherche le meilleur coup. `seed` rend le bruit et les bévues reproductibles. */
export function search(state: GameState, prof: AiProfile, seed = 1): SearchResult {
  const root: Node = { pits: state.pits.slice(), s: [state.scores[0], state.scores[1]], turn: state.turn };
  const moves = legalMoves(state);
  if (moves.length === 0) throw new Error('Aucun coup légal');
  const rng = mulberry32(seed);
  const s = new Searcher(prof);
  const start = performance.now();
  let ranked = moves.map((move) => ({ move, score: 0 }));
  let reached = 0;
  const maxDepth = Math.max(1, prof.depth);
  for (let d = 1; d <= maxDepth; d++) {
    if (prof.timeMs > 0) s.setDeadline(start + prof.timeMs);
    const iter: { move: number; score: number }[] = [];
    for (const m of order(root, moves, ranked[0]?.move)) {
      const v = -s.negamax(child(root, m), d - 1, -MATE * 2, MATE * 2, 1);
      if (s.aborted) break;
      iter.push({ move: m, score: v });
    }
    if (s.aborted) break;
    iter.sort((a, b) => b.score - a.score);
    ranked = iter;
    reached = d;
    if (Math.abs(iter[0]?.score ?? 0) >= MATE / 2) break; // issue forcée trouvée
    if (prof.timeMs > 0 && performance.now() - start > prof.timeMs * 0.45) break;
  }
  // Personnalité : bruit et bévues, jamais sur un gain ou une défense forcée évidents.
  let pick = ranked[0] ?? { move: moves[0] as number, score: 0 };
  const forced = Math.abs(pick.score) >= MATE / 2;
  if (!forced && prof.blunder > 0 && rng() < prof.blunder) {
    pick = ranked[Math.floor(rng() * ranked.length)] ?? pick;
  } else if (!forced && prof.noise > 0) {
    let bestNoisy = -Infinity;
    for (const r of ranked) {
      const v = r.score + (rng() * 2 - 1) * prof.noise * 10;
      if (v > bestNoisy) {
        bestNoisy = v;
        pick = r;
      }
    }
  }
  return { move: pick.move, score: pick.score, depth: reached, nodes: s.nodes, ranked };
}

/** Les six niveaux de difficulté proposés en partie rapide. */
export const LEVELS: readonly { id: number; name: string; blurb: string; profile: AiProfile }[] = [
  { id: 1, name: 'Novice', blurb: 'Découvre les semailles, joue souvent au hasard.', profile: { depth: 1, timeMs: 0, noise: 2.5, blunder: 0.45, hoard: 0.2, pressure: 0.2 } },
  { id: 2, name: 'Apprenti', blurb: 'Saisit les captures faciles, oublie de se protéger.', profile: { depth: 2, timeMs: 0, noise: 1.2, blunder: 0.15, hoard: 0.3, pressure: 0.3 } },
  { id: 3, name: 'Habitué', blurb: 'Voit deux coups d’avance. Un bon partenaire du soir.', profile: { depth: 4, timeMs: 0, noise: 0.6, blunder: 0.04, hoard: 0.4, pressure: 0.5 } },
  { id: 4, name: 'Expert', blurb: 'Calcule les rafles et prépare ses greniers.', profile: { depth: 6, timeMs: 400, noise: 0.25, blunder: 0, hoard: 0.5, pressure: 0.7 } },
  { id: 5, name: 'Maître', blurb: 'Lit la partie loin devant. Peu d’erreurs.', profile: { depth: 9, timeMs: 700, noise: 0.05, blunder: 0, hoard: 0.6, pressure: 0.8 } },
  { id: 6, name: 'Grand Maître', blurb: 'Calcul profond, aucune pitié.', profile: { depth: 20, timeMs: 1200, noise: 0, blunder: 0, hoard: 0.6, pressure: 0.9 } },
];

export function levelProfile(id: number): AiProfile {
  const l = LEVELS.find((x) => x.id === id) ?? LEVELS[2];
  return { ...(l as (typeof LEVELS)[number]).profile };
}

/** Conseil pour le joueur humain : le meilleur coup selon une recherche solide et rapide. */
export function hint(state: GameState): number {
  return search(state, { depth: 8, timeMs: 350, noise: 0, blunder: 0, hoard: 0.5, pressure: 0.7 }).move;
}

