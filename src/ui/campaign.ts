import { MASTERS, goalText, isUnlocked } from '../campaign/masters';
import type { Master } from '../campaign/masters';
import { beatenSet, totalStars } from '../campaign/progress';
import type { CampaignUpdate } from '../campaign/progress';
import type { Outcome } from '../core/rules';
import type { SaveData } from '../save/schema';
import { h, initials, painting } from './dom';
import { ICONS } from './icons';
import { header } from './menus';

const starRow = (on: boolean[], cls = ''): HTMLElement => h('div.stars', {}, ...on.map((s) => h('i.star', { class: `${s ? 'on' : ''} ${cls}`.trim() })));

export function campaignMap(save: SaveData, onPick: (m: Master) => void, onBack: () => void): HTMLElement {
  const beaten = beatenSet(save);
  const items = MASTERS.map((m) => {
    const open = isUnlocked(m.index, beaten);
    const rec = save.campaign[m.id];
    const card = h(
      'button.card.master',
      { class: open ? undefined : 'locked', 'data-master': m.id, 'aria-disabled': String(!open), onclick: () => open && onPick(m) },
      open ? painting(m.portrait, '', m.name, initials(m.name)) : h('div.painting.fallback', {}, h('span.monogram', {}, '?')),
      h(
        'div',
        {},
        h('div.place', {}, `${m.index}. ${m.place}`),
        h('h3', {}, open ? m.name : 'Maître inconnu'),
        h('p', {}, open ? m.title : 'Bats le Maître précédent pour découvrir cette étape.'),
        starRow(rec ? rec.stars : [false, false, false]),
      ),
      open ? null : h('span.lock', { html: ICONS.lock, style: 'width:20px;height:20px;display:block' }),
    );
    card.style.setProperty('--accent', m.accent);
    return card;
  });
  return h(
    'div.screen',
    { 'data-screen': 'campagne' },
    header('La Route des Maîtres', `${totalStars(save)} / ${MASTERS.length * 3} étoiles`, onBack),
    h('div.content.route', {}, ...items),
  );
}

export function masterIntro(m: Master, save: SaveData, onPlay: () => void, onBack: () => void): HTMLElement {
  const rec = save.campaign[m.id];
  const art = painting(m.portrait, '', m.name, initials(m.name));
  art.style.setProperty('--accent', m.accent);
  return h(
    'div.screen',
    { 'data-screen': 'maitre' },
    header(m.place, null, onBack),
    h(
      'div.intro',
      {},
      art,
      h('h2', {}, m.name),
      h('div.title', {}, m.title),
      h('p.quote', {}, m.intro),
      h('div.lesson', {}, h('strong', {}, 'Leçon · '), m.lesson),
      h('ul.goals', {}, ...m.stars.map((g, i) => h('li', {}, h('i.star', { class: rec?.stars[i] ? 'on' : undefined }), goalText(g)))),
      h('div.actions', {}, h('button.btn.primary', { 'data-action': 'defier', onclick: onPlay }, `Défier ${m.name}`)),
      h('div.footnote', {}, m.starter === 0 ? 'Tu commences.' : `${m.name} commence.`),
    ),
  );
}

export interface ResultActions {
  again: () => void;
  next: (() => void) | null;
  menu: () => void;
}

export function resultDialog(opts: {
  outcome: Outcome;
  scores: readonly [number, number];
  names: [string, string];
  /** Adversaire affiché en médaillon (portrait peint ou initiales). */
  opponent?: { name: string; portrait: string | null };
  duo: boolean;
  master: Master | null;
  update: CampaignUpdate | null;
  actions: ResultActions;
}): HTMLElement {
  const { outcome, scores, master, update, actions } = opts;
  const won = outcome.winner === 0;
  let title: string;
  if (outcome.winner === null) title = 'Partie nulle';
  else if (opts.duo) title = `${opts.names[outcome.winner]} gagne`;
  else title = won ? 'Victoire' : 'Défaite';
  const reason =
    outcome.reason === 'famine' ? 'Famine : chacun a ramassé son camp.' : outcome.reason === 'bloque' ? 'Partie bloquée : chacun a ramassé son camp.' : outcome.reason === 'abandon' ? 'Abandon.' : '';
  const stars = update ? h('div.result-stars', {}, ...update.stars.map((s, i) => h('i.star.big', { class: `${s ? 'on' : ''} ${update.newStars[i] ? 'pop' : ''}`.trim(), style: `animation-delay:${0.25 + i * 0.25}s` }))) : null;
  const goals = master && update ? h('ul.goal-list', {}, ...master.stars.map((g, i) => h('li', { class: update.stars[i] ? 'ok' : undefined }, h('span', {}, update.stars[i] ? '✓' : '·'), h('span', {}, goalText(g))))) : null;
  const quote = master ? h('p.quote', { style: 'font-size:18px' }, won ? master.onWin : master.onLose) : null;
  const mood = outcome.winner === null ? 'nul' : opts.duo || won ? 'victoire' : 'defaite';
  const opp = opts.opponent;
  const medal =
    opp && !opts.duo
      ? opp.portrait
        ? painting(opp.portrait, 'medal', opp.name, initials(opp.name))
        : h('div.painting.medal.fallback', {}, h('span.monogram', {}, initials(opp.name) || opp.name.slice(0, 1)))
      : null;
  const score = (v: number, who: string) => h('div.score-col', {}, h('b', { 'data-count': String(v) }, String(v)), h('span', {}, who));
  return h(
    'div.overlay',
    { 'data-screen': 'resultat', 'data-winner': String(outcome.winner), 'data-mood': mood },
    h(
      'div.dialog.result',
      { role: 'dialog', 'aria-label': title },
      medal,
      h('h2', {}, title),
      h('div.final', {}, score(scores[0], opts.names[0]), h('small', {}, '·'), score(scores[1], opts.names[1])),
      reason ? h('div.sub', {}, reason) : null,
      stars,
      goals,
      quote,
      update?.unlocked ? h('div.lesson', {}, `Nouvelle étape : ${update.unlocked.place}`) : null,
      h(
        'div.menu',
        {},
        actions.next ? h('button.btn.primary', { 'data-action': 'suivant', onclick: actions.next }, update?.completed ? 'Voir la fin' : 'Maître suivant') : null,
        h('button.btn', { class: actions.next ? undefined : 'primary', 'data-action': 'rejouer', onclick: actions.again }, 'Rejouer'),
        h('button.btn.ghost', { 'data-action': 'menu', onclick: actions.menu }, 'Menu principal'),
      ),
    ),
  );
}

export function pauseDialog(actions: { resume: () => void; restart: () => void; resign: (() => void) | null; quit: () => void }): HTMLElement {
  return h(
    'div.overlay',
    { 'data-screen': 'pause' },
    h(
      'div.dialog',
      { role: 'dialog', 'aria-label': 'Pause' },
      h('h2', {}, 'Pause'),
      h(
        'div.menu',
        {},
        h('button.btn.primary', { 'data-action': 'continuer', onclick: actions.resume }, 'Continuer'),
        h('button.btn', { 'data-action': 'recommencer', onclick: actions.restart }, 'Recommencer'),
        actions.resign ? h('button.btn', { 'data-action': 'abandonner', onclick: actions.resign }, 'Abandonner') : null,
        h('button.btn.ghost', { 'data-action': 'quitter', onclick: actions.quit }, 'Quitter (partie gardée)'),
      ),
    ),
  );
}

export function endingScreen(save: SaveData, onDone: () => void): HTMLElement {
  return h(
    'div.screen.ending',
    { 'data-screen': 'fin' },
    painting('titre', 'title-art', '', ''),
    h('p.crown', {}, 'Maître des Graines d’Or'),
    h('div.ornament'),
    h('p.quote', {}, 'D’Ebolowa à Foumban, huit maîtres se sont inclinés. Les anciens disent que les graines choisissent leur joueur. Elles t’ont choisi.'),
    h('p', {}, `${totalStars(save)} étoiles sur ${MASTERS.length * 3}. Les étoiles manquantes t’attendent encore sur la route.`),
    h('div.actions', {}, h('button.btn.primary', { 'data-action': 'terminer', onclick: onDone }, 'Retour au village')),
  );
}
