package com.beriii.studyvault.utils;

import android.content.Context;

import com.beriii.studyvault.model.dao.FlashcardDeckDao;
import com.beriii.studyvault.model.dao.FolderDao;
import com.beriii.studyvault.model.dao.NoteDao;
import com.beriii.studyvault.model.db.Database;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.util.HashMap;
import java.util.Map;

public class JsonExporter {
    public static boolean export(Context context, OutputStream outputStream) {
        try {
            Database dbHelper = Database.getInstance(context);
            Gson gson = new GsonBuilder().setPrettyPrinting().create();

            Map<String, Object> data = new HashMap<>();
            data.put("version", 1);
            data.put("exported_at", System.currentTimeMillis());
            data.put("folders", new FolderDao(dbHelper).getAll());
//            data.put("tags", new TagDao(dbHelper).getAll());
            data.put("notes", new NoteDao(dbHelper).getAll());
            data.put("flashcard_decks", new FlashcardDeckDao(dbHelper).getAll());
//            data.put("quiz_results", new QuizResultDao(dbHelper).getAll());
//            data.put("pomodoro_sessions", new PomodoroSessionDao(dbHelper).getAll());
//            data.put("exam_countdowns", new ExamCountdownDao(dbHelper).getAll());
//            data.put("user_progress", new UserProgressDao(dbHelper).get());
//            data.put("achievements", new AchievementDao(dbHelper).getAll());

            OutputStreamWriter writer = new OutputStreamWriter(outputStream);
            gson.toJson(data, writer);
            writer.flush();
            writer.close();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
