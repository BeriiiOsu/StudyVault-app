package com.beriii.studyvault.model.dao;

import static com.beriii.studyvault.utils.DataConstants.COL_POMO_COMPLETED;
import static com.beriii.studyvault.utils.DataConstants.COL_POMO_DURATION;
import static com.beriii.studyvault.utils.DataConstants.COL_POMO_ID;
import static com.beriii.studyvault.utils.DataConstants.COL_POMO_TYPE;
import static com.beriii.studyvault.utils.DataConstants.TABLE_POMODORO;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.PomodoroSession;

import java.util.ArrayList;
import java.util.List;

public class PomodoroSessionDao {
    private final Database db;

    public PomodoroSessionDao(Database db) {
        this.db = db;
    }

    public long insert(PomodoroSession session) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_POMO_DURATION, session.getDurationMinutes());
        cv.put(COL_POMO_TYPE, session.getType());
        cv.put(COL_POMO_COMPLETED, session.getCompletedAt());
        return sqLiteDatabase.insert(TABLE_POMODORO, null, cv);
    }

    public List<PomodoroSession> getAll() {
        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
        List<PomodoroSession> sessions = new ArrayList<>();
        Cursor cursor = sqLiteDatabase.query(TABLE_POMODORO, null, null, null, null, null,
                COL_POMO_COMPLETED + " DESC");
        while (cursor.moveToNext()) {
            sessions.add(fromCursor(cursor));
        }
        sqLiteDatabase.close();
        cursor.close();
        return sessions;
    }

    public int getTodayWorkSessions() {
        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
        long startOfDay = getStartOfDay();
        Cursor cursor = sqLiteDatabase.rawQuery("SELECT COUNT(*) FROM " + TABLE_POMODORO
                        + " WHERE " + COL_POMO_TYPE + "='work' AND " + COL_POMO_COMPLETED + ">=?",
                new String[]{String.valueOf(startOfDay)});
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        sqLiteDatabase.close();
        cursor.close();
        return count;
    }

    private long getStartOfDay() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
        cal.set(java.util.Calendar.MINUTE, 0);
        cal.set(java.util.Calendar.SECOND, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    public static PomodoroSession fromCursor(Cursor cursor) {
        PomodoroSession session = new PomodoroSession();
        session.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_POMO_ID)));
        session.setDurationMinutes(cursor.getInt(cursor.getColumnIndexOrThrow(COL_POMO_DURATION)));
        session.setType(cursor.getString(cursor.getColumnIndexOrThrow(COL_POMO_TYPE)));
        session.setCompletedAt(cursor.getLong(cursor.getColumnIndexOrThrow(COL_POMO_COMPLETED)));
        return session;
    }
}
