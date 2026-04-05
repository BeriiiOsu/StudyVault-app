package com.beriii.studyvault.model.entity;

public class Flashcard {
    private long id;
    private long deckId;
    private String front;
    private String back;
    private int cardOrder;
    private double easeFactor;
    private int intervalDays;
    private int repetitions;
    private long nextReviewDate;

    public Flashcard() {
        this.easeFactor = 2.5;
        this.intervalDays = 0;
        this.repetitions = 0;
        this.nextReviewDate = 0;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getDeckId() { return deckId; }
    public void setDeckId(long deckId) { this.deckId = deckId; }

    public String getFront() { return front; }
    public void setFront(String front) { this.front = front; }

    public String getBack() { return back; }
    public void setBack(String back) { this.back = back; }

    public int getCardOrder() { return cardOrder; }
    public void setCardOrder(int cardOrder) { this.cardOrder = cardOrder; }

    public double getEaseFactor() { return easeFactor; }
    public void setEaseFactor(double easeFactor) { this.easeFactor = easeFactor; }

    public int getIntervalDays() { return intervalDays; }
    public void setIntervalDays(int intervalDays) { this.intervalDays = intervalDays; }

    public int getRepetitions() { return repetitions; }
    public void setRepetitions(int repetitions) { this.repetitions = repetitions; }

    public long getNextReviewDate() { return nextReviewDate; }
    public void setNextReviewDate(long nextReviewDate) { this.nextReviewDate = nextReviewDate; }
}
