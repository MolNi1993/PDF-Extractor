<p align="center">
  <img src="docs/icon.png" width="112" alt="App-Symbol von PDF Extractor">
</p>

<h1 align="center">PDF Extractor</h1>

<p align="center">
  <b>Ausgewählte Seiten aus einer PDF in eine neue PDF übernehmen – offline auf Android.</b><br>
  Seitenübersicht · Exportieren und löschen · 11 Sprachen · Ohne Internet
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B-3DDC84">
  <a href="../../releases/latest"><img alt="Version 2.0" src="https://img.shields.io/badge/Version-2.0-success"></a>
  <img alt="No internet permission" src="https://img.shields.io/badge/Internet-not%20required-lightgrey">
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <a href="README.fr.md">Français</a> ·
  <b>Deutsch</b> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

PDF Extractor zeigt jede Seite einer PDF als Vorschaubild. Tippe die gewünschten Seiten an und speichere sie als neue PDF – oder nimm sie in einem Schritt aus dem Original heraus. Alles geschieht auf dem Gerät; die App hat keine Internetberechtigung.

**Download:** Die APK liegt auf der [Releases-Seite](../../releases/latest). Benötigt Android 10 oder neuer.

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/de/1-pages.png" width="250" alt="Seitenübersicht mit Auswahl"><br><sub>Seitenübersicht mit Auswahl</sub></td>
    <td align="center"><img src="docs/screenshots/de/2-progress.png" width="250" alt="Export mit Fortschritt und Restzeit"><br><sub>Export mit Fortschritt und Restzeit</sub></td>
    <td align="center"><img src="docs/screenshots/de/3-settings.png" width="250" alt="Einstellungen: 11 Sprachen"><br><sub>Einstellungen: 11 Sprachen</sub></td>
  </tr>
</table>

## Funktionen

- **Seitenübersicht** als Raster mit Seitenzahlen. Tippen markiert eine Seite, langes Drücken den ganzen Bereich bis zur zuletzt angetippten Seite. Alle / Keine / Umkehren, 2–4 Spalten.
- **Exportieren** erzeugt eine neue PDF nur mit den markierten Seiten, in der Reihenfolge des Originals.
- **Exportieren und löschen** entfernt diese Seiten zusätzlich aus dem Original. Beide Dateien werden auf die richtige Seitenzahl geprüft; das Original wird erst nach erfolgreichem Export ersetzt.
- **Ausgabeordner** frei wählbar – ohne Angabe der Ordner der Eingabe-PDF. Bestehende Dateien werden nie überschrieben.
- **Fortschrittsleiste** mit Prozent, vergangener Zeit und geschätzter Restzeit, auch in der Benachrichtigung mit Abbrechen-Knopf.
- **Arbeitet im Hintergrund** als Vordergrunddienst; erreicht Android 15+ seine Zeitgrenze, endet die App sauber mit Hinweis.
- **11 Sprachen**: Englisch, Deutsch, Chinesisch (Mandarin), Hindi, Spanisch, Französisch, Arabisch (von rechts nach links), Bengali, Portugiesisch, Russisch, Urdu – Auswahl beim ersten Start, änderbar in den Einstellungen.
- **Debug-Protokoll** als .txt-Datei pro Nutzung (anzeigen, teilen, speichern). 24 Stunden nach der Installation aktiv, danach in der ersten Minute nach jedem Start; sofort einschaltbar, in Minuten einstellbar oder dauerhaft.
- Knöpfe **Zurücksetzen** und **Beenden**; PDFs lassen sich direkt aus anderen Apps öffnen („Öffnen mit“).

## Bedienung

1. **PDF öffnen** antippen und eine Datei wählen.
2. Die gewünschten Seiten antippen (lang drücken = Bereich).
3. **Exportieren** antippen – oder **Exportieren und löschen**, um die Seiten auch aus dem Original zu entfernen.

## Berechtigungen

- **Zugriff auf alle Dateien** (Android 11+): zum Speichern im Ordner der Eingabe-PDF und zum Ersetzen des Originals. Alternativ einen Ausgabeordner wählen.
- **Benachrichtigungen, Vordergrunddienst, WakeLock**: für die Hintergrundverarbeitung.
- **Keine Internetberechtigung.**

## Aus dem Quellcode bauen

JDK 17+, Android SDK 35 (Build-Tools 35.0.0):

```
./gradlew assembleGithubRelease
./gradlew testGithubReleaseUnitTest
```

Ohne Datei `github-signing.properties` ist die Release-APK unsigniert – mit eigenem Schlüssel signieren.

## Lizenz

Apache License 2.0 – siehe [LICENSE](LICENSE). Die PDF-Verarbeitung nutzt [PdfBox-Android](https://github.com/TomRoush/PdfBox-Android) (Apache License 2.0).
