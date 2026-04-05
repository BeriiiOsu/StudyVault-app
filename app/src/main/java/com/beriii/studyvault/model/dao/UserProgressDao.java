package com.beriii.studyvault.model.dao;

import static com.beriii.studyvault.utils.DataConstants.*;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.UserProgress;

public class UserProgressDao {

    private final Database db;

    public UserProgressDao(Database db) {
        this.db = db;
    }

    public UserProgress get() {
        SQLiteDatabase sq = db.getReadableDatabase();
        Cursor c = sq.query(TABLE_USER_PROGRESS, null, null, null, null, null, null);
        UserProgress up = new UserProgress();
        if (c.moveToFirst()) {
            up = fromCursor(c);
        }
        c.close();
        sq.close();
        return up;
    }

    public void update(UserProgress up) {
        SQLiteDatabase sq = db.getWritableDatabase();
        ContentValues cv = toContentValues(up);
        sq.update(TABLE_USER_PROGRESS, cv, COL_UP_ID + "=1", null);
        sq.close();
    }

    public UserProgress addXp(int amount) {
        SQLiteDatabase sq = db.getWritableDatabase();
        sq.execSQL("UPDATE " + TABLE_USER_PROGRESS + " SET "
                + COL_UP_XP + " = " + COL_UP_XP + " + " + amount
                + " WHERE " + COL_UP_ID + "=1");
        sq.close();
        UserProgress up = get();
        int newLevel = UserProgress.calculateLevel(up.getXp());
        if (newLevel != up.getLevel()) {
            up.setLevel(newLevel);
            SQLiteDatabase sq2 = db.getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put(COL_UP_LEVEL, newLevel);
            sq2.update(TABLE_USER_PROGRESS, cv, COL_UP_ID + "=1", null);
            sq2.close();
        }
        return up;
    }

    public void incrementNotes() {
        increment(COL_UP_TOTAL_NOTES);
    }

    public void incrementQuizzes() {
        increment(COL_UP_TOTAL_QUIZZES);
    }

    public void incrementPerfectQuizzes() {
        increment(COL_UP_TOTAL_PERFECT_QUIZZES);
    }

    public void incrementPomodoros() {
        increment(COL_UP_TOTAL_POMODOROS);
    }

    public void incrementDecks() {
        increment(COL_UP_TOTAL_DECKS);
    }

    public UserProgress updateStreak() {
        UserProgress up = get();
        long now = System.currentTimeMillis();
        long last = up.getLastStudyDate();

        boolean sameDay = isSameDay(last, now);
        boolean yesterday = isYesterday(last, now);

        if (!sameDay) {
            if (yesterday) {
                up.setCurrentStreak(up.getCurrentStreak() + 1);
            } else {
                up.setCurrentStreak(1);
            }
            if (up.getCurrentStreak() > up.getLongestStreak()) {
                up.setLongestStreak(up.getCurrentStreak());
            }
            up.setLastStudyDate(now);
            update(up);
        }
        return up;
    }


    private void increment(String column) {
        SQLiteDatabase sq = db.getWritableDatabase();
        sq.execSQL("UPDATE " + TABLE_USER_PROGRESS + " SET "
                + column + " = " + column + " + 1 WHERE " + COL_UP_ID + "=1");
        sq.close();
    }

    private static boolean isSameDay(long t1, long t2) {
        java.util.Calendar c1 = java.util.Calendar.getInstance();
        c1.setTimeInMillis(t1);
        java.util.Calendar c2 = java.util.Calendar.getInstance();
        c2.setTimeInMillis(t2);
        return c1.get(java.util.Calendar.YEAR) == c2.get(java.util.Calendar.YEAR)
                && c1.get(java.util.Calendar.DAY_OF_YEAR) == c2.get(java.util.Calendar.DAY_OF_YEAR);
    }

    private static boolean isYesterday(long past, long now) {
        java.util.Calendar yesterday = java.util.Calendar.getInstance();
        yesterday.setTimeInMillis(now);
        yesterday.add(java.util.Calendar.DAY_OF_YEAR, -1);
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(past);
        return yesterday.get(java.util.Calendar.YEAR) == c.get(java.util.Calendar.YEAR)
                && yesterday.get(java.util.Calendar.DAY_OF_YEAR) == c.get(java.util.Calendar.DAY_OF_YEAR);
    }

    private static UserProgress fromCursor(Cursor c) {
        UserProgress up = new UserProgress();
        up.setId(c.getLong(c.getColumnIndexOrThrow(COL_UP_ID)));
        up.setXp(c.getInt(c.getColumnIndexOrThrow(COL_UP_XP)));
        up.setLevel(c.getInt(c.getColumnIndexOrThrow(COL_UP_LEVEL)));
        up.setCurrentStreak(c.getInt(c.getColumnIndexOrThrow(COL_UP_STREAK)));
        up.setLongestStreak(c.getInt(c.getColumnIndexOrThrow(COL_UP_LONGEST_STREAK)));
        up.setLastStudyDate(c.getLong(c.getColumnIndexOrThrow(COL_UP_LAST_STUDY)));
        up.setTotalNotes(c.getInt(c.getColumnIndexOrThrow(COL_UP_TOTAL_NOTES)));
        up.setTotalQuizzes(c.getInt(c.getColumnIndexOrThrow(COL_UP_TOTAL_QUIZZES)));
        up.setTotalPomodoros(c.getInt(c.getColumnIndexOrThrow(COL_UP_TOTAL_POMODOROS)));
        int deckIdx = c.getColumnIndex(COL_UP_TOTAL_DECKS);
        if (deckIdx >= 0) up.setTotalDecks(c.getInt(deckIdx));
        int perfIdx = c.getColumnIndex(COL_UP_TOTAL_PERFECT_QUIZZES);
        if (perfIdx >= 0) up.setTotalPerfectQuizzes(c.getInt(perfIdx));
        return up;
    }

    private static ContentValues toContentValues(UserProgress up) {
        ContentValues cv = new ContentValues();
        cv.put(COL_UP_XP, up.getXp());
        cv.put(COL_UP_LEVEL, up.getLevel());
        cv.put(COL_UP_STREAK, up.getCurrentStreak());
        cv.put(COL_UP_LONGEST_STREAK, up.getLongestStreak());
        cv.put(COL_UP_LAST_STUDY, up.getLastStudyDate());
        cv.put(COL_UP_TOTAL_NOTES, up.getTotalNotes());
        cv.put(COL_UP_TOTAL_QUIZZES, up.getTotalQuizzes());
        cv.put(COL_UP_TOTAL_POMODOROS, up.getTotalPomodoros());
        cv.put(COL_UP_TOTAL_DECKS, up.getTotalDecks());
        cv.put(COL_UP_TOTAL_PERFECT_QUIZZES, up.getTotalPerfectQuizzes());
        return cv;
    }
}