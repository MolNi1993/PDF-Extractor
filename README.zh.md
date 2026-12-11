<p align="center">
  <img src="docs/icon.png" width="112" alt="PDF Extractor 应用图标">
</p>

<h1 align="center">PDF Extractor</h1>

<p align="center">
  <b>将 PDF 中选定的页面提取为新的 PDF——在 Android 上离线完成。</b><br>
  页面缩略图 · 导出并删除 · 11 种语言 · 无需联网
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
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.ru.md">Русский</a> ·
  <b>中文</b> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

PDF Extractor 以缩略图显示 PDF 的每一页。轻点所需页面，将其保存为新的 PDF，或一步将其从原文件中移出。所有操作都在设备上完成；应用没有联网权限。

**下载：** APK 位于[发布页面](../../releases/latest)。需要 Android 10 或更高版本。

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/zh/1-pages.png" width="250" alt="带选择的页面总览"><br><sub>带选择的页面总览</sub></td>
    <td align="center"><img src="docs/screenshots/zh/2-progress.png" width="250" alt="导出进度与剩余时间"><br><sub>导出进度与剩余时间</sub></td>
    <td align="center"><img src="docs/screenshots/zh/3-settings.png" width="250" alt="设置：11 种语言"><br><sub>设置：11 种语言</sub></td>
  </tr>
</table>

## 功能

- **页面总览**：带页码的缩略图网格。轻点选择单页，长按选择到上次轻点页面的整个范围。全部 / 无 / 反选，2–4 列。
- **导出**：创建只包含所选页面的新 PDF，页面保持原有顺序。
- **导出并删除**：同时从原文件中删除这些页面。两个文件都会校验页数，只有导出成功后才会替换原文件。
- **输出文件夹**可自由选择，默认为输入 PDF 所在的文件夹。绝不覆盖已有文件。
- **进度条**显示百分比、已用时间和预计剩余时间，通知中也会显示，并带有取消按钮。
- **后台运行**：作为前台服务运行；如果 Android 15+ 达到时间限制，应用会正常停止并提示。
- **11 种语言**：英语、德语、中文（普通话）、印地语、西班牙语、法语、阿拉伯语（从右到左）、孟加拉语、葡萄牙语、俄语、乌尔都语——首次启动时选择，可在设置中更改。
- **调试日志**：每次使用生成一个 .txt 文件（查看、分享、保存）。安装后 24 小时内启用，之后在每次启动后的第一分钟启用；可立即开启、按分钟设置或始终开启。
- **重置**和**退出**按钮；可通过“打开方式”从其他应用直接打开 PDF。

## 使用方法

1. 轻点 **打开 PDF** 并选择文件。
2. 轻点所需页面（长按 = 范围）。
3. 轻点 **导出**，或轻点 **导出并删除** 同时从原文件中移除这些页面。

## 权限

- **所有文件访问权限**（Android 11+）：用于保存到输入 PDF 所在文件夹并替换原文件。也可以选择输出文件夹。
- **通知、前台服务、唤醒锁**：用于后台处理。
- **没有联网权限。**

## 从源代码构建

JDK 17+，Android SDK 35（build tools 35.0.0）：

```
./gradlew assembleGithubRelease
./gradlew testGithubReleaseUnitTest
```

如果没有 `github-signing.properties` 文件，发布版 APK 将不签名——请使用自己的密钥签名。

## 许可证

Apache License 2.0——参见 [LICENSE](LICENSE)。PDF 处理使用 [PdfBox-Android](https://github.com/TomRoush/PdfBox-Android)（Apache License 2.0）。
