package com.beriii.studyvault.view.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.beriii.studyvault.R;
import com.beriii.studyvault.model.entity.Note;
import com.beriii.studyvault.utils.DateUtils;
import com.beriii.studyvault.utils.NoteColorHelper;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.utils.ThemeManager;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.NoteViewHolder> {

    private final Context context;
    private List<Note> notes = new ArrayList<>();
    private final OnNoteClickListener clickListener;
    private OnNoteLongClickListener longClickListener;

    public interface OnNoteClickListener {
        void onNoteClick(Note note);
    }

    public interface OnNoteLongClickListener {
        void onNoteLongClick(Note note);
    }

    public NoteAdapter(Context context, OnNoteClickListener listener) {
        this.context = context;
        this.clickListener = listener;
    }

    public void setOnLongClickListener(OnNoteLongClickListener listener) {
        this.longClickListener = listener;
    }

    public void setNotes(List<Note> notes) {
        this.notes = notes != null ? notes : new ArrayList<>();
        notifyDataSetChanged();
    }

    public Note getNoteAt(int position) {
        return notes.get(position);
    }
    public List<Note> getNotes() {
        return notes;
    }
    public void removeAt(int position) {
        notes.remove(position);
        notifyItemRemoved(position);
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_note_card, parent, false);
        return new NoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        Note note = notes.get(position);

        holder.tvTitle.setText(note.getTitle() != null && !note.getTitle().isEmpty() ? note.getTitle() : "Untitled");
        holder.tvBody.setText(note.getBody() != null ? note.getBody() : "");
        holder.tvBody.setVisibility(note.getBody() != null && !note.getBody().isEmpty() ? View.VISIBLE : View.GONE);
        holder.tvDate.setText(DateUtils.getRelativeTime(note.getUpdatedAt()));
        holder.ivPin.setVisibility(note.isPinned() ? View.VISIBLE : View.GONE);

        int color = NoteColorHelper.resolveNoteColor(context, note.getColorKey());
        holder.cardView.setCardBackgroundColor(color);

        holder.itemView.setOnClickListener(v -> clickListener.onNoteClick(note));
        holder.itemView.setOnLongClickListener(v -> {
            if (longClickListener != null) {
                longClickListener.onNoteLongClick(note);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return notes.size();
    }

    static class NoteViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardView;
        ImageView ivPin;
        TextView tvTitle, tvBody, tvDate;

        NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = (MaterialCardView) itemView;
            ivPin = itemView.findViewById(R.id.ivPin);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvBody = itemView.findViewById(R.id.tvBody);
            tvDate = itemView.findViewById(R.id.tvDate);
        }
    }
}

