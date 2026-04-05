package com.beriii.studyvault.model.dao;

import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_BODY;
import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_BODY_HTML;
import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_COLOR;
import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_CREATED;
import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_FOLDER_ID;
import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_HIDDEN;
import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_ID;
import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_PINNED;
import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_TITLE;
import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_UPDATED;
import static com.beriii.studyvault.utils.DataConstants.TABLE_NOTES;
import static com.beriii.studyvault.utils.DataConstants.TABLE_NOTES_FTS;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Note;

import java.util.ArrayList;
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
        sqLiteDatabase.close();
        cursor.close();
        return note;
    }

    public List<Note> getAll(String orderBy) {
        return query(COL_NOTE_HIDDEN + "=0", null, orderBy);
    }
    public List<Note> getAll() {
        return query(COL_NOTE_HIDDEN + "=0", null, COL_NOTE_PINNED + " DESC, " + COL_NOTE_UPDATED + " DESC");
    }

    public List<Note> getByFolder(long folderId, String orderBy) {
        return query(COL_NOTE_FOLDER_ID + "=? AND " + COL_NOTE_HIDDEN + "=0", new String[]{String.valueOf(folderId)}, orderBy);
    }

    public List<Note> getHidden() {
        return query(COL_NOTE_HIDDEN + "=1", null, COL_NOTE_UPDATED + " DESC");
    }

    public List<Note> search(String queryText) {
        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
        List<Note> notes = new ArrayList<>();
        String sql = "SELECT " + TABLE_NOTES + ".* FROM " + TABLE_NOTES
                + " JOIN " + TABLE_NOTES_FTS + " ON " + TABLE_NOTES + "." + COL_NOTE_ID + " = " + TABLE_NOTES_FTS + ".docid"
                + " WHERE " + TABLE_NOTES_FTS + " MATCH ?"
                + " AND " + TABLE_NOTES + "." + COL_NOTE_HIDDEN + " = 0"
                + " ORDER BY " + TABLE_NOTES + "." + COL_NOTE_UPDATED + " DESC";
        Cursor cursor = sqLiteDatabase.rawQuery(sql, new String[]{queryText + "*"});
        while (cursor.moveToNext()) {
            notes.add(fromCursor(cursor));
        }
        sqLiteDatabase.close();
        cursor.close();
        return notes;
    }

//    public int getCount() {
//        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
//        Cursor cursor = sqLiteDatabase.rawQuery("SELECT COUNT(*) FROM " + TABLE_NOTES + " WHERE " + COL_NOTE_HIDDEN + "=0", null);
//        int count = 0;
//        if (cursor.moveToFirst()) {
//            count = cursor.getInt(0);
//        }
//        sqLiteDatabase.close();
//        cursor.close();
//        return count;
//    }

    public void togglePin(long id, boolean pinned) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_NOTE_PINNED, pinned ? 1 : 0);
        sqLiteDatabase.update(TABLE_NOTES, cv, COL_NOTE_ID + "=?", new String[]{String.valueOf(id)});
        sqLiteDatabase.close();
    }

    public void toggleHidden(long id, boolean hidden) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_NOTE_HIDDEN, hidden ? 1 : 0);
        sqLiteDatabase.update(TABLE_NOTES, cv, COL_NOTE_ID + "=?", new String[]{String.valueOf(id)});
        sqLiteDatabase.close();
    }

    private List<Note> query(String selection, String[] args, String orderBy) {
        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
        List<Note> notes = new ArrayList<>();
        Cursor cursor = sqLiteDatabase.query(TABLE_NOTES, null, selection, args, null, null, orderBy);
        while (cursor.moveToNext()) {
            notes.add(fromCursor(cursor));
        }
        sqLiteDatabase.close();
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
        return note;
    }
}
