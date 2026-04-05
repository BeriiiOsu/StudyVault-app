package com.beriii.studyvault.view.fragment;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import android.content.Intent;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;

import android.speech.tts.TextToSpeech;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import com.beriii.studyvault.R;
import com.beriii.studyvault.utils.GameEngine;
import com.beriii.studyvault.view.activity.FlashcardResultActivity;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.controller.FlashcardController;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Flashcard;
import com.beriii.studyvault.model.entity.FlashcardDeck;
import com.beriii.studyvault.utils.ThemeManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;


public class FlashcardStudyFragment extends Fragment implements FlashcardController.FlashcardView, TextToSpeech.OnInitListener{

    private static final String ARG_DECK_ID = "deck_id";
    private static final String ARG_DECK_NAME = "deck_name";

    private FlashcardController controller;
    private List<Flashcard> cards;
    private int currentIndex = 0;
    private boolean showingAnswer = false;

    private boolean showDefinitionFirst = false;
    private boolean autoTts = false;
    private boolean isTtsInitialized = false;
    private TextToSpeech tts;

    private TextView tvProgress, tvDeckName, tvCardLabel, tvCardContent;
    private TextView tvLearningCount, tvKnownCount;
    private MaterialCardView cardFlashcard, cardLearning, cardKnown;
    private ImageButton btnStudySettings, btnTts;
    
    private com.google.android.material.progressindicator.LinearProgressIndicator progressBar;

    private int learningCount = 0;
    private int knownCount = 0;
    
    private List<Flashcard> initialSessionCards = new ArrayList<>();
    private List<Flashcard> currentLearningCards = new ArrayList<>();
    
    private ActivityResultLauncher<Intent> resultLauncher;

    public FlashcardStudyFragment() {
    }
    public static FlashcardStudyFragment newInstance(long deckId, String deckName) {
        FlashcardStudyFragment fragment = new FlashcardStudyFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_DECK_ID, deckId);
        args.putString(ARG_DECK_NAME, deckName);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        resultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == FlashcardResultActivity.RESULT_REVIEW_LEARNING) {
                    reviewLearning();
                } else if (result.getResultCode() == FlashcardResultActivity.RESULT_RESTART) {
                    restartAll();
                } else {
                    if (getActivity() != null) {
                        getActivity().onBackPressed();
                    }
                }
            }
        );
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ThemeManager.applyFont(getActivity(), PrefManager.getInstance().getFontStyle());

        controller = new FlashcardController(Database.getInstance(requireContext()));
        controller.attachView(this);

        showDefinitionFirst = PrefManager.getInstance().isShowDefinitionFirst();
        autoTts = PrefManager.getInstance().isAutoTtsEnabled();

        tts = new TextToSpeech(requireContext(), this);

        tvProgress = view.findViewById(R.id.tvProgress);
        tvDeckName = view.findViewById(R.id.tvDeckName);
        tvCardLabel = view.findViewById(R.id.tvCardLabel);
        tvCardContent = view.findViewById(R.id.tvCardContent);
        cardFlashcard = view.findViewById(R.id.cardFlashcard);
        cardLearning = view.findViewById(R.id.cardLearning);
        cardKnown = view.findViewById(R.id.cardKnown);
        tvLearningCount = view.findViewById(R.id.tvLearningCount);
        tvKnownCount = view.findViewById(R.id.tvKnownCount);

        progressBar = view.findViewById(R.id.progressBar);

        float distance = 8000;
        float scale = getResources().getDisplayMetrics().density * distance;
        cardFlashcard.setCameraDistance(scale);

        btnStudySettings = view.findViewById(R.id.btnStudySettings);
        btnTts = view.findViewById(R.id.btnTts);

        if (getArguments() != null) {
            tvDeckName.setText(getArguments().getString(ARG_DECK_NAME, ""));
        }

        btnStudySettings.setOnClickListener(this::showSettingsMenu);
        btnTts.setOnClickListener(v -> speakCurrentText());

        setupSwipeGestures();

        long deckId = getArguments() != null ? getArguments().getLong(ARG_DECK_ID, -1) : -1;
        if (deckId > 0) {
            controller.loadDueCards(deckId);
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupSwipeGestures() {
        cardFlashcard.setOnTouchListener(new View.OnTouchListener() {
            private float dX, dY;
            private boolean isMoved = false;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (cards == null || currentIndex >= cards.size()) return false;
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        dX = v.getTranslationX() - event.getRawX();
                        dY = v.getTranslationY() - event.getRawY();
                        isMoved = false;
                        v.animate().cancel();
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        float newX = event.getRawX() + dX;
                        float newY = event.getRawY() + dY;

                        v.setTranslationX(newX);
                        v.setTranslationY(newY);
                        v.setRotation(newX / 20f);
                        
                        if (Math.abs(newX) > 20 || Math.abs(newY) > 20) {
                            isMoved = true;
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                        float transX = v.getTranslationX();
                        if (transX > 300) {
                            animateCardOffScreenAndRate(v, true);
                        } else if (transX < -300) {
                            animateCardOffScreenAndRate(v, false);
                        } else {
                            v.animate().translationX(0).translationY(0).rotation(0).setDuration(200)
                                .setInterpolator(new android.view.animation.OvershootInterpolator()).start();
                            if (!isMoved) {
                                toggleFlip();
                            }
                        }
                        return true;

                    default:
                        return false;
                }
            }
        });
    }

    private void animateCardOffScreenAndRate(View v, boolean isRight) {
        float width = getResources().getDisplayMetrics().widthPixels;
        float targetX = isRight ? width : -width;
        
        v.animate()
            .translationX(targetX)
            .rotation(isRight ? 45 : -45)
            .setDuration(300)
            .setInterpolator(new android.view.animation.AccelerateInterpolator())
            .setListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    if (isRight) {
                        knownCount++;
                        tvKnownCount.setText("Known: " + knownCount);
                        rateCard(4); // Good
                    } else {
                        learningCount++;
                        tvLearningCount.setText("Learning: " + learningCount);
                        if (currentIndex < cards.size()) {
                            currentLearningCards.add(cards.get(currentIndex));
                        }
                        rateCard(0); // Again
                    }
                    v.setTranslationX(0f);
                    v.setTranslationY(0f);
                    v.setRotation(0f);
                    v.animate().setListener(null);
                }
            })
            .start();
    }

    private void showSettingsMenu(View view) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View bottomSheetView = getLayoutInflater().inflate(R.layout.layout_study_settings, null);
        dialog.setContentView(bottomSheetView);

        SwitchMaterial switchOrientation = bottomSheetView.findViewById(R.id.switchOrientation);
        SwitchMaterial switchTts = bottomSheetView.findViewById(R.id.switchTts);
        MaterialButton btnShuffle = bottomSheetView.findViewById(R.id.btnShuffle);
        MaterialButton btnRestart = bottomSheetView.findViewById(R.id.btnRestart);

        switchOrientation.setChecked(showDefinitionFirst);
        switchTts.setChecked(autoTts);

        switchOrientation.setOnCheckedChangeListener((buttonView, isChecked) -> {
            showDefinitionFirst = isChecked;
            PrefManager.getInstance().setShowDefinitionFirst(isChecked);
            currentIndex = 0;
            showCard();
        });

        switchTts.setOnCheckedChangeListener((buttonView, isChecked) -> {
            autoTts = isChecked;
            PrefManager.getInstance().setAutoTtsEnabled(isChecked);
        });

        btnShuffle.setOnClickListener(v -> {
            Collections.shuffle(cards);
            currentIndex = 0;
            showCard();
            dialog.dismiss();
        });

        btnRestart.setOnClickListener(v -> {
            currentIndex = 0;
            showCard();
            dialog.dismiss();
        });

        dialog.show();
    }
    private void flipCard(Runnable onMidpoint) {
        ObjectAnimator flipOut = ObjectAnimator.ofFloat(cardFlashcard, "rotationY", 0f, 90f);
        flipOut.setDuration(150);
        ObjectAnimator flipIn = ObjectAnimator.ofFloat(cardFlashcard, "rotationY", -90f, 0f);
        flipIn.setDuration(150);
        flipOut.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                onMidpoint.run();
                flipIn.start();
            }
        });
        flipOut.start();
    }

    private void rateCard(int quality) {
        if (cards == null || currentIndex >= cards.size()) return;
        Flashcard card = cards.get(currentIndex);
        controller.updateCardAfterReview(card, quality);
        currentIndex++;
        showCard();
    }
    private void showCard() {
        progressBar.setProgress(currentIndex);
        if (currentIndex >= cards.size()) {
            btnTts.setVisibility(View.GONE);
            cardFlashcard.setOnTouchListener(null);
            cardFlashcard.setVisibility(View.GONE);
            cardKnown.setVisibility(View.GONE);
            cardLearning.setVisibility(View.GONE);

            GameEngine.onStudySessionComplete(requireContext());
            
            Intent intent = new Intent(requireContext(), FlashcardResultActivity.class);
            intent.putExtra(FlashcardResultActivity.EXTRA_KNOWN_COUNT, knownCount);
            intent.putExtra(FlashcardResultActivity.EXTRA_LEARNING_COUNT, learningCount);
            resultLauncher.launch(intent);
            return;
        }
        btnTts.setVisibility(View.VISIBLE);
        Flashcard card = cards.get(currentIndex);
        tvProgress.setText((currentIndex + 1) + " / " + cards.size());

        tvCardLabel.setText(showDefinitionFirst ? "DEFINITION" : "QUESTION");
        tvCardContent.setText(showDefinitionFirst ? card.getBack() : card.getFront());

        showingAnswer = false;

        if(autoTts) speakCurrentText();
    }
    
    private void reviewLearning() {
        this.cards = new ArrayList<>(currentLearningCards);
        resetSession();
    }

    private void restartAll() {
        this.cards = new  ArrayList<>(initialSessionCards);
        resetSession();
    }

    private void resetSession() {
        this.currentLearningCards.clear();
        this.learningCount = 0;
        this.knownCount = 0;
        this.currentIndex = 0;
        tvLearningCount.setText("Learning: 0");
        tvKnownCount.setText("Known: 0");
        progressBar.setMax(cards.size());
        
        cardFlashcard.setVisibility(View.VISIBLE);
        cardKnown.setVisibility(View.VISIBLE);
        cardLearning.setVisibility(View.VISIBLE);
        
        setupSwipeGestures();
        showCard();
    }
    private void speakCurrentText() {
        if (cards == null || currentIndex >= cards.size() || tts == null || !isTtsInitialized) return;
        Flashcard card = cards.get(currentIndex);
        String textToSpeak;

        if (!showingAnswer) {
            textToSpeak = showDefinitionFirst ? card.getBack() : card.getFront();
        } else {
            textToSpeak = showDefinitionFirst ? card.getFront() : card.getBack();
        }

        tts.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, null);
    }

    private void toggleFlip() {
        if (cards == null || currentIndex >= cards.size()) return;

        flipCard(() -> {
            Flashcard card = cards.get(currentIndex);
            showingAnswer = !showingAnswer;
            
            if (showingAnswer) {
                tvCardLabel.setText(showDefinitionFirst ? "QUESTION" : "ANSWER");
                tvCardContent.setText(showDefinitionFirst ? card.getFront() : card.getBack());
            } else {
                tvCardLabel.setText(showDefinitionFirst ? "DEFINITION" : "QUESTION");
                tvCardContent.setText(showDefinitionFirst ? card.getBack() : card.getFront());
            }
            if(autoTts) speakCurrentText();
        });
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_flashcard_study, container, false);
    }

    @Override
    public void onDecksLoaded(List<FlashcardDeck> decks) {}

    @Override
    public void onCardsLoaded(List<Flashcard> cards) {
        if (this.initialSessionCards.isEmpty() && !cards.isEmpty()) {
            this.initialSessionCards = new ArrayList<>(cards);
        }
        this.cards = new ArrayList<>(cards);
        progressBar.setMax(this.cards.size());
        currentIndex = 0;
        if (this.cards.isEmpty()) {
            tvCardLabel.setText("");
            tvCardContent.setText("No cards in this deck yet.");
            cardFlashcard.setOnTouchListener(null);
        } else {
            showCard();
        }
    }

    @Override
    public void onDeckCreated(long deckId, int cardCount) {}

    @Override
    public void onCardUpdated() {}

    @Override
    public void onDeckDeleted() {}

    @Override
    public void onError(String message) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        controller.detachView();
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            int result = tts.setLanguage(Locale.getDefault());
            if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                isTtsInitialized = true;
                if (autoTts && cards != null && !cards.isEmpty()) {
                    speakCurrentText();
                }
            } else {
                Toast.makeText(requireContext(), "TTS Language not supported", Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(requireContext(), "TTS Initialization failed", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getActivity() != null) {
            View fab = getActivity().findViewById(R.id.fab);
            if (fab != null) {
                fab.setVisibility(View.GONE);
            }
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (getActivity() != null) {
            View fab = getActivity().findViewById(R.id.fab);
            if (fab != null) {
                fab.setVisibility(View.VISIBLE);
            }
        }
    }
}