package com.beriii.studyvault.model.dao;

import static com.beriii.studyvault.utils.DataConstants.COL_QUIZ_DATE;
import static com.beriii.studyvault.utils.DataConstants.COL_QUIZ_DECK_ID;
import static com.beriii.studyvault.utils.DataConstants.COL_QUIZ_ID;
import static com.beriii.studyvault.utils.DataConstants.COL_QUIZ_SCORE;
import static com.beriii.studyvault.utils.DataConstants.COL_QUIZ_TIME;
import static com.beriii.studyvault.utils.DataConstants.COL_QUIZ_TOTAL;
import static com.beriii.studyvault.utils.DataConstants.TABLE_QUIZ_RESULTS;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.QuizResult;

import java.util.ArrayList;
import java.util.List;

public class QuizResultDao {
    private final Database db;

    public QuizResultDao(Database db) {
        this.db = db;
    }

    public long insert(QuizResult result) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_QUIZ_DECK_ID, result.getDeckId());
        cv.put(COL_QUIZ_SCORE, result.getScore());
        cv.put(COL_QUIZ_TOTAL, result.getTotalQuestions());
        cv.put(COL_QUIZ_TIME, result.getTimeTakenSec());
        cv.put(COL_QUIZ_DATE, result.getDateTaken());
        return sqLiteDatabase.insert(TABLE_QUIZ_RESULTS, null, cv);
    }

    public List<QuizResult> getAll() {
        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
        List<QuizResult> results = new ArrayList<>();
        Cursor cursor = sqLiteDatabase.query(TABLE_QUIZ_RESULTS, null, null, null, null, null, COL_QUIZ_DATE + " DESC");
        while (cursor.moveToNext()) {
            results.add(fromCursor(cursor));
        }
        sqLiteDatabase.close();
        cursor.close();
        return results;
    }

    public static QuizResult fromCursor(Cursor cursor) {
        QuizResult result = new QuizResult();
        result.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_QUIZ_ID)));
        result.setDeckId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_QUIZ_DECK_ID)));
        result.setScore(cursor.getInt(cursor.getColumnIndexOrThrow(COL_QUIZ_SCORE)));
        result.setTotalQuestions(cursor.getInt(cursor.getColumnIndexOrThrow(COL_QUIZ_TOTAL)));
        result.setTimeTakenSec(cursor.getInt(cursor.getColumnIndexOrThrow(COL_QUIZ_TIME)));
        result.setDateTaken(cursor.getLong(cursor.getColumnIndexOrThrow(COL_QUIZ_DATE)));
        return result;
    }
}
