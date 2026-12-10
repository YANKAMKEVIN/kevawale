import '@fontsource/caprasimo/latin-400.css';
import '@fontsource/caprasimo/latin-ext-400.css';
import '@fontsource/nunito/400.css';
import '@fontsource/nunito/700.css';
import '@fontsource/nunito/800.css';
import './ui/style.css';
import './ui/ndop.css';
import './ui/rapide.css';
import { levelProfile, LEVELS } from './ai/search';
import type { AiProfile } from './ai/search';
import { AiClient } from './ai/client';
import { audio } from './audio/audio';
import { MASTERS, MASTER_BY_ID } from './campaign/masters';
import type { Master } from './campaign/masters';
import { isNewcomer, recordCampaign, recordQuick } from './campaign/progress';
import type { CampaignUpdate } from './campaign/progress';
import { legalMoves } from './core/rules';
import type { Outcome, Player } from './core/rules';
import { GameController } from './game/controller';
import type { Side } from './game/controller';
import { Session } from './game/session';
import { browserStore, loadSave, writeSave } from './save/store';
import type { SaveData } from './save/schema';
import { asset, clear } from './ui/dom';
import { campaignMap, endingScreen, masterIntro, pauseDialog, resultDialog } from './ui/campaign';
import { quickSetup, rulesScreen, settingsScreen } from './ui/menus';
import { titleScreen } from './ui/titre';
import { accentNiveau } from './ui/adversaire';
import { initNatif, isNative } from './native/natif';
import { BOUTONS_RETOUR, type ActionRetour, type EtatRetour } from './native/retour';
import { countUp, seedRain } from './ui/celebrate';

declare const __APP_VERSION__: string;

const params = new URLSearchParams(location.search);
/** Mode test : animations instantanées et IA plafonnée (parcours automatisé). */
const FAST = params.has('rapide');
const AI_CAP = params.has('capia') ? Math.max(1, Number(params.get('capia')) || 1) : 0;

const store = browserStore();
const loaded = loadSave(store);
const save: SaveData = loaded.data;
const app = document.getElementById('app') as HTMLElement;
const ai = new AiClient();
let game: GameController | null = null;
let woodImg: HTMLImageElement | null = null;

const persist = (): void => {
  writeSave(store, save);
};

function applySettings(): void {
  audio.setVolumes(save.settings.sfx, save.settings.music);
}
applySettings();

function capped(p: AiProfile): AiProfile {
  return AI_CAP ? { ...p, depth: Math.min(p.depth, AI_CAP), timeMs: 0, blunder: Math.max(p.blunder, 0.5) } : p;
}

function show(el: HTMLElement): void {
  game?.destroy();
  game = null;
  clear(app);
  app.append(el);
  app.dataset.screen = el.dataset.screen ?? '';
}

// Le premier geste débloque l'audio et lance la musique.
window.addEventListener(
  'pointerdown',
  () => {
    audio.unlock();
    audio.startMusic();
  },
  { once: true },
);
document.addEventListener('visibilitychange', () => {
  if (document.hidden) persist();
});

function home(): void {
  const resume = save.current ? () => resumeGame() : null;
  show(
    titleScreen(
      {
        resume,
        first: isNewcomer(save) ? () => startCampaign(MASTERS[0] as Master) : null,
        campaign: () => show(campaignMap(save, (m) => intro(m), home)),
        quick: () => show(quickSetup(save, (lvl, starter) => startQuick(lvl, starter), home)),
        duo: () => startDuo(),
        rules: () => show(rulesScreen(home)),
        settings: () =>
          show(
            settingsScreen(
              save.settings,
              () => {
                applySettings();
                persist();
              },
              () => {
                store.removeItem('kevawale.save');
                store.removeItem('kevawale.save.bak');
                location.reload();
              },
              home,
            ),
          ),
      },
      __APP_VERSION__,
      save,
    ),
  );
}

function intro(m: Master): void {
  show(masterIntro(m, save, () => startCampaign(m), () => show(campaignMap(save, (x) => intro(x), home))));
}

function sidesFor(s: Session): [Side, Side] {
  const me: Side = { name: 'Toi', status: 'Sud', portrait: null, accent: '#d4a64a', profile: null };
  if (s.mode === 'duo') return [{ ...me, name: 'Joueur Sud', status: 'Rangée du bas' }, { name: 'Joueur Nord', status: 'Rangée du haut', portrait: null, accent: '#2b3a67', profile: null }];
  if (s.mode === 'campagne') {
    const m = MASTER_BY_ID.get(s.masterId ?? '') ?? (MASTERS[0] as Master);
    return [me, { name: m.name, status: m.title, portrait: m.portrait, accent: m.accent, profile: capped(m.profile) }];
  }
  const l = LEVELS.find((x) => x.id === s.level) ?? LEVELS[2]!;
  return [me, { name: l.name, status: `Adversaire · niveau ${l.id}/6`, portrait: null, embleme: l.id, accent: accentNiveau(l.id), profile: capped(levelProfile(l.id)) }];
}

function run(s: Session, lesson?: string): void {
  // Calculé avant d'enregistrer la partie : la main fantôme n'apparaît qu'au tout premier lancement.
  const guide = s.mode !== 'duo' && s.plies === 0 && isNewcomer(save);
  show(document.createElement('div'));
  app.dataset.screen = 'jeu';
  save.current = s.toSaved();
  persist();
  game = new GameController(app, s, sidesFor(s), ai, {
    settings: () => save.settings,
    fast: FAST,
    lesson,
    guide,
    onPersist: (x) => {
      save.current = x.outcome ? null : x.toSaved();
      persist();
    },
    onFinish: (x, o) => finish(x, o),
    onMenu: () => pause(s),
  });
  if (woodImg) game.view.setWood(woodImg);
}

function startCampaign(m: Master): void {
  run(new Session({ mode: 'campagne', masterId: m.id, starter: m.starter }), m.lesson);
}
function startQuick(level: number, starter: Player): void {
  run(new Session({ mode: 'rapide', level, starter }));
}
function startDuo(): void {
  run(new Session({ mode: 'duo', starter: 0 }));
}
function resumeGame(): void {
  const s = save.current ? Session.fromSaved(save.current) : null;
  if (!s) {
    save.current = null;
    persist();
    return home();
  }
  run(s);
}

function restart(s: Session): void {
  if (s.mode === 'campagne') startCampaign(MASTER_BY_ID.get(s.masterId ?? '') ?? (MASTERS[0] as Master));
  else if (s.mode === 'rapide') startQuick(s.level, s.starter);
  else startDuo();
}

function pause(s: Session): void {
  if (!game) return;
  const dlg = pauseDialog({
    resume: () => dlg.remove(),
    restart: () => restart(s),
    resign:
      s.mode === 'duo' || s.outcome
        ? null
        : () => {
            dlg.remove();
            finish(s, s.resign());
          },
    quit: () => {
      persist();
      home();
    },
  });
  game.root.append(dlg);
}

function finish(s: Session, o: Outcome): void {
  save.current = null;
  const st = s.state;
  const scores: [number, number] = [st.scores[0], st.scores[1]];
  let update: CampaignUpdate | null = null;
  const master = s.mode === 'campagne' ? (MASTER_BY_ID.get(s.masterId ?? '') ?? null) : null;
  if (master) {
    update = recordCampaign(save, master.id, { won: o.winner === 0, myScore: scores[0], theirScore: scores[1], plies: s.plies, usedAssist: s.usedAssist });
  } else if (s.mode === 'rapide') recordQuick(save, s.level, o.winner);
  else save.duo++;
  save.seedsCaptured += scores[0];
  persist();
  const nextMaster = master && o.winner === 0 ? MASTERS[master.index] : undefined;
  let next: (() => void) | null = null;
  if (update?.completed) next = () => ending();
  else if (nextMaster) next = () => intro(nextMaster);
  const sides = sidesFor(s);
  const dlg = resultDialog({
    outcome: o,
    scores,
    names: [sides[0].name, sides[1].name],
    opponent: { name: sides[1].name, portrait: sides[1].portrait },
    duo: s.mode === 'duo',
    master,
    update,
    actions: { again: () => restart(s), next, menu: () => home() },
  });
  const delay = FAST ? 0 : 900;
  setTimeout(() => {
    if (!game) return;
    game.root.append(dlg);
    celebrate(dlg, o.winner === 0 || (s.mode === 'duo' && o.winner !== null), update?.stars ?? []);
  }, delay);
}

/** Scores qui défilent, pluie de graines à la victoire, une note et une vibration par étoile gagnée. */
function celebrate(dlg: HTMLElement, won: boolean, stars: readonly boolean[]): void {
  countUp(dlg, FAST ? 0 : 900);
  if (won && !FAST) seedRain(dlg);
  stars.forEach((on, i) => {
    if (!on) return;
    setTimeout(() => {
      audio.star(i);
      audio.haptic(18 + i * 10, save.settings.haptics);
    }, 250 + i * 250 + 300);
  });
}

function ending(): void {
  save.endingSeen = true;
  persist();
  show(endingScreen(save, home));
}

/** Préchargement de la texture du plateau (si présente). */
const wood = new Image();
wood.onload = () => {
  woodImg = wood;
  game?.view.setWood(wood);
};
wood.src = asset('bois.webp');

/** Accès pour les tests automatisés (lecture seule, aucun effet sur le jeu). */
(window as unknown as { __kevawale: unknown }).__kevawale = {
  save: () => JSON.parse(JSON.stringify(save)) as SaveData,
  loadSource: loaded.source,
  game: () => {
    if (!game) return null;
    const s = game.session;
    const l = game.view.currentLayout;
    return { state: s.state, legal: s.isHumanTurn() ? legalMoves(s.state) : [], human: s.isHumanTurn(), outcome: s.outcome, pits: l.pits, busy: game.root.dataset.busy === 'true' };
  },
};

// ——— Appli Android : bouton retour et arrière-plan ———

/** Bouton « retour » de l'écran affiché, s'il en a un. */
function boutonRetour(): HTMLElement | null {
  for (const sel of BOUTONS_RETOUR) {
    const el = app.querySelector<HTMLElement>(sel);
    if (el) return el;
  }
  return null;
}

function dialogue(): EtatRetour['dialogue'] {
  if (app.querySelector('[data-screen=pause]')) return 'pause';
  if (app.querySelector('[data-screen=resultat]')) return 'resultat';
  return null;
}

initNatif({
  etatRetour: (): EtatRetour => ({ ecran: app.dataset.screen ?? 'titre', dialogue: dialogue(), bouton: !!boutonRetour() }),
  retour: (a: Exclude<ActionRetour, 'quitter'>) => {
    if (a === 'reprendre') app.querySelector<HTMLElement>('[data-screen=pause] [data-action=continuer]')?.click();
    else if (a === 'menu') app.querySelector<HTMLElement>('[data-screen=resultat] [data-action=menu]')?.click();
    else if (a === 'pause') { if (game) pause(game.session); }
    else if (a === 'bouton') boutonRetour()?.click();
    else home();
  },
  veille: (active: boolean) => {
    audio.suspend(active);
    if (active) persist();
  },
});

// Dans l'appli Android, les fichiers sont déjà embarqués : pas de service worker.
if ('serviceWorker' in navigator && import.meta.env.PROD && !FAST && !isNative()) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register(`${import.meta.env.BASE_URL}sw.js`).catch(() => undefined);
  });
}

home();
