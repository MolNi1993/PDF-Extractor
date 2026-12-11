<p align="center">
  <img src="docs/icon.png" width="112" alt="PDF Extractor app icon">
</p>

<h1 align="center">PDF Extractor</h1>

<p align="center">
  <b>Extract selected pages from a PDF into a new PDF – offline on Android.</b><br>
  Page grid · Export and delete · 11 languages · No internet
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B-3DDC84">
  <a href="../../releases/latest"><img alt="Version 2.0" src="https://img.shields.io/badge/Version-2.0-success"></a>
  <img alt="No internet permission" src="https://img.shields.io/badge/Internet-not%20required-lightgrey">
</p>

<p align="center">
  <b>English</b> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

PDF Extractor shows every page of a PDF as a thumbnail. Tap the pages you need and save them as a new PDF – or move them out of the original in one step. Everything happens on the device; the app has no internet permission.

**Download:** the APK is on the [Releases page](../../releases/latest). Requires Android 10 or later.

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/en/1-pages.png" width="250" alt="Page overview with selection"><br><sub>Page overview with selection</sub></td>
    <td align="center"><img src="docs/screenshots/en/2-progress.png" width="250" alt="Export with progress and time left"><br><sub>Export with progress and time left</sub></td>
    <td align="center"><img src="docs/screenshots/en/3-settings.png" width="250" alt="Settings: 11 languages"><br><sub>Settings: 11 languages</sub></td>
  </tr>
</table>

## Features

- **Page overview** as a thumbnail grid with page numbers. Tap selects a page, a long press selects the whole range up to the last tapped page. All / None / Invert, 2–4 columns.
- **Export** creates a new PDF with only the selected pages, in their original order.
- **Export and delete** also removes these pages from the original. Both files are checked for the correct page count, and the original is only replaced after a successful export.
- **Output folder** of your choice – by default the folder of the input PDF. Existing files are never overwritten.
- **Progress bar** with percentage, elapsed time and estimated time left, also in the notification with a Cancel button.
- **Works in the background** as a foreground service; if Android 15+ reaches its time limit, the app stops cleanly and tells you.
- **11 languages**: English, German, Chinese (Mandarin), Hindi, Spanish, French, Arabic (right-to-left), Bengali, Portuguese, Russian, Urdu – chosen on first start, changeable in the settings.
- **Debug log** as a .txt file per session (view, share, save). Active for 24 hours after installation, then for the first minute after each start; can be switched on immediately, set in minutes or kept on permanently.
- **Reset** and **Quit** buttons; open PDFs directly from other apps with “Open with”.

## How to use

1. Tap **Open PDF** and choose a file.
2. Tap the pages you want (long press = range).
3. Tap **Export** – or **Export and delete** to remove the pages from the original as well.

## Permissions

- **All files access** (Android 11+): to save into the folder of the input PDF and to replace the original. Alternatively choose an output folder.
- **Notifications, foreground service, wake lock**: for background processing.
- **No internet permission.**

## Build from source

JDK 17+, Android SDK 35 (build tools 35.0.0):

```
./gradlew assembleGithubRelease
./gradlew testGithubReleaseUnitTest
```

Without a `github-signing.properties` file the release APK is unsigned – sign it with your own key.

## License

Apache License 2.0 – see [LICENSE](LICENSE). PDF processing uses [PdfBox-Android](https://github.com/TomRoush/PdfBox-Android) (Apache License 2.0).
