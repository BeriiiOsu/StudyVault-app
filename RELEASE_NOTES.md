# 📚🔒 StudyVault v2.1 — Multi-Provider AI

> AI Generation is no longer Gemini-only. Pick from seven providers (Claude, Gemini, OpenAI, DeepSeek, xAI/Grok, Mistral, Groq) or wire up any OpenAI-compatible endpoint. API keys are now stored encrypted, verified before use, and the model dropdown reflects what *your* key can actually access.

## 🆕 What's New (v2.1)

### 🤖 Multi-provider AI Generation
Settings → AI Generation now has three rows: **AI Provider**, **AI Model**, and **API Key & Verification**.

| Provider | Default model | Notes |
|---|---|---|
| 🟣 Anthropic Claude | `claude-sonnet-4-6` | Opus / Sonnet / Haiku 4.5 |
| 🔵 Google Gemini | `gemini-2.5-flash` | Existing default — no action needed for current users |
| 🟢 OpenAI (GPT) | `gpt-5-mini` | GPT-5 family + GPT-4o |
| 🐋 DeepSeek | `deepseek-chat` | V3 chat + R1 reasoner |
| ⚫ xAI (Grok) | `grok-3` | Grok 4 / 3 / 3-mini / 2 |
| 🟠 Mistral AI | `mistral-medium-latest` | Large / Medium / Small / Codestral |
| ⚡ Groq | `llama-3.3-70b-versatile` | Free tier; very fast inference |
| 🛠️ Other (Custom Endpoint) | _your input_ | Any OpenAI-compatible API — base URL + model + key |

The **Other** option covers anything not in the first-class list (Cohere, Perplexity, Together, Ollama, LiteLLM, LocalAI, custom proxies, etc.) as long as it speaks the OpenAI `/chat/completions` shape.

### ✅ Verify before you use
- The dialog has a **Verify** button that fires a 1-token authenticated ping to the chosen provider/model and returns ✅ Verified, ❌ <error message>, or ⚠ Network error.
- AI features (camera scan, file scan, flashcard generation) are **disabled** until the active provider is verified at least once. The status persists across launches — no need to re-verify every time.
- Verification state and key are scoped per-provider: switching from Gemini to Claude doesn't wipe either's setup; both can be configured in parallel.

### 🔍 Dynamic model lists
After a successful Verify, the app calls the provider's `/models` endpoint and replaces the static dropdown with the live list — filtered to chat-capable models only (no embeddings, audio, image-gen, moderation, etc.). Means:
- New models the provider ships are picked up automatically without an app update.
- Models your key *can't* access (e.g. an Anthropic key without Opus, an OpenAI org without GPT-5) won't show up.
- If `/models` is unreachable or unsupported (some Custom endpoints), the static fallback list keeps the dropdown usable.

The fetched list is cached per provider, so the next time you open Settings the dropdown loads instantly with the live entries.

### 🛡️ Encrypted key storage
- API keys are now stored in **`EncryptedSharedPreferences`** (AES-256-GCM, AndroidX Security) in a separate `studyvault_secure.xml` file, **not** in plain `SharedPreferences`.
- `adb shell run-as com.beriii.studyvault cat shared_prefs/studyvault_secure.xml` shows ciphertext only — keys are never written in plaintext on disk and never echoed to logs.
- A safe fallback file kicks in only on the rare devices where the Android Keystore is broken (so the app still functions; you'd just be asked to re-verify).

### 🔐 Password-masked input + show/hide
The API key field is masked by default with a trailing eye icon to peek when you need to. Closes the old behavior where the key was rendered in plain text in the dialog.

---

## 🔄 Migration & Backward Compatibility

- **Existing Gemini users keep working without touching anything.** On first launch of v2.1, your previously-saved Gemini key is moved from plain prefs to the encrypted store, marked as already-verified, and your model selection is preserved. The plain-text copy is then **deleted** from `shared_prefs`.
- The migration runs once (gated by an `ai_migrated_v1` flag) and is idempotent.
- AI features remain available immediately — no re-verify prompt for existing users.

---

## 🧰 Under the Hood (v2.1)

- **New `com.beriii.studyvault.ai` package** with `AIProvider` interface + `ClaudeProvider`, `GeminiProvider`, `OpenAIProvider` (also serves DeepSeek/xAI/Mistral/Groq via constructor parameterization), `CustomProvider`, plus a small `AIProviders` registry. The rest of the app calls `AiService`, which is now a thin dispatcher reading the active provider out of `PrefManager`.
- **Provider abstraction** keeps each integration tiny:
  - Claude → `POST /v1/messages` (`x-api-key` + `anthropic-version: 2023-06-01`), Anthropic content blocks for text/image/PDF
  - Gemini → existing `:generateContent` flow preserved verbatim
  - OpenAI-compatible → `POST /chat/completions` (`Authorization: Bearer`), `image_url` content blocks for vision-capable models, automatic `max_completion_tokens` ↔ `max_tokens` fallback for older models
- **`HttpUtil`** keeps networking on stock `HttpURLConnection` — no new HTTP/JSON dependencies pulled in.
- **`PrefManager`** gained provider/model/key/verified accessors, model cache helpers, and the v1 legacy-key migration. The encrypted prefs handle is provided by a new `SecurePrefs` singleton.

### Dependencies added
- `androidx.security:security-crypto:1.1.0-alpha06` — for `EncryptedSharedPreferences` + `MasterKey`

### Files added
- `ai/AIProvider.java`, `ai/AIProviders.java`, `ai/ClaudeProvider.java`, `ai/GeminiProvider.java`, `ai/OpenAIProvider.java`, `ai/CustomProvider.java`, `ai/HttpUtil.java`
- `utils/SecurePrefs.java`
- `res/layout/dialog_ai_setup.xml`

---

## ⚠️ Known Limitations / Out of Scope (v2.1)

- No usage / cost tracking or billing UI.
- No rate-limit warnings or quota meters.
- Custom (Other) endpoints are assumed to speak OpenAI's `/chat/completions` shape — fully bespoke schemas aren't supported.
- Some non-chat providers (image generation, voice) are filtered out of the live model list — this is intentional, not a bug.

---

# 📚🔒 StudyVault v2.0.2 — Stability Patch

> Three crash/data fixes reported against v2.0.1.

## 🩹 Patch Notes (v2.0.2)

### 🐛 Bug fixes
- 💥 **Random crash on launch after long absence is fixed.** Cold-launching the release APK after the OS had killed the process would sometimes crash on the first try and work on the second. Root cause: `PrefManager` is a static singleton that was only initialized in `SplashActivity.onCreate`. When Android restored the top activity (MainActivity / NoteEditor / Authentication / etc.) directly after process death, `PrefManager.getInstance()` returned `null` → NPE on the first `getThemeMode()` / `getFontStyle()` call. Initialization now happens in a new `StudyVaultApp` `Application` subclass, so it runs before any restored activity regardless of which one the OS picks as the entry point.
- 👯 **MainActivity no longer launches twice.** Pressing back from the home screen previously sometimes returned to a duplicate MainActivity instead of exiting. Root cause: `SplashActivity` posted a 1.5 s delayed `Runnable` that started MainActivity and finished — but the runnable was never cancelled on activity destroy and didn't check `isFinishing()`/`isDestroyed()`. A configuration change or recents-relaunch during the splash delay caused both the original and the recreated SplashActivity's runnables to fire, stacking two MainActivity instances (which uses standard launchMode). The Handler/Runnable are now instance fields, cancelled in `onDestroy()`, and the runnable bails out if the activity is already finishing.
- 🖼️ **Removed media stays removed.** Inserting an image / drawing / voice clip into a note, deleting it with backspace, then reopening the note caused the deleted item to reappear. Root cause: backspacing the inline `ImageSpan` removed it from the body but left the underlying row in the `note_attachments` table. On reopen, a "legacy migration" path detected the orphaned attachment row and re-inserted it as an inline span. `NoteEditorActivity.saveNote()` now scans the body for `sv-attachment://{id}` references and deletes any DB row + file for this note that's no longer referenced (with a 3 s recency window so an in-flight insertion can't be torpedoed). Existing legacy data still migrates correctly because cleanup runs before reopen, leaving nothing for the migration path to re-attach.

---

# 📚🔒 StudyVault v2.0.1 — Patch

> Small follow-up patch addressing two issues reported against v2.0.

## 🩹 Patch Notes (v2.0.1)

### 🐛 Bug fixes
- 🎨 **Multi-select "Change Color" now actually changes the color.** Previously every selection fell back to *Default* regardless of which color you tapped. Root cause was a case-mismatch between the bulk picker's lowercase keys (`"red"`, `"blue"`, ...) and `NoteColorHelper`'s Title Case map (`"Red"`, `"Blue"`, ...). The picker now passes the displayed label straight through so it matches the map lookup that the single-note picker already used.

### ✨ Small improvements
- 🗂️ **New notes inherit the current folder filter.** When you're viewing a specific folder in the Notes tab and tap the FAB to add a new note — whether via **+ Note**, **Camera scan**, or **File scan** — the new note is automatically assigned to that folder. No more "why did my new note land in 'All'?" moments.
  - Implementation detail: `NotesFragment.getSelectedFolderId()` exposes the active chip id, MainActivity captures it at FAB-tap time (important for async AI scans where the user might switch tabs before the result lands), and `NoteEditorActivity` applies it via a new `EXTRA_PRESELECTED_FOLDER_ID` intent extra on the new-note path only.

---

# 📚🔒 StudyVault v2.0 — The Notes Overhaul

> **Biggest update since launch.** Multi-select, rich multimedia attachments, archive + trash, checklists, and a proper ZIP backup format — all while keeping your existing data safe through the first non-destructive migration.

---

## ✨ Highlights

- 🖼️ **Rich multimedia notes** — attach images, camera photos, freehand drawings, and voice recordings to any note
- ✅ **Interactive checklists** — tap to check/uncheck boxes right in the body, persist through export/import
- 🗂️ **Two-tier cleanup** — permanent **Archive** (manual) + 30-day auto-purging **Trash** (replaces the old single "Hidden" bucket)
- 👆 **Multi-select with bulk actions** — long-press to select many notes at once, then pin / color / hide / archive / trash / move to folder in one shot
- 💾 **New v2 ZIP backup format** — exports now include all your attachments (not just text). Old `.json` backups still import fine.
- 🛡️ **Non-destructive DB migration** — your existing notes, folders, decks, and achievements survive the upgrade

---

## 🆕 What's New

### 🖼️ Multimedia Attachments
Attach rich content directly to any note via the new buttons in the editor's formatting toolbar:

| Type       | How to add                  | Tap the thumbnail to…                          |
|------------|------------------------------|-----------------------------------------------|
| 🖼️ Image    | Pick from gallery (Photo Picker — no permission needed) | Open **fullscreen preview** |
| 📷 Photo    | Capture with camera           | Open **fullscreen preview**                   |
| ✏️ Drawing  | Freehand canvas with 5 colors + 3 stroke sizes + undo/redo | Open **fullscreen preview** |
| 🎙️ Voice    | Record via bottom sheet (M4A/AAC) | Play inline                                  |

Attachments live in a horizontal row below the body. Each thumbnail has a tap-to-preview action and a remove button.

### ✅ Interactive Checklists
- Tap the new checkbox button in the formatting toolbar to insert a checkbox at the cursor.
- Tap any checkbox in the body to toggle checked/unchecked — state persists across save, reopen, export, and import.
- Unlocked behind-the-scenes by a custom `CheckboxSpan` + HTML round-trip with PUA-char markers, so your checklists survive HTML serialization cleanly.

### 🗂️ Archive + Trash (Two-Tier Cleanup)
Replaces the previous single "Hidden" bucket with a proper state machine:

- **Archive** → permanent, manually-managed storage. Archived notes disappear from the main list but stay forever until you unarchive.
- **Trash** → 30-day holding pen. Deleted notes land here first. A background `WorkManager` worker auto-purges anything older than 30 days (every 24h). Restore anytime before then.
- **Hidden** → still supported (biometric-locked private notes). A note can freely move between {main, hidden, archive}. Trashing overrides all three.

Access from the notes toolbar overflow menu.

### 👆 Multi-Select with Bulk Actions
- Long-press any note card to enter selection mode.
- Tap additional cards to select / deselect. Selected count appears in a contextual toolbar.
- One-tap bulk operations: **Pin/Unpin**, **Change color**, **Hide/Unhide**, **Archive**, **Move to Trash**, **Move to Folder**.
- All wrapped in a single DB transaction so you can't end up half-applied.

### 💾 New Backup Format (v2 ZIP)
- **Export** (Settings → Export data) now produces a `.zip` containing:
  - `manifest.json` — folders, notes, decks, attachments metadata, and all new flags (archived/trashed/etc.)
  - `attachments/` — actual image / audio / drawing files preserved at their relative paths
- **Size warning** — if your export is over 50 MB, you'll be asked to confirm before it's created.
- **Import** auto-detects format:
  - 🆕 `.zip` — full round-trip including binaries
  - 📄 `.json` — legacy v1 backups still work (no attachments, of course)
- **Duplicate handling** — importing into an existing DB **merges** (appends with new IDs); nothing is overwritten.

### 🏆 New Achievements
Four new gamification goals seeded during upgrade:
- 🗄️ **Archivist** — Archive your first note (10 XP)
- ⚡ **Multi-tasker** — Bulk-act on 5+ notes at once (15 XP)
- 🎨 **Show & Tell** — Add your first image, photo, drawing, or voice note (15 XP)
- ☑️ **Checklist Champion** — Create your first note with checkboxes (10 XP)

---

## 🐛 Bug Fixes

- ✏️ **Drawing canvas now actually draws.** Single taps produce a visible dot instead of nothing, and strokes render reliably across devices (software layer enabled, quadTo → lineTo).
- 🎨 **Drawing toolbar redesigned.** The awkward middle gap is gone — color swatches are now circular, stroke sizes are proper pills, and both rows distribute evenly. Selected color / stroke are clearly indicated.
- 🖼️ **Drawing button uses a pencil icon** instead of the italic icon (placeholder bug).
- 💥 **Fixed a longstanding import bug** where folder → note and note → attachment foreign keys weren't remapped after ID assignment. Imported notes now land in their original folders correctly.
- ☠️ **No more data loss on upgrade.** The old `onUpgrade` recreated the database from scratch (!). Replaced with a proper non-destructive `ALTER TABLE` dispatcher + post-migration `SchemaValidator` that refuses to launch on a failed migration rather than silently losing data.

---

## 🧰 Under the Hood

- **Database:** v4 → v5 with non-destructive migration. Adds `is_archived`, `archived_at`, `is_trashed`, `trashed_at`, `has_attachments`, `has_checklist` columns on `notes`; new `note_attachments` table with FK cascade; indexes on archive/trash flags.
- **Attachment storage:** Internal app storage only (`filesDir/attachments/{images,audio,drawings,thumbs}/`). No new storage permissions requested.
- **FileProvider** declared with authority `${applicationId}.fileprovider` for camera capture URIs.
- **Modern permissions:** `ActivityResultContracts.RequestPermission` for camera + mic; `PickVisualMedia` for gallery (permissionless on Android 13+).
- **Trash auto-purge:** `androidx.work.PeriodicWorker` running every 24h, purges rows with `trashed_at < now - 30d` and cascades to files.
- **OOM-safe image decoding** via `BitmapFactory.inSampleSize`; preview capped at 2048px longer axis.
- **Software-rendered drawing canvas** (`LAYER_TYPE_SOFTWARE`) for reliability on older GPUs.

### New permissions
| Permission | Why |
|---|---|
| `RECORD_AUDIO` | Voice note recording |
| `CAMERA` (already declared) | Photo capture |

### Dependencies added
- `androidx.work:work-runtime` — for trash auto-purge worker

---

## 🔄 Migration & Backward Compatibility

- **Your existing data is safe.** First launch after install runs the v4→v5 migration in a transaction. If validation fails, the app refuses to launch with a user-visible error rather than corrupting the DB.
- **Old v1 JSON backups still import.** Format detection peeks the first few bytes and routes to the right importer.
- **Export format has changed to ZIP.** Old app versions can't import these new `.zip` files, but the content is just `manifest.json` + an `attachments/` folder inside a standard ZIP — easy to inspect by hand.

---

## ⚠️ Known Limitations / Out of Scope

- No cloud sync (still offline-first).
- No inline images in note body — attachments live in the separate row below.
- Drawing canvas supports pen + color + stroke + undo/redo only. No layers, shapes, or pressure/tilt.
- No voice transcription.

---

## 📦 Install

Download the APK from this release or build from source:

```bash
./gradlew assembleDebug
```

Minimum SDK: **Android 8.0 (API 26)** · Target SDK: **35**

---

## 🙏 Thanks
If you hit a bug, please open an issue with device info + a repro. Data loss reports take priority.

— _StudyVault v2.0_
