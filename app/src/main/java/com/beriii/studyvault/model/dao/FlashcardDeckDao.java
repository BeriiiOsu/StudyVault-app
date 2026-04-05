package com.beriii.studyvault.model.dao;

import static com.beriii.studyvault.utils.DataConstants.COL_DECK_CARD_COUNT;
import static com.beriii.studyvault.utils.DataConstants.COL_DECK_CREATED;
import static com.beriii.studyvault.utils.DataConstants.COL_DECK_ID;
import static com.beriii.studyvault.utils.DataConstants.COL_DECK_NAME;
import static com.beriii.studyvault.utils.DataConstants.COL_DECK_NOTE_ID;
import static com.beriii.studyvault.utils.DataConstants.TABLE_DECKS;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.FlashcardDeck;

import java.util.ArrayList;
import java.util.List;

public class FlashcardDeckDao {
    private final Database db;

    public FlashcardDeckDao (Database db){
        this.db = db;
    }
    public long insert(FlashcardDeck deck) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_DECK_NAME, deck.getName());
        cv.put(COL_DECK_NOTE_ID, deck.getNoteId() > 0 ? deck.getNoteId() : null);
        cv.put(COL_DECK_CARD_COUNT, deck.getCardCount());
        cv.put(COL_DECK_CREATED, deck.getCreatedAt());
        return sqLiteDatabase.insert(TABLE_DECKS, null, cv);
    }

    public int update(FlashcardDeck deck) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_DECK_NAME, deck.getName());
        cv.put(COL_DECK_NOTE_ID, deck.getNoteId() > 0 ? deck.getNoteId() : null);
        cv.put(COL_DECK_CARD_COUNT, deck.getCardCount());
        return sqLiteDatabase.update(TABLE_DECKS, cv, COL_DECK_ID + "=?", new String[]{String.valueOf(deck.getId())});
    }

    public int delete(long id) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        return sqLiteDatabase.delete(TABLE_DECKS, COL_DECK_ID + "=?", new String[]{String.valueOf(id)});
    }

    public FlashcardDeck getById(long id) {
        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
        Cursor cursor = sqLiteDatabase.query(TABLE_DECKS, null, COL_DECK_ID + "=?",
                new String[]{String.valueOf(id)}, null, null, null);
        FlashcardDeck deck = null;
        if (cursor.moveToFirst()) {
            deck = fromCursor(cursor);
        }
        sqLiteDatabase.close();
        cursor.close();
        return deck;
    }

    public List<FlashcardDeck> getAll() {
        SQLiteDatabase sqLiteDatabase = db.getReadableDatabase();
        List<FlashcardDeck> decks = new ArrayList<>();
        Cursor cursor = sqLiteDatabase.query(TABLE_DECKS, null, null, null, null, null, COL_DECK_CREATED + " DESC");
        while (cursor.moveToNext()) {
            decks.add(fromCursor(cursor));
        }
        sqLiteDatabase.close();
        cursor.close();
        return decks;
    }

    public void updateCardCount(long deckId, int count) {
        SQLiteDatabase sqLiteDatabase = db.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_DECK_CARD_COUNT, count);
        sqLiteDatabase.update(TABLE_DECKS, cv, COL_DECK_ID + "=?", new String[]{String.valueOf(deckId)});
    }

    public static FlashcardDeck fromCursor(Cursor cursor) {
        FlashcardDeck deck = new FlashcardDeck();
        deck.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_DECK_ID)));
        deck.setName(cursor.getString(cursor.getColumnIndexOrThrow(COL_DECK_NAME)));
        int noteIdx = cursor.getColumnIndexOrThrow(COL_DECK_NOTE_ID);
        deck.setNoteId(cursor.isNull(noteIdx) ? 0 : cursor.getLong(noteIdx));
        deck.setCardCount(cursor.getInt(cursor.getColumnIndexOrThrow(COL_DECK_CARD_COUNT)));
        deck.setCreatedAt(cursor.getLong(cursor.getColumnIndexOrThrow(COL_DECK_CREATED)));
        return deck;
    }
}
