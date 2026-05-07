package com.beriii.studyvault.view.activity;

import static com.beriii.studyvault.utils.DataConstants.AUTO_SAVE_DELAY_MS;
import static com.beriii.studyvault.utils.DataConstants.EXTRA_NOTE_ID;
import static com.beriii.studyvault.utils.DataConstants.EXTRA_PRESELECTED_FOLDER_ID;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.Spannable;
import android.text.TextWatcher;
import android.text.style.ImageSpan;
import android.util.Pair;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.beriii.studyvault.R;
import com.beriii.studyvault.controller.FlashcardController;
import com.beriii.studyvault.controller.FolderController;
import com.beriii.studyvault.controller.NoteAttachmentController;
import com.beriii.studyvault.controller.NoteController;
import com.beriii.studyvault.model.dao.NoteAttachmentDao;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Folder;
import com.beriii.studyvault.model.entity.Note;
import com.beriii.studyvault.model.entity.NoteAttachment;
import com.beriii.studyvault.utils.AppExecutors;
import com.beriii.studyvault.utils.AttachmentFileManager;
import com.beriii.studyvault.utils.AttachmentImageGetter;
import com.beriii.studyvault.utils.DateUtils;
import com.beriii.studyvault.utils.GameEngine;
import com.beriii.studyvault.utils.ImageLoader;
import com.beriii.studyvault.utils.NoteColorHelper;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.utils.SpannableHelper;
import com.beriii.studyvault.utils.ThemeManager;
import com.beriii.studyvault.view.adapter.AttachmentAdapter;
import com.beriii.studyvault.view.fragment.NoteColorBottomSheet;
import com.beriii.studyvault.view.fragment.VoiceRecorderBottomSheet;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NoteEditorActivity extends AppCompatActivity
        implements NoteController.NoteView, FolderController.FolderView,
                   NoteAttachmentController.AttachmentView {

    private EditText etTitle, etBody;
    private TextView tvLastEdited;
    private MaterialToolbar toolbar;
    private NoteController noteController;
    private FlashcardController flashcardController;
    private FolderController folderController;
    private NoteAttachmentController attachmentController;
    private AttachmentFileManager fileManager;
    private AttachmentAdapter attachmentAdapter;
    private RecyclerView rvAttachments;
    private List<Folder> folderList;
    private Note currentNote;
    private boolean isNewNote = true;
    private boolean hasUnsavedChanges = false;
    public static long pendingDeleteNoteId = -1;

    private final Handler autoSaveHandler = new Handler(Looper.getMainLooper());
    private final Runnable autoSaveRunnable = this::saveNote;
    private ActivityResultLauncher<PickVisualMediaRequest> pickImageLauncher;
    private ActivityResultLauncher<Uri> takePictureLauncher;
    private ActivityResultLauncher<String> cameraPermissionLauncher;
    private ActivityResultLauncher<String> micPermissionLauncher;
    private ActivityResultLauncher<Intent> drawingLauncher;
    private File pendingCameraFile;
    private int pendingAttachCursor = -1;

    private boolean pendingLegacyInlineMigration = false;
    private long pendingEditAttachmentId = -1L;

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
        attachmentController = new NoteAttachmentController(db);
        attachmentController.attachView(this);
        fileManager = new AttachmentFileManager(this);
        folderList = new ArrayList<>();

        SetupID();
        setupAttachments();
        registerAttachmentLaunchers();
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
            long preselectedFolderId = getIntent().getLongExtra(EXTRA_PRESELECTED_FOLDER_ID, -1L);
            if (preselectedFolderId > 0) {
                currentNote.setFolderId(preselectedFolderId);
            }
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
        View cbBtn = findViewById(R.id.btnCheckbox);
        if (cbBtn != null) cbBtn.setOnClickListener(v -> insertCheckbox());
        wireCheckboxTapToToggle();
    }

    private void insertBullet() {
        int start = etBody.getSelectionStart();
        Editable text = etBody.getText();
        text.insert(start, "\n• ");
        etBody.setSelection(start + 3);
    }

    private void insertCheckbox() {
        int cursor = etBody.getSelectionStart();
        if (cursor < 0) cursor = etBody.length();
        Editable text = etBody.getText();
        int newCursor = SpannableHelper.insertCheckbox(text, cursor, this);
        etBody.setSelection(Math.min(newCursor, etBody.length()));
        hasUnsavedChanges = true;
        if (currentNote != null && !currentNote.hasChecklist()) {
            currentNote.setHasChecklist(true);
            GameEngine.onFirstChecklist(this);
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private void wireCheckboxTapToToggle() {
        etBody.setOnTouchListener((view, event) -> {
            if (event.getAction() != android.view.MotionEvent.ACTION_UP) return false;
            int offset = coordsToOffset(event.getX(), event.getY());
            if (offset < 0) return false;
            Spannable text = etBody.getText();
            if (text == null) return false;
            if (SpannableHelper.toggleCheckboxAt(text, offset, this)) {
                hasUnsavedChanges = true;
                autoSaveHandler.removeCallbacks(autoSaveRunnable);
                autoSaveHandler.postDelayed(autoSaveRunnable, AUTO_SAVE_DELAY_MS);
                return true;
            }
            if (handleInlineAttachmentTap(text, offset)) {
                return true;
            }
            return false;
        });
    }
    private boolean handleInlineAttachmentTap(Spannable text, int offset) {
        int probeStart = Math.max(0, offset);
        int probeEnd = Math.min(text.length(), offset + 1);
        if (probeStart >= probeEnd) return false;
        android.text.style.ImageSpan[] spans = text.getSpans(
                probeStart, probeEnd, android.text.style.ImageSpan.class);
        if (spans.length == 0) return false;
        final long attId = SpannableHelper.parseAttachmentId(spans[0]);
        if (attId <= 0) return false;
        AppExecutors.getInstance().diskIO().execute(() -> {
            NoteAttachmentDao dao =
                    new NoteAttachmentDao(
                            Database.getInstance(this));
            final NoteAttachment att = dao.getById(attId);
            if (att == null) return;
            runOnUiThread(() -> onAttachmentClicked(att));
        });
        return true;
    }

    private int coordsToOffset(float x, float y) {
        android.text.Layout layout = etBody.getLayout();
        if (layout == null) return -1;
        int adjX = (int) (x - etBody.getTotalPaddingLeft() + etBody.getScrollX());
        int adjY = (int) (y - etBody.getTotalPaddingTop() + etBody.getScrollY());
        int line = layout.getLineForVertical(adjY);
        return layout.getOffsetForHorizontal(line, adjX);
    }

    private boolean onMenuItemClick(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_delete) {
            moveCurrentToTrash();
            return true;
        } else if (id == R.id.action_delete_forever) {
            confirmDeleteForever();
            return true;
        } else if (id == R.id.action_archive) {
            archiveCurrent(true);
            return true;
        } else if (id == R.id.action_unarchive) {
            archiveCurrent(false);
            return true;
        } else if (id == R.id.action_restore) {
            restoreCurrent();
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
        } else if (id == R.id.action_duplicate) {
            duplicateCurrentNote();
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
    private void duplicateCurrentNote() {
        if (currentNote == null || currentNote.getId() <= 0) {
            if (hasUnsavedChanges) saveNote();
            if (currentNote == null || currentNote.getId() <= 0) {
                Toast.makeText(this, "Save the note first", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        if (hasUnsavedChanges) saveNote();
        Toast.makeText(this, "Duplicating…", Toast.LENGTH_SHORT).show();
        noteController.duplicateNote(currentNote.getId(), getApplicationContext());
    }
    private void archiveCurrent(boolean archive) {
        if (currentNote == null || currentNote.getId() <= 0) { finish(); return; }
        autoSaveHandler.removeCallbacks(autoSaveRunnable);
        hasUnsavedChanges = false;
        noteController.toggleArchive(currentNote.getId(), archive);
        Toast.makeText(this, archive ? "Archived" : "Unarchived", Toast.LENGTH_SHORT).show();
        if (archive) GameEngine.onNoteArchived(this);
        finish();
    }

    private void moveCurrentToTrash() {
        if (currentNote == null || currentNote.getId() <= 0) {
            hasUnsavedChanges = false;
            finish();
            return;
        }
        autoSaveHandler.removeCallbacks(autoSaveRunnable);
        hasUnsavedChanges = false;
        noteController.moveToTrash(currentNote.getId());
        Toast.makeText(this, "Moved to Trash", Toast.LENGTH_SHORT).show();
        GameEngine.onNoteTrashed(this);
        finish();
    }
    private void restoreCurrent() {
        if (currentNote == null || currentNote.getId() <= 0) { finish(); return; }
        noteController.restoreFromTrash(currentNote.getId());
        Toast.makeText(this, "Restored", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void confirmDeleteForever() {
        if (currentNote == null || currentNote.getId() <= 0) { finish(); return; }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete forever?")
                .setMessage("This cannot be undone. Attachments will also be removed.")
                .setPositiveButton("Delete", (d, w) -> {
                    hasUnsavedChanges = false;
                    noteController.bulkDelete(Collections.singletonList(currentNote.getId()));
                    Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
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

    private void showColorPicker() {
        if (currentNote == null) return;
        String currentKey = currentNote.getColorKey() != null
                ? currentNote.getColorKey() : "Default";
        NoteColorBottomSheet sheet =
                NoteColorBottomSheet.newInstance(currentKey);
        sheet.setListener(key -> {
            currentNote.setColorKey(key);
            hasUnsavedChanges = true;
            saveNote();
            updateBackgroundColor();
        });
        sheet.show(getSupportFragmentManager(), "color_picker");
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
        cleanupOrphanedAttachments();
    }

    private Set<Long> collectInlineAttachmentIds() {
        Set<Long> ids = new HashSet<>();
        if (etBody == null) return ids;
        Editable body = etBody.getText();
        if (body == null) return ids;
        ImageSpan[] spans = body.getSpans(0, body.length(), ImageSpan.class);
        for (ImageSpan s : spans) {
            long id = SpannableHelper.parseAttachmentId(s);
            if (id > 0) ids.add(id);
        }
        return ids;
    }

    private void cleanupOrphanedAttachments() {
        if (currentNote == null || currentNote.getId() <= 0) return;
        final long noteId = currentNote.getId();
        final Set<Long> referenced = collectInlineAttachmentIds();
        final long recencyThreshold = System.currentTimeMillis() - 3000L;
        AppExecutors.getInstance().diskIO().execute(() -> {
            NoteAttachmentDao dao = new NoteAttachmentDao(Database.getInstance(this));
            List<NoteAttachment> all = dao.getByNoteId(noteId);
            boolean anyDeleted = false;
            for (NoteAttachment a : all) {
                if (referenced.contains(a.getId())) continue;
                if (a.getCreatedAt() > recencyThreshold) continue;
                fileManager.deleteAttachmentFile(a);
                dao.delete(a.getId());
                anyDeleted = true;
            }
            if (anyDeleted) {
                runOnUiThread(this::refreshAttachments);
            }
        });
    }

    private void SetupID() {
        etTitle = findViewById(R.id.etTitle);
        etBody = findViewById(R.id.etBody);
        tvLastEdited = findViewById(R.id.tvLastEdited);
        toolbar = findViewById(R.id.toolbar);
        rvAttachments = findViewById(R.id.rvAttachments);
    }

    private void setupAttachments() {
        attachmentAdapter = new AttachmentAdapter(this, fileManager);
        attachmentAdapter.setOnAttachmentClickListener(this::onAttachmentClicked);
        attachmentAdapter.setOnAttachmentRemoveListener(this::onAttachmentRemoveRequested);
        rvAttachments.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvAttachments.setAdapter(attachmentAdapter);

        View imgBtn     = findViewById(R.id.btnAttachImage);
        View photoBtn   = findViewById(R.id.btnAttachPhoto);
        View drawingBtn = findViewById(R.id.btnAttachDrawing);
        View voiceBtn   = findViewById(R.id.btnAttachVoice);
        if (imgBtn != null)     imgBtn.setOnClickListener(v -> { capturePendingCursor(); onAttachImageClicked(); });
        if (photoBtn != null)   photoBtn.setOnClickListener(v -> { capturePendingCursor(); onAttachPhotoClicked(); });
        if (drawingBtn != null) drawingBtn.setOnClickListener(v -> { capturePendingCursor(); onAttachDrawingClicked(); });
        if (voiceBtn != null)   voiceBtn.setOnClickListener(v -> { capturePendingCursor(); onAttachVoiceClicked(); });
    }

    private void capturePendingCursor() {
        if (etBody == null) {
            pendingAttachCursor = -1;
            return;
        }
        int sel = etBody.getSelectionStart();
        pendingAttachCursor = sel >= 0 ? sel : etBody.length();
        pendingLegacyInlineMigration = false;
    }

    private void registerAttachmentLaunchers() {
        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(),
                this::onImagePicked);
        takePictureLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                this::onPhotoTaken);
        cameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) launchCamera();
                    else Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show();
                });
        drawingLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() != RESULT_OK || result.getData() == null) return;
                    String path = result.getData().getStringExtra(DrawingActivity.EXTRA_RESULT_PATH);
                    if (path == null) return;
                    boolean editedInPlace = result.getData().getBooleanExtra(
                            DrawingActivity.EXTRA_EDIT_IN_PLACE, false);
                    if (editedInPlace) {
                        if (attachmentAdapter != null) attachmentAdapter.notifyDataSetChanged();
                        refreshAttachments();
                        if (pendingEditAttachmentId > 0) {
                            refreshInlineAttachmentSpan(pendingEditAttachmentId);
                        }
                    } else {
                        onDrawingSaved(new File(path));
                    }
                });
        micPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) launchVoiceRecorder();
                    else Toast.makeText(this, "Microphone permission denied",
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void onAttachVoiceClicked() {
        ensureNoteSavedBeforeAttach(() -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED) {
                launchVoiceRecorder();
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
            }
        });
    }

    private void launchVoiceRecorder() {
        VoiceRecorderBottomSheet sheet =
                new VoiceRecorderBottomSheet();
        sheet.setListener(this::onVoiceRecorded);
        sheet.show(getSupportFragmentManager(), "voice_recorder");
    }

    private void onVoiceRecorded(String absolutePath, long durationMs) {
        if (currentNote == null || currentNote.getId() <= 0) return;
        final long noteId = currentNote.getId();
        final File file = new File(absolutePath);
        AppExecutors.getInstance().diskIO().execute(() -> {
            String relative = fileManager.relativize(file);
            if (relative == null) return;
            NoteAttachment att = new NoteAttachment();
            att.setNoteId(noteId);
            att.setType(NoteAttachment.TYPE_AUDIO);
            att.setFilePath(relative);
            att.setMimeType("audio/mp4");
            att.setFileSize(file.length());
            att.setDurationMs(Math.max(0, durationMs));
            att.setSortOrder(attachmentAdapter.getItemCount());
            runOnUiThread(() -> {
                attachmentController.saveAttachment(att);
                GameEngine.onFirstMediaAttachment(this);
            });
        });
    }

    private void onAttachDrawingClicked() {
        ensureNoteSavedBeforeAttach(() -> drawingLauncher.launch(
                new Intent(this, DrawingActivity.class)));
    }

    private void onDrawingSaved(File file) {
        if (currentNote == null || currentNote.getId() <= 0 || !file.exists()) return;
        final long noteId = currentNote.getId();
        AppExecutors.getInstance().diskIO().execute(() -> {
            String relative = fileManager.relativize(file);
            if (relative == null) return;
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);

            String thumbRel = fileManager.newRelativePath(
                    AttachmentFileManager.SUBDIR_THUMBS, "jpg");
            File thumbFile = fileManager.resolve(thumbRel);
            if (thumbFile.getParentFile() != null) thumbFile.getParentFile().mkdirs();
            boolean thumbOk = ImageLoader.writeThumbnail(file, thumbFile, 320);

            NoteAttachment att = new NoteAttachment();
            att.setNoteId(noteId);
            att.setType(NoteAttachment.TYPE_DRAWING);
            att.setFilePath(relative);
            att.setMimeType("image/png");
            att.setFileSize(file.length());
            att.setWidth(Math.max(0, bounds.outWidth));
            att.setHeight(Math.max(0, bounds.outHeight));
            if (thumbOk) att.setThumbnailPath(thumbRel);
            att.setSortOrder(attachmentAdapter.getItemCount());

            runOnUiThread(() -> {
                attachmentController.saveAttachment(att);
                GameEngine.onFirstMediaAttachment(this);
            });
        });
    }

    private void onAttachImageClicked() {
        ensureNoteSavedBeforeAttach(() -> pickImageLauncher.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
    }

    private void onAttachPhotoClicked() {
        ensureNoteSavedBeforeAttach(() -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                    == PackageManager.PERMISSION_GRANTED) {
                launchCamera();
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
            }
        });
    }

    private void launchCamera() {
        try {
            pendingCameraFile = fileManager.createEmptyAttachmentFile(
                    AttachmentFileManager.SUBDIR_IMAGES, "jpg");
            Uri target = fileManager.uriFor(pendingCameraFile);
            takePictureLauncher.launch(target);
        } catch (Exception e) {
            pendingCameraFile = null;
            Toast.makeText(this, "Could not start camera: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
        }
    }
    private void ensureNoteSavedBeforeAttach(Runnable afterSaved) {
        if (currentNote != null && currentNote.getId() > 0) {
            afterSaved.run();
            return;
        }
        String titleText = etTitle.getText().toString().trim();
        String bodyText  = etBody.getText().toString().trim();
        if (titleText.isEmpty() && bodyText.isEmpty()) {
            etTitle.setText("Untitled");
        }
        saveNote();
        autoSaveHandler.postDelayed(() -> {
            if (currentNote != null && currentNote.getId() > 0) afterSaved.run();
            else Toast.makeText(this, "Could not save note first", Toast.LENGTH_SHORT).show();
        }, 150);
    }

    private void onImagePicked(Uri uri) {
        if (uri == null) return;
        if (currentNote == null || currentNote.getId() <= 0) {
            Toast.makeText(this, "Save note first", Toast.LENGTH_SHORT).show();
            return;
        }
        final long noteId = currentNote.getId();
        AppExecutors.getInstance().diskIO().execute(() -> {
            String mime = getContentResolver().getType(uri);
            String ext = AttachmentFileManager.extensionFromMime(mime);
            String relative = fileManager.copyUriToAttachment(
                    uri, AttachmentFileManager.SUBDIR_IMAGES, ext);
            if (relative == null) {
                runOnUiThread(() -> Toast.makeText(this, "Failed to copy image", Toast.LENGTH_SHORT).show());
                return;
            }
            persistImageAttachment(noteId, relative, mime);
        });
    }

    private void onPhotoTaken(Boolean success) {
        if (success == null || !success || pendingCameraFile == null) {
            if (pendingCameraFile != null && pendingCameraFile.exists()) pendingCameraFile.delete();
            pendingCameraFile = null;
            return;
        }
        if (currentNote == null || currentNote.getId() <= 0) {
            pendingCameraFile.delete();
            pendingCameraFile = null;
            return;
        }
        final long noteId = currentNote.getId();
        final File captured = pendingCameraFile;
        pendingCameraFile = null;
        AppExecutors.getInstance().diskIO().execute(() -> {
            String relative = fileManager.relativize(captured);
            if (relative == null) {
                runOnUiThread(() -> Toast.makeText(this, "Capture path invalid",
                        Toast.LENGTH_SHORT).show());
                return;
            }
            persistImageAttachment(noteId, relative, "image/jpeg");
        });
    }
    private void persistImageAttachment(long noteId, String relative, String mime) {
        File stored = fileManager.resolve(relative);
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(stored.getAbsolutePath(), bounds);

        String thumbRel = fileManager.newRelativePath(
                AttachmentFileManager.SUBDIR_THUMBS, "jpg");
        File thumbFile = fileManager.resolve(thumbRel);
        if (thumbFile.getParentFile() != null) thumbFile.getParentFile().mkdirs();
        boolean thumbOk = ImageLoader.writeThumbnail(stored, thumbFile, 320);

        NoteAttachment att = new NoteAttachment();
        att.setNoteId(noteId);
        att.setType(NoteAttachment.TYPE_IMAGE);
        att.setFilePath(relative);
        att.setMimeType(mime != null ? mime : "image/jpeg");
        att.setFileSize(stored.length());
        att.setWidth(Math.max(0, bounds.outWidth));
        att.setHeight(Math.max(0, bounds.outHeight));
        if (thumbOk) att.setThumbnailPath(thumbRel);
        att.setSortOrder(attachmentAdapter.getItemCount());

        runOnUiThread(() -> {
            attachmentController.saveAttachment(att);
            GameEngine.onFirstMediaAttachment(this);
        });
    }

    private void refreshAttachments() {
        if (currentNote == null || currentNote.getId() <= 0) {
            attachmentAdapter.setAttachments(new ArrayList<>());
            rvAttachments.setVisibility(View.GONE);
            return;
        }
        attachmentController.loadAttachments(currentNote.getId());
    }
    private void insertInlineAttachment(long attachmentId) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            NoteAttachmentDao dao =
                    new NoteAttachmentDao(
                            Database.getInstance(this));
            final NoteAttachment att = dao.getById(attachmentId);
            if (att == null) return;
            final Drawable thumb = decodeInlineThumbnail(att);
            if (thumb == null) return;
            runOnUiThread(() -> applyInlineAttachmentSpan(att, thumb));
        });
    }

    private void refreshInlineAttachmentSpan(long attachmentId) {
        if (attachmentId <= 0) return;
        final long targetId = attachmentId;
        pendingEditAttachmentId = -1L;
        AppExecutors.getInstance().diskIO().execute(() -> {
            NoteAttachmentDao dao =
                    new NoteAttachmentDao(
                            Database.getInstance(this));
            final NoteAttachment att = dao.getById(targetId);
            if (att == null) return;
            if (att.getThumbnailPath() != null && !att.getThumbnailPath().isEmpty()
                    && att.getFilePath() != null && !att.getFilePath().isEmpty()) {
                File src = fileManager.resolve(att.getFilePath());
                File thumb = fileManager.resolve(att.getThumbnailPath());
                if (src != null && src.exists() && thumb != null) {
                    if (thumb.getParentFile() != null) thumb.getParentFile().mkdirs();
                    ImageLoader.writeThumbnail(src, thumb, 320);
                }
            }
            final Drawable fresh = decodeInlineThumbnail(att);
            if (fresh == null) return;
            runOnUiThread(() -> swapInlineAttachmentSpan(att.getId(), fresh));
        });
    }

    private void swapInlineAttachmentSpan(long attachmentId,
                                          Drawable freshDrawable) {
        if (etBody == null || attachmentId <= 0 || freshDrawable == null) return;
        Editable body = etBody.getText();
        if (body == null) return;
        android.text.style.ImageSpan[] spans = body.getSpans(
                0, body.length(), android.text.style.ImageSpan.class);
        for (android.text.style.ImageSpan old : spans) {
            if (SpannableHelper.parseAttachmentId(old) != attachmentId) continue;
            int start = body.getSpanStart(old);
            int end = body.getSpanEnd(old);
            if (start < 0 || end < 0 || start >= end) return;
            int targetW = Math.max(1, (int) Math.min(freshDrawable.getIntrinsicWidth(), 600));
            int targetH = freshDrawable.getIntrinsicHeight() > 0
                    ? (int) Math.ceil(freshDrawable.getIntrinsicHeight()
                            * (targetW / (float) freshDrawable.getIntrinsicWidth()))
                    : targetW;
            freshDrawable.setBounds(0, 0, targetW, targetH);
            android.text.style.ImageSpan replacement = new android.text.style.ImageSpan(
                    freshDrawable,
                    SpannableHelper.ATTACHMENT_SRC_PREFIX + attachmentId,
                    android.text.style.ImageSpan.ALIGN_BOTTOM);
            body.removeSpan(old);
            body.setSpan(replacement, start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            etBody.invalidate();
            hasUnsavedChanges = true;
            saveNote();
            return;
        }
    }

    private void applyInlineAttachmentSpan(NoteAttachment att,
                                           Drawable thumb) {
        if (etBody == null || att == null || thumb == null) return;
        Editable body = etBody.getText();
        if (body == null) return;
        android.text.style.ImageSpan[] existing = body.getSpans(
                0, body.length(), android.text.style.ImageSpan.class);
        for (android.text.style.ImageSpan s : existing) {
            if (SpannableHelper.parseAttachmentId(s) == att.getId()) return;
        }
        int cursor = pendingAttachCursor >= 0
                ? Math.min(pendingAttachCursor, body.length())
                : body.length();
        int newCursor = SpannableHelper.insertAttachmentImage(
                body, cursor, att.getId(), thumb);
        etBody.setSelection(Math.min(newCursor, etBody.length()));
        pendingAttachCursor = -1;
        hasUnsavedChanges = true;
        saveNote();
    }

    private void migrateLegacyAttachmentsInline(List<NoteAttachment> attachments) {
        if (attachments == null || attachments.isEmpty() || etBody == null) return;
        Editable body = etBody.getText();
        if (body == null) return;
        Set<Long> referenced = new java.util.HashSet<>();
        ImageSpan[] spans = body.getSpans(
                0, body.length(), ImageSpan.class);
        for (ImageSpan s : spans) {
            long id = SpannableHelper.parseAttachmentId(s);
            if (id > 0) referenced.add(id);
        }
        final List<NoteAttachment> missing = new ArrayList<>();
        for (NoteAttachment a : attachments) {
            if (!referenced.contains(a.getId())) missing.add(a);
        }
        if (missing.isEmpty()) return;
        AppExecutors.getInstance().diskIO().execute(() -> {
            final List<Pair<NoteAttachment, Drawable>> decoded =
                    new ArrayList<>();
            for (NoteAttachment a : missing) {
                Drawable d = decodeInlineThumbnail(a);
                if (d != null) decoded.add(Pair.create(a, d));
            }
            if (decoded.isEmpty()) return;
            runOnUiThread(() -> {
                Editable target = etBody.getText();
                if (target == null) return;
                boolean appendedAny = false;
                for (Pair<NoteAttachment, Drawable> p : decoded) {
                    boolean alreadyThere = false;
                    ImageSpan[] current = target.getSpans(
                            0, target.length(), ImageSpan.class);
                    for (ImageSpan s : current) {
                        if (SpannableHelper.parseAttachmentId(s) == p.first.getId()) {
                            alreadyThere = true; break;
                        }
                    }
                    if (alreadyThere) continue;
                    SpannableHelper.insertAttachmentImage(
                            target, target.length(), p.first.getId(), p.second);
                    appendedAny = true;
                }
                if (appendedAny) {
                    hasUnsavedChanges = true;
                    saveNote();
                }
            });
        });
    }

    private Drawable decodeInlineThumbnail(NoteAttachment att) {
        if (att == null) return null;
        if (att.isAudio()) {
            Drawable d = ContextCompat.getDrawable(this, R.drawable.ic_speaker);
            if (d != null) {
                int size = (int) (getResources().getDisplayMetrics().density * 48);
                d.setBounds(0, 0, size, size);
            }
            return d;
        }
        String path = att.getThumbnailPath() != null && !att.getThumbnailPath().isEmpty()
                ? att.getThumbnailPath() : att.getFilePath();
        if (path == null || path.isEmpty()) return null;
        File f = fileManager.resolve(path);
        if (f == null || !f.exists()) return null;
        int maxEdge = (int) (getResources().getDisplayMetrics().density * 200);
        Bitmap bmp = decodeScaledBitmap(f.getAbsolutePath(), maxEdge);
        if (bmp == null) return null;
        BitmapDrawable drawable =
                new BitmapDrawable(getResources(), bmp);
        drawable.setBounds(0, 0, bmp.getWidth(), bmp.getHeight());
        return drawable;
    }

    private static Bitmap decodeScaledBitmap(String path, int maxEdge) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            int w = bounds.outWidth, h = bounds.outHeight;
            if (w <= 0 || h <= 0) return null;
            int sample = 1;
            while (Math.max(w, h) / (sample * 2) >= maxEdge) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            opts.inPreferredConfig = android.graphics.Bitmap.Config.RGB_565;
            return BitmapFactory.decodeFile(path, opts);
        } catch (OutOfMemoryError | Exception e) {
            return null;
        }
    }

    private AttachmentImageGetter createImageGetter() {
        NoteAttachmentDao dao =
                new NoteAttachmentDao(
                        Database.getInstance(this));
        return new AttachmentImageGetter(this, dao, fileManager);
    }

    private MediaPlayer audioPlayer;

    private void onAttachmentClicked(NoteAttachment attachment) {
        if (attachment == null) return;
        if (attachment.isAudio()) {
            playAudio(attachment);
        } else if (attachment.isDrawing()) {
            editDrawing(attachment);
        } else if (attachment.isImage()) {
            previewImage(attachment);
        }
    }

    private void previewImage(NoteAttachment attachment) {
        if (attachment.getFilePath() == null || attachment.getFilePath().isEmpty()) {
            Toast.makeText(this, "File missing", Toast.LENGTH_SHORT).show();
            return;
        }
        startActivity(ImagePreviewActivity.newIntent(this, attachment.getFilePath()));
    }

    private void editDrawing(NoteAttachment attachment) {
        if (attachment.getFilePath() == null || attachment.getFilePath().isEmpty()) {
            Toast.makeText(this, "Drawing file missing", Toast.LENGTH_SHORT).show();
            return;
        }
        File f = fileManager.resolve(attachment.getFilePath());
        if (f == null || !f.exists()) {
            Toast.makeText(this, "Drawing file missing", Toast.LENGTH_SHORT).show();
            return;
        }
        pendingEditAttachmentId = attachment.getId();
        Intent intent = new Intent(this, DrawingActivity.class);
        intent.putExtra(DrawingActivity.EXTRA_EDIT_FILE_PATH, f.getAbsolutePath());
        intent.putExtra(DrawingActivity.EXTRA_EDIT_IN_PLACE, true);
        drawingLauncher.launch(intent);
    }

    private void playAudio(NoteAttachment attachment) {
        File f = fileManager.resolve(attachment.getFilePath());
        if (f == null || !f.exists()) {
            Toast.makeText(this, "Audio file missing", Toast.LENGTH_SHORT).show();
            return;
        }
        stopAudio();
        try {
            audioPlayer = new MediaPlayer();
            audioPlayer.setDataSource(f.getAbsolutePath());
            audioPlayer.setOnCompletionListener(mp -> stopAudio());
            audioPlayer.prepare();
            audioPlayer.start();
            Toast.makeText(this, "Playing…", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            stopAudio();
            Toast.makeText(this, "Playback failed", Toast.LENGTH_SHORT).show();
        }
    }

    private void stopAudio() {
        if (audioPlayer != null) {
            try { audioPlayer.stop(); } catch (IllegalStateException ignored) {}
            try { audioPlayer.release(); } catch (Exception ignored) {}
            audioPlayer = null;
        }
    }

    private void onAttachmentRemoveRequested(NoteAttachment attachment) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Remove attachment?")
                .setMessage("The file will be permanently deleted.")
                .setPositiveButton("Remove", (d, w) -> {
                    fileManager.deleteAttachmentFile(attachment);
                    attachmentController.deleteAttachment(attachment.getId());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onAttachmentsLoaded(List<NoteAttachment> attachments) {
        attachmentAdapter.setAttachments(attachments);
        rvAttachments.setVisibility(View.GONE);
        if (currentNote != null) {
            boolean has = !attachments.isEmpty();
            if (currentNote.hasAttachments() != has) {
                currentNote.setHasAttachments(has);
            }
        }
        if (pendingLegacyInlineMigration) {
            pendingLegacyInlineMigration = false;
            migrateLegacyAttachmentsInline(attachments);
        }
    }

    @Override
    public void onAttachmentSaved(long attachmentId) {
        refreshAttachments();
        if (attachmentId > 0) {
            insertInlineAttachment(attachmentId);
        }
    }

    @Override
    public void onAttachmentDeleted() {
        refreshAttachments();
    }

    @Override public void onNotesLoaded(List<Note> notes) {}

    @Override
    public void onNoteLoaded(Note note) {
        currentNote = note;
        if (note != null) {
            etTitle.setText(note.getTitle());
            if (note.getBodyHtml() != null && !note.getBodyHtml().isEmpty()) {
                etBody.setText(SpannableHelper.fromHtml(
                        note.getBodyHtml(), this, createImageGetter()));
            } else {
                etBody.setText(note.getBody());
            }
            tvLastEdited.setText("Edited " + DateUtils.getRelativeTime(note.getUpdatedAt()));
            hasUnsavedChanges = false;
            updateBackgroundColor();
            configureMenuForState(note);
            pendingLegacyInlineMigration = true;
            refreshAttachments();
        }
    }
    private void configureMenuForState(Note note) {
        Menu menu = toolbar.getMenu();
        MenuItem pinItem        = menu.findItem(R.id.action_pin);
        MenuItem colorItem      = menu.findItem(R.id.action_color);
        MenuItem folderItem     = menu.findItem(R.id.action_folder);
        MenuItem hideItem       = menu.findItem(R.id.action_hide);
        MenuItem flashcardsItem = menu.findItem(R.id.action_to_flashcards);
        MenuItem archiveItem    = menu.findItem(R.id.action_archive);
        MenuItem unarchiveItem  = menu.findItem(R.id.action_unarchive);
        MenuItem restoreItem    = menu.findItem(R.id.action_restore);
        MenuItem deleteItem     = menu.findItem(R.id.action_delete);
        MenuItem deleteForever  = menu.findItem(R.id.action_delete_forever);

        boolean trashed  = note.isTrashed();
        boolean archived = note.isArchived();
        boolean hidden   = note.isHidden();

        setVisible(pinItem,        !trashed);
        setVisible(colorItem,      !trashed);
        setVisible(folderItem,     !trashed && !hidden);
        setVisible(hideItem,       !trashed && !archived && !hidden);
        setVisible(flashcardsItem, !trashed);
        setVisible(archiveItem,    !trashed && !archived);
        setVisible(unarchiveItem,  !trashed && archived);
        setVisible(restoreItem,    trashed);
        setVisible(deleteItem,     !trashed);
        setVisible(deleteForever,  trashed);

        etTitle.setEnabled(!trashed);
        etBody.setEnabled(!trashed);
        if (trashed) {
            tvLastEdited.setText("In Trash — restore to edit");
        }
    }

    private static void setVisible(MenuItem item, boolean visible) {
        if (item != null) item.setVisible(visible);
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
    public void onNoteDuplicated(long newNoteId) {
        if (newNoteId <= 0) {
            Toast.makeText(this, "Could not duplicate note", Toast.LENGTH_SHORT).show();
            return;
        }
        Snackbar.make(findViewById(R.id.main), "Copied", Snackbar.LENGTH_LONG)
                .setAction("Open", v -> {
                    Intent intent = new Intent(this, NoteEditorActivity.class);
                    intent.putExtra(EXTRA_NOTE_ID, newNoteId);
                    startActivity(intent);
                    finish();
                })
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        noteController.detachView();
        folderController.detachView();
        if (attachmentController != null) attachmentController.detachView();
        stopAudio();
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
            return;
        }
        Drawable bg =
                NoteColorHelper.resolveBackgroundDrawable(this, colorKey);
        if (bg != null) {
            mainLayout.setBackground(bg);
        } else {
            mainLayout.setBackgroundColor(NoteColorHelper.resolveNoteColor(this, colorKey));
        }
    }

    @Override public void onFolderSaved(long folderId) {}
    @Override public void onFolderDeleted() {}
}