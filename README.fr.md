<p align="center">
  <img src="docs/icon.png" width="112" alt="Icône de l’app PDF Extractor">
</p>

<h1 align="center">PDF Extractor</h1>

<p align="center">
  <b>Extraire des pages choisies d’un PDF dans un nouveau PDF – hors ligne sur Android.</b><br>
  Aperçu des pages · Exporter et supprimer · 11 langues · Sans Internet
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B-3DDC84">
  <a href="../../releases/latest"><img alt="Version 2.0" src="https://img.shields.io/badge/Version-2.0-success"></a>
  <img alt="No internet permission" src="https://img.shields.io/badge/Internet-not%20required-lightgrey">
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <b>Français</b> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

PDF Extractor affiche chaque page d’un PDF sous forme de miniature. Touchez les pages voulues et enregistrez-les dans un nouveau PDF – ou retirez-les de l’original en une seule étape. Tout se passe sur l’appareil ; l’app n’a pas d’autorisation Internet.

**Téléchargement :** l’APK se trouve sur la [page des versions](../../releases/latest). Android 10 ou plus récent requis.

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/fr/1-pages.png" width="250" alt="Aperçu des pages avec sélection"><br><sub>Aperçu des pages avec sélection</sub></td>
    <td align="center"><img src="docs/screenshots/fr/2-progress.png" width="250" alt="Export avec progression et temps restant"><br><sub>Export avec progression et temps restant</sub></td>
    <td align="center"><img src="docs/screenshots/fr/3-settings.png" width="250" alt="Paramètres : 11 langues"><br><sub>Paramètres : 11 langues</sub></td>
  </tr>
</table>

## Fonctionnalités

- **Aperçu des pages** en grille de miniatures avec numéros. Un toucher sélectionne une page, un appui long toute la plage jusqu’à la dernière page touchée. Toutes / Aucune / Inverser, 2 à 4 colonnes.
- **Exporter** crée un nouveau PDF contenant uniquement les pages choisies, dans leur ordre d’origine.
- **Exporter et supprimer** retire en plus ces pages de l’original. Le nombre de pages des deux fichiers est vérifié, et l’original n’est remplacé qu’après un export réussi.
- **Dossier de sortie** au choix – par défaut le dossier du PDF d’entrée. Les fichiers existants ne sont jamais écrasés.
- **Barre de progression** avec pourcentage, temps écoulé et temps restant estimé, aussi dans la notification avec un bouton Annuler.
- **Fonctionne en arrière-plan** comme service de premier plan ; si Android 15+ atteint sa limite de temps, l’app s’arrête proprement et vous prévient.
- **11 langues** : anglais, allemand, chinois (mandarin), hindi, espagnol, français, arabe (de droite à gauche), bengali, portugais, russe, ourdou – choisie au premier démarrage, modifiable dans les paramètres.
- **Journal de débogage** en fichier .txt par session (afficher, partager, enregistrer). Actif 24 heures après l’installation, puis pendant la première minute après chaque démarrage ; activable immédiatement, réglable en minutes ou permanent.
- Boutons **Réinitialiser** et **Quitter** ; ouverture directe des PDF depuis d’autres apps (« Ouvrir avec »).

## Utilisation

1. Touchez **Ouvrir un PDF** et choisissez un fichier.
2. Touchez les pages voulues (appui long = plage).
3. Touchez **Exporter** – ou **Exporter et supprimer** pour retirer aussi les pages de l’original.

## Autorisations

- **Accès à tous les fichiers** (Android 11+) : pour enregistrer dans le dossier du PDF d’entrée et remplacer l’original. Sinon, choisissez un dossier de sortie.
- **Notifications, service de premier plan, wake lock** : pour le traitement en arrière-plan.
- **Aucune autorisation Internet.**

## Compiler depuis les sources

JDK 17+, Android SDK 35 (build tools 35.0.0) :

```
./gradlew assembleGithubRelease
./gradlew testGithubReleaseUnitTest
```

Sans fichier `github-signing.properties`, l’APK de release n’est pas signé – signez-le avec votre propre clé.

## Licence

Apache License 2.0 – voir [LICENSE](LICENSE). Le traitement des PDF utilise [PdfBox-Android](https://github.com/TomRoush/PdfBox-Android) (Apache License 2.0).
