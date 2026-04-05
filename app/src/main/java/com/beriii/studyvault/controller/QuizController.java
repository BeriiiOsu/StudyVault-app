package com.beriii.studyvault.controller;

import com.beriii.studyvault.model.dao.FlashcardDao;
import com.beriii.studyvault.model.dao.QuizResultDao;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Flashcard;
import com.beriii.studyvault.model.entity.QuizResult;
import com.beriii.studyvault.utils.AppExecutors;

import java.util.Collections;
import java.util.List;

public class QuizController {
    public interface QuizView {
        void onQuizReady(List<Flashcard> cards);
        void onQuizResultSaved(QuizResult result);
        void onError(String message);
    }

    private QuizView view;
    private final FlashcardDao cardDao;
    private final QuizResultDao quizResultDao;
    private final AppExecutors executors;

    public QuizController(Database db) {
        this.cardDao = new FlashcardDao(db);
        this.quizResultDao = new QuizResultDao(db);
        this.executors = AppExecutors.getInstance();
    }

    public void attachView(QuizView view) {
        this.view = view;
    }
    public void detachView() {
        this.view = null;
    }

    public void prepareQuiz(long deckId) {
        executors.diskIO().execute(() -> {
            List<Flashcard> cards = cardDao.getByDeckId(deckId);
            if (cards.isEmpty()) {
                executors.mainThread().execute(() -> {
                    if (view != null) view.onError("No flashcards in this deck.");
                });
                return;
            }
            executors.mainThread().execute(() -> {
                if (view != null) view.onQuizReady(cards);
            });
        });
    }

    public void saveQuizResult(long deckId, int score, int totalQuestions, int timeTakenSec) {
        executors.diskIO().execute(() -> {
            QuizResult result = new QuizResult();
            result.setDeckId(deckId);
            result.setScore(score);
            result.setTotalQuestions(totalQuestions);
            result.setTimeTakenSec(timeTakenSec);
            result.setDateTaken(System.currentTimeMillis());
            quizResultDao.insert(result);
            executors.mainThread().execute(() -> {
                if (view != null) view.onQuizResultSaved(result);
            });
        });
    }

    public boolean checkAnswer(String userAnswer, String correctAnswer) {
        if (userAnswer == null || correctAnswer == null) return false;
        String normalized = userAnswer.trim().toLowerCase();
        String correct = correctAnswer.trim().toLowerCase();
        return normalized.equals(correct) || correct.contains(normalized) || normalized.contains(correct);
    }
}
