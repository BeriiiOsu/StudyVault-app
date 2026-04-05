package com.beriii.studyvault.model.dao;

import static com.beriii.studyvault.utils.DataConstants.COL_FOLDER_COLOR;
import static com.beriii.studyvault.utils.DataConstants.COL_FOLDER_CREATED;
import static com.beriii.studyvault.utils.DataConstants.COL_FOLDER_HIDDEN;
import static com.beriii.studyvault.utils.DataConstants.COL_FOLDER_ICON;
import static com.beriii.studyvault.utils.DataConstants.COL_FOLDER_ID;
import static com.beriii.studyvault.utils.DataConstants.COL_FOLDER_NAME;
import static com.beriii.studyvault.utils.DataConstants.COL_FOLDER_SORT;
import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_FOLDER_ID;
import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_HIDDEN;
import static com.beriii.studyvault.utils.DataConstants.TABLE_FOLDERS;
import static com.beriii.studyvault.utils.DataConstants.TABLE_NOTES;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Folder;

import java.util.ArrayList;
import java.util.List;

public class FolderDao {
    private final Database db;

    public FolderDao(Database db) {
        this.db = db;
    }

    public long insert(Folder folder) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = toContentValues(folder);
        return sqLiteDatabase.insert(TABLE_FOLDERS, null, cv);
    }

    public int update(Folder folder) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = toContentValues(folder);
        return sqLiteDatabase.update(TABLE_FOLDERS, cv, COL_FOLDER_ID + "=?", new String[]{String.valueOf(folder.getId())});
    }

    public int delete(long id) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        return sqLiteDatabase.delete(TABLE_FOLDERS, COL_FOLDER_ID + "=?", new String[]{String.valueOf(id)});
    }

    public Folder getById(long id) {
        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
        Cursor cursor = sqLiteDatabase.query(TABLE_FOLDERS, null, COL_FOLDER_ID + "=?",
                new String[]{String.valueOf(id)}, null, null, null);
        Folder folder = null;
        if (cursor.moveToFirst()) {
            folder = fromCursor(cursor);
        }
        sqLiteDatabase.close();
        cursor.close();
        return folder;
    }

    public List<Folder> getAll() {
        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
        List<Folder> folders = new ArrayList<>();
        Cursor cursor = sqLiteDatabase.query(TABLE_FOLDERS, null, COL_FOLDER_HIDDEN + "=0",
                null, null, null, COL_FOLDER_SORT + " ASC, " + COL_FOLDER_NAME + " ASC");
        while (cursor.moveToNext()) {
            folders.add(fromCursor(cursor));
        }
        sqLiteDatabase.close();
        cursor.close();
        return folders;
    }

    public int getNoteCount(long folderId) {
        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
        Cursor cursor = sqLiteDatabase.rawQuery("SELECT COUNT(*) FROM " + TABLE_NOTES
                        + " WHERE " + COL_NOTE_FOLDER_ID + "=? AND " + COL_NOTE_HIDDEN + "=0",
                new String[]{String.valueOf(folderId)});
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        sqLiteDatabase.close();
        cursor.close();
        return count;
    }

    private ContentValues toContentValues(Folder folder) {
        ContentValues cv = new ContentValues();
        cv.put(COL_FOLDER_NAME, folder.getName());
        cv.put(COL_FOLDER_COLOR, folder.getColorKey());
        cv.put(COL_FOLDER_ICON, folder.getIconName());
        cv.put(COL_FOLDER_SORT, folder.getSortOrder());
        cv.put(COL_FOLDER_HIDDEN, folder.isHidden() ? 1 : 0);
        cv.put(COL_FOLDER_CREATED, folder.getCreatedAt());
        return cv;
    }

    public static Folder fromCursor(Cursor cursor) {
        Folder folder = new Folder();
        folder.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_FOLDER_ID)));
        folder.setName(cursor.getString(cursor.getColumnIndexOrThrow(COL_FOLDER_NAME)));
        folder.setColorKey(cursor.getString(cursor.getColumnIndexOrThrow(COL_FOLDER_COLOR)));
        folder.setIconName(cursor.getString(cursor.getColumnIndexOrThrow(COL_FOLDER_ICON)));
        folder.setSortOrder(cursor.getInt(cursor.getColumnIndexOrThrow(COL_FOLDER_SORT)));
        folder.setHidden(cursor.getInt(cursor.getColumnIndexOrThrow(COL_FOLDER_HIDDEN)) == 1);
        folder.setCreatedAt(cursor.getLong(cursor.getColumnIndexOrThrow(COL_FOLDER_CREATED)));
        return folder;
    }
}
