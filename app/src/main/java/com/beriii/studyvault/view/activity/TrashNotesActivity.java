package com.beriii.studyvault.view.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.beriii.studyvault.R;
import com.beriii.studyvault.controller.NoteController;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Note;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.utils.ThemeManager;
import com.beriii.studyvault.view.adapter.NoteAdapter;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Collections;
import java.util.List;

public class TrashNotesActivity extends AppCompatActivity implements NoteController.NoteView {

    private NoteController noteController;
    private NoteAdapter adapter;
    private LinearLayout emptyState;
    private RecyclerView recyclerView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_trash_notes);
        ThemeManager.applyFont(this, PrefManager.getInstance().getFontStyle());
        noteController = new NoteController(Database.getInstance(this));
        noteController.attachView(this);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.recyclerView);
        emptyState = findViewById(R.id.emptyState);

        adapter = new NoteAdapter(this, note ->
                showTrashActionDialog(note));
        adapter.setOnLongClickListener(this::showTrashActionDialog);
        recyclerView.setLayoutManager(new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL));
        recyclerView.setAdapter(adapter);

        noteController.loadTrashedNotes();
    }

    private void showTrashActionDialog(Note note) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(note.getTitle() != null && !note.getTitle().isEmpty()
                        ? note.getTitle() : "Trashed note")
                .setItems(new CharSequence[]{"Restore", "Delete forever"}, (d, which) -> {
                    if (which == 0) {
                        noteController.restoreFromTrash(note.getId());
                    } else {
                        confirmDeleteForever(note);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmDeleteForever(Note note) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete forever?")
                .setMessage("This cannot be undone. Attachments will also be removed.")
                .setPositiveButton("Delete", (d, w) ->
                        noteController.bulkDelete(Collections.singletonList(note.getId())))
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        noteController.loadTrashedNotes();
    }

    @Override
    public void onNotesLoaded(List<Note> notes) {
        adapter.setNotes(notes);
        emptyState.setVisibility(notes.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(notes.isEmpty() ? View.GONE : View.VISIBLE);
    }

    @Override public void onNoteLoaded(Note note) {}

    @Override public void onNoteSaved(long noteId) {
        noteController.loadTrashedNotes();
    }

    @Override public void onNoteDeleted() {
        noteController.loadTrashedNotes();
    }

    @Override
    public void onBulkActionComplete(int affected) {
        noteController.loadTrashedNotes();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        noteController.detachView();
    }
}
