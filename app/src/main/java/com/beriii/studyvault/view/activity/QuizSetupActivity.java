package com.beriii.studyvault.view.activity;

import static com.beriii.studyvault.utils.DataConstants.EXTRA_DECK_ID;

import android.content.Intent;
import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.beriii.studyvault.R;
import com.beriii.studyvault.controller.QuizController;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Flashcard;
import com.beriii.studyvault.model.entity.QuizResult;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.utils.ThemeManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

public class QuizSetupActivity extends AppCompatActivity implements QuizController.QuizView {

    public static final String EXTRA_QUESTION_COUNT = "question_count";
    public static final String EXTRA_INSTANT_FEEDBACK = "instant_feedback";
    public static final String EXTRA_PROMPT_TERM = "prompt_term";
    public static final String EXTRA_PROMPT_DEF = "prompt_def";
    public static final String EXTRA_MODE_WRITTEN = "mode_written";
    public static final String EXTRA_MODE_MCQ = "mode_mcq";
    public static final String EXTRA_MODE_TF = "mode_tf";

    public static final String EXTRA_SHUFFLE = "shuffle";
    public static final String EXTRA_AUTO_TTS = "auto_tts";

    private long deckId;
    private QuizController controller;
    private int totalCards = 0;

    private TextView tvDeckName, tvCardCount;
    private TextInputEditText etQuestionCount;
    private SwitchMaterial switchInstantFeedback, switchShuffle, switchAutoTts;
    private CheckBox cbPromptTerm, cbPromptDefinition;
    private CheckBox cbFormatWritten, cbFormatMultipleChoice, cbFormatTrueFalse;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyFont(this, PrefManager.getInstance().getFontStyle());
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz_setup);
        ThemeManager.applyFont(this, PrefManager.getInstance().getFontStyle());
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        deckId = getIntent().getLongExtra(EXTRA_DECK_ID, -1);
        if (deckId == -1) {
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvDeckName = findViewById(R.id.tvDeckName);
        tvCardCount = findViewById(R.id.tvCardCount);
        etQuestionCount = findViewById(R.id.etQuestionCount);
        switchShuffle = findViewById(R.id.switchShuffle);
        switchAutoTts = findViewById(R.id.switchAutoTts);
        switchInstantFeedback = findViewById(R.id.switchInstantFeedback);
        cbPromptTerm = findViewById(R.id.cbPromptTerm);
        cbPromptDefinition = findViewById(R.id.cbPromptDefinition);
        cbFormatWritten = findViewById(R.id.cbFormatWritten);
        cbFormatMultipleChoice = findViewById(R.id.cbFormatMultipleChoice);
        cbFormatTrueFalse = findViewById(R.id.cbFormatTrueFalse);
        MaterialButton btnStartQuiz = findViewById(R.id.btnStartQuiz);

        btnStartQuiz.setOnClickListener(v -> startQuiz());

        controller = new QuizController(Database.getInstance(this));
        controller.attachView(this);
        controller.prepareQuiz(deckId);
    }

    private void startQuiz() {
        if (totalCards == 0) {
            Toast.makeText(this, "No cards to quiz on!", Toast.LENGTH_SHORT).show();
            return;
        }

        String countText = etQuestionCount.getText().toString().trim();
        int questionCount = totalCards;
        if (!countText.isEmpty()) {
            try {
                questionCount = Integer.parseInt(countText);
                if (questionCount <= 0) questionCount = 1;
                if (questionCount > totalCards) questionCount = totalCards;
            } catch (NumberFormatException e) {}
        }

        boolean pTerm = cbPromptTerm.isChecked();
        boolean pDef = cbPromptDefinition.isChecked();
        if (!pTerm && !pDef) {
            Toast.makeText(this, "Select at least one Prompt Type!", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean fWritten = cbFormatWritten.isChecked();
        boolean fMcq = cbFormatMultipleChoice.isChecked();
        boolean fTf = cbFormatTrueFalse.isChecked();
        if (!fWritten && !fMcq && !fTf) {
            Toast.makeText(this, "Select at least one Question Format!", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(this, QuizActivity.class);
        intent.putExtra(EXTRA_DECK_ID, deckId);
        intent.putExtra(EXTRA_QUESTION_COUNT, questionCount);
        intent.putExtra(EXTRA_SHUFFLE, switchShuffle.isChecked());
        intent.putExtra(EXTRA_AUTO_TTS, switchAutoTts.isChecked());
        intent.putExtra(EXTRA_INSTANT_FEEDBACK, switchInstantFeedback.isChecked());
        intent.putExtra(EXTRA_PROMPT_TERM, pTerm);
        intent.putExtra(EXTRA_PROMPT_DEF, pDef);
        intent.putExtra(EXTRA_MODE_WRITTEN, fWritten);
        intent.putExtra(EXTRA_MODE_MCQ, fMcq);
        intent.putExtra(EXTRA_MODE_TF, fTf);
        startActivity(intent);
        finish();
    }

    @Override
    public void onQuizReady(List<Flashcard> cards) {
        totalCards = cards.size();
        tvCardCount.setText("Total Cards: " + totalCards);
        etQuestionCount.setText(String.valueOf(totalCards));
    }

    @Override
    public void onQuizResultSaved(QuizResult result) {}

    @Override
    public void onError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        controller.detachView();
    }
}
