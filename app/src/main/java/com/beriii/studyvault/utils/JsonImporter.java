package com.beriii.studyvault.utils;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import com.beriii.studyvault.model.dao.FlashcardDeckDao;
import com.beriii.studyvault.model.dao.FolderDao;
import com.beriii.studyvault.model.dao.NoteDao;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.FlashcardDeck;
import com.beriii.studyvault.model.entity.Folder;
import com.beriii.studyvault.model.entity.Note;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

public class JsonImporter {
    public static boolean importData(Context context, InputStream inputStream) {
        try {
            InputStreamReader reader = new InputStreamReader(inputStream);
            Gson gson = new Gson();
            Type type = new TypeToken<Map<String, Object>>(){}.getType();
            Map<String, Object> data = gson.fromJson(reader, type);
            reader.close();

            if (data == null || !data.containsKey("version")) {
                return false;
            }

            Database dbHelper = Database.getInstance(context);
            SQLiteDatabase db = dbHelper.getWritableDatabase();

            db.beginTransaction();
            try {
                // Import folders
                String foldersJson = gson.toJson(data.get("folders"));
                List<Folder> folders = gson.fromJson(foldersJson, new TypeToken<List<Folder>>(){}.getType());
                FolderDao folderDao = new FolderDao(dbHelper);
                if (folders != null) {
                    for (Folder f : folders) {
                        folderDao.insert(f);
                    }
                }

                // Import tags
//                String tagsJson = gson.toJson(data.get("tags"));
//                List<Tag> tags = gson.fromJson(tagsJson, new TypeToken<List<Tag>>(){}.getType());
//                TagDao tagDao = new TagDao(dbHelper);
//                if (tags != null) {
//                    for (Tag t : tags) {
//                        tagDao.insert(t);
//                    }
//                }

                // Import notes
                String notesJson = gson.toJson(data.get("notes"));
                List<Note> notes = gson.fromJson(notesJson, new TypeToken<List<Note>>(){}.getType());
                NoteDao noteDao = new NoteDao(dbHelper);
                if (notes != null) {
                    for (Note n : notes) {
                        noteDao.insert(n);
                    }
                }

                // Import flashcard decks
                String decksJson = gson.toJson(data.get("flashcard_decks"));
                List<FlashcardDeck> decks = gson.fromJson(decksJson, new TypeToken<List<FlashcardDeck>>(){}.getType());
                FlashcardDeckDao deckDao = new FlashcardDeckDao(dbHelper);
                if (decks != null) {
                    for (FlashcardDeck d : decks) {
                        deckDao.insert(d);
                    }
                }

                // Import exam countdowns
//                String examsJson = gson.toJson(data.get("exam_countdowns"));
//                List<ExamCountdown> exams = gson.fromJson(examsJson, new TypeToken<List<ExamCountdown>>(){}.getType());
//                ExamCountdownDao examDao = new ExamCountdownDao(dbHelper);
//                if (exams != null) {
//                    for (ExamCountdown e : exams) {
//                        examDao.insert(e);
//                    }
//                }

                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }

            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
