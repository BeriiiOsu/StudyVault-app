package com.beriii.studyvault.view.fragment;

import static com.beriii.studyvault.utils.DataConstants.EXTRA_DECK_ID;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.beriii.studyvault.R;
import com.beriii.studyvault.controller.FlashcardController;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Flashcard;
import com.beriii.studyvault.model.entity.FlashcardDeck;
import com.beriii.studyvault.utils.GameEngine;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.utils.ThemeManager;
import com.beriii.studyvault.view.activity.QuizSetupActivity;
import com.beriii.studyvault.view.adapter.FlashcardDeckAdapter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

public class FlashcardFragment extends Fragment implements FlashcardController.FlashcardView {

    private FlashcardController controller;
    private FlashcardDeckAdapter adapter;
    private RecyclerView recyclerView;
    private LinearLayout emptyState;

    public FlashcardFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ThemeManager.applyFont(getActivity(), PrefManager.getInstance().getFontStyle());

        controller = new FlashcardController(Database.getInstance(requireContext()));
        controller.attachView(this);

        recyclerView = view.findViewById(R.id.recyclerViewDecks);
        emptyState = view.findViewById(R.id.emptyState);

        adapter = new FlashcardDeckAdapter(requireContext(), new FlashcardDeckAdapter.DeckClickListener() {
            @Override
            public void onStudyClick(FlashcardDeck deck) {
                FlashcardStudyFragment fragment = FlashcardStudyFragment.newInstance(deck.getId(), deck.getName());
                requireActivity().getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragmentContainer, fragment)
                        .addToBackStack(null)
                        .commit();
            }

            @Override
            public void onQuizClick(FlashcardDeck deck) {
                Intent intent = new Intent(requireContext(), QuizSetupActivity.class);
                intent.putExtra(EXTRA_DECK_ID, deck.getId());
                startActivity(intent);
            }

            @Override
            public void onDeleteClick(FlashcardDeck deck) {
                showDeleteConfirmation(deck);
            }

            @Override
            public void onEditClick(FlashcardDeck deck) {
                android.content.Intent intent = new android.content.Intent(requireContext(),
                        com.beriii.studyvault.view.activity.DeckEditorActivity.class);
                intent.putExtra(com.beriii.studyvault.view.activity.DeckEditorActivity.EXTRA_DECK_ID, deck.getId());
                startActivity(intent);
            }
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        android.widget.EditText etSearch = view.findViewById(R.id.etSearch);
        etSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        controller.loadDecks();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_flashcard, container, false);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (controller != null) {
            controller.loadDecks();
        }
    }

    private void showDeleteConfirmation(FlashcardDeck deck) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Delete Deck")
                .setMessage("Delete \"" + deck.getName() + "\" and all its cards?")
                .setPositiveButton("Delete", (d, w) -> controller.deleteDeck(deck.getId()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    public void showCreateDeckDialog() {
        EditText input = new EditText(requireContext());
        input.setHint("Deck name");
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("New Deck")
                .setView(input)
                .setPositiveButton("Create", (d, w) -> {
                    String baseName = input.getText().toString().trim();
                    if (!baseName.isEmpty()) {
                        String name = baseName;
                        int copyIndex = 1;
                        boolean exists;
                        do {
                            exists = false;
                            for (FlashcardDeck currentDeck : adapter.getDecks()) {
                                if (currentDeck.getName().equalsIgnoreCase(name)) {
                                    exists = true;
                                    break;
                                }
                            }
                            if (exists) {
                                name = baseName + "(" + copyIndex + ")";
                                copyIndex++;
                            }
                        } while (exists);
                        controller.createEmptyDeck(name);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
    @Override
    public void onDecksLoaded(List<FlashcardDeck> decks) {
        adapter.setDecks(decks);
        emptyState.setVisibility(decks.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(decks.isEmpty() ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onCardsLoaded(List<Flashcard> cards) {}

    @Override
    public void onDeckCreated(long deckId, int cardCount) {
        GameEngine.onDeckCreated(requireContext(), false);
        Toast.makeText(requireContext(), "Deck created", Toast.LENGTH_SHORT).show();
        controller.loadDecks();
    }

    @Override
    public void onCardUpdated() {}

    @Override
    public void onDeckDeleted() {
        controller.loadDecks();
    }

    @Override
    public void onError(String message) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        controller.detachView();
    }
}