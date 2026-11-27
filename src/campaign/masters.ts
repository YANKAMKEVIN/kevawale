import type { AiProfile } from '../ai/search';
import type { Player } from '../core/rules';

/** Un objectif d'étoile, évalué à la fin d'une partie gagnée. */
export type StarGoal =
  | { kind: 'win' }
  | { kind: 'margin'; min: number }
  | { kind: 'pure' } // sans conseil ni retour en arrière
  | { kind: 'fast'; maxPlies: number }
  | { kind: 'clean'; maxConceded: number };

export interface Master {
  id: string;
  index: number;
  name: string;
  title: string;
  place: string;
  /** Couleur d'accent de l'étape (CSS). */
  accent: string;
  portrait: string;
  profile: AiProfile;
  /** Qui commence : le joueur (0) ou le Maître (1). */
  starter: Player;
  intro: string;
  lesson: string;
  onWin: string;
  onLose: string;
  stars: readonly [StarGoal, StarGoal, StarGoal];
}

const p = (depth: number, timeMs: number, noise: number, blunder: number, hoard: number, pressure: number): AiProfile => ({
  depth,
  timeMs,
  noise,
  blunder,
  hoard,
  pressure,
});

export const MASTERS: readonly Master[] = [
  {
    id: 'ngo',
    index: 1,
    name: 'Mama Ngo',
    title: 'La grand-mère du village',
    place: 'Ebolowa, Sud',
    accent: '#d9973f',
    portrait: 'm1',
    profile: p(1, 0, 3, 0.5, 0.2, 0.1),
    starter: 0,
    intro: 'Assieds-toi, mon enfant. Prends les graines d’une de tes cases et sème-les une à une, case après case, dans le sens du jeu. Le reste viendra tout seul.',
    lesson: 'Si ta dernière graine tombe chez l’adversaire et que la case compte 2 ou 3 graines, tu les prends.',
    onWin: 'Ah ! Tes mains ont déjà compris ce que ta tête ignore encore. Va voir Tonton Ekané au marché.',
    onLose: 'Ce n’est rien. Les graines reviennent toujours à celui qui revient.',
    stars: [{ kind: 'win' }, { kind: 'margin', min: 8 }, { kind: 'pure' }],
  },
  {
    id: 'ekane',
    index: 2,
    name: 'Tonton Ekané',
    title: 'Le marchand de Mokolo',
    place: 'Marché Mokolo, Yaoundé',
    accent: '#e0603a',
    portrait: 'm2',
    profile: p(2, 0, 1.5, 0.2, 0.2, 1.2),
    starter: 1,
    intro: 'Ici au marché, tout se négocie, sauf mes captures ! Fais attention : quand je prends une case, je regarde aussi celles d’avant.',
    lesson: 'Les captures se font en chaîne : après la dernière case, on remonte et on prend chaque case adverse à 2 ou 3.',
    onWin: 'Tchié ! Tu m’as eu comme un client pressé. Le Capitaine Dibussi t’attend au port.',
    onLose: 'Le marché est dur, petit. Reviens avec plus de monnaie dans tes cases.',
    stars: [{ kind: 'win' }, { kind: 'margin', min: 8 }, { kind: 'clean', maxConceded: 12 }],
  },
  {
    id: 'dibussi',
    index: 3,
    name: 'Capitaine Dibussi',
    title: 'Le pêcheur du Wouri',
    place: 'Port de pêche, Douala',
    accent: '#3f8fb0',
    portrait: 'm3',
    profile: p(3, 0, 1, 0.08, 0.9, 0.4),
    starter: 0,
    intro: 'La mer ne laisse jamais un pêcheur sans poisson, et je ne laisse jamais mon adversaire sans graines. C’est la loi.',
    lesson: 'Si l’adversaire n’a plus rien, tu dois le nourrir. Si tu ne peux pas, la partie s’arrête et chacun ramasse son camp.',
    onWin: 'Bon vent, matelot. Descends la côte jusqu’à Kribi : Nya connaît des histoires que les graines racontent.',
    onLose: 'La marée remonte toujours. Réessaie à la prochaine.',
    stars: [{ kind: 'win' }, { kind: 'margin', min: 6 }, { kind: 'pure' }],
  },
  {
    id: 'nya',
    index: 4,
    name: 'Nya la Conteuse',
    title: 'Gardienne des chutes de la Lobé',
    place: 'Plage de Kribi',
    accent: '#2fa39a',
    portrait: 'm4',
    profile: p(4, 0, 0.7, 0.03, 0.5, 0.7),
    starter: 1,
    intro: 'On raconte qu’un roi voulut prendre toutes les graines de son rival en un seul coup. Les anciens le lui interdirent. Sais-tu pourquoi ?',
    lesson: 'Grand chelem : une capture qui viderait tout le camp adverse n’a pas lieu. On n’affame jamais complètement son adversaire.',
    onWin: 'Ton histoire mérite d’être contée. Monte vers le Nord, Ardo Bello garde les plus vieux secrets.',
    onLose: 'Chaque défaite est une histoire. Écris la suivante.',
    stars: [{ kind: 'win' }, { kind: 'margin', min: 6 }, { kind: 'fast', maxPlies: 70 }],
  },
  {
    id: 'bello',
    index: 5,
    name: 'Ardo Bello',
    title: 'L’éleveur de la savane',
    place: 'Sous le baobab, Garoua',
    accent: '#c9a227',
    portrait: 'm5',
    profile: p(5, 0, 0.4, 0, 1.1, 0.6),
    starter: 0,
    intro: 'Un bon éleveur ne disperse pas son troupeau. J’accumule, j’attends, et quand je frappe, je fais le tour du plateau.',
    lesson: 'Le grenier (kroo) : une case qui accumule 12 graines ou plus fait un tour complet et peut rafler plusieurs cases.',
    onWin: 'Ton troupeau est plus grand que le mien aujourd’hui. La Reine-Mère Mafo veut te voir à la chefferie.',
    onLose: 'La patience est un troupeau qui grandit. Reviens.',
    stars: [{ kind: 'win' }, { kind: 'margin', min: 5 }, { kind: 'clean', maxConceded: 16 }],
  },
  {
    id: 'mafo',
    index: 6,
    name: 'Mafo Ngassa',
    title: 'Reine-Mère de la chefferie',
    place: 'Chefferie des hauts plateaux, Ouest',
    accent: '#7b5cc4',
    portrait: 'm6',
    profile: p(7, 500, 0.2, 0, 0.6, 0.8),
    starter: 1,
    intro: 'À la chefferie, on mesure un joueur à sa retenue. Celui qui prend trop vite perd souvent tout.',
    lesson: 'Avant de capturer, regarde ce que tu laisses derrière toi : les cases à 1 ou 2 graines sont des proies.',
    onWin: 'Tu as la sagesse des notables. Le Sage Mbarga t’attend au cœur de la forêt du Dja.',
    onLose: 'La retenue s’apprend. Reviens quand tes mains seront patientes.',
    stars: [{ kind: 'win' }, { kind: 'margin', min: 4 }, { kind: 'pure' }],
  },
  {
    id: 'mbarga',
    index: 7,
    name: 'Le Sage Mbarga',
    title: 'L’ermite de la forêt du Dja',
    place: 'Réserve du Dja, Est',
    accent: '#3f9b55',
    portrait: 'm7',
    profile: p(9, 800, 0.08, 0, 0.6, 0.9),
    starter: 0,
    intro: 'Dans la forêt, chaque arbre voit loin. Moi aussi. Ton coup, je l’ai déjà joué dans ma tête il y a longtemps.',
    lesson: 'Les grands joueurs comptent : combien de graines, jusqu’où elles vont, et ce que l’autre pourra répondre.',
    onWin: 'La forêt s’incline. Il ne te reste qu’un adversaire : le Grand Maître du Palais.',
    onLose: 'Les racines sont lentes, mais elles percent la pierre. Reviens.',
    stars: [{ kind: 'win' }, { kind: 'margin', min: 3 }, { kind: 'fast', maxPlies: 90 }],
  },
  {
    id: 'ndam',
    index: 8,
    name: 'Grand Maître Ndam',
    title: 'Le Maître du Palais',
    place: 'Palais royal, Foumban',
    accent: '#c0392b',
    portrait: 'm8',
    profile: p(20, 1300, 0, 0, 0.6, 0.9),
    starter: 1,
    intro: 'Tu as traversé le pays et battu sept maîtres. Ici, aucune graine ne tombe par hasard. Montre-moi qui tu es.',
    lesson: 'Le Grand Maître ne commet pas d’erreur. Garde des graines en réserve et ne laisse jamais de proie facile.',
    onWin: 'Le palais a un nouveau maître. Les graines d’or sont à toi.',
    onLose: 'Aucun maître n’est né maître. Reviens t’asseoir face à moi.',
    stars: [{ kind: 'win' }, { kind: 'margin', min: 2 }, { kind: 'pure' }],
  },
];

export const MASTER_BY_ID = new Map(MASTERS.map((m) => [m.id, m]));

/** Bilan d'une partie gagnée, pour l'attribution des étoiles. */
export interface GameReport {
  won: boolean;
  myScore: number;
  theirScore: number;
  plies: number;
  usedAssist: boolean;
}

export function goalMet(goal: StarGoal, r: GameReport): boolean {
  if (!r.won) return false;
  switch (goal.kind) {
    case 'win':
      return true;
    case 'margin':
      return r.myScore - r.theirScore >= goal.min;
    case 'pure':
      return !r.usedAssist;
    case 'fast':
      return r.plies <= goal.maxPlies;
    case 'clean':
      return r.theirScore <= goal.maxConceded;
  }
}

export function starsFor(m: Master, r: GameReport): boolean[] {
  return m.stars.map((g) => goalMet(g, r));
}

export function goalText(g: StarGoal): string {
  switch (g.kind) {
    case 'win':
      return 'Gagner la partie';
    case 'margin':
      return `Gagner avec ${g.min} graines d’avance ou plus`;
    case 'pure':
      return 'Gagner sans conseil ni retour arrière';
    case 'fast':
      return `Gagner en ${g.maxPlies} coups au plus (les deux joueurs)`;
    case 'clean':
      return `Gagner en concédant ${g.maxConceded} graines au plus`;
  }
}

/** Un Maître est accessible si le précédent a été battu au moins une fois. */
export function isUnlocked(index: number, beaten: ReadonlySet<string>): boolean {
  if (index <= 1) return true;
  const prev = MASTERS[index - 2];
  return prev ? beaten.has(prev.id) : false;
}
