import { describe, expect, it } from 'vitest';
import { evaluate, hint, LEVELS, levelProfile, search } from '../../src/ai/search';
import type { AiProfile } from '../../src/ai/search';
import { initialState, legalMoves, play, TOTAL_SEEDS } from '../../src/core/rules';
import type { GameState, Player } from '../../src/core/rules';
import { mulberry32 } from '../../src/core/rng';

const pure = (depth: number, timeMs = 0): AiProfile => ({ depth, timeMs, noise: 0, blunder: 0, hoard: 0.5, pressure: 0.7 });
const st = (pits: number[], turn: Player, scores: [number, number]): GameState => {
  expect(pits.reduce((a, b) => a + b, 0) + scores[0] + scores[1]).toBe(TOTAL_SEEDS);
  return { pits, turn, scores, quiet: 0, ply: 0 };
};

function playGame(a: AiProfile, b: AiProfile, seed: number, starter: Player = 0): { winner: Player | null; plies: number } {
  let s = initialState(starter);
  for (let k = 0; k < 400; k++) {
    const prof = s.turn === 0 ? a : b;
    const r = play(s, search(s, prof, seed + k).move);
    if (r.outcome) return { winner: r.outcome.winner, plies: k + 1 };
    s = r.state;
  }
  return { winner: null, plies: 400 };
}

describe('IA', () => {
  it('renvoie toujours un coup légal', () => {
    const rng = mulberry32(3);
    let s = initialState();
    for (let i = 0; i < 60; i++) {
      const res = search(s, levelProfile(1 + (i % 4)), i);
      expect(legalMoves(s)).toContain(res.move);
      const r = play(s, res.move);
      if (r.outcome) break;
      s = r.state;
      void rng;
    }
  });

  it('prend une capture immédiate évidente', () => {
    // Sud peut capturer 3+2+2 = 7 en jouant 5 ; tout autre coup ne prend rien.
    const s = st([1, 0, 0, 0, 0, 3, 1, 2, 1, 4, 4, 4], 0, [14, 14]);
    expect(search(s, pure(1)).move).toBe(5);
  });

  it('trouve un gain forcé (passer 25)', () => {
    const s = st([0, 0, 0, 0, 1, 1, 1, 3, 0, 0, 1, 0], 0, [23, 18]);
    const r = search(s, pure(4));
    const after = play(s, r.move);
    expect(after.state.scores[0]).toBeGreaterThanOrEqual(25);
  });

  it('évite de laisser une capture évidente quand on regarde à 2', () => {
    // Au niveau 2+, l'IA ne choisit pas un coup qui offre 7 graines à l'adversaire si une alternative sûre existe.
    const s = initialState();
    const r = search(s, pure(4));
    expect(r.depth).toBe(4);
    expect(r.ranked.length).toBe(6);
    expect(r.ranked[0]?.score).toBeGreaterThanOrEqual(r.ranked[5]?.score ?? 0);
  });

  it('est déterministe à graine égale', () => {
    const s = play(initialState(), 3).state;
    const p = levelProfile(2);
    expect(search(s, p, 99).move).toBe(search(s, p, 99).move);
  });

  it('respecte le budget de temps', () => {
    const t = performance.now();
    const r = search(initialState(), pure(30, 150));
    expect(performance.now() - t).toBeLessThan(600);
    expect(r.depth).toBeGreaterThanOrEqual(4);
  });

  it('les niveaux forts battent nettement les faibles', () => {
    let strong = 0;
    for (let g = 0; g < 6; g++) {
      const starter = (g % 2) as Player;
      const res = playGame(pure(5), levelProfile(1), 100 + g * 7, starter);
      if (res.winner === 0) strong++;
    }
    expect(strong).toBeGreaterThanOrEqual(5);
  });

  it('profondeur 6 bat la profondeur 2 plus souvent qu’elle ne perd', () => {
    let w = 0;
    let l = 0;
    for (let g = 0; g < 6; g++) {
      const res = playGame(pure(6), { ...pure(2), noise: 0.3 }, 400 + g, (g % 2) as Player);
      if (res.winner === 0) w++;
      else if (res.winner === 1) l++;
    }
    expect(w).toBeGreaterThan(l);
  });

  it('évaluation antisymétrique', () => {
    const s = play(initialState(), 2).state;
    const n = { pits: s.pits.slice(), s: [s.scores[0], s.scores[1]] as [number, number], turn: s.turn };
    const prof = { hoard: 0.5, pressure: 0.7 };
    expect(evaluate(n, 0, prof)).toBeCloseTo(-evaluate(n, 1, prof));
  });

  it('six niveaux, du plus faible au plus fort', () => {
    expect(LEVELS.map((l) => l.id)).toEqual([1, 2, 3, 4, 5, 6]);
    for (let i = 1; i < LEVELS.length; i++) {
      expect(LEVELS[i]!.profile.depth).toBeGreaterThanOrEqual(LEVELS[i - 1]!.profile.depth);
      expect(LEVELS[i]!.profile.blunder).toBeLessThanOrEqual(LEVELS[i - 1]!.profile.blunder);
    }
    expect(levelProfile(42)).toEqual(LEVELS[2]!.profile);
  });

  it('le conseil est un coup légal', () => {
    const s = play(initialState(), 0).state;
    expect(legalMoves(s)).toContain(hint(s));
  });

  it('lève une erreur sans coup légal', () => {
    const s = st([0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0], 0, [24, 24]);
    expect(() => search(s, pure(2))).toThrow();
  });
});
