package com.beriii.studyvault.view.adapter;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.beriii.studyvault.R;
import com.beriii.studyvault.model.entity.Flashcard;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DeckEditorAdapter extends RecyclerView.Adapter<DeckEditorAdapter.CardViewHolder> {

    private final Context context;
    private List<Flashcard> cards = new ArrayList<>();
    private List<Flashcard> filteredCards = new ArrayList<>();
    private final CardInteractionListener listener;

    public interface CardInteractionListener {
        void onDeleteClick(Flashcard card);
        void onStartDrag(RecyclerView.ViewHolder viewHolder);
    }

    public DeckEditorAdapter(Context context, CardInteractionListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setCards(List<Flashcard> cards) {
        this.cards = cards != null ? cards : new ArrayList<>();
        this.filteredCards = new ArrayList<>(this.cards);
        notifyDataSetChanged();
    }

    public List<Flashcard> getCards() {
        return cards;
    }

    public void filter(String query) {
        filteredCards.clear();
        if (query == null || query.trim().isEmpty()) {
            filteredCards.addAll(cards);
        } else {
            String q = query.toLowerCase().trim();
            for (Flashcard card : cards) {
                if (card.getFront() != null && card.getFront().toLowerCase().contains(q)) {
                    filteredCards.add(card);
                }
            }
        }
        notifyDataSetChanged();
    }

    public boolean onItemMove(int fromPosition, int toPosition) {
        if (fromPosition < filteredCards.size() && toPosition < filteredCards.size()) {
            Collections.swap(filteredCards, fromPosition, toPosition);
            Flashcard c1 = filteredCards.get(fromPosition);
            Flashcard c2 = filteredCards.get(toPosition);
            int m1 = cards.indexOf(c1);
            int m2 = cards.indexOf(c2);
            if (m1 != -1 && m2 != -1) {
                Collections.swap(cards, m1, m2);
            }
            notifyItemMoved(fromPosition, toPosition);
            return true;
        }
        return false;
    }

    @NonNull
    @Override
    public CardViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_deck_editor_card, parent, false);
        return new CardViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull CardViewHolder holder, int position) {
        if (holder.termWatcher != null) holder.etTerm.removeTextChangedListener(holder.termWatcher);
        if (holder.defWatcher != null) holder.etDefinition.removeTextChangedListener(holder.defWatcher);

        Flashcard card = filteredCards.get(position);
        holder.etTerm.setText(card.getFront());
        holder.etDefinition.setText(card.getBack());

        holder.termWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                card.setFront(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        };
        holder.etTerm.addTextChangedListener(holder.termWatcher);

        holder.defWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                card.setBack(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        };
        holder.etDefinition.addTextChangedListener(holder.defWatcher);

        holder.btnDrag.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                listener.onStartDrag(holder);
            }
            return false;
        });

        holder.btnDelete.setOnClickListener(v -> {
            listener.onDeleteClick(card);
        });
    }

    @Override
    public int getItemCount() {
        return filteredCards.size();
    }

    static class CardViewHolder extends RecyclerView.ViewHolder {
        TextInputEditText etTerm, etDefinition;
        ImageView btnDrag, btnDelete;
        TextWatcher termWatcher, defWatcher;

        CardViewHolder(@NonNull View itemView) {
            super(itemView);
            etTerm = itemView.findViewById(R.id.etTerm);
            etDefinition = itemView.findViewById(R.id.etDefinition);
            btnDrag = itemView.findViewById(R.id.btnDrag);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
