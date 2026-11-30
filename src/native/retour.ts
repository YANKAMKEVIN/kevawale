/** Ce que fait le bouton retour du téléphone. */
export type ActionRetour = 'quitter' | 'pause' | 'reprendre' | 'menu' | 'bouton' | 'titre';

/** Ce que voit le joueur au moment d'appuyer sur retour. */
export interface EtatRetour {
  /** Écran affiché (titre, campagne, maitre, rapide, regles, reglages, fin, jeu). */
  ecran: string;
  /** Fenêtre ouverte par-dessus la partie. */
  dialogue: 'pause' | 'resultat' | null;
  /** L'écran a son propre bouton « Retour ». */
  bouton: boolean;
}

/**
 * Bouton retour : en partie, il ouvre la pause puis la referme ; sur le résultat, il ramène au
 * menu ; ailleurs, il fait comme le bouton « Retour » de l'écran ; au titre, il quitte l'appli.
 */
export function actionRetour(e: EtatRetour): ActionRetour {
  if (e.dialogue === 'pause') return 'reprendre';
  if (e.dialogue === 'resultat') return 'menu';
  if (e.ecran === 'titre') return 'quitter';
  if (e.ecran === 'jeu') return 'pause';
  return e.bouton ? 'bouton' : 'titre';
}

/** Boutons « retour » des écrans. */
export const BOUTONS_RETOUR = ['[data-action=retour]', '[data-action=terminer]'] as const;
