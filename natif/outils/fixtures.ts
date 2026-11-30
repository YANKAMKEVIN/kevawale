/**
 * Fixtures de conformité : le jeu web (TypeScript) est la référence exécutable.
 * Ce script en tire des cas figés (règles, IA, sauvegarde, campagne) que les versions natives
 * Kotlin et Swift doivent reproduire à l'identique. Un test Vitest (`fixtures.test.ts`) vérifie
 * que les fichiers commités sont toujours à jour : toute évolution des règles web casse la CI
 * tant que les fixtures (et donc les versions natives) ne suivent pas.
 *
 *   npm run natif:fixtures      # régénère natif/spec/*.json
 */
import { initialState, legalMoves, play, preview, sow } from '../../src/core/rules';
import type { GameState, Player } from '../../src/core/rules';
import { fnv1a, mulberry32 } from '../../src/core/rng';
import { evaluate, search, LEVELS } from '../../src/ai/search';
import type { AiProfile } from '../../src/ai/search';
import { MASTERS, goalMet } from '../../src/campaign/masters';
import type { GameReport, StarGoal } from '../../src/campaign/masters';
import { recordCampaign, recordQuick } from '../../src/campaign/progress';
import { defaultSave, encode, migrate, sanitize } from '../../src/save/store';

type Json = unknown;

const st = (s: GameState) => ({ pits: [...s.pits], scores: [...s.scores], turn: s.turn, quiet: s.quiet, ply: s.ply });

/** Parties aléatoires reproductibles : chaque coup avec tout son détail. */
function rulesFixture(): Json {
  const games: Json[] = [];
  for (let g = 0; g < 24; g++) {
    const rng = mulberry32(1000 + g);
    let s = initialState((g % 2) as Player);
    const steps: Json[] = [];
    for (let guard = 0; guard < 400; guard++) {
      const legal = legalMoves(s);
      if (legal.length === 0) break;
      const previews = Array.from({ length: 12 }, (_, pit) => preview(s, pit));
      const move = legal[Math.floor(rng() * legal.length)] as number;
      const r = play(s, move);
      steps.push({
        before: st(s),
        legal,
        previews,
        move,
        path: r.path,
        captures: r.captures,
        grandSlam: r.grandSlam,
        sweep: r.sweep,
        outcome: r.outcome,
        after: st(r.state),
      });
      s = r.state;
      if (r.outcome) break;
    }
    games.push({ seed: 1000 + g, starter: g % 2, steps });
  }
  // Positions remarquables (grand chelem, tour complet, famine).
  const special = [
    [0, 0, 0, 0, 0, 13, 1, 1, 1, 1, 1, 1],
    [0, 0, 0, 0, 0, 1, 1, 0, 0, 0, 0, 0],
    [0, 0, 0, 0, 2, 1, 1, 1, 0, 0, 0, 0],
    [3, 0, 0, 0, 0, 5, 1, 2, 1, 2, 1, 2],
    [0, 0, 0, 0, 0, 23, 1, 1, 2, 1, 1, 2],
  ].map((pits) => ({ pits, sows: pits.map((n, from) => (n > 0 ? sow(pits, from) : null)) }));
  return { games, special };
}

const FIXED: { name: string; profile: AiProfile }[] = [
  { name: 'novice', profile: { depth: 1, timeMs: 0, noise: 2.5, blunder: 0.45, hoard: 0.2, pressure: 0.2 } },
  { name: 'apprenti', profile: { depth: 2, timeMs: 0, noise: 1.2, blunder: 0.15, hoard: 0.3, pressure: 0.3 } },
  { name: 'habitue', profile: { depth: 4, timeMs: 0, noise: 0.6, blunder: 0.04, hoard: 0.4, pressure: 0.5 } },
  { name: 'pur5', profile: { depth: 5, timeMs: 0, noise: 0, blunder: 0, hoard: 0.6, pressure: 0.9 } },
  { name: 'pur7', profile: { depth: 7, timeMs: 0, noise: 0, blunder: 0, hoard: 0.5, pressure: 0.7 } },
];

/** Recherches à profondeur fixe : coup choisi, score, nœuds visités et classement doivent coïncider. */
function aiFixture(): Json {
  const positions: GameState[] = [];
  for (let g = 0; g < 12; g++) {
    const rng = mulberry32(77 + g);
    let s = initialState((g % 2) as Player);
    const plies = 4 + Math.floor(rng() * 40);
    for (let i = 0; i < plies; i++) {
      const legal = legalMoves(s);
      if (!legal.length) break;
      const r = play(s, legal[Math.floor(rng() * legal.length)] as number);
      if (r.outcome) break;
      s = r.state;
    }
    positions.push(s);
  }
  const cases: Json[] = [];
  positions.forEach((s, i) => {
    for (const f of FIXED) {
      const seed = 1000 + i * 7919;
      const r = search(s, f.profile, seed);
      cases.push({ state: st(s), profile: f.name, seed, move: r.move, score: r.score, depth: r.depth, nodes: r.nodes, ranked: r.ranked });
    }
  });
  const evals = positions.map((s) => ({
    state: st(s),
    p0: evaluate({ pits: [...s.pits], s: [s.scores[0], s.scores[1]], turn: s.turn }, 0, { hoard: 0.6, pressure: 0.9 }),
    p1: evaluate({ pits: [...s.pits], s: [s.scores[0], s.scores[1]], turn: s.turn }, 1, { hoard: 0.2, pressure: 0.3 }),
  }));
  return { profiles: Object.fromEntries(FIXED.map((f) => [f.name, f.profile])), levels: LEVELS.map((l) => ({ id: l.id, name: l.name, profile: l.profile })), cases, evals };
}

/** Somme de contrôle, RNG, migrations et nettoyage de sauvegardes abîmées. */
function saveFixture(): Json {
  const texts = ['', 'a', 'kevawale', '{"version":2}', 'Graines d’or — Foumban ★'];
  const rng = Array.from({ length: 5 }, (_, k) => {
    const r = mulberry32(k * 12345 + 1);
    return { seed: k * 12345 + 1, values: Array.from({ length: 8 }, () => r()) };
  });
  const raws: Record<string, unknown>[] = [
    {},
    { version: 1, stars: { ngo: 3, ekane: 1, inconnu: 2 }, sound: false, levelWins: { '2': 4, '9': 1 } },
    { version: 1, stars: { ngo: 7.6, dibussi: -1 } },
    { version: 2, campaign: { ngo: { stars: [true, 'x', true], wins: 3.7, losses: -2, best: 99 } }, quick: { '3': { wins: 2, losses: 'a' } }, duo: 1e20, settings: { music: 5, sfx: -1, haptics: 'oui', speed: 'vive', preview: false } },
    { version: 2, current: { mode: 'campagne', masterId: 'mafo', level: 9, starter: 1, moves: [6, 2, 11], usedAssist: true } },
    { version: 2, current: { mode: 'campagne', masterId: 'fantome', moves: [] } },
    { version: 2, current: { mode: 'rapide', level: 0, starter: 0, moves: [1, 13] } },
    { version: 2, tutorialSeen: true, endingSeen: 1, seedsCaptured: 123.4, writes: 9 },
  ];
  const sanitized = raws.map((raw) => ({ raw, out: sanitize(migrate(raw)) }));
  const tooNew = { version: 99 };
  let tooNewError = false;
  try {
    migrate(tooNew);
  } catch {
    tooNewError = true;
  }
  const d = defaultSave();
  d.campaign.ngo = { stars: [true, false, true], wins: 2, losses: 1, best: 9 };
  d.current = { mode: 'duo', masterId: null, level: 3, starter: 0, moves: [2, 8, 3], usedAssist: false };
  return { fnv1a: texts.map((t) => ({ text: t, sum: fnv1a(t) })), rng, sanitized, tooNewError, envelope: { data: d, encoded: encode(d) } };
}

/** Étoiles et progression de la Route des Maîtres. */
function campaignFixture(): Json {
  const goals: StarGoal[] = [{ kind: 'win' }, { kind: 'margin', min: 6 }, { kind: 'pure' }, { kind: 'fast', maxPlies: 70 }, { kind: 'clean', maxConceded: 12 }];
  const reports: GameReport[] = [
    { won: true, myScore: 30, theirScore: 10, plies: 60, usedAssist: false },
    { won: true, myScore: 25, theirScore: 22, plies: 120, usedAssist: true },
    { won: false, myScore: 20, theirScore: 25, plies: 50, usedAssist: false },
    { won: true, myScore: 25, theirScore: 12, plies: 70, usedAssist: false },
  ];
  const goalCases = goals.flatMap((g) => reports.map((r) => ({ goal: g, report: r, met: goalMet(g, r) })));
  const save = defaultSave();
  const steps: Json[] = [];
  const script: [string, GameReport][] = [
    ['ngo', reports[2] as GameReport],
    ['ngo', reports[1] as GameReport],
    ['ngo', reports[0] as GameReport],
    ...MASTERS.slice(1).map((m) => [m.id, reports[3] as GameReport] as [string, GameReport]),
    ['ndam', reports[0] as GameReport],
  ];
  for (const [id, r] of script) {
    const u = recordCampaign(save, id, r);
    steps.push({ master: id, report: r, update: { stars: u.stars, newStars: u.newStars, firstWin: u.firstWin, unlocked: u.unlocked?.id ?? null, completed: u.completed }, campaign: JSON.parse(JSON.stringify(save.campaign)) });
  }
  const quick = defaultSave();
  const tallies = ([[3, 0], [3, 1], [3, null], [6, 0]] as [number, 0 | 1 | null][]).map(([lvl, w]) => ({ level: lvl, winner: w, tally: { ...recordQuick(quick, lvl, w) } }));
  return { masters: MASTERS, goalCases, steps, tallies };
}

export function buildFixtures(): Record<string, Json> {
  return { regles: rulesFixture(), ia: aiFixture(), sauvegarde: saveFixture(), campagne: campaignFixture() };
}

/** Sérialisation stable (indentation légère, pour des diffs lisibles). */
export const serialize = (x: Json): string => JSON.stringify(x) + '\n';

