package com.beriii.studyvault.model.dao;

import static com.beriii.studyvault.utils.DataConstants.*;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Achievement;

import java.util.ArrayList;
import java.util.List;

public class AchievementDao {

    private final Database db;

    public AchievementDao(Database db) {
        this.db = db;
    }

    public List<Achievement> getAll() {
        SQLiteDatabase sq = db.getReadableDatabase();
        List<Achievement> list = new ArrayList<>();
        // Show unlocked first, then by id
        Cursor c = sq.query(TABLE_ACHIEVEMENTS, null, null, null, null, null,
                COL_ACH_UNLOCKED + " DESC, " + COL_ACH_ID + " ASC");
        while (c.moveToNext()) {
            list.add(fromCursor(c));
        }
        c.close();
        sq.close();
        return list;
    }

    public boolean isUnlocked(String key) {
        SQLiteDatabase sq = db.getReadableDatabase();
        Cursor c = sq.query(TABLE_ACHIEVEMENTS, new String[]{COL_ACH_UNLOCKED},
                COL_ACH_KEY + "=?", new String[]{key}, null, null, null);
        boolean unlocked = false;
        if (c.moveToFirst()) {
            unlocked = c.getInt(0) == 1;
        }
        c.close();
        sq.close();
        return unlocked;
    }

    public Achievement unlock(String key) {
        if (isUnlocked(key)) return null;

        SQLiteDatabase sq = db.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_ACH_UNLOCKED, 1);
        cv.put(COL_ACH_UNLOCKED_AT, System.currentTimeMillis());
        sq.update(TABLE_ACHIEVEMENTS, cv, COL_ACH_KEY + "=?", new String[]{key});
        sq.close();

        // Return the full achievement object
        SQLiteDatabase sq2 = db.getReadableDatabase();
        Cursor c = sq2.query(TABLE_ACHIEVEMENTS, null,
                COL_ACH_KEY + "=?", new String[]{key}, null, null, null);
        Achievement ach = null;
        if (c.moveToFirst()) {
            ach = fromCursor(c);
        }
        c.close();
        sq2.close();
        return ach;
    }

    public int getUnlockedCount() {
        SQLiteDatabase sq = db.getReadableDatabase();
        Cursor c = sq.rawQuery("SELECT COUNT(*) FROM " + TABLE_ACHIEVEMENTS
                + " WHERE " + COL_ACH_UNLOCKED + "=1", null);
        int count = 0;
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        sq.close();
        return count;
    }

    public int getTotalCount() {
        SQLiteDatabase sq = db.getReadableDatabase();
        Cursor c = sq.rawQuery("SELECT COUNT(*) FROM " + TABLE_ACHIEVEMENTS, null);
        int count = 0;
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        sq.close();
        return count;
    }

    private static Achievement fromCursor(Cursor c) {
        Achievement a = new Achievement();
        a.setId(c.getLong(c.getColumnIndexOrThrow(COL_ACH_ID)));
        a.setKey(c.getString(c.getColumnIndexOrThrow(COL_ACH_KEY)));
        a.setName(c.getString(c.getColumnIndexOrThrow(COL_ACH_NAME)));
        a.setDescription(c.getString(c.getColumnIndexOrThrow(COL_ACH_DESC)));
        a.setIconName(c.getString(c.getColumnIndexOrThrow(COL_ACH_ICON)));
        a.setXpReward(c.getInt(c.getColumnIndexOrThrow(COL_ACH_XP)));
        a.setUnlocked(c.getInt(c.getColumnIndexOrThrow(COL_ACH_UNLOCKED)) == 1);
        a.setUnlockedAt(c.getLong(c.getColumnIndexOrThrow(COL_ACH_UNLOCKED_AT)));
        return a;
    }
}