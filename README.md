<div align="center">

# 📚🔒 StudyVault

**A modern, feature-rich Android productivity application designed to supercharge student learning.**

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Language-Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Database](https://img.shields.io/badge/Database-SQLite%20%2F%20Room-003B57?style=for-the-badge&logo=sqlite&logoColor=white)
![AI Powered](https://img.shields.io/badge/AI_Powered-Google_Gemini-8E75B2?style=for-the-badge&logo=google&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue.svg?style=for-the-badge)

<br/>

StudyVault combines powerful rich-text note-taking, multimedia attachments, AI-assisted study tools, gamification, and robust privacy features into a single, offline-first experience. Capture ideas with images, camera photos, freehand drawings, voice recordings, and interactive checklists — then organize them with multi-select bulk actions, a permanent **Archive**, and a 30-day auto-purging **Trash**. Need to extract text from a physical document, drill flashcards using spaced repetition, or hide sensitive personal journals behind a biometric lock? StudyVault has you covered.

> **v2.0 is here!** Biggest update since launch — see [RELEASE_NOTES.md](RELEASE_NOTES.md) for the full rundown.

</div>

---

## ✨ Key Features

### 📝 Smart Note-Taking
* **Rich Text Editor:** Format your thoughts with bold, italics, strikethrough, underline, and bulleted lists.
* **Interactive Checklists:** Insert real tap-to-toggle checkboxes directly in the body. Check/uncheck state persists across save, reopen, export, and import.
* **Multimedia Attachments:** Attach **images** (gallery), **photos** (camera), **freehand drawings**, and **voice recordings** (M4A/AAC) to any note. Tap image/drawing thumbnails for a fullscreen preview; audio plays inline.
* **Freehand Drawing Canvas:** Sketch diagrams or annotations with a built-in drawing tool — 5 colors, 3 stroke sizes, undo/redo, and clear.
* **Organization:** Group notes into folders, change note colors for visual grouping, and pin important notes to the top.
* **Sorting Options:** Sort your library by Title, Date Created, or Last Modified.
* **Multi-Select with Bulk Actions:** Long-press any note to enter selection mode, then **pin/unpin**, **change color**, **hide/unhide**, **archive**, **move to trash**, or **move to folder** — all in one shot, all wrapped in a single DB transaction.
* **Two-Tier Cleanup:**
    * **Hidden Notes** — Move sensitive notes to a biometric-locked private folder.
    * **Archive** — Permanent manual storage for notes you want out of the main list but not deleted.
    * **Trash** — Deleted notes land here for 30 days, then auto-purge via a background worker. Restore anytime before then.

### 🧠 AI-Powered Learning (Google Gemini Integration)
* **Document Scanning:** Extract text directly from Camera scans or uploaded DOCX/PDF files.
* **AI Processing Options:** * Extract exact transcriptions.
    * Highlight and summarize key points.
    * Auto-generate flashcard decks directly from your notes or documents.
* **Customization:** Choose your preferred AI Model and input your own custom Gemini API Key for unrestricted, fast generation.

### 🗂️ Advanced Flashcards & Quizzes
* **Study Mode:** Swipe-based learning interface that tracks "Known" vs. "Learning" cards.
* **Quiz Setup:** Highly customizable quizzes. Choose your prompt type (Term or Definition) and question format (Written, Multiple Choice, True/False).
* **Audio Support:** Built-in Text-to-Speech (TTS) with Auto-TTS toggle for hands-free review.
* **Session Control:** Shuffle decks, randomize questions, and enable instant feedback.

### ⏱️ Time & Task Management
* **Pomodoro Timer:** Built-in focus timer with customizable work/break intervals and selectable alarm sounds.
* **Exam Countdown:** Track upcoming exams by adding the subject name, date, and time.

### 🔒 Ultimate Privacy & Security
* **App Lock:** Secure the entire application with a custom PIN or Biometric authentication (Fingerprint/Face Unlock).
* **Disguise Mode:** Hide the app in plain sight. When enabled, the app icon and launch screen masquerade as a functional calculator.

### 🎮 Gamification & Motivation
* **Profile System:** Customize your display name.
* **Leveling & XP:** Earn XP by creating notes, finishing Pomodoro sessions, and completing quizzes.
* **Streaks:** Build a daily study habit and track your active streak.
* **Achievements:** Unlock milestone achievements (e.g., *First Step, Organizer, Card Starter, Archivist, Multi-tasker, Show & Tell, Checklist Champion*) to stay motivated.

### ⚙️ App Customization & Data Control
* **Themes:** Full Light and Dark mode support.
* **Typography:** Change the global app font style (Sans-serif, Serif, Monospace).
* **Data Portability (v2 ZIP Format):** Export and import your entire database — including all attachment binaries (images, audio, drawings) — via a portable `.zip` backup. Old v1 `.json` backups still import for backward compatibility. Exports over 50 MB prompt a size confirmation.
* **Safe Upgrades:** Non-destructive schema migration with post-migration validation — your existing notes, folders, decks, and achievements survive every update.

---

## 📸 Screenshots

| Notes & AI | Flashcards | Quiz Setup |
|:---:|:---:|:---:|
| <img src="assets/screenshots/notes.png" width="250"/> | <img src="assets/screenshots/flashcards.png" width="250"/> | <img src="assets/screenshots/quiz_setup.png" width="250"/> |
| **Pomodoro Timer** | **Gamified Profile** | **Settings & Privacy** |
| <img src="assets/screenshots/timer.png" width="250"/> | <img src="assets/screenshots/profile.png" width="250"/> | <img src="assets/screenshots/settings.png" width="250"/> |

---

## 🛠️ Technical Stack

* **Language:** Java, Android SDK
* **Architecture:** MVC
* **Database:** SQLite (with non-destructive `ALTER TABLE` migration dispatcher + post-migration schema validator)
* **Background Work:** `androidx.work` (`WorkManager`) for the 30-day trash auto-purge worker
* **Storage:** Internal app storage for all attachments (`filesDir/attachments/{images,audio,drawings,thumbs}`) — no external storage permission required
* **Camera / Media:** `FileProvider` for camera capture URIs, `ActivityResultContracts.PickVisualMedia` for gallery (permissionless Photo Picker on Android 13+), `MediaRecorder` for voice recording (M4A/AAC)
* **Rich Text:** Custom `DynamicDrawableSpan`-based `CheckboxSpan` with HTML round-trip via a custom `Html.TagHandler`
* **Drawing:** Custom `View` with `Path`/`Canvas`, software-rendered layer for reliability across GPUs
* **AI Integration:** Google Gemini API (`generativelanguage.googleapis.com/v1beta`)
* **UI Components:** Material Design 3, `NestedScrolling`, `PreferenceFragmentCompat`

---

## 🚀 Getting Started

### Prerequisites
* Android Studio (Latest Version)
* Android device or emulator running **API Level 24+** (Android 7.0 Nougat or higher)
* *(Optional)* A free Google Gemini API Key for AI features.
* *(Optional, for voice notes)* Device microphone — permission requested at runtime on first use.
* *(Optional, for camera photos)* Device camera — permission requested at runtime on first use.

### Installation

1. Clone the repository:
   ```bash
   git clone https://github.com/BeriiiOsu/StudyVault.git
   
2. Open the project in Android Studio.

3. Sync the project with Gradle files.

4. Build and run the app on your emulator or physical device.

## Setting up the AI Features
StudyVault comes with a default configuration, but for the best experience (no rate limits), users can add their own API key:

1. Open StudyVault and navigate to the Notes tab.

2. 3 Dots Menu and Open Settings.

3. Under AI Generation, tap Custom Gemini API Key.

4. Paste your API key generated from Google AI Studio. The app will automatically validate and save it.

## 📄 License
This project is licensed under the MIT License - see the LICENSE file for details.
