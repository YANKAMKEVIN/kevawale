import { describe, expect, it } from 'vitest';
import { computeLayout, hitPit, slotInPit, slotInStore } from '../../src/render/layout';
import { SeedField, TIMINGS } from '../../src/render/seeds';
import type { SeedEvent } from '../../src/render/seeds';
import { initialState, play } from '../../src/core/rules';
import type { GameState } from '../../src/core/rules';

describe('mise en page', () => {
  it('paysage sur ordinateur, portrait sur téléphone', () => {
    expect(computeLayout(1366, 800).portrait).toBe(false);
    expect(computeLayout(412, 915).portrait).toBe(true);
  });
  for (const [w, h] of [[1366, 800], [412, 915], [360, 640], [915, 412], [768, 1024]] as const) {
    it(`tout tient à l’écran et rien ne se chevauche (${w}×${h})`, () => {
      const l = computeLayout(w, h, { top: 74, bottom: 74 });
      for (const p of l.pits) {
        expect(p.x - p.r).toBeGreaterThanOrEqual(0);
        expect(p.x + p.r).toBeLessThanOrEqual(w);
        expect(p.y - p.r).toBeGreaterThanOrEqual(74);
        expect(p.y + p.r).toBeLessThanOrEqual(h - 74);
      }
      for (let i = 0; i < 12; i++)
        for (let j = i + 1; j < 12; j++) {
          const a = l.pits[i]!;
          const b = l.pits[j]!;
          expect(Math.hypot(a.x - b.x, a.y - b.y)).toBeGreaterThan(a.r + b.r);
        }
      // Cibles tactiles d'au moins 44 px.
      expect(l.pits[0]!.r * 2).toBeGreaterThanOrEqual(44);
    });
  }
  it('le doigt trouve la bonne case', () => {
    const l = computeLayout(412, 915);
    l.pits.forEach((p, i) => expect(hitPit(l, p.x + p.r * 0.5, p.y)).toBe(i));
    expect(hitPit(l, 0, 0)).toBe(-1);
  });
  it('les graines restent dans leur case et leur grenier', () => {
    const l = computeLayout(1366, 800);
    const c = l.pits[3]!;
    for (let k = 0; k < 40; k++) {
      const s = slotInPit(c, k, l.seedR);
      expect(Math.hypot(s.x - c.x, s.y - c.y)).toBeLessThan(c.r);
      const t = slotInStore(l.stores[0], k, l.seedR);
      expect(t.x).toBeGreaterThan(l.stores[0].x);
      expect(t.x).toBeLessThan(l.stores[0].x + l.stores[0].w);
    }
  });
});

describe('graines animées', () => {
  it('l’affichage suit exactement la logique sur toute une partie', async () => {
    let s: GameState = initialState();
    const f = new SeedField(s);
    expect(f.matches(s)).toBe(true);
    const events: SeedEvent[] = [];
    for (let k = 0; k < 300; k++) {
      const legal = [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11].filter((p) => {
        try {
          play(s, p);
          return true;
        } catch {
          return false;
        }
      });
      const r = play(s, legal[k % legal.length]!);
      const done = f.animate(r, s.turn, 0, TIMINGS.normale);
      f.update(1e9, (e) => events.push(e));
      await done;
      expect(f.matches(r.state)).toBe(true);
      expect(new Set(f.seeds.map((x) => x.id)).size).toBe(48);
      if (r.outcome) break;
      s = r.state;
    }
    expect(events.some((e) => e.kind === 'drop')).toBe(true);
    expect(events.some((e) => e.kind === 'capture')).toBe(true);
  });
  it('mode instantané : se termine immédiatement', async () => {
    const s = initialState();
    const f = new SeedField(s);
    await f.animate(play(s, 0), 0, 0, TIMINGS.instant);
    expect(f.animating).toBe(false);
  });
});
