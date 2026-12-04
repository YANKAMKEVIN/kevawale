import { LEVELS } from '../ai/search';
import { MASTERS } from '../campaign/masters';
import { beatenSet, isNewcomer, totalStars, unlockedMasters } from '../campaign/progress';
import type { SaveData } from '../save/schema';
import { h, painting } from './dom';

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

export type ActionBande = 'reprendre' | 'premiere-partie' | 'campagne' | 'rapide' | 'duo';

/** Une bande de pagne cousue sur l'accueil : un nom, une ligne tirée de la sauvegarde, des graines. */
export interface Bande {
  readonly action: ActionBande;
  readonly nom: string;
  readonly note: string;
  /** La bande claire, celle qu'on touche d'abord. Une seule par écran. */
  readonly principale: boolean;
  /** Nombre de graines brodées au bout de la bande (1 à 4). */
  readonly graines: number;
}

/** Étape de la Route où le joueur en est : le premier Maître ouvert et pas encore battu, sinon le dernier. */
export function etapeEnCours(save: SaveData): { numero: number; lieu: string; nom: string } {
  const battus = beatenSet(save);
  const ouverts = unlockedMasters(save);
  const m = ouverts.find((x) => !battus.has(x.id)) ?? ouverts[ouverts.length - 1] ?? MASTERS[0];
  if (!m) throw new Error('Aucun Maître');
  return { numero: m.index, lieu: m.place, nom: m.name };
}

/**
 * Les bandes de l'accueil, dans l'ordre. Rien d'inventé : la partie en cours, l'étape de la Route
 * et les étoiles viennent de la sauvegarde. Le verbe du jeu est « Semer ».
 */
export function bandesTitre(save: SaveData): Bande[] {
  const etape = etapeEnCours(save);
  const etoiles = totalStars(save);
  const reprise = save.current !== null;
  const premiere = !reprise && isNewcomer(save);
  const bandes: Bande[] = [];
  if (reprise) bandes.push({ action: 'reprendre', nom: 'Reprendre', note: 'Ta partie t’attend sur la natte', principale: true, graines: 4 });
  if (premiere) bandes.push({ action: 'premiere-partie', nom: 'Semer', note: `Première partie · ${etape.nom}, ${etape.lieu}`, principale: true, graines: 4 });
  const libre = !reprise && !premiere;
  bandes.push({
    action: 'campagne',
    nom: libre ? 'Semer' : 'La Route des Maîtres',
    note: libre ? `Route des Maîtres · étape ${etape.numero}, ${etape.lieu}` : `Étape ${etape.numero} sur ${MASTERS.length}${etoiles > 0 ? ` · ${etoiles} ★` : ''}`,
    principale: libre,
    graines: libre ? 4 : 3,
  });
  bandes.push({ action: 'rapide', nom: 'Partie rapide', note: `${LEVELS.length} forces d’adversaire`, principale: false, graines: 2 });
  bandes.push({ action: 'duo', nom: 'À deux sur la natte', note: 'Un seul téléphone, chacun son camp', principale: false, graines: 3 });
  return bandes;
}

function bande(b: Bande, onclick: () => void): HTMLElement {
  return h(
    'button.btn.bande',
    { class: b.principale ? 'primary' : undefined, onclick, 'data-action': b.action },
    h('span.bande-texte', {}, h('span.bande-nom', {}, b.nom), h('small', {}, b.note)),
    h('span.graines', { 'aria-hidden': 'true' }, ...Array.from({ length: b.graines }, () => h('i'))),
  );
}

/** L'accueil : le tableau peint reste en fond, le pagne ndop est cousu par-dessus. */
export function titleScreen(a: TitleActions, version: string, save: SaveData): HTMLElement {
  const faire: Record<ActionBande, (() => void) | null> = { reprendre: a.resume, 'premiere-partie': a.first, campagne: a.campaign, rapide: a.quick, duo: a.duo };
  const bandes = bandesTitre(save)
    .map((b) => {
      const f = faire[b.action];
      return f ? bande(b, f) : null;
    })
    .filter((x): x is HTMLElement => x !== null);
  return h(
    'div.screen.title-screen',
    { 'data-screen': 'titre' },
    painting('titre', 'title-art', '', ''),
    h('div.logo', {}, h('span.sur', {}, 'Le jeu des semailles'), h('h1', { 'aria-label': 'Kevawalé' }, h('span', {}, 'Kev'), h('span', {}, 'awalé'))),
    h(
      'div.pagne',
      {},
      h('div.lisiere', { 'aria-hidden': 'true' }),
      h(
        'nav.menu',
        {},
        ...bandes,
        h(
          'div.bandes-duo',
          {},
          h('button.btn.bande.courte', { onclick: a.rules, 'data-action': 'regles' }, 'Règles'),
          h('button.btn.bande.courte', { onclick: a.settings, 'data-action': 'reglages' }, 'Réglages'),
        ),
      ),
      h('div.footnote', {}, `De Ebolowa à Foumban · variante abapa · v${version}`),
    ),
  );
}
