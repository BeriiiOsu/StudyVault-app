package com.beriii.studyvault.controller;

import com.beriii.studyvault.model.dao.NoteAttachmentDao;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.NoteAttachment;
import com.beriii.studyvault.utils.AppExecutors;

import java.util.List;

public class NoteAttachmentController {

    public interface AttachmentView {
        default void onAttachmentsLoaded(List<NoteAttachment> attachments) {}
        default void onAttachmentSaved(long attachmentId) {}
        default void onAttachmentDeleted() {}
        default void onError(String message) {}
    }

    private AttachmentView view;
    private final NoteAttachmentDao dao;
    private final AppExecutors executors;

    public NoteAttachmentController(Database db) {
        this.dao = new NoteAttachmentDao(db);
        this.executors = AppExecutors.getInstance();
    }

    public void attachView(AttachmentView view) {
        this.view = view;
    }

    public void detachView() {
        this.view = null;
    }

    public void loadAttachments(long noteId) {
        executors.diskIO().execute(() -> {
            List<NoteAttachment> list = dao.getByNoteId(noteId);
            executors.mainThread().execute(() -> {
                if (view != null) view.onAttachmentsLoaded(list);
            });
        });
    }

    public void saveAttachment(NoteAttachment attachment) {
        executors.diskIO().execute(() -> {
            try {
                long id;
                if (attachment.getId() > 0) {
                    dao.update(attachment);
                    id = attachment.getId();
                } else {
                    id = dao.insert(attachment);
                    attachment.setId(id);
                }
                final long savedId = id;
                executors.mainThread().execute(() -> {
                    if (view != null) view.onAttachmentSaved(savedId);
                });
            } catch (Exception e) {
                executors.mainThread().execute(() -> {
                    if (view != null) view.onError("Failed to save attachment: " + e.getMessage());
                });
            }
        });
    }

    public void deleteAttachment(long attachmentId) {
        executors.diskIO().execute(() -> {
            dao.delete(attachmentId);
            executors.mainThread().execute(() -> {
                if (view != null) view.onAttachmentDeleted();
            });
        });
    }

    public void deleteAllForNote(long noteId) {
        executors.diskIO().execute(() -> {
            dao.deleteByNoteId(noteId);
            executors.mainThread().execute(() -> {
                if (view != null) view.onAttachmentDeleted();
            });
        });
    }
}
