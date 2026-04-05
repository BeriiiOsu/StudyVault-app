package com.beriii.studyvault.view.activity;

import static com.beriii.studyvault.utils.DataConstants.AUTO_SAVE_DELAY_MS;
import static com.beriii.studyvault.utils.DataConstants.EXTRA_NOTE_ID;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.Spannable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.beriii.studyvault.R;
import com.beriii.studyvault.controller.FlashcardController;
import com.beriii.studyvault.controller.FolderController;
import com.beriii.studyvault.controller.NoteController;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Folder;
import com.beriii.studyvault.model.entity.Note;
import com.beriii.studyvault.utils.DateUtils;
import com.beriii.studyvault.utils.GameEngine;
import com.beriii.studyvault.utils.NoteColorHelper;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.utils.SpannableHelper;
import com.beriii.studyvault.utils.ThemeManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class NoteEditorActivity extends AppCompatActivity
        implements NoteController.NoteView, FolderController.FolderView {

    private EditText etTitle, etBody;
    private TextView tvLastEdited;
    private MaterialToolbar toolbar;
    private NoteController noteController;
    private FlashcardController flashcardController;
    private FolderController folderController;
    private List<Folder> folderList;
    private Note currentNote;
    private boolean isNewNote = true;
    private boolean hasUnsavedChanges = false;
    public static long pendingDeleteNoteId = -1;

    private final Handler autoSaveHandler = new Handler(Looper.getMainLooper());
    private final Runnable autoSaveRunnable = this::saveNote;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_note_editor);
        Database db = Database.getInstance(this);
        ThemeManager.applyFont(this, PrefManager.getInstance().getFontStyle());
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        noteController = new NoteController(db);
        noteController.attachView(this);
        flashcardController = new FlashcardController(db);
        folderController = new FolderController(db);
        folderController.attachView(this);
        folderList = new ArrayList<>();

        SetupID();
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        toolbar.setOnMenuItemClickListener(this::onMenuItemClick);
        setupFormattingToolbar();
        setupTextWatchers();

        long noteId = getIntent().getLongExtra(EXTRA_NOTE_ID, -1);
        if (noteId > 0) {
            isNewNote = false;
            noteController.loadNote(noteId);
        } else {
            currentNote = new Note();
            tvLastEdited.setText("New note");
            if (getIntent().hasExtra("AI_CONTENT")) {
                String aiTitle = getIntent().getStringExtra("AI_TITLE");
                etTitle.setText(aiTitle != null ? aiTitle : "AI Generated Note");
                String rawHtml = getIntent().getStringExtra("AI_CONTENT");
                etBody.setText(SpannableHelper.fromHtml(rawHtml));
                hasUnsavedChanges = true;
                saveNote();
            }
        }
    }

    private void setupTextWatchers() {
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                hasUnsavedChanges = true;
                autoSaveHandler.removeCallbacks(autoSaveRunnable);
                autoSaveHandler.postDelayed(autoSaveRunnable, AUTO_SAVE_DELAY_MS);
            }
        };
        etTitle.addTextChangedListener(watcher);
        etBody.addTextChangedListener(watcher);
    }

    private void applyFormat(String format) {
        int start = etBody.getSelectionStart();
        int end = etBody.getSelectionEnd();
        if (start == end) return;
        Spannable text = etBody.getText();
        switch (format) {
            case "bold":          SpannableHelper.toggleBold(text, start, end); break;
            case "italic":        SpannableHelper.toggleItalic(text, start, end); break;
            case "underline":     SpannableHelper.toggleUnderline(text, start, end); break;
            case "strikethrough": SpannableHelper.toggleStrikethrough(text, start, end); break;
        }
    }

    private void setupFormattingToolbar() {
        findViewById(R.id.btnBold).setOnClickListener(v -> applyFormat("bold"));
        findViewById(R.id.btnItalic).setOnClickListener(v -> applyFormat("italic"));
        findViewById(R.id.btnUnderline).setOnClickListener(v -> applyFormat("underline"));
        findViewById(R.id.btnStrikethrough).setOnClickListener(v -> applyFormat("strikethrough"));
        findViewById(R.id.btnBulletList).setOnClickListener(v -> insertBullet());
    }

    private void insertBullet() {
        int start = etBody.getSelectionStart();
        Editable text = etBody.getText();
        text.insert(start, "\n• ");
        etBody.setSelection(start + 3);
    }

    private boolean onMenuItemClick(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_delete) {
            confirmDelete();
            return true;
        } else if (id == R.id.action_pin) {
            if (currentNote != null && currentNote.getId() > 0) {
                boolean newState = !currentNote.isPinned();
                currentNote.setPinned(newState);
                noteController.togglePin(currentNote.getId(), newState);
                Toast.makeText(this, newState ? "Pinned" : "Unpinned", Toast.LENGTH_SHORT).show();
                if (newState) GameEngine.onNotePinned(this);
            }
            return true;
        } else if (id == R.id.action_hide) {
            if (currentNote != null && currentNote.getId() > 0) {
                currentNote.setHidden(true);
                noteController.toggleHidden(currentNote.getId(), true);
                GameEngine.onNoteHidden(this);
                Toast.makeText(this, "Note hidden", Toast.LENGTH_SHORT).show();
                finish();
            }
            return true;
        } else if (id == R.id.action_color) {
            showColorPicker();
            return true;
        } else if (id == R.id.action_to_flashcards) {
            convertToFlashcards();
            return true;
        } else if (id == R.id.action_folder) {
            showFolderPicker();
            return true;
        }
        return false;
    }

    private void showFolderPicker() {
        folderController.loadFolders();
    }

    private void convertToFlashcards() {
        if (currentNote == null || currentNote.getId() <= 0) {
            Toast.makeText(this, "Save the note first", Toast.LENGTH_SHORT).show();
            return;
        }
        saveNote();
        String deckName = currentNote.getTitle() != null && !currentNote.getTitle().isEmpty()
                ? currentNote.getTitle() : "Untitled Deck";

        flashcardController.attachView(new FlashcardController.FlashcardView() {
            @Override public void onDecksLoaded(List decks) {}
            @Override public void onCardsLoaded(List cards) {}
            @Override
            public void onDeckCreated(long deckId, int cardCount) {
                Toast.makeText(NoteEditorActivity.this,
                        "Created deck with " + cardCount + " cards", Toast.LENGTH_SHORT).show();
                GameEngine.onDeckCreated(NoteEditorActivity.this, false);
            }
            @Override public void onCardUpdated() {}
            @Override public void onDeckDeleted() {}
            @Override public void onError(String message) {
                Toast.makeText(NoteEditorActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
        flashcardController.convertNoteToFlashcards(currentNote, deckName);
    }

    private void confirmDelete() {
        if (currentNote != null && currentNote.getId() > 0) {
            pendingDeleteNoteId = currentNote.getId();
            hasUnsavedChanges = false;
            finish();
        } else {
            hasUnsavedChanges = false;
            finish();
        }
    }

    private void showColorPicker() {
        Set<String> keys = NoteColorHelper.getColorKeys();
        String[] colorNames = keys.toArray(new String[0]);
        int checkedItem = 0;
        String currentColor = currentNote.getColorKey() != null ? currentNote.getColorKey() : "default";
        for (int i = 0; i < colorNames.length; i++) {
            if (colorNames[i].equals(currentColor)) { checkedItem = i; break; }
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Note Color")
                .setSingleChoiceItems(colorNames, checkedItem, (dialog, which) -> {
                    currentNote.setColorKey(colorNames[which]);
                    hasUnsavedChanges = true;
                    saveNote();
                    updateBackgroundColor();
                    dialog.dismiss();
                }).show();
    }

    private void saveNote() {
        String titleText = etTitle.getText().toString().trim();
        String bodyText  = etBody.getText().toString().trim();
        if (titleText.isEmpty() && bodyText.isEmpty()) { hasUnsavedChanges = false; return; }
        if (currentNote == null) currentNote = new Note();
        currentNote.setTitle(titleText);
        currentNote.setBody(etBody.getText().toString());
        currentNote.setBodyHtml(SpannableHelper.toHtml(etBody.getText()));
        noteController.saveNote(currentNote);
        hasUnsavedChanges = false;
    }

    private void SetupID() {
        etTitle = findViewById(R.id.etTitle);
        etBody = findViewById(R.id.etBody);
        tvLastEdited = findViewById(R.id.tvLastEdited);
        toolbar = findViewById(R.id.toolbar);
    }

    @Override public void onNotesLoaded(List<Note> notes) {}

    @Override
    public void onNoteLoaded(Note note) {
        currentNote = note;
        if (note != null) {
            etTitle.setText(note.getTitle());
            if (note.getBodyHtml() != null && !note.getBodyHtml().isEmpty()) {
                etBody.setText(SpannableHelper.fromHtml(note.getBodyHtml()));
            } else {
                etBody.setText(note.getBody());
            }
            tvLastEdited.setText("Edited " + DateUtils.getRelativeTime(note.getUpdatedAt()));
            hasUnsavedChanges = false;
            updateBackgroundColor();
            if (note.isHidden()) {
                Menu menu = toolbar.getMenu();
                MenuItem folderItem = menu.findItem(R.id.action_folder);
                MenuItem hideItem   = menu.findItem(R.id.action_hide);
                MenuItem pinItem    = menu.findItem(R.id.action_pin);
                if (folderItem != null) folderItem.setVisible(false);
                if (hideItem   != null) hideItem.setVisible(false);
                if (pinItem    != null) pinItem.setVisible(false);
            }
        }
    }

    @Override
    public void onNoteSaved(long noteId) {
        if (isNewNote && currentNote != null) {
            currentNote.setId(noteId);
            isNewNote = false;
            boolean wasAi = getIntent().hasExtra("AI_CONTENT");
            GameEngine.onNoteCreated(this, wasAi);
        }
        tvLastEdited.setText("Edited " + DateUtils.getRelativeTime(System.currentTimeMillis()));
    }

    @Override
    public void onNoteDeleted() {
        Toast.makeText(this, "Note Deleted", Toast.LENGTH_SHORT).show();
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        noteController.detachView();
        folderController.detachView();
    }

    @Override
    protected void onPause() {
        super.onPause();
        autoSaveHandler.removeCallbacks(autoSaveRunnable);
        if (hasUnsavedChanges) saveNote();
    }

    @Override
    public void onFoldersLoaded(List<Folder> folders) {
        String[] folderNames = new String[folders.size() + 1];
        folderNames[0] = "No Folder";
        for (int i = 0; i < folders.size(); i++) folderNames[i + 1] = folders.get(i).getName();
        int checkedItem = 0;
        long currentFolderId = (currentNote != null) ? currentNote.getFolderId() : 0;
        for (int i = 0; i < folders.size(); i++) {
            if (folders.get(i).getId() == currentFolderId) { checkedItem = i + 1; break; }
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Move to Folder")
                .setSingleChoiceItems(folderNames, checkedItem, (dialog, which) -> {
                    long newFolderId = (which == 0) ? 0 : folders.get(which - 1).getId();
                    if (currentNote != null) {
                        currentNote.setFolderId(newFolderId);
                        saveNote();
                        if (newFolderId > 0) GameEngine.onNoteOrganized(this);
                        Toast.makeText(this, "Moved to " + folderNames[which], Toast.LENGTH_SHORT).show();
                    }
                    dialog.dismiss();
                }).show();
    }

    private void updateBackgroundColor() {
        View mainLayout = findViewById(R.id.main);
        if (mainLayout == null || currentNote == null) return;
        String colorKey = currentNote.getColorKey();
        if (colorKey == null || colorKey.equalsIgnoreCase("Default")) {
            mainLayout.setBackground(null);
        } else {
            mainLayout.setBackgroundColor(NoteColorHelper.resolveNoteColor(this, colorKey));
        }
    }

    @Override public void onFolderSaved(long folderId) {}
    @Override public void onFolderDeleted() {}
}