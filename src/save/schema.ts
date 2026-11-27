import type { Player } from '../core/rules';

export const SAVE_VERSION = 2;

export type AnimSpeed = 'posee' | 'normale' | 'vive';
export type Mode = 'campagne' | 'rapide' | 'duo';

export interface Settings {
  music: number;
  sfx: number;
  haptics: boolean;
  speed: AnimSpeed;
  /** Affiche l'aperçu du coup (case d'arrivée, captures) au survol ou à l'appui. */
  preview: boolean;
}

export interface MasterRecord {
  stars: [boolean, boolean, boolean];
  wins: number;
  losses: number;
  /** Meilleur écart de graines dans une victoire. */
  best: number;
}

export interface Tally {
  wins: number;
  losses: number;
  draws: number;
}

/** Partie en cours, stockée sous forme de liste de coups (rejouée et validée au chargement). */
export interface SavedGame {
  mode: Mode;
  masterId: string | null;
  level: number;
  starter: Player;
  moves: number[];
  usedAssist: boolean;
}

export interface SaveData {
  version: number;
  campaign: Record<string, MasterRecord>;
  quick: Record<string, Tally>;
  duo: number;
  settings: Settings;
  tutorialSeen: boolean;
  endingSeen: boolean;
  current: SavedGame | null;
  /** Nombre total de graines capturées (statistique de vitrine). */
  seedsCaptured: number;
  writes: number;
}

/** Ancien format (v1) : étoiles en nombre, réglage « son » unique. Conservé pour la migration. */
export interface SaveDataV1 {
  version: 1;
  stars?: Record<string, number>;
  sound?: boolean;
  levelWins?: Record<string, number>;
}

export const DEFAULT_SETTINGS: Settings = { music: 0.5, sfx: 0.8, haptics: true, speed: 'normale', preview: true };
