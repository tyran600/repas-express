# Repas Express : notes pour Claude

Appli perso en français (tutoiement). Style voulu : sombre, moderne, épuré.

## Structure
- `source/app.html` : **toute l'appli** (HTML, CSS, JS). C'est le seul fichier à modifier pour une nouveauté.
- `index.html`, `version.json` : fabriqués par `publier.py`, ne pas les modifier à la main.
- `android/` : enveloppe WebView (`Main.java`, pont JS `RepasNative`). `windows/` : enveloppe Electron (pont `RepasPC`).
- `RepasExpress.apk` : APK installable. L'installateur Windows (108 Mo) dépasse la limite du dépôt : l'envoyer directement à l'utilisateur.

## Aliments et repas (version 8)
- `DEF` : toujours ajouter à la fin (l'ordre donne l'identifiant `dN`) et compléter `INFO` (nom court, goûts, rayon) sur la même position. `upgrade()` ajoute les nouveaux aux anciens utilisateurs.
- Légumes : catégorie `t` avec `veg:true`. `clash()` évite les mélanges sans goût commun, `dish()` fabrique le nom du plat.
- Gardes : `S.work` (jours), repas froid sauf `S.gheat`. Budget du mois : `S.mb`.
- Refusé par l'utilisateur : cuisson, conserves, tofu, rillettes, poivre.

## Goûts, report et prix (version 9)
- `S.votes` : clé du repas (`favKey`) à 1 ou -1, `f:<id>` à -1. `liking()` et `dislike()` les utilisent dans `score()`.
- « Pas mangé, reporter » (`X.later`) décale les repas non mangés ; `S.dn` garde les jours habituels, remis à « Semaine finie ».
- `f.ph` : historique des prix confirmés par l'utilisateur (jamais les estimations de `DEF`), comparés par unité dans `change()`.

## Visuel (version 10)
- Chaque repas est dessiné en SVG par `art(m)` à partir de ses ingrédients ; `food(f)` dessine un aliment seul (Courses, Stock). Formes et couleurs dans `ART` : à compléter pour tout nouvel aliment de `DEF`.
- Téléphone : repas du jour en grand (`.hero`), les autres jours en lignes, le tout sans défiler. PC : carte du jour en grand. Accents choisis : blanc et jaune.
- `android` et `pc` de `version.json` restent sous la version de l'enveloppe tant que la nouvelle n'est pas indispensable (sinon la mise à jour de la page est bloquée).

## Fonctions qui dépendent de l'enveloppe (version 7)
- Scan (`Scan.java`, `Code.java`, ZXing) : **uniquement pour les prix**, ne touche jamais au stock. Nom et prix suggérés par Open Food Facts / Open Prices.
- Synchro téléphone et PC : Wi-Fi local, chiffrée, clé donnée par le QR du PC (`Sync.java` et `windows/sync.js`, même format). La fusion est dans `merge()` de `source/app.html` : tout nouveau champ de `S` doit y être ajouté.
- Dépenses par mois : `S.spend`, alimenté par « Semaine finie » et les cases cochées dans Courses.
- L'APK a besoin de `core.jar` de ZXing (paquet `libzxing-core-java`), passé à `dx` avec les classes.

## Publier une mise à jour
1. Modifier `source/app.html`, tester dans Chromium (génération, stock, courses).
2. `python3 publier.py` (augmente `BUILD`), commit en français, push sur `main`.
3. Les applis cherchent à chaque ouverture, vérifient le SHA-256 puis proposent « Redémarrer ». Pas d'APK à refaire.

Une page qui ne démarre pas deux fois de suite est abandonnée et l'appli revient à la page d'origine.

## Refaire l'APK ou l'installateur
Seulement si `android/` ou `windows/` change. Augmenter `versionCode` et `ASSET_BUILD` (Android), `pc` et `assetBuild` (`windows/main.js`),
puis `android` / `pc` dans `version.json`. L'appli propose alors le téléchargement.
L'APK doit être signé avec la clé de l'utilisateur (`cle.jks`, dans son `RepasExpress-projet.zip`, la lui demander).

## Règles
- Dépôt public : **jamais** de clé, mot de passe ou donnée personnelle ici.
- Les données de l'utilisateur sont locales (`v:2`) : toute évolution du format doit passer par `upgrade()`.
- Projet séparé de ProTimeManager.
