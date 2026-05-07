package com.beriii.studyvault.utils;

public class DataConstants {
    public static final int SPLASH_DELAY_MS = 1000;
    public static final int AUTO_SAVE_DELAY_MS = 3000;

    // Pref
    public static final String PREF_NAME = "STUDY_VAULT_PREF";
    public static final String THEME_MODE = "THEME_MODE";
    public static final String FONT_STYLE = "FONT_STYLE";
    public static final String KEY_NOTE_SORT = "NOTE_SORT";
    public static final String KEY_NOTE_LAYOUT = "NOTE_LAYOUT";
    public static final String NOTE_LAYOUT_GRID = "grid";
    public static final String NOTE_LAYOUT_LIST = "list";
    public static final String KEY_DISGUISE_ENABLED = "DISGUISE_ENABLED";
    public static final String KEY_DISPLAY_NAME = "DISPLAY_NAME";
    public static final String KEY_STUDY_AUTO_TTS = "STUDY_AUTO_TTS";
    public static final String KEY_STUDY_DEF_FIRST = "STUDY_DEF_FIRST";
    public static final String KEY_WORK_DURATION = "KEY_WORK_DURATION";
    public static final int DEFAULT_WORK_DURATION = 25;
    public static final String KEY_SHORT_BREAK = "KEY_SHORT_BREAK";
    public static final String KEY_LONG_BREAK = "KEY_LONG_BREAK";
    public static final int DEFAULT_SHORT_BREAK = 5;
    public static final int DEFAULT_LONG_BREAK = 15;

    // Authentication Activity
    public static final String AUTH_PURPOSE = "AUTH_PURPOSE";
    public static final String AUTH_UNLOCK_APP = "AUTH_UNLOCK_APP";
    public static final String AUTH_SETUP_PIN = "SETUP_PIN";
    public static final String KEY_PIN_HASH = "PIN_HASH";
    public static final String KEY_BIOMETRIC_ENABLED = "BIOMETRIC_ENABLED";
    public static final String KEY_LOCK_ENABLED = "LOCK_ENABLED";
    public static final String AUTH_CHANGE_PIN = "CHANGE_PIN";
    public static final String AUTH_HIDDEN_NOTES = "HIDDEN_NOTES";

    // INTENT EXTRA
    public static final String EXTRA_NOTE_ID = "EXTRA_NOTE_ID";
    public static final String EXTRA_AUTH_PURPOSE = "EXTRA_NOTE_PURPOSE";
    public static final String EXTRA_DECK_ID = "EXTRA_DECK_ID";
    public static final String EXTRA_PRESELECTED_FOLDER_ID = "EXTRA_PRESELECTED_FOLDER_ID";

    // Database
    public static final String DATABASE_NAME = "studyvault.db";
    public static final int DATABASE_VERSION = 5;

    // Trash auto-purge cutoff (30 days in milliseconds)
    public static final long TRASH_RETENTION_MS = 30L * 24L * 60L * 60L * 1000L;

    // Folder Table
    public static final String TABLE_FOLDERS = "folders";
    public static final String COL_FOLDER_ID = "id";
    public static final String COL_FOLDER_NAME = "name";
    public static final String COL_FOLDER_COLOR = "color_key";
    public static final String COL_FOLDER_ICON = "icon_name";
    public static final String COL_FOLDER_SORT = "sort_order";
    public static final String COL_FOLDER_HIDDEN = "is_hidden";
    public static final String COL_FOLDER_CREATED = "created_at";

    // Tags table
    public static final String TABLE_TAGS = "tags";
    public static final String COL_TAG_ID = "id";
    public static final String COL_TAG_NAME = "name";
    public static final String COL_TAG_COLOR = "color_hex";

    // Notes table
    public static final String TABLE_NOTES = "notes";
    public static final String COL_NOTE_ID = "id";
    public static final String COL_NOTE_TITLE = "title";
    public static final String COL_NOTE_BODY = "body";
    public static final String COL_NOTE_BODY_HTML = "body_html";
    public static final String COL_NOTE_FOLDER_ID = "folder_id";
    public static final String COL_NOTE_COLOR = "color_key";
    public static final String COL_NOTE_PINNED = "is_pinned";
    public static final String COL_NOTE_HIDDEN = "is_hidden";
    public static final String COL_NOTE_CREATED = "created_at";
    public static final String COL_NOTE_UPDATED = "updated_at";
    // v5 additions
    public static final String COL_NOTE_ARCHIVED = "is_archived";
    public static final String COL_NOTE_ARCHIVED_AT = "archived_at";
    public static final String COL_NOTE_TRASHED = "is_trashed";
    public static final String COL_NOTE_TRASHED_AT = "trashed_at";
    public static final String COL_NOTE_HAS_ATTACHMENTS = "has_attachments";
    public static final String COL_NOTE_HAS_CHECKLIST = "has_checklist";

    // Notes FTS table
    public static final String TABLE_NOTES_FTS = "notes_fts";

    // Note Attachments table (v5)
    public static final String TABLE_NOTE_ATTACHMENTS = "note_attachments";
    public static final String COL_AT_ID = "attachment_id";
    public static final String COL_AT_NOTE_ID = "note_id";
    public static final String COL_AT_TYPE = "type";
    public static final String COL_AT_FILE_PATH = "file_path";
    public static final String COL_AT_MIME_TYPE = "mime_type";
    public static final String COL_AT_FILE_SIZE = "file_size";
    public static final String COL_AT_DURATION_MS = "duration_ms";
    public static final String COL_AT_WIDTH = "width";
    public static final String COL_AT_HEIGHT = "height";
    public static final String COL_AT_THUMBNAIL_PATH = "thumbnail_path";
    public static final String COL_AT_SORT_ORDER = "sort_order";
    public static final String COL_AT_CREATED = "created_at";

    // Attachment type values
    public static final String ATTACHMENT_TYPE_IMAGE = "image";
    public static final String ATTACHMENT_TYPE_AUDIO = "audio";
    public static final String ATTACHMENT_TYPE_DRAWING = "drawing";

    // Auth purpose for trash deletion
    public static final String AUTH_TRASH_NOTES = "TRASH_NOTES";

    // Note-Tag cross reference
    public static final String TABLE_NOTE_TAGS = "note_tag_cross_ref";
    public static final String COL_NT_NOTE_ID = "note_id";
    public static final String COL_NT_TAG_ID = "tag_id";

    // Flashcard Decks table
    public static final String TABLE_DECKS = "flashcard_decks";
    public static final String COL_DECK_ID = "id";
    public static final String COL_DECK_NAME = "name";
    public static final String COL_DECK_NOTE_ID = "note_id";
    public static final String COL_DECK_CARD_COUNT = "card_count";
    public static final String COL_DECK_CREATED = "created_at";

    // Flashcards table
    public static final String TABLE_FLASHCARDS = "flashcards";
    public static final String COL_CARD_ID = "id";
    public static final String COL_CARD_DECK_ID = "deck_id";
    public static final String COL_CARD_FRONT = "front";
    public static final String COL_CARD_BACK = "back";
    public static final String COL_CARD_ORDER = "card_order";
    public static final String COL_CARD_EASE = "ease_factor";
    public static final String COL_CARD_INTERVAL = "interval_days";
    public static final String COL_CARD_REPS = "repetitions";
    public static final String COL_CARD_NEXT_REVIEW = "next_review_date";

    // Quiz Results table
    public static final String TABLE_QUIZ_RESULTS = "quiz_results";
    public static final String COL_QUIZ_ID = "id";
    public static final String COL_QUIZ_DECK_ID = "deck_id";
    public static final String COL_QUIZ_SCORE = "score";
    public static final String COL_QUIZ_TOTAL = "total_questions";
    public static final String COL_QUIZ_TIME = "time_taken_sec";
    public static final String COL_QUIZ_DATE = "date_taken";

    // User Progress table
    public static final String TABLE_USER_PROGRESS = "user_progress";
    public static final String COL_UP_ID = "id";
    public static final String COL_UP_XP = "xp";
    public static final String COL_UP_LEVEL = "level";
    public static final String COL_UP_STREAK = "current_streak";
    public static final String COL_UP_LONGEST_STREAK = "longest_streak";
    public static final String COL_UP_LAST_STUDY = "last_study_date";
    public static final String COL_UP_TOTAL_NOTES = "total_notes";
    public static final String COL_UP_TOTAL_QUIZZES = "total_quizzes";
    public static final String COL_UP_TOTAL_POMODOROS = "total_pomodoros";
    // v3 additions
    public static final String COL_UP_TOTAL_DECKS = "total_decks";
    public static final String COL_UP_TOTAL_PERFECT_QUIZZES = "total_perfect_quizzes";

    // Achievements table
    public static final String TABLE_ACHIEVEMENTS = "achievements";
    public static final String COL_ACH_ID = "id";
    public static final String COL_ACH_KEY = "ach_key";
    public static final String COL_ACH_NAME = "name";
    public static final String COL_ACH_DESC = "description";
    public static final String COL_ACH_ICON = "icon_name";
    public static final String COL_ACH_XP = "xp_reward";
    public static final String COL_ACH_UNLOCKED = "is_unlocked";
    public static final String COL_ACH_UNLOCKED_AT = "unlocked_at";

    // Pomodoro Sessions table
    public static final String TABLE_POMODORO = "pomodoro_sessions";
    public static final String COL_POMO_ID = "id";
    public static final String COL_POMO_DURATION = "duration_minutes";
    public static final String COL_POMO_TYPE = "type";
    public static final String COL_POMO_COMPLETED = "completed_at";

    // Exam Countdowns table
    public static final String TABLE_EXAMS = "exam_countdowns";
    public static final String COL_EXAM_ID = "id";
    public static final String COL_EXAM_SUBJECT = "subject";
    public static final String COL_EXAM_DATE = "exam_date";
    public static final String COL_EXAM_COLOR = "color_key";
    public static final String COL_EXAM_CREATED = "created_at";
}