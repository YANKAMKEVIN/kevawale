import type { GameState, MoveResult, Player } from '../core/rules';
import type { Layout } from './layout';
import { slotInPit, slotInStore } from './layout';
import { ordreMiseEnPlace } from './ceremonie';

/** Emplacements : 0..11 cases, 12 grenier Sud, 13 grenier Nord. */
export const STORE: Record<Player, number> = { 0: 12, 1: 13 };

export interface Seed {
  id: number;
  variant: number;
  rot: number;
  loc: number;
  slot: number;
}

interface Tween {
  seed: Seed;
  fromLoc: number;
  fromSlot: number;
  start: number;
  dur: number;
  lift: number;
}

export type SeedEvent =
  | { kind: 'drop'; loc: number; index: number; total: number }
  | { kind: 'capture'; pit: number; seeds: number; chain: number }
  | { kind: 'store'; player: Player }
  | { kind: 'sweep' }
  | { kind: 'grandSlam' };

interface Scheduled {
  at: number;
  ev: SeedEvent;
}

export interface Timing {
  /** Intervalle entre deux graines semées (ms). */
  step: number;
  flight: number;
  pause: number;
}

export const TIMINGS: Record<'posee' | 'normale' | 'vive' | 'instant', Timing> = {
  posee: { step: 260, flight: 380, pause: 420 },
  normale: { step: 170, flight: 300, pause: 300 },
  vive: { step: 95, flight: 200, pause: 180 },
  instant: { step: 0, flight: 1, pause: 0 },
};

/** Position à l'écran d'un emplacement/slot. */
export function anchor(l: Layout, loc: number, slot: number): { x: number; y: number } {
  if (loc < 12) return slotInPit(l.pits[loc]!, slot, l.seedR);
  return slotInStore(l.stores[loc === 12 ? 0 : 1], slot, l.seedR);
}

/** Les 48 graines, leur place, et les animations en cours. */
export class SeedField {
  seeds: Seed[] = [];
  private lists: Seed[][] = [];
  private tweens = new Map<number, Tween>();
  private events: Scheduled[] = [];
  private finishAt = 0;
  private resolve: (() => void) | null = null;

  constructor(state: GameState) {
    this.reset(state);
  }

  reset(state: GameState): void {
    this.seeds = [];
    this.lists = Array.from({ length: 14 }, () => []);
    this.tweens.clear();
    this.events = [];
    let id = 0;
    const put = (loc: number, n: number) => {
      for (let k = 0; k < n; k++) {
        const h = Math.sin(id * 91.7 + 3.3) * 1000;
        const s: Seed = { id, variant: id % 5, rot: (h - Math.floor(h)) * Math.PI * 2, loc, slot: 0 };
        id++;
        this.push(s, loc);
        this.seeds.push(s);
      }
    };
    state.pits.forEach((n, i) => put(i, n));
    put(12, state.scores[0]);
    put(13, state.scores[1]);
    this.resolveNow();
  }

  private push(s: Seed, loc: number): void {
    const list = this.lists[loc] as Seed[];
    s.loc = loc;
    s.slot = list.length;
    list.push(s);
  }

  count(loc: number): number {
    return (this.lists[loc] as Seed[]).length;
  }

  /** Graines déjà arrivées dans un emplacement (celles encore en vol vers lui ne comptent pas). */
  landed(loc: number, now: number): number {
    let n = 0;
    for (const s of this.lists[loc] as Seed[]) {
      const tw = this.tweens.get(s.id);
      if (!tw || now >= tw.start + tw.dur) n++;
    }
    return n;
  }

  get animating(): boolean {
    return this.resolve !== null;
  }

  /** Planifie l'animation d'un coup. La promesse se résout quand tout est posé. */
  animate(r: MoveResult, mover: Player, now: number, t: Timing): Promise<void> {
    this.resolveNow();
    const moveSeed = (s: Seed, to: number, start: number, dur: number, lift: number) => {
      const fromLoc = s.loc;
      const fromSlot = s.slot;
      this.push(s, to);
      this.tweens.set(s.id, { seed: s, fromLoc, fromSlot, start, dur, lift });
    };
    const origin = (this.lists[r.from] as Seed[]).splice(0);
    let tEnd = now;
    origin.forEach((s, i) => {
      const to = r.path[i];
      if (to === undefined) return;
      const start = now + i * t.step;
      moveSeed(s, to, start, t.flight, 1);
      this.events.push({ at: start + t.flight, ev: { kind: 'drop', loc: to, index: i, total: origin.length } });
      tEnd = Math.max(tEnd, start + t.flight);
    });
    let cursor = tEnd + (r.captures.length || r.sweep || r.grandSlam ? t.pause : 0);
    if (r.grandSlam) this.events.push({ at: cursor, ev: { kind: 'grandSlam' } });
    r.captures.forEach((c, j) => {
      const taken = (this.lists[c.pit] as Seed[]).splice(0);
      this.events.push({ at: cursor, ev: { kind: 'capture', pit: c.pit, seeds: c.seeds, chain: j } });
      taken.forEach((s, k) => moveSeed(s, STORE[mover], cursor + k * t.step * 0.25, t.flight * 1.4, 1.6));
      cursor += t.step * 1.6 + t.flight * 0.3;
      tEnd = Math.max(tEnd, cursor + t.flight * 1.4);
    });
    if (r.captures.length) this.events.push({ at: tEnd, ev: { kind: 'store', player: mover } });
    if (r.sweep) {
      const at = Math.max(cursor, tEnd) + t.pause;
      this.events.push({ at, ev: { kind: 'sweep' } });
      for (let pit = 0; pit < 12; pit++) {
        const taken = (this.lists[pit] as Seed[]).splice(0);
        const to = STORE[pit < 6 ? 0 : 1];
        taken.forEach((s, k) => moveSeed(s, to, at + k * 30, t.flight * 1.5, 1.2));
        if (taken.length) tEnd = Math.max(tEnd, at + taken.length * 30 + t.flight * 1.5);
      }
    }
    this.events.sort((a, b) => a.at - b.at);
    this.finishAt = tEnd;
    return new Promise((res) => {
      this.resolve = res;
      if (t.flight <= 1) this.update(Infinity, () => undefined);
    });
  }

  /**
   * Mise en place d'une partie neuve : les graines partent des greniers et sont distribuées
   * case par case. Le décompte logique ne change pas (elles sont déjà « dans » leur case),
   * seule leur trajectoire est animée.
   */
  setup(now: number, step: number, flight: number): Promise<void> {
    this.resolveNow();
    const order = ordreMiseEnPlace(this.lists.slice(0, 12).map((l) => l.length));
    const rang = new Map<number, number>();
    const restant: Record<12 | 13, number> = { 12: 0, 13: 0 };
    for (const o of order) restant[o.store]++;
    let tEnd = now;
    for (const o of order) {
      const k = rang.get(o.pit) ?? 0;
      rang.set(o.pit, k + 1);
      const s = (this.lists[o.pit] as Seed[])[k];
      if (!s) continue;
      const start = now + o.index * step;
      // Prise sur le dessus du tas : le grenier se vide au fil de la distribution.
      this.tweens.set(s.id, { seed: s, fromLoc: o.store, fromSlot: --restant[o.store], start, dur: flight, lift: 1.1 });
      this.events.push({ at: start + flight, ev: { kind: 'drop', loc: o.pit, index: o.index, total: order.length } });
      tEnd = start + flight;
    }
    this.finishAt = tEnd;
    return new Promise((res) => {
      this.resolve = res;
      if (flight <= 1 || !order.length) this.update(Infinity, () => undefined);
    });
  }

  /** Fait avancer le temps : déclenche les événements échus et termine l'animation si besoin. */
  update(now: number, onEvent: (e: SeedEvent) => void): void {
    while (this.events.length && (this.events[0] as Scheduled).at <= now) onEvent((this.events.shift() as Scheduled).ev);
    if (this.resolve && now >= this.finishAt) this.resolveNow();
  }

  private resolveNow(): void {
    this.events = [];
    this.tweens.clear();
    const r = this.resolve;
    this.resolve = null;
    r?.();
  }

  /** Position courante d'une graine (interpolée si elle vole) et sa hauteur (0 = posée). */
  position(l: Layout, s: Seed, now: number): { x: number; y: number; z: number } {
    const target = anchor(l, s.loc, s.slot);
    const tw = this.tweens.get(s.id);
    if (!tw) return { ...target, z: 0 };
    const from = anchor(l, tw.fromLoc, tw.fromSlot);
    const k = Math.min(1, Math.max(0, (now - tw.start) / tw.dur));
    if (k <= 0) return { ...from, z: 0 };
    const e = k < 0.5 ? 2 * k * k : 1 - Math.pow(-2 * k + 2, 2) / 2;
    const z = Math.sin(Math.PI * k) * l.cell * 0.35 * tw.lift;
    return { x: from.x + (target.x - from.x) * e, y: from.y + (target.y - from.y) * e, z };
  }

  /** Vérifie que l'affichage correspond exactement à l'état logique. */
  matches(state: GameState): boolean {
    return state.pits.every((n, i) => this.count(i) === n) && this.count(12) === state.scores[0] && this.count(13) === state.scores[1];
  }
}
