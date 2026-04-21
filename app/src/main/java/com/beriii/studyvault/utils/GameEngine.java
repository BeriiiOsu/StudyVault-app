package com.beriii.studyvault.utils;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.beriii.studyvault.model.dao.AchievementDao;
import com.beriii.studyvault.model.dao.PomodoroSessionDao;
import com.beriii.studyvault.model.dao.UserProgressDao;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Achievement;
import com.beriii.studyvault.model.entity.UserProgress;

import java.util.Calendar;

public class GameEngine {

    public static final int XP_NOTE_CREATED = 5;
    public static final int XP_NOTE_AI_BONUS = 5;
    public static final int XP_NOTE_PINNED = 2;
    public static final int XP_NOTE_HIDDEN = 2;
    public static final int XP_FOLDER = 2;
    public static final int XP_NOTE_ARCHIVED = 3;
    public static final int XP_BULK_ACTION = 4;
    public static final int XP_FIRST_ATTACHMENT = 5;
    public static final int XP_FIRST_CHECKLIST = 3;
    public static final int XP_QUIZ = 10;
    public static final int XP_QUIZ_PERFECT = 25;
    public static final int XP_QUIZ_HIGH = 5;
    public static final int XP_POMODORO = 15;
    public static final int XP_DECK = 10;
    public static final int XP_AI_DECK_BONUS = 5;
    public static final int XP_STUDY_SESSION = 10;
    public static final int XP_EXAM = 5;
    public static final int XP_EXPORT = 5;
    public static final int XP_AI_SCAN = 5;


    public static void onNoteCreated(Context ctx, boolean isAi) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            UserProgressDao ud = ud(ctx);
            AchievementDao ad = ad(ctx);
            ud.incrementNotes();
            UserProgress up = ud.addXp(XP_NOTE_CREATED + (isAi ? XP_NOTE_AI_BONUS : 0));
            up = ud.updateStreak();
            checkNoteAchievements(ctx, ad, up);
            if (isAi) tryUnlock(ctx, ad, up, "ai_scan");
            checkTimeAchievements(ctx, ad, up);
            checkStreakAchievements(ctx, ad, up);
            checkLevelAchievements(ctx, ad, up);
        });
    }

    public static void onNotePinned(Context ctx) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            UserProgress up = ud(ctx).addXp(XP_NOTE_PINNED);
            ud(ctx).updateStreak();
            tryUnlock(ctx, ad(ctx), up, "pinned_note");
        });
    }

    public static void onNoteHidden(Context ctx) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            UserProgress up = ud(ctx).addXp(XP_NOTE_HIDDEN);
            tryUnlock(ctx, ad(ctx), up, "hidden_note");
        });
    }

    public static void onNoteOrganized(Context ctx) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            UserProgress up = ud(ctx).addXp(XP_FOLDER);
            tryUnlock(ctx, ad(ctx), up, "note_with_folder");
        });
    }

    public static void onNoteArchived(Context ctx) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            UserProgress up = ud(ctx).addXp(XP_NOTE_ARCHIVED);
            tryUnlock(ctx, ad(ctx), up, "first_archive");
        });
    }
    public static void onNoteTrashed(Context ctx) {
    }

    public static void onBulkAction(Context ctx, int count) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            UserProgress up = ud(ctx).addXp(XP_BULK_ACTION);
            if (count >= 5) tryUnlock(ctx, ad(ctx), up, "bulk_master");
        });
    }

    public static void onFirstMediaAttachment(Context ctx) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            UserProgress up = ud(ctx).addXp(XP_FIRST_ATTACHMENT);
            tryUnlock(ctx, ad(ctx), up, "first_attachment");
        });
    }

    public static void onFirstChecklist(Context ctx) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            UserProgress up = ud(ctx).addXp(XP_FIRST_CHECKLIST);
            tryUnlock(ctx, ad(ctx), up, "first_checklist");
        });
    }

    public static void onQuizCompleted(Context ctx, int score, int total, int timeSec) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            UserProgressDao ud = ud(ctx);
            AchievementDao ad = ad(ctx);
            ud.incrementQuizzes();
            boolean perfect = (total > 0 && score == total);
            boolean high    = (!perfect && total > 0 && score * 100 / total >= 80);
            int xp = XP_QUIZ + (perfect ? XP_QUIZ_PERFECT : high ? XP_QUIZ_HIGH : 0);
            if (perfect) ud.incrementPerfectQuizzes();
            UserProgress up = ud.addXp(xp);
            up = ud.updateStreak();
            checkQuizAchievements(ctx, ad, up, perfect, timeSec, total);
            checkStreakAchievements(ctx, ad, up);
            checkTimeAchievements(ctx, ad, up);
            checkLevelAchievements(ctx, ad, up);
        });
    }

    public static void onPomodoroCompleted(Context ctx) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            UserProgressDao ud = ud(ctx);
            AchievementDao ad = ad(ctx);
            ud.incrementPomodoros();
            UserProgress up = ud.addXp(XP_POMODORO);
            up = ud.updateStreak();
            int today = new PomodoroSessionDao(Database.getInstance(ctx)).getTodayWorkSessions();
            checkPomodoroAchievements(ctx, ad, up, today);
            checkStreakAchievements(ctx, ad, up);
            checkTimeAchievements(ctx, ad, up);
            checkLevelAchievements(ctx, ad, up);
        });
    }

    public static void onDeckCreated(Context ctx, boolean isAi) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            UserProgressDao ud = ud(ctx);
            AchievementDao ad = ad(ctx);
            ud.incrementDecks();
            UserProgress up = ud.addXp(XP_DECK + (isAi ? XP_AI_DECK_BONUS : 0));
            up = ud.updateStreak();
            checkDeckAchievements(ctx, ad, up, isAi);
            checkLevelAchievements(ctx, ad, up);
        });
    }

    public static void onStudySessionComplete(Context ctx) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            UserProgressDao ud = ud(ctx);
            AchievementDao ad = ad(ctx);
            UserProgress up = ud.addXp(XP_STUDY_SESSION);
            up = ud.updateStreak();
            tryUnlock(ctx, ad, up, "study_complete");
            checkStreakAchievements(ctx, ad, up);
            checkLevelAchievements(ctx, ad, up);
        });
    }

    public static void onExamAdded(Context ctx) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            UserProgress up = ud(ctx).addXp(XP_EXAM);
            tryUnlock(ctx, ad(ctx), up, "exam_added");
        });
    }

    public static void onDataExported(Context ctx) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            UserProgress up = ud(ctx).addXp(XP_EXPORT);
            tryUnlock(ctx, ad(ctx), up, "data_exported");
        });
    }

    public static void onAiScan(Context ctx) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            UserProgress up = ud(ctx).addXp(XP_AI_SCAN);
            tryUnlock(ctx, ad(ctx), up, "ai_scan");
        });
    }


    private static void checkNoteAchievements(Context ctx, AchievementDao ad, UserProgress up) {
        int n = up.getTotalNotes();
        if (n >= 1)   tryUnlock(ctx, ad, up, "first_note");
        if (n >= 5)   tryUnlock(ctx, ad, up, "five_notes");
        if (n >= 10)  tryUnlock(ctx, ad, up, "ten_notes");
        if (n >= 50)  tryUnlock(ctx, ad, up, "fifty_notes");
        if (n >= 100) tryUnlock(ctx, ad, up, "hundred_notes");
        if (n >= 200) tryUnlock(ctx, ad, up, "two_hundred_notes");
        if (n >= 500) tryUnlock(ctx, ad, up, "five_hundred_notes");
    }

    private static void checkQuizAchievements(Context ctx, AchievementDao ad, UserProgress up,
                                              boolean perfect, int timeSec, int total) {
        int q = up.getTotalQuizzes();
        if (q >= 1)   tryUnlock(ctx, ad, up, "first_quiz");
        if (q >= 5)   tryUnlock(ctx, ad, up, "five_quizzes");
        if (q >= 10)  tryUnlock(ctx, ad, up, "ten_quizzes");
        if (q >= 50)  tryUnlock(ctx, ad, up, "fifty_quizzes");
        if (q >= 100) tryUnlock(ctx, ad, up, "hundred_quizzes");
        if (perfect) {
            tryUnlock(ctx, ad, up, "perfect_quiz");
            int pq = up.getTotalPerfectQuizzes();
            if (pq >= 5)  tryUnlock(ctx, ad, up, "five_perfect");
            if (pq >= 10) tryUnlock(ctx, ad, up, "ten_perfect");
        }
        if (timeSec > 0 && timeSec <= 60 && total >= 3)
            tryUnlock(ctx, ad, up, "speed_quiz");
    }

    private static void checkPomodoroAchievements(Context ctx, AchievementDao ad,
                                                  UserProgress up, int todaySessions) {
        int p = up.getTotalPomodoros();
        if (p >= 1)   tryUnlock(ctx, ad, up, "first_pomodoro");
        if (p >= 5)   tryUnlock(ctx, ad, up, "five_pomodoros");
        if (p >= 10)  tryUnlock(ctx, ad, up, "ten_pomodoros");
        if (p >= 50)  tryUnlock(ctx, ad, up, "fifty_pomodoros");
        if (p >= 100) tryUnlock(ctx, ad, up, "hundred_pomodoros");
        if (p >= 250) tryUnlock(ctx, ad, up, "two_fifty_pomodoros");
        if (todaySessions >= 4) tryUnlock(ctx, ad, up, "marathon");
    }

    private static void checkDeckAchievements(Context ctx, AchievementDao ad,
                                              UserProgress up, boolean isAi) {
        int d = up.getTotalDecks();
        if (d >= 1)  tryUnlock(ctx, ad, up, "first_deck");
        if (d >= 5)  tryUnlock(ctx, ad, up, "five_decks");
        if (d >= 10) tryUnlock(ctx, ad, up, "ten_decks");
        if (isAi)    tryUnlock(ctx, ad, up, "ai_flashcards");
    }

    private static void checkStreakAchievements(Context ctx, AchievementDao ad, UserProgress up) {
        int s = up.getCurrentStreak();
        if (s >= 3)   tryUnlock(ctx, ad, up, "streak_3");
        if (s >= 5)   tryUnlock(ctx, ad, up, "streak_5");
        if (s >= 7)   tryUnlock(ctx, ad, up, "streak_7");
        if (s >= 14)  tryUnlock(ctx, ad, up, "streak_14");
        if (s >= 30)  tryUnlock(ctx, ad, up, "streak_30");
        if (s >= 60)  tryUnlock(ctx, ad, up, "streak_60");
        if (s >= 100) tryUnlock(ctx, ad, up, "streak_100");
        if (s >= 365) tryUnlock(ctx, ad, up, "streak_365");
    }

    private static void checkLevelAchievements(Context ctx, AchievementDao ad, UserProgress up) {
        int lv = UserProgress.calculateLevel(up.getXp());
        if (lv >= 5)   tryUnlock(ctx, ad, up, "level_5");
        if (lv >= 10)  tryUnlock(ctx, ad, up, "level_10");
        if (lv >= 15)  tryUnlock(ctx, ad, up, "level_15");
        if (lv >= 20)  tryUnlock(ctx, ad, up, "level_20");
        if (lv >= 25)  tryUnlock(ctx, ad, up, "level_25");
        if (lv >= 50)  tryUnlock(ctx, ad, up, "level_50");
        if (lv >= 100) tryUnlock(ctx, ad, up, "level_100");
    }

    private static void checkTimeAchievements(Context ctx, AchievementDao ad, UserProgress up) {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (h < 7)  tryUnlock(ctx, ad, up, "early_bird");
        if (h >= 23) tryUnlock(ctx, ad, up, "night_owl");
        int dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY)
            tryUnlock(ctx, ad, up, "weekend_warrior");
    }

    private static void tryUnlock(Context ctx, AchievementDao ad,
                                  UserProgress up, String key) {
        Achievement ach = ad.unlock(key);
        if (ach != null) {
            ud(ctx).addXp(ach.getXpReward());
            new Handler(Looper.getMainLooper()).post(() ->
                    Toast.makeText(ctx.getApplicationContext(),
                            "🏆 " + ach.getName() + " unlocked! (+" + ach.getXpReward() + " XP)",
                            Toast.LENGTH_LONG).show());
        }
    }

    private static UserProgressDao ud(Context ctx) {
        return new UserProgressDao(Database.getInstance(ctx));
    }
    private static AchievementDao ad(Context ctx) {
        return new AchievementDao(Database.getInstance(ctx));
    }
}