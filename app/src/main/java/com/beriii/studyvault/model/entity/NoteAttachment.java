package com.beriii.studyvault.model.entity;

import com.beriii.studyvault.utils.DataConstants;
public class NoteAttachment {

    public static final String TYPE_IMAGE = DataConstants.ATTACHMENT_TYPE_IMAGE;
    public static final String TYPE_AUDIO = DataConstants.ATTACHMENT_TYPE_AUDIO;
    public static final String TYPE_DRAWING = DataConstants.ATTACHMENT_TYPE_DRAWING;

    private long id;
    private long noteId;
    private String type;
    private String filePath;
    private String mimeType;
    private long fileSize;
    private long durationMs;
    private int width;
    private int height;
    private String thumbnailPath;
    private int sortOrder;
    private long createdAt;

    public NoteAttachment() {
        this.createdAt = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getNoteId() { return noteId; }
    public void setNoteId(long noteId) { this.noteId = noteId; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }

    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }

    public long getDurationMs() { return durationMs; }
    public void setDurationMs(long durationMs) { this.durationMs = durationMs; }

    public int getWidth() { return width; }
    public void setWidth(int width) { this.width = width; }

    public int getHeight() { return height; }
    public void setHeight(int height) { this.height = height; }

    public String getThumbnailPath() { return thumbnailPath; }
    public void setThumbnailPath(String thumbnailPath) { this.thumbnailPath = thumbnailPath; }

    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public boolean isImage()   { return TYPE_IMAGE.equals(type); }
    public boolean isAudio()   { return TYPE_AUDIO.equals(type); }
    public boolean isDrawing() { return TYPE_DRAWING.equals(type); }
}
