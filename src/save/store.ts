import { fnv1a } from '../core/rng';
import { MASTER_BY_ID } from '../campaign/masters';
import { LEVELS } from '../ai/search';
import { DEFAULT_SETTINGS, SAVE_VERSION } from './schema';
import type { MasterRecord, SaveData, SaveDataV1, SavedGame, Settings, Tally } from './schema';

/** Stockage clé/valeur (localStorage en jeu, mémoire en test). */
export interface KeyValueStore {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  removeItem(key: string): void;
}

export const SAVE_KEY = 'kevawale.save';
export const BACKUP_KEY = 'kevawale.save.bak';

interface Envelope {
  sum: string;
  data: string;
}

export function defaultSave(): SaveData {
  return {
    version: SAVE_VERSION,
    campaign: {},
    quick: {},
    duo: 0,
    settings: { ...DEFAULT_SETTINGS },
    tutorialSeen: false,
    endingSeen: false,
    current: null,
    seedsCaptured: 0,
    writes: 0,
  };
}

type Migration = (raw: Record<string, unknown>) => Record<string, unknown>;

/** MIGRATIONS[n] transforme une sauvegarde vN en vN+1. */
export const MIGRATIONS: Record<number, Migration> = {
  1: (raw) => {
    const v1 = raw as unknown as SaveDataV1;
    const campaign: Record<string, MasterRecord> = {};
    for (const [id, n] of Object.entries(v1.stars ?? {})) {
      const k = typeof n === 'number' ? Math.max(0, Math.min(3, Math.floor(n))) : 0;
      campaign[id] = { stars: [k >= 1, k >= 2, k >= 3], wins: k > 0 ? 1 : 0, losses: 0, best: 0 };
    }
    const quick: Record<string, Tally> = {};
    for (const [lvl, w] of Object.entries(v1.levelWins ?? {})) {
      if (typeof w === 'number') quick[lvl] = { wins: w, losses: 0, draws: 0 };
    }
    const off = v1.sound === false;
    return { ...defaultSave(), campaign, quick, settings: { ...DEFAULT_SETTINGS, music: off ? 0 : DEFAULT_SETTINGS.music, sfx: off ? 0 : DEFAULT_SETTINGS.sfx } };
  },
};

export function migrate(raw: Record<string, unknown>): Record<string, unknown> {
  let current = raw;
  let version = typeof current.version === 'number' ? current.version : 1;
  if (version > SAVE_VERSION) throw new Error(`Sauvegarde plus récente que le jeu (v${version})`);
  while (version < SAVE_VERSION) {
    const m = MIGRATIONS[version];
    if (!m) throw new Error(`Migration manquante depuis v${version}`);
    current = { ...m(current), version: version + 1 };
    version++;
  }
  return current;
}

const num = (v: unknown, lo: number, hi: number, fallback: number): number =>
  typeof v === 'number' && Number.isFinite(v) ? Math.min(hi, Math.max(lo, v)) : fallback;
const int = (v: unknown, lo: number, hi: number, fallback: number): number => Math.round(num(v, lo, hi, fallback));
const bool = (v: unknown, fallback: boolean): boolean => (typeof v === 'boolean' ? v : fallback);

function sanitizeSettings(raw: unknown): Settings {
  const s = (raw ?? {}) as Partial<Settings>;
  return {
    music: num(s.music, 0, 1, DEFAULT_SETTINGS.music),
    sfx: num(s.sfx, 0, 1, DEFAULT_SETTINGS.sfx),
    haptics: bool(s.haptics, DEFAULT_SETTINGS.haptics),
    speed: s.speed === 'posee' || s.speed === 'vive' || s.speed === 'normale' ? s.speed : DEFAULT_SETTINGS.speed,
    preview: bool(s.preview, DEFAULT_SETTINGS.preview),
  };
}

function sanitizeTally(raw: unknown): Tally {
  const t = (raw ?? {}) as Partial<Tally>;
  return { wins: int(t.wins, 0, 1e9, 0), losses: int(t.losses, 0, 1e9, 0), draws: int(t.draws, 0, 1e9, 0) };
}

function sanitizeGame(raw: unknown): SavedGame | null {
  if (!raw || typeof raw !== 'object') return null;
  const g = raw as Partial<SavedGame>;
  if (g.mode !== 'campagne' && g.mode !== 'rapide' && g.mode !== 'duo') return null;
  if (!Array.isArray(g.moves) || g.moves.length > 2000) return null;
  if (!g.moves.every((m) => Number.isInteger(m) && m >= 0 && m < 12)) return null;
  const masterId = typeof g.masterId === 'string' && MASTER_BY_ID.has(g.masterId) ? g.masterId : null;
  if (g.mode === 'campagne' && !masterId) return null;
  return {
    mode: g.mode,
    masterId,
    level: int(g.level, 1, LEVELS.length, 3),
    starter: g.starter === 1 ? 1 : 0,
    moves: g.moves.slice(),
    usedAssist: bool(g.usedAssist, false),
  };
}

/** Valide chaque champ : une sauvegarde abîmée ne doit jamais faire planter le jeu. */
export function sanitize(raw: Record<string, unknown>): SaveData {
  const out = defaultSave();
  const camp = (raw.campaign ?? {}) as Record<string, Partial<MasterRecord>>;
  for (const [id, rec] of Object.entries(camp)) {
    if (!MASTER_BY_ID.has(id) || !rec || typeof rec !== 'object') continue;
    const st = Array.isArray(rec.stars) ? rec.stars : [];
    out.campaign[id] = {
      stars: [st[0] === true, st[1] === true, st[2] === true],
      wins: int(rec.wins, 0, 1e9, 0),
      losses: int(rec.losses, 0, 1e9, 0),
      best: int(rec.best, 0, 48, 0),
    };
  }
  const quick = (raw.quick ?? {}) as Record<string, unknown>;
  for (const l of LEVELS) if (quick[String(l.id)]) out.quick[String(l.id)] = sanitizeTally(quick[String(l.id)]);
  out.duo = int(raw.duo, 0, 1e9, 0);
  out.settings = sanitizeSettings(raw.settings);
  out.tutorialSeen = raw.tutorialSeen === true;
  out.endingSeen = raw.endingSeen === true;
  out.current = sanitizeGame(raw.current);
  out.seedsCaptured = int(raw.seedsCaptured, 0, 1e12, 0);
  out.writes = int(raw.writes, 0, Number.MAX_SAFE_INTEGER, 0);
  return out;
}

function decode(text: string | null): SaveData | null {
  if (!text) return null;
  try {
    const env = JSON.parse(text) as Envelope;
    if (typeof env.data !== 'string' || fnv1a(env.data) !== env.sum) return null;
    const raw = JSON.parse(env.data) as Record<string, unknown>;
    if (!raw || typeof raw !== 'object') return null;
    return sanitize(migrate(raw));
  } catch {
    return null;
  }
}

export function encode(data: SaveData): string {
  const json = JSON.stringify(data);
  return JSON.stringify({ sum: fnv1a(json), data: json } satisfies Envelope);
}

export interface LoadResult {
  data: SaveData;
  source: 'principale' | 'secours' | 'neuve';
}

/** Charge la sauvegarde principale, ou la copie de secours si la principale est abîmée. */
export function loadSave(store: KeyValueStore): LoadResult {
  const main = decode(safeGet(store, SAVE_KEY));
  if (main) return { data: main, source: 'principale' };
  const backup = decode(safeGet(store, BACKUP_KEY));
  if (backup) return { data: backup, source: 'secours' };
  return { data: defaultSave(), source: 'neuve' };
}

/** Écrit la sauvegarde ; l'ancienne version valide devient la copie de secours. */
export function writeSave(store: KeyValueStore, data: SaveData): boolean {
  try {
    data.writes++;
    const previous = safeGet(store, SAVE_KEY);
    if (previous && decode(previous)) store.setItem(BACKUP_KEY, previous);
    store.setItem(SAVE_KEY, encode(data));
    return true;
  } catch {
    return false;
  }
}

function safeGet(store: KeyValueStore, key: string): string | null {
  try {
    return store.getItem(key);
  } catch {
    return null;
  }
}

/** Stockage mémoire (tests, navigation privée sans localStorage). */
export class MemoryStore implements KeyValueStore {
  private readonly m = new Map<string, string>();
  getItem(k: string): string | null {
    return this.m.get(k) ?? null;
  }
  setItem(k: string, v: string): void {
    this.m.set(k, v);
  }
  removeItem(k: string): void {
    this.m.delete(k);
  }
}

/** localStorage si disponible, sinon mémoire. */
export function browserStore(): KeyValueStore {
  try {
    const ls = globalThis.localStorage;
    const probe = '__kevawale_probe';
    ls.setItem(probe, '1');
    ls.removeItem(probe);
    return ls;
  } catch {
    return new MemoryStore();
  }
}
