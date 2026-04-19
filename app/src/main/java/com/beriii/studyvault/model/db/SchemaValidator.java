package com.beriii.studyvault.model.db;

import static com.beriii.studyvault.utils.DataConstants.*;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;
public final class SchemaValidator {

    private static final String TAG = "SchemaValidator";

    private SchemaValidator() {}

    public static void validateV5(SQLiteDatabase db) throws IllegalStateException {
        probeColumn(db, TABLE_NOTES, COL_NOTE_ARCHIVED);
        probeColumn(db, TABLE_NOTES, COL_NOTE_ARCHIVED_AT);
        probeColumn(db, TABLE_NOTES, COL_NOTE_TRASHED);
        probeColumn(db, TABLE_NOTES, COL_NOTE_TRASHED_AT);
        probeColumn(db, TABLE_NOTES, COL_NOTE_HAS_ATTACHMENTS);
        probeColumn(db, TABLE_NOTES, COL_NOTE_HAS_CHECKLIST);

        probeColumn(db, TABLE_NOTE_ATTACHMENTS, COL_AT_NOTE_ID);
        probeColumn(db, TABLE_NOTE_ATTACHMENTS, COL_AT_TYPE);
        probeColumn(db, TABLE_NOTE_ATTACHMENTS, COL_AT_FILE_PATH);

        Log.i(TAG, "Schema v5 validation passed");
    }

    private static void probeColumn(SQLiteDatabase db, String table, String column) {
        try (Cursor c = db.rawQuery("SELECT " + column + " FROM " + table + " LIMIT 0", null)) {
        } catch (Exception e) {
            String msg = "Schema validation failed: missing column '" + column + "' on table '" + table + "'";
            Log.e(TAG, msg, e);
            throw new IllegalStateException(msg, e);
        }
    }
}
