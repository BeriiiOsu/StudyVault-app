<div align="center">

# 📚🔒 StudyVault

**A modern, feature-rich Android productivity application designed to supercharge student learning.**

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Language-Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Database](https://img.shields.io/badge/Database-SQLite%20%2F%20Room-003B57?style=for-the-badge&logo=sqlite&logoColor=white)
![AI Powered](https://img.shields.io/badge/AI_Powered-Google_Gemini-8E75B2?style=for-the-badge&logo=google&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue.svg?style=for-the-badge)

<br/>

StudyVault combines powerful rich-text note-taking, AI-assisted study tools, gamification, and robust privacy features into a single, offline-first experience. Whether you need to extract text from a physical document, drill flashcards using spaced repetition, or hide sensitive personal journals behind a biometric lock, StudyVault has you covered.

</div>

---

## ✨ Key Features

### 📝 Smart Note-Taking
* **Rich Text Editor:** Format your thoughts with bold, italics, strikethrough, underline, and bulleted lists.
* **Organization:** Group notes into folders, change note colors for visual grouping, and pin important notes to the top.
* **Sorting Options:** Sort your library by Title, Date Created, or Last Modified.
* **Hidden Notes:** Move sensitive notes to a secure, hidden folder.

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
* **Achievements:** Unlock milestone achievements (e.g., *First Step, Organizer, Card Starter*) to stay motivated.

### ⚙️ App Customization & Data Control
* **Themes:** Full Light and Dark mode support.
* **Typography:** Change the global app font style (Sans-serif, Serif, Monospace).
* **Data Portability:** Export and Import your entire database locally via JSON backup files.

---

## 📸 Screenshots

> **Note:** Replace the `src` paths with the actual image links once uploaded to your repository.

| Notes & AI | Flashcards | Quiz Setup |
|:---:|:---:|:---:|
| <img src="assets/screenshots/notes.png" width="250"/> | <img src="assets/screenshots/flashcards.png" width="250"/> | <img src="assets/screenshots/quiz_setup.png" width="250"/> |
| **Pomodoro Timer** | **Gamified Profile** | **Settings & Privacy** |
| <img src="assets/screenshots/timer.png" width="250"/> | <img src="assets/screenshots/profile.png" width="250"/> | <img src="assets/screenshots/settings.png" width="250"/> |

---

## 🛠️ Technical Stack

* **Language:** Java, Android SDK
* **Architecture:** MVC
* **Database:** SQLite
* **AI Integration:** Google Gemini API (`generativelanguage.googleapis.com/v1beta`)
* **UI Components:** Material Design 3, `NestedScrolling`, `PreferenceFragmentCompat`

---

## 🚀 Getting Started

### Prerequisites
* Android Studio (Latest Version)
* Android device or emulator running API Level 24+
* *(Optional)* A free Google Gemini API Key for AI features.

### Installation

1. Clone the repository:
   ```bash
   git clone [https://github.com/yourusername/StudyVault.git](https://github.com/BeriiiOsu/StudyVault.git)
   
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
