package com.beriii.studyvault.view.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.beriii.studyvault.R;
import com.beriii.studyvault.model.entity.FlashcardDeck;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class FlashcardDeckAdapter extends RecyclerView.Adapter<FlashcardDeckAdapter.DeckViewHolder> {
    private final Context context;
    private List<FlashcardDeck> decks = new ArrayList<>();
    private List<FlashcardDeck> filteredDecks = new ArrayList<>();
    private final DeckClickListener listener;

    public interface DeckClickListener {
        void onStudyClick(FlashcardDeck deck);
        void onQuizClick(FlashcardDeck deck);
        void onDeleteClick(FlashcardDeck deck);
        void onEditClick(FlashcardDeck deck);
    }

    public FlashcardDeckAdapter(Context context, DeckClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setDecks(List<FlashcardDeck> decks) {
        this.decks = decks != null ? decks : new ArrayList<>();
        this.filteredDecks = new ArrayList<>(this.decks);
        notifyDataSetChanged();
    }

    public List<FlashcardDeck> getDecks() {
        return decks;
    }

    public void filter(String query) {
        filteredDecks.clear();
        if (query == null || query.trim().isEmpty()) {
            filteredDecks.addAll(decks);
        } else {
            String lowerCaseQuery = query.toLowerCase().trim();
            for (FlashcardDeck deck : decks) {
                if (deck.getName().toLowerCase().contains(lowerCaseQuery)) {
                    filteredDecks.add(deck);
                }
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DeckViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_flashcard_deck, parent, false);
        return new DeckViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DeckViewHolder holder, int position) {
        FlashcardDeck deck = filteredDecks.get(position);
        holder.tvDeckName.setText(deck.getName());
        holder.tvCardCount.setText(deck.getCardCount() + " cards");
        holder.btnStudy.setOnClickListener(v -> listener.onStudyClick(deck));
        holder.btnQuiz.setOnClickListener(v -> listener.onQuizClick(deck));
        holder.btnDeleteDeck.setOnClickListener(v -> listener.onDeleteClick(deck));
        holder.itemView.setOnClickListener(v -> listener.onEditClick(deck));
    }

    @Override
    public int getItemCount() {
        return filteredDecks.size();
    }

    static class DeckViewHolder extends RecyclerView.ViewHolder {
        TextView tvDeckName, tvCardCount;
        MaterialButton btnStudy, btnQuiz;
        android.widget.ImageView btnDeleteDeck;

        DeckViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDeckName = itemView.findViewById(R.id.tvDeckName);
            tvCardCount = itemView.findViewById(R.id.tvCardCount);
            btnStudy = itemView.findViewById(R.id.btnStudy);
            btnQuiz = itemView.findViewById(R.id.btnQuiz);
            btnDeleteDeck = itemView.findViewById(R.id.btnDeleteDeck);
        }
    }
}
