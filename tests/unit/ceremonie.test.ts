import { describe, expect, it } from 'vitest';
import { MISE_EN_PLACE, caseGuide, dureeMiseEnPlace, ordreMiseEnPlace, plateauNeuf } from '../../src/render/ceremonie';
import { SeedField } from '../../src/render/seeds';
import type { SeedEvent } from '../../src/render/seeds';
import { computeLayout } from '../../src/render/layout';
import { initialState, play } from '../../src/core/rules';

describe('mise en place du plateau', () => {
  it('distribue les 48 graines, 4 par case, chaque camp depuis son grenier', () => {
    const o = ordreMiseEnPlace(Array(12).fill(4));
    expect(o).toHaveLength(48);
    for (let pit = 0; pit < 12; pit++) expect(o.filter((s) => s.pit === pit)).toHaveLength(4);
    for (const s of o) expect(s.store).toBe(s.pit < 6 ? 12 : 13);
    expect(o.map((s) => s.index)).toEqual([...Array(48).keys()]);
  });

  it('sert une case et celle d’en face ensemble, un tour de plateau par graine', () => {
    const o = ordreMiseEnPlace(Array(12).fill(4));
    expect(o.slice(0, 4).map((s) => s.pit)).toEqual([0, 11, 1, 10]);
    // Après un tour complet (12 graines), chaque case en a exactement une.
    expect(new Set(o.slice(0, 12).map((s) => s.pit)).size).toBe(12);
  });

  it('ne reconnaît que les plateaux neufs', () => {
    const st = initialState(0);
    expect(plateauNeuf(st)).toBe(true);
    expect(plateauNeuf(play(st, 3).state)).toBe(false);
    expect(plateauNeuf({ ...st, pits: Array(12).fill(0) })).toBe(false);
  });

  it('dure moins de 2 secondes : on joue vite', () => {
    expect(dureeMiseEnPlace(48)).toBeLessThan(2000);
    expect(dureeMiseEnPlace(48)).toBe(47 * MISE_EN_PLACE.pas + MISE_EN_PLACE.vol);
    expect(dureeMiseEnPlace(0)).toBe(0);
  });

  it('la main fantôme montre la case qui prend le plus, sinon la plus à droite', () => {
    expect(caseGuide([0, 1, 2, 3, 4, 5], () => 0)).toBe(5);
    expect(caseGuide([0, 1, 2, 3], (p) => (p === 1 ? 3 : 0))).toBe(1);
    expect(caseGuide([], () => 0)).toBe(-1);
  });
});

describe('graines versées des greniers', () => {
  const l = computeLayout(412, 915, { top: 74, bottom: 74 });

  it('les graines partent des greniers et arrivent dans leur case, décompte juste à la fin', async () => {
    const st = initialState(0);
    const f = new SeedField(st);
    const drops: SeedEvent[] = [];
    const p = f.setup(0, MISE_EN_PLACE.pas, MISE_EN_PLACE.vol);
    expect(f.animating).toBe(true);
    // Au départ, aucune graine n'est arrivée et elles sont posées dans les greniers.
    for (let i = 0; i < 12; i++) expect(f.landed(i, 0)).toBe(0);
    const first = f.seeds.find((s) => s.loc === 0)!;
    const store = l.stores[0];
    const at0 = f.position(l, first, 0);
    expect(at0.x).toBeGreaterThanOrEqual(store.x);
    expect(at0.x).toBeLessThanOrEqual(store.x + store.w);
    expect(at0.y).toBeGreaterThanOrEqual(store.y);
    expect(at0.y).toBeLessThanOrEqual(store.y + store.h);
    // À mi-parcours, les cases se remplissent progressivement.
    const mid = dureeMiseEnPlace(48) / 2;
    f.update(mid, (e) => drops.push(e));
    const total = Array.from({ length: 12 }, (_, i) => f.landed(i, mid)).reduce((a, b) => a + b, 0);
    expect(total).toBeGreaterThan(10);
    expect(total).toBeLessThan(40);
    f.update(dureeMiseEnPlace(48) + 1, (e) => drops.push(e));
    await p;
    expect(f.animating).toBe(false);
    expect(drops.filter((e) => e.kind === 'drop')).toHaveLength(48);
    expect(f.matches(st)).toBe(true);
    for (let i = 0; i < 12; i++) expect(f.landed(i, 99_999)).toBe(4);
  });

  it('en mode instantané, tout est posé aussitôt', async () => {
    const st = initialState(1);
    const f = new SeedField(st);
    await f.setup(0, 0, 1);
    expect(f.animating).toBe(false);
    expect(f.matches(st)).toBe(true);
  });
});
