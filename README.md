# Kevawalé

L'awalé (variante abapa) en version luxueuse, jouable au doigt sur téléphone et à la souris ou au clavier sur ordinateur.

- **La Route des Maîtres** : huit Maîtres à travers le Cameroun, d'Ebolowa à Foumban, chacun avec sa leçon, son style de jeu et trois étoiles à gagner.
- **Partie rapide** : six niveaux d'IA, de Novice à Grand Maître (alpha-bêta, approfondissement itératif, table de transposition, calcul dans un Web Worker).
- **Deux joueurs** sur le même appareil.
- Aperçu des coups (case d'arrivée, captures), conseil, retour arrière, reprise de la partie en cours après fermeture.
- Sons et musique synthétisés (balafon, maracas en 12/8), vibrations, hors ligne (PWA).

## Développement

```
npm ci
npm run dev        # serveur local
npm run verify     # typage, lint, tests unitaires, build
npm run build && npm run e2e   # parcours complets Playwright (mobile + ordinateur)
```

## Architecture

| Dossier | Rôle |
| --- | --- |
| `src/core` | Règles pures (semis, captures en chaîne, grand chelem, obligation de nourrir, fins de partie) |
| `src/ai` | Recherche alpha-bêta, niveaux, worker |
| `src/campaign` | Maîtres, objectifs d'étoiles, progression |
| `src/save` | Sauvegarde versionnée (migrations, somme de contrôle, copie de secours) |
| `src/game` | Session (historique, annulation) et orchestration d'une partie |
| `src/render` | Plateau en canvas : mise en page, peinture, graines animées |
| `src/ui`, `src/audio` | Écrans, styles, sons |

La CI bloque sur le typage, le lint, les tests unitaires, le build et les parcours Playwright (dont la campagne entière jouée dans le vrai jeu).

## Illustrations

Les illustrations peintes (titre, huit Maîtres, texture d'ébène) sont produites à partir des prompts de `art/prompts`, puis optimisées par `npm run assets <dossier>`. Le jeu reste complet sans elles (replis élégants).
