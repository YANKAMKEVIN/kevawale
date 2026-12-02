import { LEVELS } from '../ai/search';
import type { Player } from '../core/rules';
import type { SaveData, Settings, AnimSpeed } from '../save/schema';
import { h, painting } from './dom';
import { ICONS } from './icons';

export function header(title: string, sub: string | null, onBack: () => void): HTMLElement {
  return h(
    'div.page-head',
    {},
    h('button.icon-btn', { 'aria-label': 'Retour', html: ICONS.back, onclick: onBack, 'data-action': 'retour' }),
    h('div', {}, h('h2', {}, title), sub ? h('div.sub', {}, sub) : null),
  );
}

export interface TitleActions {
  resume: (() => void) | null;
  /** Premier lancement : un seul toucher pour jouer contre le premier Maître. */
  first: (() => void) | null;
  campaign: () => void;
  quick: () => void;
  duo: () => void;
  rules: () => void;
  settings: () => void;
}

export function titleScreen(a: TitleActions, version: string, stars: number): HTMLElement {
  const art = painting('titre', 'title-art', '', '');
  return h(
    'div.screen.title-screen',
    { 'data-screen': 'titre' },
    art,
    h('div.logo', {}, h('h1', {}, 'Kevawalé'), h('div.ornament'), h('div.tagline', {}, 'Le jeu des semailles, de Ebolowa à Foumban')),
    h(
      'nav.menu',
      {},
      a.resume ? h('button.btn.primary', { onclick: a.resume, 'data-action': 'reprendre' }, 'Reprendre la partie') : null,
      a.first && !a.resume ? h('button.btn.primary', { onclick: a.first, 'data-action': 'premiere-partie' }, 'Jouer') : null,
      h('button.btn', { class: a.resume || a.first ? undefined : 'primary', onclick: a.campaign, 'data-action': 'campagne' }, stars > 0 ? `La Route des Maîtres · ${stars} ★` : 'La Route des Maîtres'),
      h('button.btn', { onclick: a.quick, 'data-action': 'rapide' }, 'Partie rapide'),
      h('button.btn', { onclick: a.duo, 'data-action': 'duo' }, 'Deux joueurs'),
      h('div', { style: 'display:flex;gap:12px' }, h('button.btn.ghost', { style: 'flex:1', onclick: a.rules, 'data-action': 'regles' }, 'Règles'), h('button.btn.ghost', { style: 'flex:1', onclick: a.settings, 'data-action': 'reglages' }, 'Réglages')),
    ),
    h('div.footnote', {}, `Awalé, variante abapa · v${version}`),
  );
}

export function quickSetup(save: SaveData, onStart: (level: number, starter: Player) => void, onBack: () => void): HTMLElement {
  let level = 3;
  let starter: Player | 'hasard' = 0;
  const cards = LEVELS.map((l) => {
    const t = save.quick[String(l.id)];
    const c = h(
      'button.card',
      { 'data-level': String(l.id), onclick: () => select(l.id) },
      h('h3', {}, l.name),
      h('p', {}, l.blurb),
      h('div.pips', {}, ...LEVELS.map((_, i) => h('i', { class: i < l.id ? 'on' : undefined }))),
      t ? h('div.record', {}, `${t.wins} victoire${t.wins > 1 ? 's' : ''} · ${t.losses} défaite${t.losses > 1 ? 's' : ''}${t.draws ? ` · ${t.draws} nulle${t.draws > 1 ? 's' : ''}` : ''}`) : null,
    );
    return c;
  });
  const select = (id: number) => {
    level = id;
    cards.forEach((c) => c.classList.toggle('selected', c.dataset.level === String(id)));
  };
  select(level);
  const seg = segmented<Player | 'hasard'>(
    [
      ['Moi', 0],
      ['L’adversaire', 1],
      ['Au hasard', 'hasard'],
    ] as const,
    starter,
    (v) => (starter = v),
  );
  return h(
    'div.screen',
    { 'data-screen': 'rapide' },
    header('Partie rapide', 'Choisis ton adversaire', onBack),
    h(
      'div.content',
      {},
      h('div.grid', {}, ...cards),
      h('div.field-label', {}, 'Qui commence ?'),
      seg,
      h('div.actions', {}, h('button.btn.primary', { 'data-action': 'jouer', onclick: () => onStart(level, starter === 'hasard' ? (Math.random() < 0.5 ? 0 : 1) : starter) }, 'Jouer')),
    ),
  );
}

export function segmented<T extends string | number>(opts: readonly (readonly [string, T])[], value: T, onChange: (v: T) => void): HTMLElement {
  const wrap = h('div.segmented', { role: 'radiogroup' });
  const buttons = opts.map(([label, v]) => {
    const b = h('button', { role: 'radio', 'aria-checked': String(v === value), class: v === value ? 'on' : undefined, onclick: () => {
      buttons.forEach((x) => {
        x.classList.remove('on');
        x.setAttribute('aria-checked', 'false');
      });
      b.classList.add('on');
      b.setAttribute('aria-checked', 'true');
      onChange(v);
    } }, label);
    return b;
  });
  wrap.append(...buttons);
  return wrap;
}

const RULES: [string, string][] = [
  ['Le plateau', 'Deux rangées de six cases, quatre graines dans chacune : 48 graines en tout. Ta rangée est celle du bas (ou de droite sur téléphone). Ton grenier recueille tes prises.'],
  ['Semer', 'Prends toutes les graines d’une de tes cases et dépose-les une à une dans les cases suivantes, dans le sens inverse des aiguilles d’une montre. Avec 12 graines ou plus, tu fais le tour et tu sautes la case de départ.'],
  ['Capturer', 'Si ta dernière graine tombe chez l’adversaire et que la case compte alors 2 ou 3 graines, tu les prends. Puis tu remontes : chaque case adverse précédente à 2 ou 3 graines est prise aussi.'],
  ['Le grand chelem', 'Une capture qui viderait tout le camp adverse n’a pas lieu : le coup se joue, mais tu ne prends rien.'],
  ['Nourrir', 'Si ton adversaire n’a plus aucune graine, tu dois jouer un coup qui lui en donne. Si c’est impossible, la partie s’arrête et chacun ramasse les graines de son camp.'],
  ['Gagner', 'Le premier à capturer 25 graines gagne. À 24 partout, c’est une partie nulle. Si plus rien ne se passe pendant longtemps, chacun ramasse son camp et on compte.'],
];

export function rulesScreen(onBack: () => void): HTMLElement {
  return h(
    'div.screen',
    { 'data-screen': 'regles' },
    header('Règles de l’awalé', 'Variante abapa, celle des tournois', onBack),
    h(
      'div.content.rules',
      {},
      ...RULES.map(([t, p], i) => h('div.rule', {}, h('div.num', {}, String(i + 1)), h('div', {}, h('h3', {}, t), h('p', {}, p)))),
      h('div.rule', {}, h('div.num', {}, '★'), h('div', {}, h('h3', {}, 'Astuce'), h('p', {}, 'Appuie longuement sur une case : l’aperçu montre où tombe ta dernière graine et quelles cases tu captures (en orange).'))),
    ),
  );
}

export function settingsScreen(s: Settings, onChange: (s: Settings) => void, onReset: () => void, onBack: () => void): HTMLElement {
  const range = (label: string, key: 'music' | 'sfx') =>
    h(
      'div.setting',
      {},
      h('label', { for: `r-${key}` }, label),
      h('input', { id: `r-${key}`, type: 'range', min: 0, max: 1, step: 0.05, value: s[key], oninput: (e: Event) => {
        s[key] = Number((e.target as HTMLInputElement).value);
        onChange(s);
      } }),
    );
  const toggle = (label: string, key: 'haptics' | 'preview') => {
    const t = h('button.toggle', { role: 'switch', 'aria-checked': String(s[key]), 'aria-label': label, 'data-setting': key, onclick: () => {
      s[key] = !s[key];
      t.setAttribute('aria-checked', String(s[key]));
      onChange(s);
    } });
    return h('div.setting', {}, h('label', {}, label), t);
  };
  const speed = segmented(
    [
      ['Posée', 'posee'],
      ['Normale', 'normale'],
      ['Vive', 'vive'],
    ] as const,
    s.speed,
    (v: AnimSpeed) => {
      s.speed = v;
      onChange(s);
    },
  );
  let armed = false;
  const reset = h('button.btn.small', { 'data-action': 'effacer', onclick: () => {
    if (!armed) {
      armed = true;
      reset.textContent = 'Confirmer : tout effacer';
      return;
    }
    onReset();
  } }, 'Effacer la progression');
  return h(
    'div.screen',
    { 'data-screen': 'reglages' },
    header('Réglages', null, onBack),
    h(
      'div.content',
      {},
      range('Musique', 'music'),
      range('Effets sonores', 'sfx'),
      toggle('Vibrations', 'haptics'),
      toggle('Aperçu des coups', 'preview'),
      h('div.field-label', {}, 'Vitesse des semailles'),
      speed,
      h('div.actions', {}, reset),
    ),
  );
}
