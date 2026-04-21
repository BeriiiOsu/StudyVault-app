package com.beriii.studyvault.model.dao;

import static com.beriii.studyvault.utils.DataConstants.COL_EXAM_COLOR;
import static com.beriii.studyvault.utils.DataConstants.COL_EXAM_CREATED;
import static com.beriii.studyvault.utils.DataConstants.COL_EXAM_DATE;
import static com.beriii.studyvault.utils.DataConstants.COL_EXAM_ID;
import static com.beriii.studyvault.utils.DataConstants.COL_EXAM_SUBJECT;
import static com.beriii.studyvault.utils.DataConstants.TABLE_EXAMS;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.ExamCountdown;

import java.util.ArrayList;
import java.util.List;

public class ExamCountdownDao {

    private final Database db;

    public ExamCountdownDao(Database db) {
        this.db = db;
    }

    public long insert(ExamCountdown exam) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_EXAM_SUBJECT, exam.getSubject());
        cv.put(COL_EXAM_DATE, exam.getExamDate());
        cv.put(COL_EXAM_COLOR, exam.getColorKey());
        cv.put(COL_EXAM_CREATED, exam.getCreatedAt());
        return sqLiteDatabase.insert(TABLE_EXAMS, null, cv);
    }

    public int update(ExamCountdown exam) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_EXAM_SUBJECT, exam.getSubject());
        cv.put(COL_EXAM_DATE, exam.getExamDate());
        cv.put(COL_EXAM_COLOR, exam.getColorKey());
        return sqLiteDatabase.update(TABLE_EXAMS, cv, COL_EXAM_ID + "=?", new String[]{String.valueOf(exam.getId())});
    }

    public int delete(long id) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        return sqLiteDatabase.delete(TABLE_EXAMS, COL_EXAM_ID + "=?", new String[]{String.valueOf(id)});
    }

    public List<ExamCountdown> getAll() {
        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
        List<ExamCountdown> exams = new ArrayList<>();
        Cursor cursor = sqLiteDatabase.query(TABLE_EXAMS, null, null, null, null, null, COL_EXAM_DATE + " ASC");
        while (cursor.moveToNext()) {
            exams.add(fromCursor(cursor));
        }
        sqLiteDatabase.close();
        cursor.close();
        return exams;
    }

    public List<ExamCountdown> getUpcoming() {
        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
        List<ExamCountdown> exams = new ArrayList<>();
        Cursor cursor = sqLiteDatabase.query(TABLE_EXAMS, null, COL_EXAM_DATE + ">=?",
                new String[]{String.valueOf(System.currentTimeMillis())},
                null, null, COL_EXAM_DATE + " ASC");
        while (cursor.moveToNext()) {
            exams.add(fromCursor(cursor));
        }
        sqLiteDatabase.close();
        cursor.close();
        return exams;
    }

    public static ExamCountdown fromCursor(Cursor cursor) {
        ExamCountdown exam = new ExamCountdown();
        exam.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_EXAM_ID)));
        exam.setSubject(cursor.getString(cursor.getColumnIndexOrThrow(COL_EXAM_SUBJECT)));
        exam.setExamDate(cursor.getLong(cursor.getColumnIndexOrThrow(COL_EXAM_DATE)));
        exam.setColorKey(cursor.getString(cursor.getColumnIndexOrThrow(COL_EXAM_COLOR)));
        exam.setCreatedAt(cursor.getLong(cursor.getColumnIndexOrThrow(COL_EXAM_CREATED)));
        return exam;
    }
}
