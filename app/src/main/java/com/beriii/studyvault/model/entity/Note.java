package com.beriii.studyvault.model.entity;

public class Note {
    private long id;
    private String title;
    private String body;
    private String bodyHtml;
    private long folderId;
    private String colorKey;
    private boolean isPinned;
    private boolean isHidden;
    private long createdAt;
    private long updatedAt;
    private boolean isArchived;
    private long archivedAt;
    private boolean isTrashed;
    private long trashedAt;
    private boolean hasAttachments;
    private boolean hasChecklist;

    public Note() {
        this.colorKey = "default";
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }

    public String getBodyHtml() { return bodyHtml; }
    public void setBodyHtml(String bodyHtml) { this.bodyHtml = bodyHtml; }

    public long getFolderId() { return folderId; }
    public void setFolderId(long folderId) { this.folderId = folderId; }

    public String getColorKey() { return colorKey; }
    public void setColorKey(String colorKey) { this.colorKey = colorKey; }

    public boolean isPinned() { return isPinned; }
    public void setPinned(boolean pinned) { isPinned = pinned; }

    public boolean isHidden() { return isHidden; }
    public void setHidden(boolean hidden) { isHidden = hidden; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    public boolean isArchived() { return isArchived; }
    public void setArchived(boolean archived) { isArchived = archived; }

    public long getArchivedAt() { return archivedAt; }
    public void setArchivedAt(long archivedAt) { this.archivedAt = archivedAt; }

    public boolean isTrashed() { return isTrashed; }
    public void setTrashed(boolean trashed) { isTrashed = trashed; }

    public long getTrashedAt() { return trashedAt; }
    public void setTrashedAt(long trashedAt) { this.trashedAt = trashedAt; }

    public boolean hasAttachments() { return hasAttachments; }
    public void setHasAttachments(boolean hasAttachments) { this.hasAttachments = hasAttachments; }

    public boolean hasChecklist() { return hasChecklist; }
    public void setHasChecklist(boolean hasChecklist) { this.hasChecklist = hasChecklist; }
}
