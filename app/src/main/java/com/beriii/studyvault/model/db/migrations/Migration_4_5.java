package com.beriii.studyvault.model.db.migrations;

import static com.beriii.studyvault.utils.DataConstants.*;

import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

/**
 * Non-destructive migration from schema v4 → v5.
 *
 * Adds:
 *  - is_archived, archived_at, is_trashed, trashed_at, has_attachments, has_checklist columns on notes
 *  - note_attachments table for image/audio/drawing media
 *  - 4 new achievements (Archivist, Multi-tasker, Show & Tell, Checklist Champion)
 *  - Indexes for new columns
 *
 * All work runs inside the existing onUpgrade transaction (SQLiteOpenHelper wraps onUpgrade automatically).
 * Existing user data is preserved.
 */
public final class Migration_4_5 {

    private static final String TAG = "Migration_4_5";

    private Migration_4_5() {}

    public static void apply(SQLiteDatabase db) {
        Log.i(TAG, "Applying migration v4 → v5");

        addNoteColumns(db);
        createAttachmentsTable(db);
        createNewIndexes(db);
        seedNewAchievements(db);

        Log.i(TAG, "Migration v4 → v5 completed successfully");
    }

    private static void addNoteColumns(SQLiteDatabase db) {
        db.execSQL("ALTER TABLE " + TABLE_NOTES + " ADD COLUMN " + COL_NOTE_ARCHIVED
                + " INTEGER NOT NULL DEFAULT 0;");
        db.execSQL("ALTER TABLE " + TABLE_NOTES + " ADD COLUMN " + COL_NOTE_ARCHIVED_AT
                + " INTEGER NOT NULL DEFAULT 0;");
        db.execSQL("ALTER TABLE " + TABLE_NOTES + " ADD COLUMN " + COL_NOTE_TRASHED
                + " INTEGER NOT NULL DEFAULT 0;");
        db.execSQL("ALTER TABLE " + TABLE_NOTES + " ADD COLUMN " + COL_NOTE_TRASHED_AT
                + " INTEGER NOT NULL DEFAULT 0;");
        db.execSQL("ALTER TABLE " + TABLE_NOTES + " ADD COLUMN " + COL_NOTE_HAS_ATTACHMENTS
                + " INTEGER NOT NULL DEFAULT 0;");
        db.execSQL("ALTER TABLE " + TABLE_NOTES + " ADD COLUMN " + COL_NOTE_HAS_CHECKLIST
                + " INTEGER NOT NULL DEFAULT 0;");
    }

    private static void createAttachmentsTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_NOTE_ATTACHMENTS + " ("
                + COL_AT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_AT_NOTE_ID + " INTEGER NOT NULL, "
                + COL_AT_TYPE + " TEXT NOT NULL, "
                + COL_AT_FILE_PATH + " TEXT NOT NULL, "
                + COL_AT_MIME_TYPE + " TEXT, "
                + COL_AT_FILE_SIZE + " INTEGER NOT NULL DEFAULT 0, "
                + COL_AT_DURATION_MS + " INTEGER NOT NULL DEFAULT 0, "
                + COL_AT_WIDTH + " INTEGER NOT NULL DEFAULT 0, "
                + COL_AT_HEIGHT + " INTEGER NOT NULL DEFAULT 0, "
                + COL_AT_THUMBNAIL_PATH + " TEXT, "
                + COL_AT_SORT_ORDER + " INTEGER NOT NULL DEFAULT 0, "
                + COL_AT_CREATED + " INTEGER NOT NULL, "
                + "FOREIGN KEY(" + COL_AT_NOTE_ID + ") REFERENCES "
                + TABLE_NOTES + "(" + COL_NOTE_ID + ") ON DELETE CASCADE"
                + ");");
    }

    private static void createNewIndexes(SQLiteDatabase db) {
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_archived ON "
                + TABLE_NOTES + "(" + COL_NOTE_ARCHIVED + ");");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_trashed ON "
                + TABLE_NOTES + "(" + COL_NOTE_TRASHED + ");");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_attachments_note ON "
                + TABLE_NOTE_ATTACHMENTS + "(" + COL_AT_NOTE_ID + ");");
    }

    private static void seedNewAchievements(SQLiteDatabase db) {
        // INSERT OR IGNORE so re-running is safe (achievement key is UNIQUE).
        insertAch(db, "first_archive",      "Archivist",          "Archive your first note",                                     "ic_note",      10);
        insertAch(db, "bulk_master",        "Multi-tasker",       "Perform a bulk action on 5+ notes at once",                   "ic_note",      15);
        insertAch(db, "first_attachment",   "Show & Tell",        "Add your first image, voice note, or drawing to a note",      "ic_camera",    15);
        insertAch(db, "first_checklist",    "Checklist Champion", "Create your first note with checkboxes",                      "ic_note",      10);
    }

    private static void insertAch(SQLiteDatabase db, String key, String name, String desc, String icon, int xp) {
        ContentValues cv = new ContentValues();
        cv.put(COL_ACH_KEY, key);
        cv.put(COL_ACH_NAME, name);
        cv.put(COL_ACH_DESC, desc);
        cv.put(COL_ACH_ICON, icon);
        cv.put(COL_ACH_XP, xp);
        cv.put(COL_ACH_UNLOCKED, 0);
        cv.put(COL_ACH_UNLOCKED_AT, 0);
        // CONFLICT_IGNORE so existing keys don't crash the migration on re-run/dev devices
        db.insertWithOnConflict(TABLE_ACHIEVEMENTS, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }
}
