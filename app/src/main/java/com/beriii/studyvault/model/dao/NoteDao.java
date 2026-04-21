package com.beriii.studyvault.model.dao;

import static com.beriii.studyvault.utils.DataConstants.*;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Note;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class NoteDao {
    private final Database db;

    public NoteDao(Database db){
        this.db = db;
    }


    public long insert(Note note){
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = toContentValues(note);
        return sqLiteDatabase.insert(TABLE_NOTES, null, cv);
    }

    public int update(Note note) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = toContentValues(note);
        return sqLiteDatabase.update(TABLE_NOTES, cv, COL_NOTE_ID + "=?", new String[]{String.valueOf(note.getId())});
    }

    public int delete(long id) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        return sqLiteDatabase.delete(TABLE_NOTES, COL_NOTE_ID + "=?", new String[]{String.valueOf(id)});
    }

    public Note getById(long id) {
        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
        Cursor cursor = sqLiteDatabase.query(TABLE_NOTES, null, COL_NOTE_ID + "=?",
                new String[]{String.valueOf(id)}, null, null, null);
        Note note = null;
        if (cursor.moveToFirst()) {
            note = fromCursor(cursor);
        }
        cursor.close();
        return note;
    }

    private static final String VISIBLE_FILTER =
            COL_NOTE_HIDDEN + "=0 AND " + COL_NOTE_ARCHIVED + "=0 AND " + COL_NOTE_TRASHED + "=0";

    public List<Note> getAll(String orderBy) {
        return query(VISIBLE_FILTER, null, orderBy);
    }
    public List<Note> getAll() {
        return query(VISIBLE_FILTER, null, COL_NOTE_PINNED + " DESC, " + COL_NOTE_UPDATED + " DESC");
    }

    public List<Note> getByFolder(long folderId, String orderBy) {
        return query(COL_NOTE_FOLDER_ID + "=? AND " + VISIBLE_FILTER,
                new String[]{String.valueOf(folderId)}, orderBy);
    }

    public List<Note> getHidden() {
        return query(COL_NOTE_HIDDEN + "=1 AND " + COL_NOTE_ARCHIVED + "=0 AND " + COL_NOTE_TRASHED + "=0",
                null, COL_NOTE_UPDATED + " DESC");
    }

    public List<Note> getArchived() {
        return query(COL_NOTE_ARCHIVED + "=1 AND " + COL_NOTE_TRASHED + "=0",
                null, COL_NOTE_ARCHIVED_AT + " DESC");
    }

    public List<Note> getTrashed() {
        return query(COL_NOTE_TRASHED + "=1",
                null, COL_NOTE_TRASHED_AT + " DESC");
    }

    public List<Note> search(String queryText) {
        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
        List<Note> notes = new ArrayList<>();
        String sql = "SELECT " + TABLE_NOTES + ".* FROM " + TABLE_NOTES
                + " JOIN " + TABLE_NOTES_FTS + " ON " + TABLE_NOTES + "." + COL_NOTE_ID + " = " + TABLE_NOTES_FTS + ".docid"
                + " WHERE " + TABLE_NOTES_FTS + " MATCH ?"
                + " AND " + TABLE_NOTES + "." + COL_NOTE_HIDDEN + " = 0"
                + " AND " + TABLE_NOTES + "." + COL_NOTE_ARCHIVED + " = 0"
                + " AND " + TABLE_NOTES + "." + COL_NOTE_TRASHED + " = 0"
                + " ORDER BY " + TABLE_NOTES + "." + COL_NOTE_UPDATED + " DESC";
        Cursor cursor = sqLiteDatabase.rawQuery(sql, new String[]{queryText + "*"});
        while (cursor.moveToNext()) {
            notes.add(fromCursor(cursor));
        }
        cursor.close();
        return notes;
    }


    public void togglePin(long id, boolean pinned) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_NOTE_PINNED, pinned ? 1 : 0);
        sqLiteDatabase.update(TABLE_NOTES, cv, COL_NOTE_ID + "=?", new String[]{String.valueOf(id)});
    }

    public void toggleHidden(long id, boolean hidden) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_NOTE_HIDDEN, hidden ? 1 : 0);
        sqLiteDatabase.update(TABLE_NOTES, cv, COL_NOTE_ID + "=?", new String[]{String.valueOf(id)});
    }

    public void toggleArchived(long id, boolean archived) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_NOTE_ARCHIVED, archived ? 1 : 0);
        cv.put(COL_NOTE_ARCHIVED_AT, archived ? System.currentTimeMillis() : 0L);
        sqLiteDatabase.update(TABLE_NOTES, cv, COL_NOTE_ID + "=?", new String[]{String.valueOf(id)});
    }

    public void toggleTrashed(long id, boolean trashed) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_NOTE_TRASHED, trashed ? 1 : 0);
        cv.put(COL_NOTE_TRASHED_AT, trashed ? System.currentTimeMillis() : 0L);
        sqLiteDatabase.update(TABLE_NOTES, cv, COL_NOTE_ID + "=?", new String[]{String.valueOf(id)});
    }

    public void setColor(long id, String colorKey) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_NOTE_COLOR, colorKey);
        sqLiteDatabase.update(TABLE_NOTES, cv, COL_NOTE_ID + "=?", new String[]{String.valueOf(id)});
    }

    public void setFolder(long id, long folderId) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = new ContentValues();
        if (folderId > 0) {
            cv.put(COL_NOTE_FOLDER_ID, folderId);
        } else {
            cv.putNull(COL_NOTE_FOLDER_ID);
        }
        sqLiteDatabase.update(TABLE_NOTES, cv, COL_NOTE_ID + "=?", new String[]{String.valueOf(id)});
    }

    public void setHasAttachments(long id, boolean has) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_NOTE_HAS_ATTACHMENTS, has ? 1 : 0);
        sqLiteDatabase.update(TABLE_NOTES, cv, COL_NOTE_ID + "=?", new String[]{String.valueOf(id)});
    }

    public void setHasChecklist(long id, boolean has) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_NOTE_HAS_CHECKLIST, has ? 1 : 0);
        sqLiteDatabase.update(TABLE_NOTES, cv, COL_NOTE_ID + "=?", new String[]{String.valueOf(id)});
    }

    public int bulkSetPinned(Collection<Long> ids, boolean pinned) {
        return bulkUpdateFlag(ids, COL_NOTE_PINNED, pinned ? 1 : 0);
    }

    public int bulkSetHidden(Collection<Long> ids, boolean hidden) {
        return bulkUpdateFlag(ids, COL_NOTE_HIDDEN, hidden ? 1 : 0);
    }

    public int bulkSetArchived(Collection<Long> ids, boolean archived) {
        if (ids == null || ids.isEmpty()) return 0;
        SQLiteDatabase sql = db.getWritableDatabase();
        int affected = 0;
        sql.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put(COL_NOTE_ARCHIVED, archived ? 1 : 0);
            cv.put(COL_NOTE_ARCHIVED_AT, archived ? System.currentTimeMillis() : 0L);
            for (Long id : ids) {
                affected += sql.update(TABLE_NOTES, cv,
                        COL_NOTE_ID + "=?", new String[]{String.valueOf(id)});
            }
            sql.setTransactionSuccessful();
        } finally {
            sql.endTransaction();
        }
        return affected;
    }

    public int bulkSetTrashed(Collection<Long> ids, boolean trashed) {
        if (ids == null || ids.isEmpty()) return 0;
        SQLiteDatabase sql = db.getWritableDatabase();
        int affected = 0;
        sql.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put(COL_NOTE_TRASHED, trashed ? 1 : 0);
            cv.put(COL_NOTE_TRASHED_AT, trashed ? System.currentTimeMillis() : 0L);
            for (Long id : ids) {
                affected += sql.update(TABLE_NOTES, cv,
                        COL_NOTE_ID + "=?", new String[]{String.valueOf(id)});
            }
            sql.setTransactionSuccessful();
        } finally {
            sql.endTransaction();
        }
        return affected;
    }

    public int bulkSetColor(Collection<Long> ids, String colorKey) {
        if (ids == null || ids.isEmpty()) return 0;
        SQLiteDatabase sql = db.getWritableDatabase();
        int affected = 0;
        sql.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put(COL_NOTE_COLOR, colorKey);
            for (Long id : ids) {
                affected += sql.update(TABLE_NOTES, cv,
                        COL_NOTE_ID + "=?", new String[]{String.valueOf(id)});
            }
            sql.setTransactionSuccessful();
        } finally {
            sql.endTransaction();
        }
        return affected;
    }

    public int bulkSetFolder(Collection<Long> ids, long folderId) {
        if (ids == null || ids.isEmpty()) return 0;
        SQLiteDatabase sql = db.getWritableDatabase();
        int affected = 0;
        sql.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            if (folderId > 0) {
                cv.put(COL_NOTE_FOLDER_ID, folderId);
            } else {
                cv.putNull(COL_NOTE_FOLDER_ID);
            }
            for (Long id : ids) {
                affected += sql.update(TABLE_NOTES, cv,
                        COL_NOTE_ID + "=?", new String[]{String.valueOf(id)});
            }
            sql.setTransactionSuccessful();
        } finally {
            sql.endTransaction();
        }
        return affected;
    }

    public int bulkDelete(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) return 0;
        SQLiteDatabase sql = db.getWritableDatabase();
        int affected = 0;
        sql.beginTransaction();
        try {
            for (Long id : ids) {
                affected += sql.delete(TABLE_NOTES, COL_NOTE_ID + "=?",
                        new String[]{String.valueOf(id)});
            }
            sql.setTransactionSuccessful();
        } finally {
            sql.endTransaction();
        }
        return affected;
    }
    public List<Long> purgeOldTrashed(long cutoffMillis) {
        SQLiteDatabase sql = db.getWritableDatabase();
        List<Long> purged = new ArrayList<>();
        sql.beginTransaction();
        try {
            // First collect the IDs about to be purged.
            try (Cursor c = sql.query(TABLE_NOTES, new String[]{COL_NOTE_ID},
                    COL_NOTE_TRASHED + "=1 AND " + COL_NOTE_TRASHED_AT + " < ?",
                    new String[]{String.valueOf(cutoffMillis)},
                    null, null, null)) {
                while (c.moveToNext()) {
                    purged.add(c.getLong(0));
                }
            }
            sql.delete(TABLE_NOTES,
                    COL_NOTE_TRASHED + "=1 AND " + COL_NOTE_TRASHED_AT + " < ?",
                    new String[]{String.valueOf(cutoffMillis)});
            sql.setTransactionSuccessful();
        } finally {
            sql.endTransaction();
        }
        return purged;
    }

    private int bulkUpdateFlag(Collection<Long> ids, String column, int value) {
        if (ids == null || ids.isEmpty()) return 0;
        SQLiteDatabase sql = db.getWritableDatabase();
        int affected = 0;
        sql.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put(column, value);
            for (Long id : ids) {
                affected += sql.update(TABLE_NOTES, cv,
                        COL_NOTE_ID + "=?", new String[]{String.valueOf(id)});
            }
            sql.setTransactionSuccessful();
        } finally {
            sql.endTransaction();
        }
        return affected;
    }

    private List<Note> query(String selection, String[] args, String orderBy) {
        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
        List<Note> notes = new ArrayList<>();
        Cursor cursor = sqLiteDatabase.query(TABLE_NOTES, null, selection, args, null, null, orderBy);
        while (cursor.moveToNext()) {
            notes.add(fromCursor(cursor));
        }
        cursor.close();
        return notes;
    }

    private ContentValues toContentValues(Note note) {
        ContentValues cv = new ContentValues();
        cv.put(COL_NOTE_TITLE, note.getTitle());
        cv.put(COL_NOTE_BODY, note.getBody());
        cv.put(COL_NOTE_BODY_HTML, note.getBodyHtml());
        cv.put(COL_NOTE_FOLDER_ID, note.getFolderId() > 0 ? note.getFolderId() : null);
        cv.put(COL_NOTE_COLOR, note.getColorKey());
        cv.put(COL_NOTE_PINNED, note.isPinned() ? 1 : 0);
        cv.put(COL_NOTE_HIDDEN, note.isHidden() ? 1 : 0);
        cv.put(COL_NOTE_CREATED, note.getCreatedAt());
        cv.put(COL_NOTE_UPDATED, note.getUpdatedAt());
        cv.put(COL_NOTE_ARCHIVED, note.isArchived() ? 1 : 0);
        cv.put(COL_NOTE_ARCHIVED_AT, note.getArchivedAt());
        cv.put(COL_NOTE_TRASHED, note.isTrashed() ? 1 : 0);
        cv.put(COL_NOTE_TRASHED_AT, note.getTrashedAt());
        cv.put(COL_NOTE_HAS_ATTACHMENTS, note.hasAttachments() ? 1 : 0);
        cv.put(COL_NOTE_HAS_CHECKLIST, note.hasChecklist() ? 1 : 0);
        return cv;
    }

    private Note fromCursor(Cursor cursor) {
        Note note = new Note();
        note.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_NOTE_ID)));
        note.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE_TITLE)));
        note.setBody(cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE_BODY)));
        note.setBodyHtml(cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE_BODY_HTML)));
        int folderIdx = cursor.getColumnIndexOrThrow(COL_NOTE_FOLDER_ID);
        note.setFolderId(cursor.isNull(folderIdx) ? 0 : cursor.getLong(folderIdx));
        note.setColorKey(cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE_COLOR)));
        note.setPinned(cursor.getInt(cursor.getColumnIndexOrThrow(COL_NOTE_PINNED)) == 1);
        note.setHidden(cursor.getInt(cursor.getColumnIndexOrThrow(COL_NOTE_HIDDEN)) == 1);
        note.setCreatedAt(cursor.getLong(cursor.getColumnIndexOrThrow(COL_NOTE_CREATED)));
        note.setUpdatedAt(cursor.getLong(cursor.getColumnIndexOrThrow(COL_NOTE_UPDATED)));
        // v5 columns — read defensively in case an older cursor (e.g., from a custom query)
        // doesn't include them.
        note.setArchived(getIntSafe(cursor, COL_NOTE_ARCHIVED, 0) == 1);
        note.setArchivedAt(getLongSafe(cursor, COL_NOTE_ARCHIVED_AT, 0L));
        note.setTrashed(getIntSafe(cursor, COL_NOTE_TRASHED, 0) == 1);
        note.setTrashedAt(getLongSafe(cursor, COL_NOTE_TRASHED_AT, 0L));
        note.setHasAttachments(getIntSafe(cursor, COL_NOTE_HAS_ATTACHMENTS, 0) == 1);
        note.setHasChecklist(getIntSafe(cursor, COL_NOTE_HAS_CHECKLIST, 0) == 1);
        return note;
    }

    private static int getIntSafe(Cursor c, String column, int fallback) {
        int idx = c.getColumnIndex(column);
        return idx < 0 || c.isNull(idx) ? fallback : c.getInt(idx);
    }

    private static long getLongSafe(Cursor c, String column, long fallback) {
        int idx = c.getColumnIndex(column);
        return idx < 0 || c.isNull(idx) ? fallback : c.getLong(idx);
    }
}
