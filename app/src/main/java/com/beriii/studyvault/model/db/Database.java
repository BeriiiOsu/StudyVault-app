package com.beriii.studyvault.model.db;

import static com.beriii.studyvault.utils.DataConstants.*;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

public class Database extends SQLiteOpenHelper {

    private static volatile Database INSTANCE;

    public Database(@Nullable Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    public static Database getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (Database.class) {
                if (INSTANCE == null) {
                    INSTANCE = new Database(context.getApplicationContext());
                }
            }
        }
        return INSTANCE;
    }

    // Lifecycle

    @Override
    public void onCreate(SQLiteDatabase db) {
        createTables(db);
        createFtsTables(db);
        createIndexes(db);
        seedAchievements(db);
        seedUserProgress(db);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        db.execSQL("PRAGMA foreign_keys = ON;");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NOTES_FTS);
        db.execSQL("DROP TRIGGER IF EXISTS notes_ai");
        db.execSQL("DROP TRIGGER IF EXISTS notes_ad");
        db.execSQL("DROP TRIGGER IF EXISTS notes_au");
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_POMODORO);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EXAMS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NOTE_TAGS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NOTES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_FOLDERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TAGS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_FLASHCARDS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_DECKS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_QUIZ_RESULTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USER_PROGRESS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ACHIEVEMENTS);
        onCreate(db);
    }

    // Table creation

    private void createTables(SQLiteDatabase db) {

        // Folders
        db.execSQL("CREATE TABLE " + TABLE_FOLDERS + " ("
                + COL_FOLDER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_FOLDER_NAME + " TEXT NOT NULL, "
                + COL_FOLDER_COLOR + " TEXT DEFAULT 'default', "
                + COL_FOLDER_ICON + " TEXT DEFAULT 'ic_folder', "
                + COL_FOLDER_SORT + " INTEGER DEFAULT 0, "
                + COL_FOLDER_HIDDEN + " INTEGER NOT NULL DEFAULT 0, "
                + COL_FOLDER_CREATED + " INTEGER NOT NULL"
                + ");");

        // Tags
        db.execSQL("CREATE TABLE " + TABLE_TAGS + " ("
                + COL_TAG_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TAG_NAME + " TEXT NOT NULL UNIQUE, "
                + COL_TAG_COLOR + " TEXT NOT NULL DEFAULT '#FF42A5F5'"
                + ");");

        // Notes
        db.execSQL("CREATE TABLE " + TABLE_NOTES + " ("
                + COL_NOTE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_NOTE_TITLE + " TEXT, "
                + COL_NOTE_BODY + " TEXT, "
                + COL_NOTE_BODY_HTML + " TEXT, "
                + COL_NOTE_FOLDER_ID + " INTEGER, "
                + COL_NOTE_COLOR + " TEXT DEFAULT 'default', "
                + COL_NOTE_PINNED + " INTEGER NOT NULL DEFAULT 0, "
                + COL_NOTE_HIDDEN + " INTEGER NOT NULL DEFAULT 0, "
                + COL_NOTE_CREATED + " INTEGER NOT NULL, "
                + COL_NOTE_UPDATED + " INTEGER NOT NULL, "
                + "FOREIGN KEY(" + COL_NOTE_FOLDER_ID + ") REFERENCES " + TABLE_FOLDERS + "(" + COL_FOLDER_ID + ") ON DELETE SET NULL"
                + ");");

        // Note-Tag cross ref
        db.execSQL("CREATE TABLE " + TABLE_NOTE_TAGS + " ("
                + COL_NT_NOTE_ID + " INTEGER NOT NULL, "
                + COL_NT_TAG_ID + " INTEGER NOT NULL, "
                + "PRIMARY KEY(" + COL_NT_NOTE_ID + ", " + COL_NT_TAG_ID + "), "
                + "FOREIGN KEY(" + COL_NT_NOTE_ID + ") REFERENCES " + TABLE_NOTES + "(" + COL_NOTE_ID + ") ON DELETE CASCADE, "
                + "FOREIGN KEY(" + COL_NT_TAG_ID + ") REFERENCES " + TABLE_TAGS + "(" + COL_TAG_ID + ") ON DELETE CASCADE"
                + ");");

        // Flashcard Decks
        db.execSQL("CREATE TABLE " + TABLE_DECKS + " ("
                + COL_DECK_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_DECK_NAME + " TEXT NOT NULL, "
                + COL_DECK_NOTE_ID + " INTEGER, "
                + COL_DECK_CARD_COUNT + " INTEGER NOT NULL DEFAULT 0, "
                + COL_DECK_CREATED + " INTEGER NOT NULL, "
                + "FOREIGN KEY(" + COL_DECK_NOTE_ID + ") REFERENCES " + TABLE_NOTES + "(" + COL_NOTE_ID + ") ON DELETE SET NULL"
                + ");");

        // Flashcards
        db.execSQL("CREATE TABLE " + TABLE_FLASHCARDS + " ("
                + COL_CARD_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_CARD_DECK_ID + " INTEGER NOT NULL, "
                + COL_CARD_FRONT + " TEXT NOT NULL, "
                + COL_CARD_BACK + " TEXT NOT NULL, "
                + COL_CARD_ORDER + " INTEGER NOT NULL DEFAULT 0, "
                + COL_CARD_EASE + " REAL NOT NULL DEFAULT 2.5, "
                + COL_CARD_INTERVAL + " INTEGER NOT NULL DEFAULT 0, "
                + COL_CARD_REPS + " INTEGER NOT NULL DEFAULT 0, "
                + COL_CARD_NEXT_REVIEW + " INTEGER NOT NULL DEFAULT 0, "
                + "FOREIGN KEY(" + COL_CARD_DECK_ID + ") REFERENCES " + TABLE_DECKS + "(" + COL_DECK_ID + ") ON DELETE CASCADE"
                + ");");

        // Quiz Results
        db.execSQL("CREATE TABLE " + TABLE_QUIZ_RESULTS + " ("
                + COL_QUIZ_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_QUIZ_DECK_ID + " INTEGER NOT NULL, "
                + COL_QUIZ_SCORE + " INTEGER NOT NULL, "
                + COL_QUIZ_TOTAL + " INTEGER NOT NULL, "
                + COL_QUIZ_TIME + " INTEGER NOT NULL DEFAULT 0, "
                + COL_QUIZ_DATE + " INTEGER NOT NULL, "
                + "FOREIGN KEY(" + COL_QUIZ_DECK_ID + ") REFERENCES " + TABLE_DECKS + "(" + COL_DECK_ID + ") ON DELETE CASCADE"
                + ");");

        // User Progress (v3 adds total_decks + total_perfect_quizzes)
        db.execSQL("CREATE TABLE " + TABLE_USER_PROGRESS + " ("
                + COL_UP_ID + " INTEGER PRIMARY KEY, "
                + COL_UP_XP + " INTEGER NOT NULL DEFAULT 0, "
                + COL_UP_LEVEL + " INTEGER NOT NULL DEFAULT 1, "
                + COL_UP_STREAK + " INTEGER NOT NULL DEFAULT 0, "
                + COL_UP_LONGEST_STREAK + " INTEGER NOT NULL DEFAULT 0, "
                + COL_UP_LAST_STUDY + " INTEGER NOT NULL DEFAULT 0, "
                + COL_UP_TOTAL_NOTES + " INTEGER NOT NULL DEFAULT 0, "
                + COL_UP_TOTAL_QUIZZES + " INTEGER NOT NULL DEFAULT 0, "
                + COL_UP_TOTAL_POMODOROS + " INTEGER NOT NULL DEFAULT 0, "
                + COL_UP_TOTAL_DECKS + " INTEGER NOT NULL DEFAULT 0, "
                + COL_UP_TOTAL_PERFECT_QUIZZES + " INTEGER NOT NULL DEFAULT 0"
                + ");");

        // Achievements
        db.execSQL("CREATE TABLE " + TABLE_ACHIEVEMENTS + " ("
                + COL_ACH_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_ACH_KEY + " TEXT NOT NULL UNIQUE, "
                + COL_ACH_NAME + " TEXT NOT NULL, "
                + COL_ACH_DESC + " TEXT NOT NULL, "
                + COL_ACH_ICON + " TEXT DEFAULT 'ic_trophy', "
                + COL_ACH_XP + " INTEGER NOT NULL DEFAULT 0, "
                + COL_ACH_UNLOCKED + " INTEGER NOT NULL DEFAULT 0, "
                + COL_ACH_UNLOCKED_AT + " INTEGER NOT NULL DEFAULT 0"
                + ");");

        // Pomodoro Sessions
        db.execSQL("CREATE TABLE " + TABLE_POMODORO + " ("
                + COL_POMO_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_POMO_DURATION + " INTEGER NOT NULL, "
                + COL_POMO_TYPE + " TEXT NOT NULL, "
                + COL_POMO_COMPLETED + " INTEGER NOT NULL"
                + ");");

        // Exam Countdowns
        db.execSQL("CREATE TABLE " + TABLE_EXAMS + " ("
                + COL_EXAM_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_EXAM_SUBJECT + " TEXT NOT NULL, "
                + COL_EXAM_DATE + " INTEGER NOT NULL, "
                + COL_EXAM_COLOR + " TEXT DEFAULT 'default', "
                + COL_EXAM_CREATED + " INTEGER NOT NULL"
                + ");");
    }

    private void createFtsTables(SQLiteDatabase db) {
        db.execSQL("CREATE VIRTUAL TABLE " + TABLE_NOTES_FTS
                + " USING fts4(" + COL_NOTE_TITLE + ", " + COL_NOTE_BODY + ");");

        db.execSQL("CREATE TRIGGER notes_ai AFTER INSERT ON " + TABLE_NOTES + " BEGIN "
                + "INSERT INTO " + TABLE_NOTES_FTS + "(docid, " + COL_NOTE_TITLE + ", " + COL_NOTE_BODY + ") "
                + "VALUES (new." + COL_NOTE_ID + ", new." + COL_NOTE_TITLE + ", new." + COL_NOTE_BODY + "); "
                + "END;");

        db.execSQL("CREATE TRIGGER notes_ad AFTER DELETE ON " + TABLE_NOTES + " BEGIN "
                + "DELETE FROM " + TABLE_NOTES_FTS + " WHERE docid = old." + COL_NOTE_ID + "; "
                + "END;");

        db.execSQL("CREATE TRIGGER notes_au AFTER UPDATE ON " + TABLE_NOTES + " BEGIN "
                + "DELETE FROM " + TABLE_NOTES_FTS + " WHERE docid = old." + COL_NOTE_ID + "; "
                + "INSERT INTO " + TABLE_NOTES_FTS + "(docid, " + COL_NOTE_TITLE + ", " + COL_NOTE_BODY + ") "
                + "VALUES (new." + COL_NOTE_ID + ", new." + COL_NOTE_TITLE + ", new." + COL_NOTE_BODY + "); "
                + "END;");
    }

    private void createIndexes(SQLiteDatabase db) {
        db.execSQL("CREATE INDEX idx_notes_folder  ON " + TABLE_NOTES + "(" + COL_NOTE_FOLDER_ID + ");");
        db.execSQL("CREATE INDEX idx_notes_pinned  ON " + TABLE_NOTES + "(" + COL_NOTE_PINNED + ");");
        db.execSQL("CREATE INDEX idx_notes_hidden  ON " + TABLE_NOTES + "(" + COL_NOTE_HIDDEN + ");");
        db.execSQL("CREATE INDEX idx_cards_deck    ON " + TABLE_FLASHCARDS + "(" + COL_CARD_DECK_ID + ");");
        db.execSQL("CREATE INDEX idx_cards_review  ON " + TABLE_FLASHCARDS + "(" + COL_CARD_NEXT_REVIEW + ");");
        db.execSQL("CREATE INDEX idx_quiz_deck     ON " + TABLE_QUIZ_RESULTS + "(" + COL_QUIZ_DECK_ID + ");");
    }

    // ── Seeding ────────────────────────────────────────────────────────────────

    private void seedUserProgress(SQLiteDatabase db) {
        ContentValues cv = new ContentValues();
        cv.put(COL_UP_ID, 1);
        cv.put(COL_UP_XP, 0);
        cv.put(COL_UP_LEVEL, 1);
        cv.put(COL_UP_STREAK, 0);
        cv.put(COL_UP_LONGEST_STREAK, 0);
        cv.put(COL_UP_LAST_STUDY, 0);
        cv.put(COL_UP_TOTAL_NOTES, 0);
        cv.put(COL_UP_TOTAL_QUIZZES, 0);
        cv.put(COL_UP_TOTAL_POMODOROS, 0);
        cv.put(COL_UP_TOTAL_DECKS, 0);
        cv.put(COL_UP_TOTAL_PERFECT_QUIZZES, 0);
        db.insert(TABLE_USER_PROGRESS, null, cv);
    }

    private void seedAchievements(SQLiteDatabase db) {
        // ── NOTES (7) ──────────────────────────────────────────────────────────
        ins(db, "first_note",         "First Step",           "Create your first note",                          "ic_note",        10);
        ins(db, "five_notes",         "Taking Notes",         "Create 5 notes",                                  "ic_note",        10);
        ins(db, "ten_notes",          "Note Taker",           "Create 10 notes",                                 "ic_note",        25);
        ins(db, "fifty_notes",        "Scribe",               "Create 50 notes",                                 "ic_note",        50);
        ins(db, "hundred_notes",      "Author",               "Create 100 notes",                                "ic_note",       100);
        ins(db, "two_hundred_notes",  "Librarian",            "Create 200 notes",                                "ic_note",       200);
        ins(db, "five_hundred_notes", "Encyclopedia",         "Create 500 notes — a true knowledge vault",       "ic_note",       500);

        // ── NOTE ACTIONS (3) ───────────────────────────────────────────────────
        ins(db, "pinned_note",        "Priority Setter",      "Pin your first note",                             "ic_pin",          5);
        ins(db, "hidden_note",        "Secret Keeper",        "Hide your first note",                            "ic_hide",        10);
        ins(db, "note_with_folder",   "Organizer",            "Organize a note in a folder",                     "ic_note",        10);

        // ── FLASHCARDS (6) ─────────────────────────────────────────────────────
        ins(db, "first_deck",         "Card Starter",         "Create your first flashcard deck",                "ic_flashcard",   10);
        ins(db, "five_decks",         "Deck Builder",         "Create 5 flashcard decks",                        "ic_flashcard",   30);
        ins(db, "ten_decks",          "Card Master",          "Create 10 flashcard decks",                       "ic_flashcard",   60);
        ins(db, "ai_flashcards",      "AI Flashcards",        "Generate flashcards with AI",                     "ic_flashcard",   20);
        ins(db, "study_complete",     "Full Session",         "Finish studying all cards in a deck",             "ic_flashcard",   15);
        ins(db, "ai_scan",            "AI Scholar",           "Scan a document or image with AI",                "ic_camera",      15);

        // ── QUIZZES (10) ───────────────────────────────────────────────────────
        ins(db, "first_quiz",         "Quiz Beginner",        "Complete your first quiz",                        "ic_trophy",      15);
        ins(db, "five_quizzes",       "Quiz Explorer",        "Complete 5 quizzes",                              "ic_trophy",      25);
        ins(db, "ten_quizzes",        "Quiz Enthusiast",      "Complete 10 quizzes",                             "ic_trophy",      50);
        ins(db, "fifty_quizzes",      "Quiz Champion",        "Complete 50 quizzes",                             "ic_trophy",     150);
        ins(db, "hundred_quizzes",    "Quiz Legend",          "Complete 100 quizzes",                            "ic_trophy",     300);
        ins(db, "perfect_quiz",       "Perfect Score",        "Get 100% on a quiz",                              "ic_trophy",      50);
        ins(db, "five_perfect",       "Five Stars",           "Earn 5 perfect quiz scores",                      "ic_trophy",     100);
        ins(db, "ten_perfect",        "Perfectionist",        "Earn 10 perfect quiz scores",                     "ic_trophy",     200);
        ins(db, "speed_quiz",         "Speed Demon",          "Complete a quiz (3+ questions) in under 60s",     "ic_timer",       40);

        // ── POMODORO (7) ───────────────────────────────────────────────────────
        ins(db, "first_pomodoro",     "Time Manager",         "Complete your first Pomodoro session",            "ic_timer",       10);
        ins(db, "five_pomodoros",     "Focus Finder",         "Complete 5 Pomodoro sessions",                    "ic_timer",       20);
        ins(db, "ten_pomodoros",      "Focus Master",         "Complete 10 Pomodoro sessions",                   "ic_timer",       30);
        ins(db, "fifty_pomodoros",    "Deep Worker",          "Complete 50 Pomodoro sessions",                   "ic_timer",      100);
        ins(db, "hundred_pomodoros",  "Zen Master",           "Complete 100 Pomodoro sessions",                  "ic_timer",      250);
        ins(db, "two_fifty_pomodoros","Flow State",           "Complete 250 Pomodoro sessions — pure focus",     "ic_timer",      500);
        ins(db, "marathon",           "Marathon Runner",      "Complete 4 Pomodoro sessions in a single day",    "ic_timer",       50);

        // ── EXAM ──────────────────────────────────────────────────────────────
        ins(db, "exam_added",         "Exam Ready",           "Add your first exam countdown",                   "ic_timer",       10);

        // ── STREAKS (8) ───────────────────────────────────────────────────────
        ins(db, "streak_3",           "Getting Started",      "Maintain a 3-day study streak",                   "ic_streak_fire", 15);
        ins(db, "streak_5",           "Momentum",             "Maintain a 5-day study streak",                   "ic_streak_fire", 20);
        ins(db, "streak_7",           "Week Warrior",         "Maintain a 7-day study streak",                   "ic_streak_fire", 30);
        ins(db, "streak_14",          "Two-Week Streak",      "Maintain a 14-day study streak",                  "ic_streak_fire", 50);
        ins(db, "streak_30",          "Monthly Master",       "Maintain a 30-day study streak",                  "ic_streak_fire",100);
        ins(db, "streak_60",          "Iron Will",            "Maintain a 60-day study streak",                  "ic_streak_fire",200);
        ins(db, "streak_100",         "Centurion",            "Maintain a 100-day study streak",                 "ic_streak_fire",500);
        ins(db, "streak_365",         "Year-Round Scholar",   "Maintain a full 365-day study streak",            "ic_streak_fire",2000);

        // ── LEVELS (7) ────────────────────────────────────────────────────────
        ins(db, "level_5",            "Rising Star",          "Reach level 5",                                   "ic_trophy",      25);
        ins(db, "level_10",           "Scholar",              "Reach level 10",                                  "ic_trophy",      50);
        ins(db, "level_15",           "Experienced",          "Reach level 15",                                  "ic_trophy",      75);
        ins(db, "level_20",           "Sage",                 "Reach level 20",                                  "ic_trophy",     100);
        ins(db, "level_25",           "Expert",               "Reach level 25",                                  "ic_trophy",     150);
        ins(db, "level_50",           "Master",               "Reach level 50 — a true expert",                  "ic_trophy",     300);
        ins(db, "level_100",          "Grandmaster",          "Reach level 100 — legendary status",              "ic_trophy",    1000);

        // ── TIME & MISC (4) ───────────────────────────────────────────────────
        ins(db, "early_bird",         "Early Bird",           "Study before 7 AM",                               "ic_streak_fire", 25);
        ins(db, "night_owl",          "Night Owl",            "Study after 11 PM",                               "ic_streak_fire", 25);
        ins(db, "weekend_warrior",    "Weekend Warrior",      "Study on a Saturday or Sunday",                   "ic_streak_fire", 15);
        ins(db, "data_exported",      "Data Guardian",        "Export your data for the first time",             "ic_note",        10);
        // ─────────────────────────────────────────────────────────────────────
        // Total: 7+3+6+10+7+1+8+7+4 = 53 achievements
    }

    private void ins(SQLiteDatabase db, String key, String name, String desc, String icon, int xp) {
        ContentValues cv = new ContentValues();
        cv.put(COL_ACH_KEY, key);
        cv.put(COL_ACH_NAME, name);
        cv.put(COL_ACH_DESC, desc);
        cv.put(COL_ACH_ICON, icon);
        cv.put(COL_ACH_XP, xp);
        cv.put(COL_ACH_UNLOCKED, 0);
        cv.put(COL_ACH_UNLOCKED_AT, 0);
        db.insert(TABLE_ACHIEVEMENTS, null, cv);
    }
}