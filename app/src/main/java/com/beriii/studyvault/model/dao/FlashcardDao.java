package com.beriii.studyvault.model.dao;

import static com.beriii.studyvault.utils.DataConstants.COL_CARD_BACK;
import static com.beriii.studyvault.utils.DataConstants.COL_CARD_DECK_ID;
import static com.beriii.studyvault.utils.DataConstants.COL_CARD_EASE;
import static com.beriii.studyvault.utils.DataConstants.COL_CARD_FRONT;
import static com.beriii.studyvault.utils.DataConstants.COL_CARD_ID;
import static com.beriii.studyvault.utils.DataConstants.COL_CARD_INTERVAL;
import static com.beriii.studyvault.utils.DataConstants.COL_CARD_NEXT_REVIEW;
import static com.beriii.studyvault.utils.DataConstants.COL_CARD_ORDER;
import static com.beriii.studyvault.utils.DataConstants.COL_CARD_REPS;
import static com.beriii.studyvault.utils.DataConstants.TABLE_FLASHCARDS;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Flashcard;

import java.util.ArrayList;
import java.util.List;

public class FlashcardDao {
    private final Database db;

    public FlashcardDao(Database db){
        this.db = db;
    }
    public long insert(Flashcard card) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = toContentValues(card);
        return sqLiteDatabase.insert(TABLE_FLASHCARDS, null, cv);
    }

    public int update(Flashcard card) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = toContentValues(card);
        return sqLiteDatabase.update(TABLE_FLASHCARDS, cv, COL_CARD_ID + "=?", new String[]{String.valueOf(card.getId())});
    }

    public int delete(long id) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        return sqLiteDatabase.delete(TABLE_FLASHCARDS, COL_CARD_ID + "=?", new String[]{String.valueOf(id)});
    }

    public List<Flashcard> getByDeckId(long deckId) {
        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
        List<Flashcard> cards = new ArrayList<>();
        Cursor cursor = sqLiteDatabase.query(TABLE_FLASHCARDS, null, COL_CARD_DECK_ID + "=?",
                new String[]{String.valueOf(deckId)}, null, null, COL_CARD_ORDER + " ASC");
        while (cursor.moveToNext()) {
            cards.add(fromCursor(cursor));
        }
        sqLiteDatabase.close();
        cursor.close();
        return cards;
    }

    public List<Flashcard> getDueCards(long deckId) {
        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
        List<Flashcard> cards = new ArrayList<>();
        long now = System.currentTimeMillis();
        Cursor cursor = sqLiteDatabase.query(TABLE_FLASHCARDS, null,
                COL_CARD_DECK_ID + "=? AND " + COL_CARD_NEXT_REVIEW + "<=?",
                new String[]{String.valueOf(deckId), String.valueOf(now)},
                null, null, COL_CARD_ORDER + " ASC");
        while (cursor.moveToNext()) {
            cards.add(fromCursor(cursor));
        }
        sqLiteDatabase.close();
        cursor.close();
        return cards;
    }

    public int getCountByDeck(long deckId) {
        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
        Cursor cursor = sqLiteDatabase.rawQuery("SELECT COUNT(*) FROM " + TABLE_FLASHCARDS
                + " WHERE " + COL_CARD_DECK_ID + "=?", new String[]{String.valueOf(deckId)});
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        sqLiteDatabase.close();
        cursor.close();
        return count;
    }

    public void deleteByDeckId(long deckId) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        sqLiteDatabase.delete(TABLE_FLASHCARDS, COL_CARD_DECK_ID + "=?", new String[]{String.valueOf(deckId)});
    }

    private ContentValues toContentValues(Flashcard card) {
        ContentValues cv = new ContentValues();
        cv.put(COL_CARD_DECK_ID, card.getDeckId());
        cv.put(COL_CARD_FRONT, card.getFront());
        cv.put(COL_CARD_BACK, card.getBack());
        cv.put(COL_CARD_ORDER, card.getCardOrder());
        cv.put(COL_CARD_EASE, card.getEaseFactor());
        cv.put(COL_CARD_INTERVAL, card.getIntervalDays());
        cv.put(COL_CARD_REPS, card.getRepetitions());
        cv.put(COL_CARD_NEXT_REVIEW, card.getNextReviewDate());
        return cv;
    }

    public static Flashcard fromCursor(Cursor cursor) {
        Flashcard card = new Flashcard();
        card.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_CARD_ID)));
        card.setDeckId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_CARD_DECK_ID)));
        card.setFront(cursor.getString(cursor.getColumnIndexOrThrow(COL_CARD_FRONT)));
        card.setBack(cursor.getString(cursor.getColumnIndexOrThrow(COL_CARD_BACK)));
        card.setCardOrder(cursor.getInt(cursor.getColumnIndexOrThrow(COL_CARD_ORDER)));
        card.setEaseFactor(cursor.getDouble(cursor.getColumnIndexOrThrow(COL_CARD_EASE)));
        card.setIntervalDays(cursor.getInt(cursor.getColumnIndexOrThrow(COL_CARD_INTERVAL)));
        card.setRepetitions(cursor.getInt(cursor.getColumnIndexOrThrow(COL_CARD_REPS)));
        card.setNextReviewDate(cursor.getLong(cursor.getColumnIndexOrThrow(COL_CARD_NEXT_REVIEW)));
        return card;
    }
}
