package com.beriii.studyvault.model.entity;

public class UserProgress {
    private long id = 1;
    private int xp;
    private int level;
    private int currentStreak;
    private int longestStreak;
    private long lastStudyDate;
    private int totalNotes;
    private int totalQuizzes;
    private int totalPomodoros;
    private int totalDecks;
    private int totalPerfectQuizzes;

    public UserProgress() {
        this.level = 1;
    }

    public static int xpForLevel(int level) {
        return level * 100;
    }

    public static int calculateLevel(int totalXp) {
        int level = 1;
        while (totalXp >= xpForLevel(level)) {
            totalXp -= xpForLevel(level);
            level++;
        }
        return level;
    }

    public static int xpInCurrentLevel(int totalXp) {
        int level = 1;
        while (totalXp >= xpForLevel(level)) {
            totalXp -= xpForLevel(level);
            level++;
        }
        return totalXp;
    }

    public static int xpForNextLevel(int totalXp) {
        int level = calculateLevel(totalXp);
        return xpForLevel(level);
    }

     // Novice → Apprentice → Scholar → Expert → Master → Grandmaster → Legend → Mythic

    public static String getRank(int level) {
        if (level >= 100) return "Mythic";
        if (level >= 50)  return "Legend";
        if (level >= 25)  return "Grandmaster";
        if (level >= 20)  return "Master";
        if (level >= 15)  return "Expert";
        if (level >= 10)  return "Scholar";
        if (level >= 5)   return "Apprentice";
        return "Novice";
    }

    public static int getNextRankLevel(int level) {
        if (level < 5)   return 5;
        if (level < 10)  return 10;
        if (level < 15)  return 15;
        if (level < 20)  return 20;
        if (level < 25)  return 25;
        if (level < 50)  return 50;
        if (level < 100) return 100;
        return -1; // Mythic - max rank
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public int getXp() { return xp; }
    public void setXp(int xp) { this.xp = xp; }

    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }

    public int getCurrentStreak() { return currentStreak; }
    public void setCurrentStreak(int currentStreak) { this.currentStreak = currentStreak; }

    public int getLongestStreak() { return longestStreak; }
    public void setLongestStreak(int longestStreak) { this.longestStreak = longestStreak; }

    public long getLastStudyDate() { return lastStudyDate; }
    public void setLastStudyDate(long lastStudyDate) { this.lastStudyDate = lastStudyDate; }

    public int getTotalNotes() { return totalNotes; }
    public void setTotalNotes(int totalNotes) { this.totalNotes = totalNotes; }

    public int getTotalQuizzes() { return totalQuizzes; }
    public void setTotalQuizzes(int totalQuizzes) { this.totalQuizzes = totalQuizzes; }

    public int getTotalPomodoros() { return totalPomodoros; }
    public void setTotalPomodoros(int totalPomodoros) { this.totalPomodoros = totalPomodoros; }

    public int getTotalDecks() { return totalDecks; }
    public void setTotalDecks(int totalDecks) { this.totalDecks = totalDecks; }

    public int getTotalPerfectQuizzes() { return totalPerfectQuizzes; }
    public void setTotalPerfectQuizzes(int totalPerfectQuizzes) { this.totalPerfectQuizzes = totalPerfectQuizzes; }
}