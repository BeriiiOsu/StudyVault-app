package com.beriii.studyvault.controller;

import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_CREATED;
import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_PINNED;
import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_TITLE;
import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_UPDATED;
import static com.beriii.studyvault.utils.DataConstants.TRASH_RETENTION_MS;

import com.beriii.studyvault.model.dao.NoteDao;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Note;
import com.beriii.studyvault.utils.AppExecutors;
import com.beriii.studyvault.utils.PrefManager;

import java.util.Collection;
import java.util.List;

public class NoteController {
    public interface NoteView {
        void onNotesLoaded(List<Note> notes);
        void onNoteLoaded(Note note);
        void onNoteSaved(long noteId);
        void onNoteDeleted();
        default void onBulkActionComplete(int affected) {}
    }

    private NoteView view;
    private final NoteDao noteDao;
    private final AppExecutors executors;

    public NoteController(Database db) {
        this.noteDao = new NoteDao(db);
        this.executors = AppExecutors.getInstance();
    }
    public void attachView(NoteView view) {
        this.view = view;
    }
    public void detachView() {
        this.view = null;
    }

    private String getSortOrder() {
        String sortPref = PrefManager.getInstance().getNoteSort();
        String column;

        switch (sortPref) {
            case "created":
                column = COL_NOTE_CREATED;
                break;
            case "title":
                return COL_NOTE_PINNED + " DESC, " + COL_NOTE_TITLE + " ASC";
            case "updated":
            default:
                column = COL_NOTE_UPDATED;
                break;
        }
        return COL_NOTE_PINNED + " DESC, " + column + " DESC";
    }

    public void loadAllNotes() {
        String orderBy = getSortOrder();
        executors.diskIO().execute(() -> {
            List<Note> notes = noteDao.getAll(orderBy);
            executors.mainThread().execute(() -> {
                if (view != null) view.onNotesLoaded(notes);
            });
        });
    }
    public void loadNotesByFolder(long folderId) {
        String orderBy = getSortOrder();
        executors.diskIO().execute(() -> {
            List<Note> notes = noteDao.getByFolder(folderId, orderBy);
            executors.mainThread().execute(() -> {
                if (view != null) view.onNotesLoaded(notes);
            });
        });
    }

    public void loadHiddenNotes() {
        executors.diskIO().execute(() -> {
            List<Note> notes = noteDao.getHidden();
            executors.mainThread().execute(() -> {
                if (view != null) view.onNotesLoaded(notes);
            });
        });
    }

    public void loadArchivedNotes() {
        executors.diskIO().execute(() -> {
            List<Note> notes = noteDao.getArchived();
            executors.mainThread().execute(() -> {
                if (view != null) view.onNotesLoaded(notes);
            });
        });
    }

    public void loadTrashedNotes() {
        executors.diskIO().execute(() -> {
            List<Note> notes = noteDao.getTrashed();
            executors.mainThread().execute(() -> {
                if (view != null) view.onNotesLoaded(notes);
            });
        });
    }

    public void loadNote(long noteId) {
        executors.diskIO().execute(() -> {
            Note note = noteDao.getById(noteId);
            executors.mainThread().execute(() -> {
                if (view != null) view.onNoteLoaded(note);
            });
        });
    }
    public void saveNote(Note note) {
        executors.diskIO().execute(() -> {
            note.setUpdatedAt(System.currentTimeMillis());
            long id;
            if (note.getId() > 0) {
                noteDao.update(note);
                id = note.getId();
            } else {
                id = noteDao.insert(note);
                note.setId(id);
            }
            executors.mainThread().execute(() -> {
                if (view != null) view.onNoteSaved(id);
            });
        });
    }

    public void deleteNote(long noteId) {
        executors.diskIO().execute(() -> {
            noteDao.delete(noteId);
            executors.mainThread().execute(() -> {
                if (view != null) view.onNoteDeleted();
            });
        });
    }

    public void togglePin(long noteId, boolean pinned) {
        executors.diskIO().execute(() -> noteDao.togglePin(noteId, pinned));
    }

    public void toggleHidden(long noteId, boolean hidden) {
        executors.diskIO().execute(() -> noteDao.toggleHidden(noteId, hidden));
    }

    public void toggleArchive(long noteId, boolean archived) {
        executors.diskIO().execute(() -> {
            noteDao.toggleArchived(noteId, archived);
            executors.mainThread().execute(() -> {
                if (view != null) view.onNoteSaved(noteId);
            });
        });
    }

    public void moveToTrash(long noteId) {
        executors.diskIO().execute(() -> {
            noteDao.toggleTrashed(noteId, true);
            executors.mainThread().execute(() -> {
                if (view != null) view.onNoteSaved(noteId);
            });
        });
    }

    public void restoreFromTrash(long noteId) {
        executors.diskIO().execute(() -> {
            noteDao.toggleTrashed(noteId, false);
            executors.mainThread().execute(() -> {
                if (view != null) view.onNoteSaved(noteId);
            });
        });
    }

    public void searchNotes(String query) {
        executors.diskIO().execute(() -> {
            List<Note> notes;
            if (query == null || query.trim().isEmpty()) {
                notes = noteDao.getAll();
            } else {
                notes = noteDao.search(query.trim());
            }
            executors.mainThread().execute(() -> {
                if (view != null) view.onNotesLoaded(notes);
            });
        });
    }

    public void bulkTogglePin(Collection<Long> ids, boolean pinned) {
        executors.diskIO().execute(() -> {
            int affected = noteDao.bulkSetPinned(ids, pinned);
            executors.mainThread().execute(() -> {
                if (view != null) view.onBulkActionComplete(affected);
            });
        });
    }

    public void bulkSetColor(Collection<Long> ids, String colorKey) {
        executors.diskIO().execute(() -> {
            int affected = noteDao.bulkSetColor(ids, colorKey);
            executors.mainThread().execute(() -> {
                if (view != null) view.onBulkActionComplete(affected);
            });
        });
    }

    public void bulkToggleHidden(Collection<Long> ids, boolean hidden) {
        executors.diskIO().execute(() -> {
            int affected = noteDao.bulkSetHidden(ids, hidden);
            executors.mainThread().execute(() -> {
                if (view != null) view.onBulkActionComplete(affected);
            });
        });
    }

    public void bulkToggleArchive(Collection<Long> ids, boolean archived) {
        executors.diskIO().execute(() -> {
            int affected = noteDao.bulkSetArchived(ids, archived);
            executors.mainThread().execute(() -> {
                if (view != null) view.onBulkActionComplete(affected);
            });
        });
    }

    public void bulkMoveToTrash(Collection<Long> ids) {
        executors.diskIO().execute(() -> {
            int affected = noteDao.bulkSetTrashed(ids, true);
            executors.mainThread().execute(() -> {
                if (view != null) view.onBulkActionComplete(affected);
            });
        });
    }

    public void bulkRestoreFromTrash(Collection<Long> ids) {
        executors.diskIO().execute(() -> {
            int affected = noteDao.bulkSetTrashed(ids, false);
            executors.mainThread().execute(() -> {
                if (view != null) view.onBulkActionComplete(affected);
            });
        });
    }

    public void bulkMoveToFolder(Collection<Long> ids, long folderId) {
        executors.diskIO().execute(() -> {
            int affected = noteDao.bulkSetFolder(ids, folderId);
            executors.mainThread().execute(() -> {
                if (view != null) view.onBulkActionComplete(affected);
            });
        });
    }
    public void bulkDelete(Collection<Long> ids) {
        executors.diskIO().execute(() -> {
            int affected = noteDao.bulkDelete(ids);
            executors.mainThread().execute(() -> {
                if (view != null) view.onBulkActionComplete(affected);
            });
        });
    }

    public List<Long> purgeExpiredTrashSync() {
        long cutoff = System.currentTimeMillis() - TRASH_RETENTION_MS;
        return noteDao.purgeOldTrashed(cutoff);
    }
}
