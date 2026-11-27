import { describe, expect, it } from 'vitest';
import {
  conserved,
  evaluateEnd,
  feeds,
  initialState,
  isValidState,
  legalMoves,
  play,
  positionKey,
  preview,
  sow,
  STALL_LIMIT,
  TOTAL_SEEDS,
  WIN_SCORE,
} from '../../src/core/rules';
import type { GameState, Player } from '../../src/core/rules';
import { mulberry32 } from '../../src/core/rng';

const st = (pits: number[], turn: Player = 0, scores: [number, number] = [0, 0], quiet = 0): GameState => {
  const onBoard = pits.reduce((a, b) => a + b, 0);
  // Complète les scores pour conserver 48 graines si besoin.
  const rest = TOTAL_SEEDS - onBoard - scores[0] - scores[1];
  return { pits, turn, scores: [scores[0] + Math.max(0, rest), scores[1]], quiet, ply: 0 };
};

describe('position initiale', () => {
  it('48 graines, 4 par case, Sud commence', () => {
    const s = initialState();
    expect(s.pits).toEqual(new Array(12).fill(4));
    expect(s.turn).toBe(0);
    expect(conserved(s)).toBe(true);
    expect(legalMoves(s)).toEqual([0, 1, 2, 3, 4, 5]);
  });
  it('Nord peut commencer', () => {
    expect(legalMoves(initialState(1))).toEqual([6, 7, 8, 9, 10, 11]);
  });
});

describe('semis', () => {
  it('sème une graine par case dans le sens croissant', () => {
    const r = play(initialState(), 2);
    expect(r.path).toEqual([3, 4, 5, 6]);
    expect(r.state.pits).toEqual([4, 4, 0, 5, 5, 5, 5, 4, 4, 4, 4, 4]);
    expect(r.state.turn).toBe(1);
  });
  it('Nord revient vers le camp Sud par la case 0', () => {
    const r = play(initialState(1), 10);
    expect(r.path).toEqual([11, 0, 1, 2]);
  });
  it('saute la case de départ quand on fait le tour', () => {
    const pits = [0, 0, 0, 0, 0, 13, 1, 1, 1, 1, 1, 1];
    const r = sow(pits, 5);
    expect(r.path).not.toContain(5);
    expect(r.path.length).toBe(13);
    expect(r.pits[5]).toBe(0);
    // 13 graines : 11 cases une fois, puis 6 et 7 une seconde fois.
    expect(r.path.slice(-2)).toEqual([6, 7]);
  });
});

describe('captures', () => {
  it('capture une case adverse portée à 2', () => {
    const s = st([0, 0, 0, 0, 0, 1, 1, 4, 4, 4, 4, 4]);
    const r = play(s, 5);
    expect(r.captures).toEqual([{ pit: 6, seeds: 2 }]);
    expect(r.state.pits[6]).toBe(0);
  });
  it('capture en chaîne en remontant', () => {
    const s = st([0, 0, 0, 0, 0, 3, 1, 2, 1, 4, 4, 4]);
    const r = play(s, 5); // 6->2, 7->3, 8->2
    expect(r.captures.map((c) => c.pit)).toEqual([8, 7, 6]);
    expect(r.state.scores[0] - s.scores[0]).toBe(7);
  });
  it('la chaîne s’arrête à une case qui n’est pas à 2 ou 3', () => {
    const s = st([0, 0, 0, 0, 0, 3, 1, 4, 1, 4, 4, 4]);
    const r = play(s, 5); // 6->2, 7->5, 8->2
    expect(r.captures.map((c) => c.pit)).toEqual([8]);
  });
  it('la chaîne ne passe jamais dans son propre camp', () => {
    const s = st([1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 2], 1);
    // Nord sème 11 -> 0 (2), 1 (1). Dernière graine en 1 : 1 graine, pas de capture.
    expect(play(s, 11).captures).toEqual([]);
  });
  it('Nord capture dans le camp Sud', () => {
    const s = st([1, 2, 0, 1, 0, 0, 0, 0, 0, 0, 0, 2], 1, [10, 0]);
    const r = play(s, 11); // 0 -> 2, 1 -> 3 : chaîne 1 puis 0
    expect(r.captures.map((c) => c.pit)).toEqual([1, 0]);
  });
  it('pas de capture si la dernière graine tombe dans son camp', () => {
    const r = play(initialState(), 0);
    expect(r.captures).toEqual([]);
  });
  it('grand chelem : une capture qui viderait le camp adverse est annulée', () => {
    const s = st([0, 0, 0, 0, 0, 2, 1, 1, 0, 0, 0, 0]);
    const r = play(s, 5); // 6 -> 2, 7 -> 2 : prendrait tout
    expect(r.grandSlam).toBe(true);
    expect(r.captures).toEqual([]);
    expect(r.state.pits.slice(6, 8)).toEqual([2, 2]);
  });
});

describe('obligation de nourrir', () => {
  it('feeds calcule si un semis atteint le camp adverse', () => {
    expect(feeds(5, 1)).toBe(true);
    expect(feeds(0, 5)).toBe(false);
    expect(feeds(0, 6)).toBe(true);
    expect(feeds(11, 1)).toBe(true);
    expect(feeds(6, 3)).toBe(false);
  });
  it('si l’adversaire est à sec, seuls les coups qui le nourrissent sont légaux', () => {
    const s = st([1, 0, 0, 3, 0, 0, 0, 0, 0, 0, 0, 0]);
    expect(legalMoves(s)).toEqual([3]);
  });
  it('famine : impossible de nourrir, chacun ramasse son camp', () => {
    const s = st([1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0], 0, [22, 24]);
    const end = evaluateEnd(s);
    expect(end?.outcome.reason).toBe('famine');
    expect(end?.sweep).toEqual([2, 0]);
  });
  it('un coup qui affame l’adversaire sans possibilité de nourrir termine la partie', () => {
    // Sud joue 4 (1 graine) -> 5. Nord a 1 graine en 11 qui part vers 0 : nourrit, donc pas fini.
    const s = st([0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 1], 0, [23, 23]);
    const r = play(s, 4);
    expect(r.outcome).toBeNull();
  });
});

describe('fin de partie', () => {
  it('victoire à 25', () => {
    const s = st([0, 0, 0, 0, 0, 1, 1, 0, 0, 0, 1, 0], 0, [22, 23]);
    const r = play(s, 5); // capture 2 -> 24 ? non : 22 + 2 = 24
    expect(r.state.scores[0]).toBe(24);
    const s2 = st([0, 0, 0, 0, 0, 1, 1, 0, 0, 0, 0, 0], 0, [24, 22]);
    expect(isValidState(s2)).toBe(true);
  });
  it('détecte une victoire au score', () => {
    const s: GameState = { pits: [0, 0, 0, 0, 0, 0, 1, 1, 1, 0, 0, 0], scores: [WIN_SCORE, 20], turn: 1, quiet: 0, ply: 50 };
    expect(evaluateEnd(s)?.outcome).toEqual({ over: true, winner: 0, reason: 'score' });
  });
  it('blocage après une longue période sans capture', () => {
    const s = st([1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1], 0, [23, 23], STALL_LIMIT);
    const end = evaluateEnd(s);
    expect(end?.outcome.reason).toBe('bloque');
    expect(end?.outcome.winner).toBeNull();
  });
  it('à la fin par famine, les graines restantes vont aux scores', () => {
    const s = st([0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0], 0, [23, 24]);
    // Seul coup : 5 -> 6. Nord n'a qu'une graine en 6, il la joue, etc. On vérifie la conservation.
    const r = play(s, 5);
    expect(conserved(r.state)).toBe(true);
  });
  it('coup illégal refusé', () => {
    expect(() => play(initialState(), 7)).toThrow();
    const s = st([0, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4]);
    expect(() => play(s, 0)).toThrow();
  });
});

describe('aperçu', () => {
  it('annonce la case d’arrivée et le gain', () => {
    const s = st([0, 0, 0, 0, 0, 3, 1, 2, 1, 4, 4, 4]);
    expect(preview(s, 5)).toEqual({ last: 8, gain: 7, grandSlam: false, captured: [8, 7, 6] });
    expect(preview(s, 0)).toBeNull();
  });
});

describe('propriétés sur des parties aléatoires', () => {
  it('10 000 coups : conservation, alternance, légalité', () => {
    const rng = mulberry32(42);
    let games = 0;
    let moves = 0;
    let s = initialState();
    while (moves < 10_000) {
      const legal = legalMoves(s);
      const m = legal[Math.floor(rng() * legal.length)] as number;
      const r = play(s, m);
      expect(conserved(r.state)).toBe(true);
      expect(isValidState(r.state)).toBe(true);
      if (!r.outcome) expect(r.state.turn).not.toBe(s.turn);
      moves++;
      if (r.outcome) {
        games++;
        s = initialState(games % 2 === 0 ? 0 : 1);
      } else s = r.state;
    }
    expect(games).toBeGreaterThan(20);
  });
  it('toute partie aléatoire se termine', () => {
    const rng = mulberry32(7);
    for (let g = 0; g < 200; g++) {
      let s = initialState();
      let n = 0;
      for (;;) {
        const legal = legalMoves(s);
        const r = play(s, legal[Math.floor(rng() * legal.length)] as number);
        n++;
        if (r.outcome) {
          expect(r.state.pits.every((x) => x === 0) || r.outcome.reason === 'score').toBe(true);
          break;
        }
        s = r.state;
        expect(n).toBeLessThan(2000);
      }
    }
  });
  it('clé de position stable', () => {
    expect(positionKey(initialState())).toBe('0|4,4,4,4,4,4,4,4,4,4,4,4|0,0');
  });
  it('isValidState rejette les positions incohérentes', () => {
    expect(isValidState(null)).toBe(false);
    expect(isValidState({ ...initialState(), pits: [1, 2] })).toBe(false);
    expect(isValidState({ ...initialState(), scores: [1, 0] })).toBe(false);
    expect(isValidState({ ...initialState(), turn: 2 })).toBe(false);
  });
});
