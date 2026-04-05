package com.beriii.studyvault.view.activity;

import static com.beriii.studyvault.utils.DataConstants.EXTRA_DECK_ID;
import static com.beriii.studyvault.view.activity.QuizSetupActivity.*;

import android.os.Bundle;
import android.os.SystemClock;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.beriii.studyvault.R;
import com.beriii.studyvault.controller.QuizController;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Flashcard;
import com.beriii.studyvault.model.entity.QuizResult;
import com.beriii.studyvault.utils.GameEngine;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.utils.ThemeManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class QuizActivity extends AppCompatActivity implements QuizController.QuizView {
    private QuizController quizController;
    private List<Flashcard> cards;
    private int currentIndex = 0;
    private int score = 0;
    private long startTime;
    private long deckId;
    private boolean answerRevealed = false;

    // Intents settings
    private int reqQuestionCount;
    private boolean instantFeedback;
    private boolean reqPromptTerm;
    private boolean reqPromptDef;
    private boolean reqModeWritten;
    private boolean reqModeMcq;
    private boolean reqModeTf;
    private boolean reqShuffle;
    private boolean reqAutoTts;

    private LinearProgressIndicator progressBar;
    private TextView tvQuestionCount, tvTimer, tvQuestion, tvFeedback;
    private EditText etAnswer;
    private MaterialButton btnSubmit;
    private LinearLayout layoutResult;
    private TextView tvResultScore, tvResultDetails, tvResultXp;

    private LinearLayout layoutMcq, layoutTf;
    private MaterialButton[] btnMcq = new MaterialButton[4];
    private MaterialButton btnTfTrue, btnTfFalse;

    private String currentAnswerExpected = "";
    private int currentMode = 0; // 0=Written, 1=MCQ, 2=TF

    private TextToSpeech tts;
    private boolean ttsReady = false;
    private String pendingSpeech = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_quiz);
        ThemeManager.applyFont(this, PrefManager.getInstance().getFontStyle());
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        deckId = getIntent().getLongExtra(EXTRA_DECK_ID, -1);
        reqQuestionCount = getIntent().getIntExtra(EXTRA_QUESTION_COUNT, 10);
        instantFeedback = getIntent().getBooleanExtra(EXTRA_INSTANT_FEEDBACK, true);
        reqPromptTerm = getIntent().getBooleanExtra(EXTRA_PROMPT_TERM, true);
        reqPromptDef = getIntent().getBooleanExtra(EXTRA_PROMPT_DEF, false);
        reqModeWritten = getIntent().getBooleanExtra(EXTRA_MODE_WRITTEN, true);
        reqModeMcq = getIntent().getBooleanExtra(EXTRA_MODE_MCQ, false);
        reqModeTf = getIntent().getBooleanExtra(EXTRA_MODE_TF, false);
        reqShuffle = getIntent().getBooleanExtra(EXTRA_SHUFFLE, true);
        reqAutoTts = getIntent().getBooleanExtra(EXTRA_AUTO_TTS, false);

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.getDefault());
                ttsReady = true;
                if (pendingSpeech != null) {
                    tts.speak(pendingSpeech, TextToSpeech.QUEUE_FLUSH, null, null);
                    pendingSpeech = null;
                }
            }
        });

        Database db = Database.getInstance(this);
        quizController = new QuizController(db);
        quizController.attachView(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        progressBar = findViewById(R.id.progressBar);
        tvQuestionCount = findViewById(R.id.tvQuestionCount);
        tvTimer = findViewById(R.id.tvTimer);
        tvQuestion = findViewById(R.id.tvQuestion);
        tvFeedback = findViewById(R.id.tvFeedback);
        
        etAnswer = findViewById(R.id.etAnswer);
        layoutMcq = findViewById(R.id.layoutMcq);
        btnMcq[0] = findViewById(R.id.btnMcq0);
        btnMcq[1] = findViewById(R.id.btnMcq1);
        btnMcq[2] = findViewById(R.id.btnMcq2);
        btnMcq[3] = findViewById(R.id.btnMcq3);
        layoutTf = findViewById(R.id.layoutTf);
        btnTfTrue = findViewById(R.id.btnTfTrue);
        btnTfFalse = findViewById(R.id.btnTfFalse);

        btnSubmit = findViewById(R.id.btnSubmit);
        layoutResult = findViewById(R.id.layoutResult);
        tvResultScore = findViewById(R.id.tvResultScore);
        tvResultDetails = findViewById(R.id.tvResultDetails);
        tvResultXp = findViewById(R.id.tvResultXp);

        findViewById(R.id.btnFinish).setOnClickListener(v -> finish());

        btnSubmit.setOnClickListener(v -> {
            if (answerRevealed) {
                nextQuestion();
            } else {
                if(currentMode == 0) {
                    processAnswer(etAnswer.getText().toString().trim(), null);
                }
            }
        });

        for (MaterialButton btn : btnMcq) {
            btn.setOnClickListener(v -> {
                if (!answerRevealed) processAnswer(btn.getText().toString(), btn);
            });
        }
        btnTfTrue.setOnClickListener(v -> {
            if (!answerRevealed) processAnswer("True", btnTfTrue);
        });
        btnTfFalse.setOnClickListener(v -> {
            if (!answerRevealed) processAnswer("False", btnTfFalse);
        });

        quizController.prepareQuiz(deckId);
    }

    @Override
    public void onQuizReady(List<Flashcard> loadedCards) {
        if (loadedCards.isEmpty()) {
            onError("No flashcards found.");
            return;
        }
        if (reqShuffle) {
            Collections.shuffle(loadedCards);
        }
        this.cards = loadedCards.subList(0, Math.min(reqQuestionCount, loadedCards.size()));
        progressBar.setMax(this.cards.size());
        startTime = SystemClock.elapsedRealtime();
        showQuestion();
    }

    private void showQuestion() {
        if (currentIndex >= cards.size()) {
            showResults();
            return;
        }

        Flashcard card = cards.get(currentIndex);
        tvQuestionCount.setText(String.format(Locale.getDefault(), "%d / %d", currentIndex + 1, cards.size()));
        progressBar.setProgress(currentIndex);
        updateTimer();
        tvFeedback.setVisibility(View.GONE);
        answerRevealed = false;

        Random rand = new Random();

        // Determine Prompt Direction
        boolean askTerm = false;
        if (reqPromptTerm && reqPromptDef) {
            askTerm = rand.nextBoolean();
        } else if (reqPromptTerm) {
            askTerm = true;
        }

        if (askTerm) {
            tvQuestion.setText(card.getBack());
            currentAnswerExpected = card.getFront();
        } else {
            tvQuestion.setText(card.getFront());
            currentAnswerExpected = card.getBack();
        }

        // Determine Format
        List<Integer> formats = new ArrayList<>();
        if (reqModeWritten) formats.add(0);
        if (reqModeMcq && cards.size() >= 4) formats.add(1);
        if (reqModeTf) formats.add(2);

        if (formats.isEmpty()) { 
            currentMode = 0;
        } else {
            currentMode = formats.get(rand.nextInt(formats.size()));
        }

        etAnswer.setVisibility(View.GONE);
        layoutMcq.setVisibility(View.GONE);
        layoutTf.setVisibility(View.GONE);
        btnSubmit.setVisibility(View.GONE);

        if (currentMode == 0) {
            // Written
            etAnswer.setVisibility(View.VISIBLE);
            btnSubmit.setVisibility(View.VISIBLE);
            etAnswer.setText("");
            etAnswer.setEnabled(true);
            btnSubmit.setText(instantFeedback ? "Check Answer" : "Submit");
        } else if (currentMode == 1) {
            // MCQ
            layoutMcq.setVisibility(View.VISIBLE);
            List<String> options = new ArrayList<>();
            options.add(currentAnswerExpected);
            
            // Gather 3 random wrong answers
            List<Flashcard> pool = new ArrayList<>(cards);
            Collections.shuffle(pool);
            for (Flashcard f : pool) {
                String wrongAns = askTerm ? f.getFront() : f.getBack();
                if (!wrongAns.equalsIgnoreCase(currentAnswerExpected) && !options.contains(wrongAns)) {
                    options.add(wrongAns);
                    if (options.size() == 4) break;
                }
            }
            
            // If we couldnt find 3 distinct wrong answers, fill with dummy
            while (options.size() < 4) {
                 options.add("Option " + rand.nextInt(9999));
            }
            
            Collections.shuffle(options);
            for (int i = 0; i < 4; i++) {
                btnMcq[i].setText(options.get(i));
                btnMcq[i].setStrokeColorResource(R.color.grey);
                btnMcq[i].setTextColor(getColor(R.color.black));
                btnMcq[i].setEnabled(true);
            }
        } else if (currentMode == 2) {
            // TF
            layoutTf.setVisibility(View.VISIBLE);
            btnTfTrue.setEnabled(true);
            btnTfFalse.setEnabled(true);
            btnTfTrue.setStrokeColorResource(R.color.grey);
            btnTfFalse.setStrokeColorResource(R.color.grey);
            btnTfTrue.setTextColor(getColor(R.color.black));
            btnTfFalse.setTextColor(getColor(R.color.black));

            boolean isTrue = rand.nextBoolean();
            if (isTrue) {
                currentAnswerExpected = "True";
                tvQuestion.setText(tvQuestion.getText() + "\n\n" + (askTerm ? card.getFront() : card.getBack()));
            } else {
                currentAnswerExpected = "False";
                // Get a wrong answer
                String wrongAns = "";
                for (Flashcard f : cards) {
                    wrongAns = askTerm ? f.getFront() : f.getBack();
                    if (!wrongAns.equalsIgnoreCase(askTerm ? card.getFront() : card.getBack())) break;
                }
                tvQuestion.setText(tvQuestion.getText() + "\n\n" + wrongAns);
            }
        }

        if (reqAutoTts && tts != null) {
            String speech = tvQuestion.getText().toString();
            if (ttsReady) {
                tts.speak(speech, TextToSpeech.QUEUE_FLUSH, null, null);
            } else {
                pendingSpeech = speech;
            }
        }
    }

    private void processAnswer(String userAnswer, MaterialButton clickedButton) {
        boolean correct = false;
        if (currentMode == 0) {
            correct = quizController.checkAnswer(userAnswer, currentAnswerExpected);
        } else {
            // Exact match for MCQ / TF
            correct = userAnswer.equalsIgnoreCase(currentAnswerExpected);
        }

        if (correct) score++;

        if (!instantFeedback) {
            nextQuestion();
            return;
        }

        // Apply Instant Feedback UI
        answerRevealed = true;
        tvFeedback.setVisibility(View.VISIBLE);

        if (correct) {
            tvFeedback.setText("Correct!");
            tvFeedback.setTextColor(getColor(R.color.quiz_green));
        } else {
            tvFeedback.setText("Incorrect. Expected: " + currentAnswerExpected);
            tvFeedback.setTextColor(getColor(R.color.red));
        }

        if (currentMode == 0) {
            etAnswer.setEnabled(false);
            btnSubmit.setText("Next Question");
        } else if (currentMode == 1) {
            for (MaterialButton btn : btnMcq) {
                btn.setEnabled(false);
                if (btn.getText().toString().equalsIgnoreCase(currentAnswerExpected)) {
                    btn.setStrokeColorResource(R.color.quiz_green);
                    btn.setTextColor(getColor(R.color.quiz_green));
                } else if (btn == clickedButton && !correct) {
                    btn.setStrokeColorResource(R.color.red);
                    btn.setTextColor(getColor(R.color.red));
                }
            }
            btnSubmit.setVisibility(View.VISIBLE);
            btnSubmit.setText("Next Question");
        } else if (currentMode == 2) {
            btnTfTrue.setEnabled(false);
            btnTfFalse.setEnabled(false);
            
            MaterialButton expectedBtn = currentAnswerExpected.equalsIgnoreCase("True") ? btnTfTrue : btnTfFalse;
            expectedBtn.setStrokeColorResource(R.color.quiz_green);
            expectedBtn.setTextColor(getColor(R.color.quiz_green));

            if (!correct && clickedButton != null) {
                clickedButton.setStrokeColorResource(R.color.red);
                clickedButton.setTextColor(getColor(R.color.red));
            }
            
            btnSubmit.setVisibility(View.VISIBLE);
            btnSubmit.setText("Next Question");
        }
    }

    private void nextQuestion() {
        currentIndex++;
        showQuestion();
    }

    private void showResults() {
        long elapsed = (SystemClock.elapsedRealtime() - startTime) / 1000;
        int timeSec = (int) elapsed;

        quizController.saveQuizResult(deckId, score, cards.size(), timeSec);

        GameEngine.onQuizCompleted(this, score, cards.size(), timeSec);

        int percentage = (cards.size() > 0) ? (int) Math.round((score * 100.0) / cards.size()) : 0;
        tvResultScore.setText(percentage + "%");
        tvResultDetails.setText(score + " / " + cards.size());
        int xpEarned = GameEngine.XP_QUIZ + (percentage == 100 ? GameEngine.XP_QUIZ_PERFECT : 0);
        tvResultXp.setText("+" + xpEarned + " XP earned");

        tvQuestionCount.setVisibility(View.GONE);
        tvTimer.setVisibility(View.GONE);
        findViewById(R.id.cardQuestion).setVisibility(View.GONE);
        findViewById(R.id.layoutAnswerArea).setVisibility(View.GONE);
        tvFeedback.setVisibility(View.GONE);
        btnSubmit.setVisibility(View.GONE);

        layoutResult.setVisibility(View.VISIBLE);
    }

    private void updateTimer() {
        long elapsed = (SystemClock.elapsedRealtime() - startTime) / 1000;
        tvTimer.setText(String.format(Locale.getDefault(), "%d:%02d", elapsed / 60, elapsed % 60));
    }

    @Override
    public void onQuizResultSaved(QuizResult result) {}

    @Override
    public void onError(String message) {
        tvQuestion.setText(message);
        btnSubmit.setVisibility(View.GONE);
        if(etAnswer != null) etAnswer.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
        quizController.detachView();
    }
}