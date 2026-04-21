package com.beriii.studyvault.view.activity;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.beriii.studyvault.R;
import com.beriii.studyvault.controller.FlashcardController;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Flashcard;
import com.beriii.studyvault.model.entity.FlashcardDeck;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.utils.ThemeManager;
import com.beriii.studyvault.view.adapter.DeckEditorAdapter;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

public class DeckEditorActivity extends AppCompatActivity implements FlashcardController.FlashcardView {
    public static final String EXTRA_DECK_ID = "deck_id";
    
    private long deckId;
    private FlashcardController controller;
    private DeckEditorAdapter adapter;
    private ItemTouchHelper touchHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeManager.applyFont(this, PrefManager.getInstance().getFontStyle());
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_deck_editor);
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
        
        findViewById(R.id.btnSave).setOnClickListener(v -> saveDeck());
        findViewById(R.id.fabAdd).setOnClickListener(v -> addEmptyCard());
        
        TextInputEditText etSearch = findViewById(R.id.etSearch);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (adapter != null) adapter.filter(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        RecyclerView recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        
        recyclerView.setItemViewCacheSize(40);
        recyclerView.setDrawingCacheEnabled(true);
        recyclerView.setDrawingCacheQuality(View.DRAWING_CACHE_QUALITY_HIGH);
        recyclerView.setHasFixedSize(false);
        
        adapter = new DeckEditorAdapter(this, new DeckEditorAdapter.CardInteractionListener() {
            @Override
            public void onDeleteClick(Flashcard card) {
                adapter.getCards().remove(card);
                adapter.filter(etSearch.getText() != null ? etSearch.getText().toString() : "");
            }

            @Override
            public void onStartDrag(RecyclerView.ViewHolder viewHolder) {
                if (touchHelper != null) {
                    touchHelper.startDrag(viewHolder);
                }
            }
        });
        recyclerView.setAdapter(adapter);

        ItemTouchHelper.Callback callback = new ItemTouchHelper.Callback() {
            @Override
            public int getMovementFlags(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
                int dragFlags = ItemTouchHelper.UP | ItemTouchHelper.DOWN;
                return makeMovementFlags(dragFlags, 0);
            }
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return adapter.onItemMove(viewHolder.getAdapterPosition(), target.getAdapterPosition());
            }
            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) { }
            @Override
            public boolean isLongPressDragEnabled() { return true; }
        };

        touchHelper = new ItemTouchHelper(callback);
        touchHelper.attachToRecyclerView(recyclerView);

        controller = new FlashcardController(Database.getInstance(this));
        controller.attachView(this);
        controller.loadCards(deckId);
    }

    private void addEmptyCard() {
        Flashcard f = new Flashcard();
        f.setDeckId(deckId);
        f.setFront("");
        f.setBack("");
        adapter.getCards().add(f);
        TextInputEditText etSearch = findViewById(R.id.etSearch);
        adapter.filter(etSearch.getText() != null ? etSearch.getText().toString() : "");
        
        RecyclerView recyclerView = findViewById(R.id.recyclerView);
        recyclerView.smoothScrollToPosition(adapter.getItemCount() - 1);
    }
    
    private void saveDeck() {
        List<Flashcard> validCards = new java.util.ArrayList<>();
        for (Flashcard card : adapter.getCards()) {
            String f = card.getFront() == null ? "" : card.getFront().trim();
            String b = card.getBack() == null ? "" : card.getBack().trim();
            if (!f.isEmpty() || !b.isEmpty()) {
                card.setFront(f);
                card.setBack(b);
                validCards.add(card);
            }
        }
        controller.updateFullDeck(deckId, validCards);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (controller != null) controller.detachView();
    }

    @Override public void onDecksLoaded(List<FlashcardDeck> decks) {}
    @Override public void onCardsLoaded(List<Flashcard> cards) { adapter.setCards(cards); }
    @Override public void onDeckCreated(long deckId, int cardCount) {}
    @Override
    public void onCardUpdated() {
        Toast.makeText(this, "Deck saved!", Toast.LENGTH_SHORT).show();
        finish();
    }
    @Override public void onDeckDeleted() {}
    @Override public void onError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
