// Mise en scène de fin de partie : compteur des scores et pluie de graines.
import { describe, expect, it } from 'vitest';
import { countAt, spawnSeeds, stepSeeds } from '../../src/ui/celebrate';
import { LEVELS } from '../../src/ai/search';

const rng = (seed = 7) => () => ((seed = (seed * 16807) % 2147483647) - 1) / 2147483646;

describe('compteur des scores', () => {
  it('part de 0, finit exactement sur la valeur, sans jamais la dépasser ni reculer', () => {
    let prev = -1;
    for (let i = 0; i <= 60; i++) {
      const v = countAt(i / 60, 26);
      expect(v).toBeGreaterThanOrEqual(prev);
      expect(v).toBeLessThanOrEqual(26);
      prev = v;
    }
    expect(countAt(0, 26)).toBe(0);
    expect(countAt(1, 26)).toBe(26);
    expect(countAt(5, 26)).toBe(26);
  });
  it('ralentit à la fin (ease-out) : la moitié du temps montre plus de la moitié du score', () => {
    expect(countAt(0.5, 48)).toBeGreaterThan(24);
  });
});

describe('pluie de graines', () => {
  it('graines au-dessus de l’écran, réparties sur toute la largeur', () => {
    const s = spawnSeeds(80, 412, 839, rng());
    expect(s).toHaveLength(80);
    expect(s.every((x) => x.y < 0 && x.x >= 0 && x.x <= 412 && x.size > 0)).toBe(true);
    expect(Math.min(...s.map((x) => x.x))).toBeLessThan(412 * 0.1);
    expect(Math.max(...s.map((x) => x.x))).toBeGreaterThan(412 * 0.9);
  });
  it('les graines tombent et toutes ont quitté l’écran en moins de 3 s', () => {
    const s = spawnSeeds(80, 412, 839, rng(3));
    for (let f = 0; f < 180; f++) stepSeeds(s, 1);
    expect(s.every((x) => x.y > 839)).toBe(true);
  });
});

describe('niveaux de partie rapide', () => {
  it('aucun adversaire ne s’appelle « Joueur » (confusion avec le joueur humain dans le bandeau)', () => {
    expect(LEVELS.map((l) => l.name)).not.toContain('Joueur');
    expect(new Set(LEVELS.map((l) => l.name)).size).toBe(LEVELS.length);
  });
});
