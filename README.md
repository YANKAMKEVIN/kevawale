# Kevawalé

L'awalé (variante abapa) en version luxueuse, jouable au doigt sur téléphone et à la souris ou au clavier sur ordinateur.

- **La Route des Maîtres** : huit Maîtres à travers le Cameroun, d'Ebolowa à Foumban, chacun avec sa leçon, son style de jeu et trois étoiles à gagner.
- **Partie rapide** : six niveaux d'IA, de Novice à Grand Maître (alpha-bêta, approfondissement itératif, table de transposition, calcul dans un Web Worker).
- **Deux joueurs** sur le même appareil.
- Aperçu des coups (case d'arrivée, captures), conseil, retour arrière, reprise de la partie en cours après fermeture.
- **Ouverture de partie** : bandeau de duel (l'adversaire descend, toi tu montes), puis les 48 graines versées des greniers dans les cases, une case et celle d'en face à chaque fois, avec un « toc » qui monte (`src/render/ceremonie.ts`). Au tout premier lancement, une main fantôme montre la case à jouer et son aperçu.
- **La prise** : chaque capture est nommée (« Prise ! », « Double prise ! », « Triple prise ! », « Razzia ! ») sur un bandeau du côté de celui qui prend, avec le gain en gros. Onde de choc sur la case prise, « +N » qui s'envole vers le grenier, médaillon du grenier qui bondit et compte les graines à leur arrivée, secousse du plateau sur les grosses prises (coupée en mouvement réduit) (`src/render/prise.ts`, `src/render/scene-prise.ts`).
- **Choisir son adversaire** (1.5) : en partie rapide, chaque niveau a son emblème, une case vue de dessus avec autant de graines que le niveau (une pour le Novice, six pour le Grand Maître), cerclée de sa couleur. L'emblème suit l'adversaire en jeu, à la place de l'initiale. Les six niveaux tiennent dans l'écran du téléphone, et le bouton « Jouer contre … », toujours visible en bas, nomme l'adversaire choisi (`src/ui/adversaire.ts`).

  ![Avant / après : choisir son adversaire](docs/captures/adversaire-avant-apres.webp)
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

## Appli Android

L'APK se télécharge depuis le téléphone : <https://github.com/yankamkevin/kevawale/releases/latest/download/kevawale.apk> (l'ouvrir, puis autoriser l'installation).

- Plein écran, écran toujours allumé, icône et écran de démarrage tirés de l'illustration du titre (la main qui sème les graines).
- Bouton retour :
  - en partie, il ouvre la pause, puis la referme ;
  - sur le résultat d'une partie, il ramène au menu ;
  - ailleurs, il fait comme le bouton « Retour » de l'écran ;
  - au titre, il quitte l'appli.
- Quand l'appli passe derrière, le son se coupe et la partie en cours est enregistrée.
- Tout est embarqué, polices comprises, sans service worker : l'appli marche hors ligne.

La CI (`.github/workflows/android.yml`) construit l'APK, le fait jouer au doigt sur un émulateur Android (`e2e/android.mjs` : partie contre l'IA en touchant les cases, bouton retour, arrière-plan, paysage) puis le publie dans les Releases à chaque fusion. Signature : secrets `ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD`, créés par `bash mobile/creer-cle.sh`.

## Appli iOS

Le même jeu existe en appli iPhone et iPad (Capacitor), construite et lancée sur un simulateur iPhone à chaque PR (`.github/workflows/ios.yml`, `e2e/ios.mjs`).

- **Usages d'iOS** : plein écran sans barre d'état, indicateur d'accueil discret (un premier glisser du bas ne quitte pas la partie par mégarde), interface hors de l'encoche et de la barre d'accueil (`env(safe-area-inset-*)`), pas de rebond de la page. Le **glisser depuis le bord gauche** fait ce que fait le bouton retour d'Android ; l'appli ne se ferme jamais d'elle-même (règle de l'App Store). En arrière-plan, la partie se met en pause.
- **Icône et démarrage** : `npm run mobile:icones-ios` (même source que l'icône Android).
- **Version** : `npm run mobile:ios` reprend la version de `package.json` (et le numéro de build, comme le versionCode d'Android).

```bash
npm run mobile:ios      # jeu construit -> ios/ (Mac avec Xcode pour la suite)
open ios/App/App.xcodeproj
```

**Ce qu'il reste à faire de ton côté (Kevin)** : sans compte Apple Developer (99 $ par an), l'appli n'est pas signée ; elle tourne sur le simulateur mais ne s'installe ni sur un vrai iPhone, ni sur TestFlight, ni sur l'App Store. Avec le compte, il faudra créer l'identifiant `dev.kevin.kevawale` dans App Store Connect et ajouter aux secrets du dépôt le certificat de distribution et une clé d'API App Store Connect ; la CI pourra alors publier sur TestFlight.

## Version native (Kotlin Multiplatform)

Le dossier [`natif/`](natif/README.md) contient KevAwalé en Kotlin + Compose Multiplatform (Android et iOS),
conforme au jeu web, avec son propre APK : `kevawale-natif.apk` (page Releases, étiquette `natif-v…`).

## Illustrations

Les illustrations peintes (titre, huit Maîtres, texture d'ébène) sont produites à partir des prompts de `art/prompts`, puis optimisées par `npm run assets <dossier>`. Le jeu reste complet sans elles (replis élégants).
