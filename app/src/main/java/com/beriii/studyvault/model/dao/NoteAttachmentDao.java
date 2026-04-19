package com.beriii.studyvault.model.dao;

import static com.beriii.studyvault.utils.DataConstants.*;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.NoteAttachment;

import java.util.ArrayList;
import java.util.List;

public class NoteAttachmentDao {

    private final Database db;

    public NoteAttachmentDao(Database db) {
        this.db = db;
    }

    public long insert(NoteAttachment attachment) {
        SQLiteDatabase sql = db.getWritableDatabase();
        return sql.insert(TABLE_NOTE_ATTACHMENTS, null, toContentValues(attachment));
    }

    public int update(NoteAttachment attachment) {
        SQLiteDatabase sql = db.getWritableDatabase();
        return sql.update(TABLE_NOTE_ATTACHMENTS, toContentValues(attachment),
                COL_AT_ID + "=?", new String[]{String.valueOf(attachment.getId())});
    }

    public int delete(long attachmentId) {
        SQLiteDatabase sql = db.getWritableDatabase();
        return sql.delete(TABLE_NOTE_ATTACHMENTS, COL_AT_ID + "=?",
                new String[]{String.valueOf(attachmentId)});
    }

    public int deleteByNoteId(long noteId) {
        SQLiteDatabase sql = db.getWritableDatabase();
        return sql.delete(TABLE_NOTE_ATTACHMENTS, COL_AT_NOTE_ID + "=?",
                new String[]{String.valueOf(noteId)});
    }

    public NoteAttachment getById(long id) {
        SQLiteDatabase sql = db.getReadableDatabase();
        try (Cursor c = sql.query(TABLE_NOTE_ATTACHMENTS, null,
                COL_AT_ID + "=?", new String[]{String.valueOf(id)},
                null, null, null)) {
            if (c.moveToFirst()) {
                return fromCursor(c);
            }
        }
        return null;
    }

    public List<NoteAttachment> getByNoteId(long noteId) {
        SQLiteDatabase sql = db.getReadableDatabase();
        List<NoteAttachment> out = new ArrayList<>();
        try (Cursor c = sql.query(TABLE_NOTE_ATTACHMENTS, null,
                COL_AT_NOTE_ID + "=?", new String[]{String.valueOf(noteId)},
                null, null, COL_AT_SORT_ORDER + " ASC, " + COL_AT_CREATED + " ASC")) {
            while (c.moveToNext()) {
                out.add(fromCursor(c));
            }
        }
        return out;
    }

    public List<NoteAttachment> getAll() {
        SQLiteDatabase sql = db.getReadableDatabase();
        List<NoteAttachment> out = new ArrayList<>();
        try (Cursor c = sql.query(TABLE_NOTE_ATTACHMENTS, null,
                null, null, null, null, COL_AT_NOTE_ID + " ASC")) {
            while (c.moveToNext()) {
                out.add(fromCursor(c));
            }
        }
        return out;
    }

    public int countForNote(long noteId) {
        SQLiteDatabase sql = db.getReadableDatabase();
        try (Cursor c = sql.rawQuery("SELECT COUNT(*) FROM " + TABLE_NOTE_ATTACHMENTS
                + " WHERE " + COL_AT_NOTE_ID + "=?", new String[]{String.valueOf(noteId)})) {
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
        }
        return 0;
    }

    private ContentValues toContentValues(NoteAttachment a) {
        ContentValues cv = new ContentValues();
        cv.put(COL_AT_NOTE_ID, a.getNoteId());
        cv.put(COL_AT_TYPE, a.getType());
        cv.put(COL_AT_FILE_PATH, a.getFilePath());
        cv.put(COL_AT_MIME_TYPE, a.getMimeType());
        cv.put(COL_AT_FILE_SIZE, a.getFileSize());
        cv.put(COL_AT_DURATION_MS, a.getDurationMs());
        cv.put(COL_AT_WIDTH, a.getWidth());
        cv.put(COL_AT_HEIGHT, a.getHeight());
        cv.put(COL_AT_THUMBNAIL_PATH, a.getThumbnailPath());
        cv.put(COL_AT_SORT_ORDER, a.getSortOrder());
        cv.put(COL_AT_CREATED, a.getCreatedAt());
        return cv;
    }

    private NoteAttachment fromCursor(Cursor c) {
        NoteAttachment a = new NoteAttachment();
        a.setId(c.getLong(c.getColumnIndexOrThrow(COL_AT_ID)));
        a.setNoteId(c.getLong(c.getColumnIndexOrThrow(COL_AT_NOTE_ID)));
        a.setType(c.getString(c.getColumnIndexOrThrow(COL_AT_TYPE)));
        a.setFilePath(c.getString(c.getColumnIndexOrThrow(COL_AT_FILE_PATH)));
        a.setMimeType(c.getString(c.getColumnIndexOrThrow(COL_AT_MIME_TYPE)));
        a.setFileSize(c.getLong(c.getColumnIndexOrThrow(COL_AT_FILE_SIZE)));
        a.setDurationMs(c.getLong(c.getColumnIndexOrThrow(COL_AT_DURATION_MS)));
        a.setWidth(c.getInt(c.getColumnIndexOrThrow(COL_AT_WIDTH)));
        a.setHeight(c.getInt(c.getColumnIndexOrThrow(COL_AT_HEIGHT)));
        a.setThumbnailPath(c.getString(c.getColumnIndexOrThrow(COL_AT_THUMBNAIL_PATH)));
        a.setSortOrder(c.getInt(c.getColumnIndexOrThrow(COL_AT_SORT_ORDER)));
        a.setCreatedAt(c.getLong(c.getColumnIndexOrThrow(COL_AT_CREATED)));
        return a;
    }
}
