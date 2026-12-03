# BaseBuilder
oxide base builder apk

## C'est quoi ?

Application Android (APK) de planification de bases **3D pour Rust**, dans l'esprit de
rustbasedesign.com, pour la communauté **Oxide Survival Island** :

- placement 3D des pièces de construction sur une grille (fondations carrées/triangles,
  murs, demi-murs, murs bas, portes, fenêtres, ossatures, planchers, toits, escaliers L/U,
  colimaçon, rampes) et des déployables (armoire à outils, coffres, fourneau, tourelle,
  barricade), avec règles de pose proches du jeu ;
- **coût de construction**, **upkeep journalier** et **coût de raid** (roquettes, roquettes HV,
  C4, sacoches) calculés en direct, dont le **chemin le moins cher vers l'armoire à outils**
  (Dijkstra sur le graphe de contact des pièces, affiché en rouge) ;
- vue 3D (orbite 1 doigt, zoom/pan à 2 doigts) et **vue 2D de dessus** ;
- annuler / rétablir, niveaux d'étage, rotation, sélection/suppression de pièces ;
- sauvegarde locale des designs, **partage par code** (Base64) et import ;
- interface en **français**, **aucune dépendance externe** (rendu en OpenGL ES 3.0 natif,
  persistance en JSON via `org.json`).

## Compiler l'APK

1. Ouvrir ce projet dans **Android Studio** (JDK 17+ fourni avec).
2. Laisser Gradle se synchroniser (AGP 8.5.2, Kotlin 2.0.20, Gradle 8.7, `compileSdk 35`, `minSdk 24`).
   Si le fichier `gradle/wrapper/gradle-wrapper.jar` est absent, exécuter une fois `gradle wrapper`
   ou utiliser directement le Gradle d'Android Studio.
3. **Build > Build Bundle(s) / APK(s) > Build APK(s)** → l'APK se trouve dans
   `app/build/outputs/apk/debug/app-debug.apk` (ou passer en *release* puis
   **Generate Signed Bundle / APK** pour une version signée installable partout).

## Structure du code

- `model/` : pièces, tiers, table des coûts/PV/explosifs (`PieceData.kt`, valeurs indicatives
  à ajuster), monde + règles de pose (`World.kt`), calculs build/upkeep/raid + chemin de raid
  (`Costs.kt`) ;
- `render/` : matrices/caméra, géométrie des pièces, maillages, renderer OpenGL ES 3.0 ;
- `ui/` : vue tactile (`PlannerView`), état de l'éditeur (`Controller`), `MainActivity`.

## Utilisation

- Choisir une pièce dans la palette du bas, un tier (Tige/Bois/Pierre/Métal/Armé) et le mode
  **Placer** : le fantôme vert/rouge indique si la pose est valide, un tap construit.
- Boutons **Étage +/−** pour changer de niveau, **Pivoter** pour tourner escaliers/triangles.
- **Vue 2D** pour le plan de dessus, **Sélection** pour inspecter une pièce, **Supprimer** pour l'enlever.
- Panneau en haut à droite : coût, upkeep/jour, raid total et chemin vers l'armoire à outils
  selon l'explosif choisi. **Enregistrer/Ouvrir** pour les designs locaux, **Partager/Importer**
  pour échanger un code de base.
