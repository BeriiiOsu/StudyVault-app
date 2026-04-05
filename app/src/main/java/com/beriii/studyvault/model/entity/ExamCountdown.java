package com.beriii.studyvault.model.entity;

public class ExamCountdown {
    private long id;
    private String subject;
    private long examDate;
    private String colorKey;
    private long createdAt;

    public ExamCountdown() {
        this.colorKey = "default";
        this.createdAt = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public long getExamDate() { return examDate; }
    public void setExamDate(long examDate) { this.examDate = examDate; }

    public String getColorKey() { return colorKey; }
    public void setColorKey(String colorKey) { this.colorKey = colorKey; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public int getDaysRemaining() {
        long diff = examDate - System.currentTimeMillis();
        return (int) Math.ceil(diff / (1000.0 * 60 * 60 * 24));
    }
}
