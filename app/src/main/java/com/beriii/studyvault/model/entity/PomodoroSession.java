package com.beriii.studyvault.model.entity;

public class PomodoroSession {
    private long id;
    private int durationMinutes;
    private String type; // "work" or "break"
    private long completedAt;

    public PomodoroSession() {
        this.completedAt = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public long getCompletedAt() { return completedAt; }
    public void setCompletedAt(long completedAt) { this.completedAt = completedAt; }
}
