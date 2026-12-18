<div align="center">

<img src="docs/papernote-icon.png" alt="PaperNote Logo" width="112" height="112" />

# PaperNote

**A warm, minimalist, offline-first Android notes app combining Apple Notes elegance with Google Keep speed — powered by Appwrite Cloud Sync.**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Appwrite](https://img.shields.io/badge/Sync-Appwrite%20Cloud-FD366E?style=for-the-badge&logo=appwrite&logoColor=white)](https://appwrite.io)
[![Android API](https://img.shields.io/badge/Android-9.0%2B%20(API%2028%E2%80%9335)-3DDC84?style=for-the-badge&logo=android&logoColor=black)](https://developer.android.com)
[![License: MIT](https://img.shields.io/badge/License-MIT-F59E0B?style=for-the-badge)](LICENSE)

[**Download Latest Release (`PaperNote.apk`)**](https://github.com/hexcrest/PaperNote/releases/latest) · [**Appwrite Backend Setup**](APPWRITE_SETUP.md) · [**Architecture**](#-architecture--tech-stack)

</div>

---

## ✨ Why PaperNote?

PaperNote is built for people who want **Apple Notes' calm paper typography and folder hierarchy** together with **Google Keep's instant checklists, color tags, and masonry cards** — without any Google account, Firebase, or vendor lock-in.

- **100% Zero-Google:** Zero Firebase, zero Google Play Services Auth, zero Google Drive dependencies.
- **Offline-First & Instant:** All notes, folders, checklists, and media save locally in **Room** first and sync in the background via **WorkManager** + **Appwrite**.
- **Delete & Reinstall Persistence:** Log back in on any Android device and all your notes, folders, checklists, photos, voice memos, and drawings automatically restore from Appwrite.

---

## 🚀 Key Features

| Category | Highlights |
|---|---|
| **Design & Themes** | Warm paper light mode (`#FAF9F6`), deep OLED dark mode (`#000000`), rounded translucent search bar, spring animations, and subtle haptic feedback |
| **Organization** | Custom & smart folders (*All Notes*, *Pinned*, *Personal*, *Work*, *Recently Deleted*) with live counts, 2-column masonry grid / 1-column list toggle, `#labels`, 7 color tags, and **bulk multi-select actions** (pin, recolor, move folder, trash/restore/delete) |
| **Rich Note Editor** | Live-styled rich text (`H1`, `H2`, Bold, Italic, Underline, Strikethrough, Bullet & Numbered lists) |
| **Smart Checklists** | Interactive swipe-to-dismiss checklist items with checked items sliding smoothly to the bottom |
| **Media & Sketches** | Camera capture, gallery image picker, AAC voice memo recorder/player, and a built-in freehand drawing canvas with multi-color ink & brush sizes |
| **Privacy & Security** | Lock individual sensitive notes behind **Android BiometricPrompt** (fingerprint/face) or a salted SHA-256 **App PIN** |
| **Utilities** | Instant full-text & filter search, 30-day Trash recovery, `AlarmManager` reminder notifications, **in-app GitHub Release auto-updater** (checks, downloads with live progress & installs `PaperNote.apk`), and local **`.json` & Markdown `.zip`** backup export/import |

---

## 🏗️ Architecture & Tech Stack

PaperNote follows **MVVM + Clean Architecture** with unidirectional `StateFlow` UI state:

- **UI:** Kotlin `2.0.21`, Jetpack Compose (`BOM 2024.12.01`), Material 3, Navigation Compose, Coil
- **DI:** Dagger Hilt + `HiltWorker`
- **Local Persistence:** Room (`2.6.1`) + Jetpack DataStore Preferences (`1.1.1`)
- **Cloud Sync:** Official **Appwrite Android SDK (`14.1.0`)** — Account, Databases (per-user document-level security), and Storage
- **Background & System:** WorkManager (`2.10.0`), `AlarmManager`, `BiometricPrompt`, `MediaRecorder` / `MediaPlayer`
- **Universal APK Compatibility:** `minSdk = 28` (Android 9.0 Pie) through `targetSdk = 35` (Android 15), supporting `arm64-v8a`, `armeabi-v7a`, `x86`, and `x86_64`

```text
app/src/main/java/com/papernote/app/
├── backup/          # JSON & Markdown ZIP export/import via SAF
├── data/
│   ├── local/       # Room entities, DAOs, database, DataStore PreferencesManager
│   ├── remote/      # AppwriteClientManager, Auth & Sync repositories
│   └── repository/  # Offline-first NoteRepository (single source of truth)
├── di/              # Hilt DatabaseModule
├── domain/model/    # Note, Folder, ChecklistItem, AttachmentRef, RichSpan
├── media/           # Camera FileProvider, Gallery import, VoiceMemoController
├── reminder/        # AlarmManager scheduler, ReminderReceiver & BootReceiver
├── security/        # BiometricPrompt & SHA-256 salted PIN helper
├── ui/
│   ├── components/  # NoteCard, DrawingCanvasDialog, PinLockDialog, RichText transform
│   ├── screens/     # HomeScreen, NoteEditorScreen, AuthScreen, SettingsScreen
│   ├── theme/       # Warm paper & OLED dark Material 3 theme
│   └── viewmodel/   # MainViewModel, NoteEditorViewModel
├── update/          # GitHub Releases API checker & APK auto-installer
└── worker/          # NoteSyncWorker for background Appwrite sync
```

---

## 📦 Download & Install (`PaperNote.apk`)

Pre-built universal APKs are published on the [**GitHub Releases**](https://github.com/hexcrest/PaperNote/releases) page:

1. Download **`PaperNote.apk`** from the [latest release](https://github.com/hexcrest/PaperNote/releases/latest).
2. Open the APK on your Android 9.0+ device (allow **"Install unknown apps"** if prompted).
3. Launch **PaperNote** — start taking notes offline immediately, or sign up / sign in to sync across devices via Appwrite.

---

## 🛠️ Building from Source

### 1. Prerequisites
- **JDK 17** (Temurin / OpenJDK 17)
- **Android SDK** (`compileSdk 35`, `build-tools 35.0.0`)
- An **Appwrite** project (see [APPWRITE_SETUP.md](APPWRITE_SETUP.md) for exact database, collection, attribute, index, and storage bucket setup)

### 2. Configure `local.properties`
Copy `local.properties.example` to `local.properties` and fill in your paths and Appwrite IDs:

```bash
cp local.properties.example local.properties
```

### 3. Build Universal APK
```bash
# Debug APK -> app/build/outputs/apk/debug/PaperNote-debug.apk
./gradlew assembleDebug

# Signed Release APK -> app/build/outputs/apk/release/PaperNote.apk
./gradlew assembleRelease
```

---

## 📄 License

Distributed under the **MIT License**. See [LICENSE](LICENSE) for details.
