package com.beriii.studyvault.controller;

import com.beriii.studyvault.model.dao.FlashcardDao;
import com.beriii.studyvault.model.dao.FlashcardDeckDao;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Flashcard;
import com.beriii.studyvault.model.entity.FlashcardDeck;
import com.beriii.studyvault.model.entity.Note;
import com.beriii.studyvault.utils.AppExecutors;

import java.util.ArrayList;
import java.util.List;
//to be implement using AI
public class FlashcardController {
    public interface FlashcardView {
        void onDecksLoaded(List<FlashcardDeck> decks);
        void onCardsLoaded(List<Flashcard> cards);
        void onDeckCreated(long deckId, int cardCount);
        void onCardUpdated();
        void onDeckDeleted();
        void onError(String message);
    }

    private FlashcardView view;
    private final FlashcardDeckDao deckDao;
    private final FlashcardDao cardDao;
    private final AppExecutors executors;

    public FlashcardController(Database db) {
        this.deckDao = new FlashcardDeckDao(db);
        this.cardDao = new FlashcardDao(db);
        this.executors = AppExecutors.getInstance();
    }
    public void attachView(FlashcardView view) {
        this.view = view;
    }
    public void detachView() {
        this.view = null;
    }

    public void loadDecks() {
        executors.diskIO().execute(() -> {
            List<FlashcardDeck> decks = deckDao.getAll();
            executors.mainThread().execute(() -> {
                if (view != null) view.onDecksLoaded(decks);
            });
        });
    }

    public void loadCards(long deckId) {
        executors.diskIO().execute(() -> {
            List<Flashcard> cards = cardDao.getByDeckId(deckId);
            executors.mainThread().execute(() -> {
                if (view != null) view.onCardsLoaded(cards);
            });
        });
    }

    public void loadDueCards(long deckId) {
        executors.diskIO().execute(() -> {
            List<Flashcard> cards = cardDao.getDueCards(deckId);
            if (cards.isEmpty()) {
                cards = cardDao.getByDeckId(deckId);
            }
            List<Flashcard> finalCards = cards;
            executors.mainThread().execute(() -> {
                if (view != null) view.onCardsLoaded(finalCards);
            });
        });
    }

    public void convertNoteToFlashcards(Note note, String deckName) {
        executors.diskIO().execute(() -> {
            List<Flashcard> cards = parseNoteToFlashcards(note);
            if (cards.isEmpty()) {
                executors.mainThread().execute(() -> {
                    if (view != null) view.onError("Could not extract flashcards from this note. Use Q&A format (question? followed by answer on next line).");
                });
                return;
            }

            FlashcardDeck deck = new FlashcardDeck();
            deck.setName(deckName);
            deck.setNoteId(note.getId());
            deck.setCardCount(cards.size());
            long deckId = deckDao.insert(deck);

            for (int i = 0; i < cards.size(); i++) {
                Flashcard card = cards.get(i);
                card.setDeckId(deckId);
                card.setCardOrder(i);
                cardDao.insert(card);
            }

            int count = cards.size();
            executors.mainThread().execute(() -> {
                if (view != null) view.onDeckCreated(deckId, count);
            });
        });
    }

    public void createEmptyDeck(String name) {
        executors.diskIO().execute(() -> {
            FlashcardDeck deck = new FlashcardDeck();
            deck.setName(name);
            long deckId = deckDao.insert(deck);
            executors.mainThread().execute(() -> {
                if (view != null) view.onDeckCreated(deckId, 0);
            });
        });
    }

    public void updateFullDeck(long deckId, List<Flashcard> cards) {
        executors.diskIO().execute(() -> {
            cardDao.deleteByDeckId(deckId);
            for (int i = 0; i < cards.size(); i++) {
                Flashcard card = cards.get(i);
                card.setDeckId(deckId);
                card.setCardOrder(i);
                if (card.getEaseFactor() == 0) card.setEaseFactor(2.5);
                cardDao.insert(card);
            }
            deckDao.updateCardCount(deckId, cards.size());
            executors.mainThread().execute(() -> {
                if (view != null) view.onCardUpdated();
            });
        });
    }

    public void addCard(long deckId, String front, String back) {
        executors.diskIO().execute(() -> {
            Flashcard card = new Flashcard();
            card.setDeckId(deckId);
            card.setFront(front);
            card.setBack(back);
            int count = cardDao.getCountByDeck(deckId);
            card.setCardOrder(count);
            cardDao.insert(card);
            deckDao.updateCardCount(deckId, count + 1);
            executors.mainThread().execute(() -> {
                if (view != null) view.onCardUpdated();
            });
        });
    }

    public void updateCardAfterReview(Flashcard card, int quality) {
        // SM-2 algorithm
        if (quality >= 3) {
            if (card.getRepetitions() == 0) {
                card.setIntervalDays(1);
            } else if (card.getRepetitions() == 1) {
                card.setIntervalDays(6);
            } else {
                card.setIntervalDays((int) Math.round(card.getIntervalDays() * card.getEaseFactor()));
            }
            card.setRepetitions(card.getRepetitions() + 1);
        } else {
            card.setRepetitions(0);
            card.setIntervalDays(1);
        }

        double newEase = card.getEaseFactor() + (0.1 - (5 - quality) * (0.08 + (5 - quality) * 0.02));
        if (newEase < 1.3) newEase = 1.3;
        card.setEaseFactor(newEase);
        card.setNextReviewDate(System.currentTimeMillis() + (card.getIntervalDays() * 86400000L));

        executors.diskIO().execute(() -> {
            cardDao.update(card);
            executors.mainThread().execute(() -> {
                if (view != null) view.onCardUpdated();
            });
        });
    }

    public void deleteDeck(long deckId) {
        executors.diskIO().execute(() -> {
            deckDao.delete(deckId);
            executors.mainThread().execute(() -> {
                if (view != null) view.onDeckDeleted();
            });
        });
    }

    private List<Flashcard> parseNoteToFlashcards(Note note) {
        List<Flashcard> cards = new ArrayList<>();
        String body = note.getBody();
        if (body == null || body.trim().isEmpty()) return cards;

        // Strategy 1: Q&A format (lines ending with ?)
        String[] lines = body.split("\\n");
        for (int i = 0; i < lines.length - 1; i++) {
            String line = lines[i].trim();
            if (line.endsWith("?") && !lines[i + 1].trim().isEmpty()) {
                Flashcard card = new Flashcard();
                card.setFront(line);
                card.setBack(lines[i + 1].trim());
                cards.add(card);
                i++;
            }
        }

        // Strategy 2: Dash-separated (- term: definition or - term - definition)
        if (cards.isEmpty()) {
            for (String line : lines) {
                String trimmed = line.trim();
                if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
                    trimmed = trimmed.substring(2);
                    int colonIdx = trimmed.indexOf(": ");
                    int dashIdx = trimmed.indexOf(" - ");
                    if (colonIdx > 0) {
                        Flashcard card = new Flashcard();
                        card.setFront(trimmed.substring(0, colonIdx).trim());
                        card.setBack(trimmed.substring(colonIdx + 2).trim());
                        cards.add(card);
                    } else if (dashIdx > 0) {
                        Flashcard card = new Flashcard();
                        card.setFront(trimmed.substring(0, dashIdx).trim());
                        card.setBack(trimmed.substring(dashIdx + 3).trim());
                        cards.add(card);
                    }
                }
            }
        }

        // Strategy 3: Paragraph pairs
        if (cards.isEmpty()) {
            String[] paragraphs = body.split("\\n\\n+");
            for (int i = 0; i < paragraphs.length - 1; i += 2) {
                String front = paragraphs[i].trim();
                String back = paragraphs[i + 1].trim();
                if (!front.isEmpty() && !back.isEmpty()) {
                    Flashcard card = new Flashcard();
                    card.setFront(front);
                    card.setBack(back);
                    cards.add(card);
                }
            }
        }

        return cards;
    }

}
