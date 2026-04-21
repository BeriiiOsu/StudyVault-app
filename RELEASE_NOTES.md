# StudyVault 2.0.2 — Color Picker & Editor Polish

This patch tightens the notes experience based on reports from real-device users: the old word-based color picker is replaced with actual color swatches, the drawing canvas gets two long-standing bugs fixed, and font changes now apply reliably on all devices (not just the emulator).

## What's new

### Real-color swatch picker for notes
- Note color and background are now chosen from **a single bottom-sheet popup** with separate "Color" and "Background" sections.
- Swatches render the **actual color** instead of the color's name — pick what you see.
- Applies both in the note editor and when long-pressing a note in the main list.
- The currently-selected swatch is surrounded by a two-tone halo (dark outer ring + white middle ring) so the selection is visible on any color in any theme — including black swatches in dark mode.

## Bug fixes

### Drawing canvas
- **Eraser now actually erases.** On some devices the eraser was drawing a color instead of clearing because Android silently no-ops `PorterDuff.Mode.CLEAR` on certain GPU paths even with a software layer. The eraser now paints the canvas background directly, which works everywhere.
- **Color swatch selection is now visible** regardless of the chosen color. The old highlight used a black stroke that was tinted by the swatch color (so selecting black in dark mode showed no highlight at all). Rebuilt as a `LayerDrawable` halo that bypasses tinting.
- **Editing a drawing attachment now refreshes inline.** Previously, opening a drawing for edit and saving would leave the stale thumbnail in the note body until you closed and reopened the note. The editor now regenerates the thumbnail and swaps the inline image span in place the moment you return.

### Settings — font style
- Font style changes in Settings now apply on all devices, not just the Android Studio emulator. Root cause was two separate issues:
  1. `MainActivity`, `QuizSetupActivity`, `FlashcardResultActivity`, and `DeckEditorActivity` were calling `ThemeManager.applyFont` **before** `setContentView`, so the view tree didn't exist yet to walk. All four now apply the font after inflation.
  2. Views added during `onCreate` (fragments, RecyclerView items) missed the first pass. `ThemeManager.applyFont` now runs an additional deferred pass on `decor.post(…)` to catch them.
- New public helper `ThemeManager.applyFontToSubtree(View root)` for dynamically-inflated layouts that want to pick up the current typeface.

## Build notes
- No schema changes. No new permissions. Drop-in upgrade.
- Internal: `NoteColorBottomSheet` is the new shared color picker, replacing the old `AlertDialog` list.

---

**Full changelog:** see the commits on `studyvault-2.0` since the previous release.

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
