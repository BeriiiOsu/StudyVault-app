package com.beriii.studyvault.controller;

import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_CREATED;
import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_PINNED;
import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_TITLE;
import static com.beriii.studyvault.utils.DataConstants.COL_NOTE_UPDATED;

import com.beriii.studyvault.model.dao.NoteDao;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Note;
import com.beriii.studyvault.utils.AppExecutors;
import com.beriii.studyvault.utils.PrefManager;

import java.util.List;

public class NoteController {
    public interface NoteView {
        void onNotesLoaded(List<Note> notes);
        void onNoteLoaded(Note note);
        void onNoteSaved(long noteId);
        void onNoteDeleted();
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
}
