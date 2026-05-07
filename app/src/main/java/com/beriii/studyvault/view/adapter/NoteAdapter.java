package com.beriii.studyvault.view.adapter;

import android.content.Context;
import android.graphics.drawable.Drawable;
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
import com.beriii.studyvault.view.selection.NoteSelectionTracker;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.NoteViewHolder> {

    private final Context context;
    private List<Note> notes = new ArrayList<>();
    private final OnNoteClickListener clickListener;
    private OnNoteLongClickListener longClickListener;
    private NoteSelectionTracker tracker;
    private OnSelectionModeEnterListener enterListener;
    private boolean listLayout = false;

    public interface OnNoteClickListener {
        void onNoteClick(Note note);
    }

    public interface OnNoteLongClickListener {
        void onNoteLongClick(Note note);
    }

    public interface OnSelectionModeEnterListener {
        void onSelectionModeEntered();
    }

    public NoteAdapter(Context context, OnNoteClickListener listener) {
        this.context = context;
        this.clickListener = listener;
    }

    public void setOnLongClickListener(OnNoteLongClickListener listener) {
        this.longClickListener = listener;
    }

    public void setSelectionTracker(NoteSelectionTracker tracker,
                                    OnSelectionModeEnterListener enterListener) {
        this.tracker = tracker;
        this.enterListener = enterListener;
    }

    public void setListLayout(boolean listLayout) {
        if (this.listLayout == listLayout) return;
        this.listLayout = listLayout;
        notifyDataSetChanged();
    }

    public void refreshSelection() {
        notifyDataSetChanged();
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
        NoteViewHolder holder = new NoteViewHolder(view);
        holder.cardView.setCheckable(true);
        return holder;
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        Note note = notes.get(position);

        holder.tvTitle.setText(note.getTitle() != null && !note.getTitle().isEmpty() ? note.getTitle() : "Untitled");
        holder.tvBody.setText(note.getBody() != null ? note.getBody() : "");
        holder.tvBody.setVisibility(note.getBody() != null && !note.getBody().isEmpty() ? View.VISIBLE : View.GONE);
        holder.tvBody.setMaxLines(listLayout ? 3 : 6);
        holder.tvDate.setText(DateUtils.getRelativeTime(note.getUpdatedAt()));
        holder.ivPin.setVisibility(note.isPinned() ? View.VISIBLE : View.GONE);
        Drawable bg = NoteColorHelper.resolveBackgroundDrawable(
                context, note.getColorKey());
        if (bg != null) {
            holder.cardView.setCardBackgroundColor(android.graphics.Color.TRANSPARENT);
            if (holder.backgroundView != null) {
                holder.backgroundView.setBackground(bg);
                holder.backgroundView.setVisibility(View.VISIBLE);
            }
        } else {
            int color = NoteColorHelper.resolveNoteColor(context, note.getColorKey());
            holder.cardView.setCardBackgroundColor(color);
            if (holder.backgroundView != null) {
                holder.backgroundView.setBackground(null);
                holder.backgroundView.setVisibility(View.GONE);
            }
        }

        boolean selected = tracker != null && tracker.contains(note.getId());
        holder.cardView.setChecked(selected);
        holder.cardView.setStrokeWidth(selected ? 3 : 1);

        holder.itemView.setOnClickListener(v -> {
            if (tracker != null && !tracker.isEmpty()) {
                int pos = holder.getAdapterPosition();
                tracker.toggle(note.getId());
                if (pos != RecyclerView.NO_POSITION) notifyItemChanged(pos);
            } else {
                clickListener.onNoteClick(note);
            }
        });
        holder.itemView.setOnLongClickListener(v -> {
            if (tracker != null) {
                boolean wasEmpty = tracker.isEmpty();
                int pos = holder.getAdapterPosition();
                tracker.add(note.getId());
                if (pos != RecyclerView.NO_POSITION) notifyItemChanged(pos);
                if (wasEmpty && enterListener != null) enterListener.onSelectionModeEntered();
                return true;
            }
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
        @androidx.annotation.Nullable View backgroundView;

        NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = (MaterialCardView) itemView;
            ivPin = itemView.findViewById(R.id.ivPin);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvBody = itemView.findViewById(R.id.tvBody);
            tvDate = itemView.findViewById(R.id.tvDate);
            backgroundView = itemView.findViewById(R.id.cardBackgroundOverlay);
        }
    }
}
