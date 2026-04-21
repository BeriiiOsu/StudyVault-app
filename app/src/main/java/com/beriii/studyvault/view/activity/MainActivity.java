package com.beriii.studyvault.view.activity;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.beriii.studyvault.R;
import com.beriii.studyvault.model.dao.FlashcardDao;
import com.beriii.studyvault.model.dao.FlashcardDeckDao;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Flashcard;
import com.beriii.studyvault.model.entity.FlashcardDeck;
import com.beriii.studyvault.utils.AiConfig;
import com.beriii.studyvault.utils.AiService;
import com.beriii.studyvault.utils.AppExecutors;
import com.beriii.studyvault.utils.DataConstants;
import com.beriii.studyvault.utils.DocxParser;
import com.beriii.studyvault.utils.GameEngine;
import com.beriii.studyvault.utils.MarkdownHelper;
import com.beriii.studyvault.utils.NetworkUtil;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.utils.ThemeManager;
import com.beriii.studyvault.view.fragment.FlashcardFragment;
import com.beriii.studyvault.view.fragment.NotesFragment;
import com.beriii.studyvault.view.fragment.PomodoroFragment;
import com.beriii.studyvault.view.fragment.ProfileFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.snackbar.Snackbar;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private FloatingActionButton fab;
    private BottomNavigationView bottomNav;
    private int currentNavId = R.id.nav_notes;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ThemeManager.applyTheme(PrefManager.getInstance().getThemeMode());
        ThemeManager.applyFont(this, PrefManager.getInstance().getFontStyle());

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        SetupLaunchers();
        SetupIDs();
        SetupBottomNav();
        SetupFAB();
        requestAppPermissions();
        com.beriii.studyvault.work.TrashAutoPurgeWorker.schedule(getApplicationContext());
    }

    private void requestAppPermissions() {
        List<String> permissionsToRequest = new ArrayList<>();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS);
            }
        }

        if (checkSelfPermission(Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add(Manifest.permission.CAMERA);
        }

        if (!permissionsToRequest.isEmpty()) {
            requestPermissions(permissionsToRequest.toArray(new String[0]), 100);
        }
    }

    private boolean isFabExpanded = false;
    private View fabOverlay;
    private LinearLayout layoutFabCamera, layoutFabFile, layoutFabNote;

    private ActivityResultLauncher<Void> cameraLauncher;
    private ActivityResultLauncher<String[]> fileLauncher;
    // Captured at FAB tap so AI scan results can auto-assign the folder that was active
    // when the user started the scan (they may switch tabs before the async result lands).
    private long pendingAiScanFolderId = -1L;

    private void SetupLaunchers() {
        cameraLauncher = registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), result -> {
            if (result != null) {
                processDocumentImage(result);
            }
        });
        fileLauncher = registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
            if (uri != null) {
                processDocumentFile(uri);
            }
        });
    }

    private void processDocumentImage(android.graphics.Bitmap bitmap) {
        String base64 = AiService.bitmapToBase64(bitmap);
        showAiOptionsDialog("image/jpeg", base64, null);
    }

    private void processDocumentFile(android.net.Uri uri) {
        try {
            String mimeType = getContentResolver().getType(uri);
            if (mimeType != null && mimeType.contains("wordprocessingml")) {
                String extractedText = DocxParser.extractText(this, uri);
                if (extractedText == null || extractedText.trim().isEmpty()) {
                    new MaterialAlertDialogBuilder(this)
                        .setTitle("Format Error")
                        .setMessage("No readable text could be found inside this DOCX document.")
                        .setPositiveButton("Okay", null)
                        .show();
                    return;
                }
                showAiOptionsDialog("text/plain", null, extractedText);
            } else {
                InputStream is = getContentResolver().openInputStream(uri);
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                int nRead;
                byte[] data = new byte[16384];
                while ((nRead = is.read(data, 0, data.length)) != -1) {
                    buffer.write(data, 0, nRead);
                }
                String base64 = Base64.encodeToString(buffer.toByteArray(), Base64.NO_WRAP);
                showAiOptionsDialog("application/pdf", base64, null);
            }
        } catch (Exception e) {
            Toast.makeText(this, "Failed to read file", Toast.LENGTH_SHORT).show();
        }
    }

    private void showAiOptionsDialog(String mimeType, String base64Payload, String rawTextPayload) {
        String[] options = {"1. Extract exact note", "2. Highlight key points", "3. Generate Flashcards"};
        new MaterialAlertDialogBuilder(this)
            .setTitle("AI Processing Options")
            .setItems(options, (dialog, which) -> {
                String baseCommand = "If there are absolutely no readable words or sentences in the provided document, reply EXACTLY with 'NO_TEXT_DETECTED' and nothing else.\nOtherwise, your very first line of output must ALWAYS start with 'TITLE:::' followed by a short, fitting title for this document. The rest of your content goes on the following lines.\n\nTask: ";
                String prompt = baseCommand;
                if (which == 0) prompt += "Transcribe all text from this document exactly as it is, maintaining paragraphs.";
                else if (which == 1) prompt += "Extract the most crucial key points into bullet points using Markdown format.";
                else if (which == 2) prompt += "Extract facts and formulate exact flashcards formatted purely as 'TERM|||DEFINITION'. Put each term on a new line and separate the term and definition strictly by |||.";
                
                if (rawTextPayload != null) {
                    prompt += "\n\nPayload: " + rawTextPayload;
                }
                
                String selectedModel = PrefManager.getInstance().getAiModel();
                executeAiRequest(selectedModel, prompt, base64Payload, mimeType, which);
            })
            .show();
    }

    private void executeAiRequest(String modelName, String prompt, String base64Payload, String mimeType, int optionIndex) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setPadding(64, 64, 64, 64);
        layout.setGravity(android.view.Gravity.CENTER_VERTICAL);

        CircularProgressIndicator progressIndicator = new CircularProgressIndicator(this);
        progressIndicator.setIndeterminate(true);
        layout.addView(progressIndicator);

        TextView tvMessage = new TextView(this);
        tvMessage.setText("AI network is scanning...");
        tvMessage.setTextSize(16f);
        tvMessage.setPadding(48, 0, 0, 0);
        layout.addView(tvMessage);

        AlertDialog pd = new MaterialAlertDialogBuilder(this)
            .setView(layout)
            .setCancelable(false)
            .create();
            
        pd.show();

        AiService.generateContent(modelName, prompt, base64Payload, mimeType, new AiService.AiCallback() {
            @Override
            public void onSuccess(String result) {
                pd.dismiss();
                if (result == null || result.trim().isEmpty() || result.trim().equals("NO_TEXT_DETECTED") || result.trim().contains("NO_TEXT_DETECTED")) {
                    new MaterialAlertDialogBuilder(MainActivity.this)
                        .setTitle("Scan Failed")
                        .setMessage("No readable words or sentences were detected in the provided file.")
                        .setPositiveButton("Okay", null)
                        .show();
                    return;
                }
                
                String finalTitle = "AI Generated Note";
                String finalBody = result;
                if (result.contains("TITLE:::")) {
                    int firstNewline = result.indexOf('\n');
                    if(firstNewline != -1) {
                        finalTitle = result.substring(8, firstNewline).trim();
                        finalBody = result.substring(firstNewline + 1).trim();
                    } else {
                        finalTitle = result.replace("TITLE:::", "").trim();
                        finalBody = "";
                    }
                }

                GameEngine.onAiScan(MainActivity.this);

                if (optionIndex == 0 || optionIndex == 1) {
                     Intent intent = new Intent(MainActivity.this, NoteEditorActivity.class);
                     intent.putExtra("AI_TITLE", finalTitle);
                     intent.putExtra("AI_CONTENT", MarkdownHelper.parseMarkdownToHtml(finalBody));
                     if (pendingAiScanFolderId > 0) {
                         intent.putExtra(DataConstants.EXTRA_PRESELECTED_FOLDER_ID, pendingAiScanFolderId);
                     }
                     pendingAiScanFolderId = -1L;
                     startActivity(intent);
                } else {
                     pendingAiScanFolderId = -1L;
                     processFlashcardResult(finalTitle, finalBody);
                }
            }

            @Override
            public void onError(String error) {
                pd.dismiss();
                new MaterialAlertDialogBuilder(MainActivity.this)
                    .setTitle("AI Generation Failed")
                    .setMessage(error)
                    .setPositiveButton("Okay", null)
                    .show();
            }
        });
    }

    private void processFlashcardResult(String title, String bodyText) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            FlashcardDeckDao deckDao = new FlashcardDeckDao(Database.getInstance(this));
            FlashcardDao cardDao = new FlashcardDao(Database.getInstance(this));

            FlashcardDeck deck = new FlashcardDeck();

            String safeTitle = title.replaceAll("\\*", "").trim();
            deck.setName(safeTitle.isEmpty() ? "AI Generated Flashcards" : safeTitle);
            long deckId = deckDao.insert(deck);

            String[] lines = bodyText.split("\n");
            int count = 0;
            for (String line : lines) {
                if (line.contains("|||")) {
                    String[] parts = line.split("\\|\\|\\|");
                    if (parts.length >= 2) {
                        Flashcard f = new Flashcard();
                        f.setDeckId(deckId);
                        f.setFront(parts[0].replaceAll("^[-*•#]\\s+", "").replaceAll("\\*\\*", "").trim());
                        f.setBack(parts[1].replaceAll("\\*\\*", "").trim());
                        f.setEaseFactor(2.5);
                        cardDao.insert(f);
                        count++;
                    }
                }
            }
            deckDao.updateCardCount(deckId, count);

            GameEngine.onDeckCreated(MainActivity.this, true);

            AppExecutors.getInstance().mainThread().execute(() -> {
                Intent intent = new Intent(MainActivity.this, DeckEditorActivity.class);
                intent.putExtra(DeckEditorActivity.EXTRA_DECK_ID, deckId);
                startActivity(intent);
            });
        });
    }

    private void SetupFAB() {
        fab.setOnClickListener(v -> {
            if (currentNavId == R.id.nav_notes) {
                toggleFab();
            } else if (currentNavId == R.id.nav_flashcards) {
                FlashcardFragment frag = (FlashcardFragment)getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
                if(frag != null) frag.showCreateDeckDialog();
            }
        });

        fabOverlay.setOnClickListener(v -> closeFab());

        findViewById(R.id.fabCamera).setOnClickListener(v -> {
            closeFab();
            startCameraScan();
        });

        findViewById(R.id.fabFile).setOnClickListener(v -> {
            closeFab();
            startFileScan();
        });

        findViewById(R.id.fabNote).setOnClickListener(v -> {
            closeFab();
            if (currentNavId == R.id.nav_notes) {
                Intent intent = new Intent(this, NoteEditorActivity.class);
                long folderId = getCurrentSelectedFolderId();
                if (folderId > 0) {
                    intent.putExtra(DataConstants.EXTRA_PRESELECTED_FOLDER_ID, folderId);
                }
                startActivity(intent);
            }
        });
    }

    /**
     * Returns the folder id currently selected in {@link NotesFragment}'s chip group,
     * or -1 if no folder is selected or the Notes tab is not active.
     * Used by FAB handlers so newly created notes inherit the current folder filter.
     */
    private long getCurrentSelectedFolderId() {
        if (currentNavId != R.id.nav_notes) return -1L;
        Fragment frag = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
        if (frag instanceof NotesFragment) {
            return ((NotesFragment) frag).getSelectedFolderId();
        }
        return -1L;
    }
    
    private void startCameraScan() {
        if (!hasValidApiKey()) {
            showMissingApiKeyDialog();
            return;
        }

        if (!NetworkUtil.isInternetAvailable(this)) {
            Snackbar.make(findViewById(R.id.main), "Internet connection required for AI scan", Snackbar.LENGTH_LONG).show();
            return;
        }
        pendingAiScanFolderId = getCurrentSelectedFolderId();
        cameraLauncher.launch(null);
    }

    private void startFileScan() {
        if (!hasValidApiKey()) {
            showMissingApiKeyDialog();
            return;
        }

        if (!NetworkUtil.isInternetAvailable(this)) {
            Snackbar.make(findViewById(R.id.main), "Internet connection required for AI scan", Snackbar.LENGTH_LONG).show();
            return;
        }
        pendingAiScanFolderId = getCurrentSelectedFolderId();
        fileLauncher.launch(new String[]{"application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"});
    }

    private void toggleFab() {
        if (isFabExpanded) {
            closeFab();
        } else {
            openFab();
        }
    }

    private void openFab() {
        isFabExpanded = true;
        fab.animate().rotation(45f).setDuration(200).start();
        fabOverlay.setVisibility(View.VISIBLE);
        fabOverlay.setAlpha(0f);
        fabOverlay.animate().alpha(1f).setDuration(200).start();

        layoutFabNote.setVisibility(View.VISIBLE);
        layoutFabFile.setVisibility(View.VISIBLE);
        layoutFabCamera.setVisibility(View.VISIBLE);

        layoutFabNote.setTranslationY(50f);
        layoutFabNote.setAlpha(0f);
        layoutFabNote.animate().translationY(0f).alpha(1f).setDuration(200).start();

        layoutFabFile.setTranslationY(50f);
        layoutFabFile.setAlpha(0f);
        layoutFabFile.animate().translationY(0f).alpha(1f).setStartDelay(50).setDuration(200).start();

        layoutFabCamera.setTranslationY(50f);
        layoutFabCamera.setAlpha(0f);
        layoutFabCamera.animate().translationY(0f).alpha(1f).setStartDelay(100).setDuration(200).start();
    }

    private void closeFab() {
        isFabExpanded = false;
        fab.animate().rotation(0f).setDuration(200).start();
        fabOverlay.animate().alpha(0f).setDuration(200).withEndAction(() -> fabOverlay.setVisibility(View.GONE)).start();

        layoutFabNote.animate().translationY(50f).alpha(0f).setStartDelay(100).setDuration(200).withEndAction(() -> layoutFabNote.setVisibility(View.GONE)).start();
        layoutFabFile.animate().translationY(50f).alpha(0f).setStartDelay(50).setDuration(200).withEndAction(() -> layoutFabFile.setVisibility(View.GONE)).start();
        layoutFabCamera.animate().translationY(50f).alpha(0f).setStartDelay(0).setDuration(200).withEndAction(() -> layoutFabCamera.setVisibility(View.GONE)).start();
    }

    private void SetupBottomNav() {
        bottomNav.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(0, 0, 0, 0);
            return insets;
        });
        bottomNav.setOnItemSelectedListener(item ->{
            int id = item.getItemId();
            currentNavId = id;
            Fragment fragment;
            if(id == R.id.nav_notes){
                fragment = new NotesFragment();
                fab.setVisibility(View.VISIBLE);
            }else if(id == R.id.nav_flashcards){
                fragment = new FlashcardFragment();
                fab.setVisibility(View.VISIBLE);
            }else if (id == R.id.nav_timer) {
                fragment = new PomodoroFragment();
                fab.setVisibility(View.GONE);
            } else if (id == R.id.nav_profile) {
                fragment = new ProfileFragment();
                fab.setVisibility(View.GONE);
            } else {
                return false;
            }

            getSupportFragmentManager().beginTransaction().replace(R.id.fragmentContainer, fragment).commit();
            return true;
        });
        bottomNav.setSelectedItemId(R.id.nav_notes);
    }

    private void SetupIDs() {
        fab = findViewById(R.id.fab);
        bottomNav = findViewById(R.id.bottomNav);
        fabOverlay = findViewById(R.id.fabOverlay);
        layoutFabCamera = findViewById(R.id.layoutFabCamera);
        layoutFabFile = findViewById(R.id.layoutFabFile);
        layoutFabNote = findViewById(R.id.layoutFabNote);
    }

    private boolean hasValidApiKey() {
        String customKey = PrefManager.getInstance().getGeminiApiKey();
        return (customKey != null && !customKey.trim().isEmpty()) ||
                (AiConfig.GEMINI_API_KEY != null && !AiConfig.GEMINI_API_KEY.isEmpty());
    }

    private void showMissingApiKeyDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("API Key Required")
                .setMessage("You need to set up a valid Gemini API Key in the Settings to use the AI Scanner.")
                .setPositiveButton("Go to Settings", (dialog, which) -> {
                    Intent intent = new Intent(MainActivity.this, SettingsActivity.class);
                    startActivity(intent);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}