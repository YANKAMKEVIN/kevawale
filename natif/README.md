# KevAwalé natif

KevAwalé en **Kotlin Multiplatform + Compose Multiplatform** : une seule base de code Kotlin pour Android et iOS,
rendue nativement (Skia, 120 Hz), avec les vibrations, les sons et les gestes du système. C'est le **jeu pilote**
qui fixe le modèle pour porter les autres jeux web.

L'appli Capacitor (`android/`, `ios/`) reste en place tant que la version native n'a pas fait ses preuves ;
les deux s'installent côte à côte (`dev.kevin.kevawale` et `dev.kevin.kevawale.natif`).

## Essayer

- **Android** : à chaque fusion dans `main`, la CI publie
  [kevawale-natif.apk](https://github.com/yankamkevin/kevawale/releases/download/natif-v1.2.0/kevawale-natif.apk)
  (signé avec la clé de Kevin, R8, release).
- **iOS** : sans compte Apple Developer, l'appli est compilée et lancée sur simulateur en CI uniquement.
- **Bureau** (développement) : `./gradlew :composeApp:run` ouvre le jeu dans une fenêtre.

## Modules

| Module | Rôle | Plateformes |
|---|---|---|
| `kit:core` | Socle réutilisable, Kotlin pur : hasard reproductible (Mulberry32 identique au JS), sauvegarde versionnée (somme FNV-1a, copie de secours, migrations), pile d'écrans | JVM, iOS |
| `kit:ui` | Socle réutilisable, Compose : vibrations (composition haptique Android, Taptic Engine), sons (SoundPool, AVAudioPlayer), stockage, retour Android, glisser du bord iOS, écran allumé, plein écran | Android, iOS, bureau |
| `core` | Le jeu : domaine (règles, IA, campagne, cas d'usage) et données (sauvegarde) | JVM, iOS |
| `composeApp` | Présentation (ViewModels, état d'écran) et interface Compose partagée | Android, iOS, bureau |
| `androidApp` | Coquille Android : écran de démarrage, bord à bord, signature | Android |
| `iosApp` | Coquille SwiftUI générée par XcodeGen (`project.yml`) | iOS |

Architecture propre (domain / data / presentation / ui / di), MVVM, Koin, un composable par fichier,
écrans en trio `Screen` / `Content` / `Preview`, textes dans `composeResources/values/strings.xml`,
espacements en jetons (`ui/theme/Spacing.kt`).

## Identité : le pagne ndop sur le tableau peint

Même direction que le jeu web (`src/ui/ndop.css`, `src/ui/titre.ts`). Le tableau peint reste le décor de
l'accueil, entier et sans voile ; le titre « Kev / awalé » y est brodé en Caprasimo écru sur deux pièces
d'indigo, ombre dure couleur terre. En bas, un pan de pagne ndop (motif en réserve dessiné en Canvas,
`ui/components/NdopCloth.kt`) bordé de sa lisière porte les bandes cousues (`ui/components/Strip.kt`) : la
bande claire « Semer » ou « Reprendre » nomme l'étape de la Route, aux trois quarts de la hauteur. Ce que
disent les bandes vient de la sauvegarde par une fonction pure testée (`core`, `TitleCloth`). Boutons,
cartes, fenêtres, bandeaux et réglages sont taillés dans le même tissu.

Polices embarquées : Caprasimo (SIL OFL 1.1, licence dans `composeResources/files/licences/`) et Nunito.

## Le jeu web comme spécification

Le jeu web reste la référence. `npm run natif:fixtures` écrit dans `spec/` ce que fait le code TypeScript
(plus de 1 500 coups avec leurs captures, les choix de l'IA avec le nombre de nœuds visités, l'enveloppe de
sauvegarde octet pour octet, la campagne). Les tests de conformité Kotlin (`core/src/jvmTest`) exigent le
même résultat. La CI web vérifie que `spec/` est à jour.

`npm run natif:sons` rend le synthé WebAudio du jeu en fichiers WAV (mêmes sons, même musique).

## Ce qui fait revenir

- **Première partie guidée** : au premier lancement, on joue tout de suite contre l'adversaire le plus
  facile ; une règle à la fois, une seule case éclairée (`domain/coach`).
- **Coup du jour** : une position tirée d'une graine publique (le jour), la même pour tout le monde et
  recalculable par n'importe qui ; trouver la meilleure capture prolonge la série (`domain/engagement`).
- **Série, paliers, rangs** : le prochain palier et la prochaine récompense sont toujours annoncés à l'avance.
  Ce suivi vit dans sa propre sauvegarde versionnée (`kevawale.suivi`) : la progression reste identique
  à celle du jeu web.
- **Fins de partie racontées** : dix titres de victoire, l'exploit nommé, la défaite expliquée (`domain/result`).

Arguments des parcours automatisés : `rapide`, `capia N`, `sansintro` (arrive sur l'accueil).

## Qualité

- `./gradlew ktlintCheck detekt` : style et analyse statique.
- `./gradlew :core:jvmTest :kit:core:jvmTest koverVerify` : domaine, conformité, couverture ≥ 90 %.
- `./gradlew :composeApp:desktopTest` : ViewModels et parcours d'interface complet (bureau).
- **Grille de qualité** (vérifiée par ces mêmes tests, `QualityGridTest` et `AppJourneyTest`) : contraste de
  tous les textes ≥ 4,5, couleurs porteuses de sens encore distinctes pour les trois daltonismes, cibles
  tactiles ≥ 44 dp (cases du plateau comprises), gros bouton de l'accueil entre 72 et 79 % de la hauteur et
  ≥ 240 × 52 dp, aucun écran avant la première partie, premier geste en moins de 10 s, aucun toucher sans réponse.
- CI (`.github/workflows/natif.yml`) : tout ce qui précède, APK release lancé sur émulateur, parcours
  instrumenté (Route des Maîtres jouée au doigt, pause par le retour système, captures), tests Kotlin/Native
  et lancement sur simulateur iPhone.

## Écarts assumés au modèle KMP habituel

- **Navigation en Kotlin pur** (`AppNavigator` sur `kit:core` `BackStack`) plutôt qu'androidx.navigation :
  pile testable sans interface, transitions maîtrisées, un magasin de ViewModels par écran.
- **Accents en `Long` ARGB** dans le domaine : le domaine ne dépend pas de Compose.
- **États d'écran avec quelques types du domaine** (`GameState`, `MoveResult`, `StarGoal`) : le plateau
  anime exactement le résultat calculé par les règles ; recopier ces structures n'apporterait rien.

## Porter un autre jeu avec ce modèle

1. Copier `kit/` tel quel (il sera extrait en bibliothèque quand le deuxième jeu l'utilisera).
2. Écrire `outils/fixtures.ts` pour le jeu web, puis le domaine Kotlin jusqu'à ce que la conformité passe.
3. Rendre les sons (`outils/sons.ts`), reprendre le thème (`ui/theme`) et les composants (`ui/components`).
4. Écrire présentation, écrans, parcours d'interface ; reprendre `androidApp`, `iosApp`, `ci/` et le workflow.
