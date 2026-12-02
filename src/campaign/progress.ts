import { MASTERS, MASTER_BY_ID, isUnlocked, starsFor } from './masters';
import type { GameReport, Master } from './masters';
import type { SaveData, Tally } from '../save/schema';

export function beatenSet(save: SaveData): Set<string> {
  return new Set(Object.entries(save.campaign).filter(([, r]) => r.wins > 0).map(([id]) => id));
}

export function totalStars(save: SaveData): number {
  return Object.values(save.campaign).reduce((n, r) => n + r.stars.filter(Boolean).length, 0);
}

/** Tout premier lancement : ni partie en cours, ni partie jouée. « Jouer » mène alors droit au premier Maître. */
export function isNewcomer(save: SaveData): boolean {
  return !save.current && Object.keys(save.campaign).length === 0 && Object.keys(save.quick).length === 0;
}

export function unlockedMasters(save: SaveData): Master[] {
  const beaten = beatenSet(save);
  return MASTERS.filter((m) => isUnlocked(m.index, beaten));
}

export function campaignComplete(save: SaveData): boolean {
  const beaten = beatenSet(save);
  return MASTERS.every((m) => beaten.has(m.id));
}

export interface CampaignUpdate {
  stars: boolean[];
  newStars: boolean[];
  firstWin: boolean;
  unlocked: Master | null;
  completed: boolean;
}

/** Enregistre une partie de campagne terminée et renvoie ce qui a changé. */
export function recordCampaign(save: SaveData, masterId: string, r: GameReport): CampaignUpdate {
  const m = MASTER_BY_ID.get(masterId);
  if (!m) throw new Error(`Maître inconnu : ${masterId}`);
  const rec = save.campaign[masterId] ?? { stars: [false, false, false], wins: 0, losses: 0, best: 0 };
  const wasComplete = campaignComplete(save);
  const before = unlockedMasters(save).length;
  const stars = starsFor(m, r);
  const newStars = stars.map((s, i) => s && !rec.stars[i]);
  const firstWin = r.won && rec.wins === 0;
  if (r.won) {
    rec.wins++;
    rec.best = Math.max(rec.best, r.myScore - r.theirScore);
  } else rec.losses++;
  rec.stars = [rec.stars[0] || !!stars[0], rec.stars[1] || !!stars[1], rec.stars[2] || !!stars[2]];
  save.campaign[masterId] = rec;
  const now = unlockedMasters(save);
  const unlocked = now.length > before ? (now[now.length - 1] ?? null) : null;
  return { stars, newStars, firstWin, unlocked, completed: !wasComplete && campaignComplete(save) };
}

export function recordQuick(save: SaveData, level: number, winner: 0 | 1 | null): Tally {
  const key = String(level);
  const t = save.quick[key] ?? { wins: 0, losses: 0, draws: 0 };
  if (winner === 0) t.wins++;
  else if (winner === 1) t.losses++;
  else t.draws++;
  save.quick[key] = t;
  return t;
}
