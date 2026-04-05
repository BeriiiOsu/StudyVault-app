package com.beriii.studyvault.model.entity;

public class QuizResult {
    private long id;
    private long deckId;
    private int score;
    private int totalQuestions;
    private int timeTakenSec;
    private long dateTaken;

    public QuizResult() {
        this.dateTaken = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getDeckId() { return deckId; }
    public void setDeckId(long deckId) { this.deckId = deckId; }

    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }

    public int getTotalQuestions() { return totalQuestions; }
    public void setTotalQuestions(int totalQuestions) { this.totalQuestions = totalQuestions; }

    public int getTimeTakenSec() { return timeTakenSec; }
    public void setTimeTakenSec(int timeTakenSec) { this.timeTakenSec = timeTakenSec; }

    public long getDateTaken() { return dateTaken; }
    public void setDateTaken(long dateTaken) { this.dateTaken = dateTaken; }
}
