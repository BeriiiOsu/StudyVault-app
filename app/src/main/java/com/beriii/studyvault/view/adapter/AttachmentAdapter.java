package com.beriii.studyvault.view.adapter;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.beriii.studyvault.R;
import com.beriii.studyvault.model.entity.NoteAttachment;
import com.beriii.studyvault.utils.AppExecutors;
import com.beriii.studyvault.utils.AttachmentFileManager;
import com.beriii.studyvault.utils.ImageLoader;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AttachmentAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface OnAttachmentClickListener {
        void onAttachmentClick(NoteAttachment attachment);
    }

    public interface OnAttachmentRemoveListener {
        void onAttachmentRemove(NoteAttachment attachment);
    }

    private static final int TYPE_IMAGE = 1;
    private static final int TYPE_AUDIO = 2;
    private static final int TYPE_DRAWING = 3;
    private static final int THUMB_DIMEN_PX = 240;

    private final Context context;
    private final AttachmentFileManager fileManager;
    private final AppExecutors executors;
    private List<NoteAttachment> attachments = new ArrayList<>();
    private OnAttachmentClickListener clickListener;
    private OnAttachmentRemoveListener removeListener;

    public AttachmentAdapter(Context context, AttachmentFileManager fileManager) {
        this.context = context;
        this.fileManager = fileManager;
        this.executors = AppExecutors.getInstance();
    }

    public void setAttachments(List<NoteAttachment> attachments) {
        this.attachments = attachments != null ? attachments : new ArrayList<>();
        notifyDataSetChanged();
    }

    public List<NoteAttachment> getAttachments() {
        return attachments;
    }

    public void setOnAttachmentClickListener(OnAttachmentClickListener l) {
        this.clickListener = l;
    }

    public void setOnAttachmentRemoveListener(OnAttachmentRemoveListener l) {
        this.removeListener = l;
    }

    @Override
    public int getItemViewType(int position) {
        NoteAttachment a = attachments.get(position);
        if (a.isImage()) return TYPE_IMAGE;
        if (a.isAudio()) return TYPE_AUDIO;
        return TYPE_DRAWING;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(context);
        switch (viewType) {
            case TYPE_AUDIO:
                return new AudioHolder(inflater.inflate(R.layout.item_attachment_audio, parent, false));
            case TYPE_DRAWING:
                return new DrawingHolder(inflater.inflate(R.layout.item_attachment_drawing, parent, false));
            case TYPE_IMAGE:
            default:
                return new ImageHolder(inflater.inflate(R.layout.item_attachment_image, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        NoteAttachment a = attachments.get(position);
        if (holder instanceof ImageHolder) {
            bindImage((ImageHolder) holder, a);
        } else if (holder instanceof AudioHolder) {
            bindAudio((AudioHolder) holder, a);
        } else if (holder instanceof DrawingHolder) {
            bindDrawing((DrawingHolder) holder, a);
        }
    }

    @Override
    public int getItemCount() {
        return attachments.size();
    }

    private void bindImage(ImageHolder h, NoteAttachment a) {
        File file = resolveBestImageFile(a);
        loadThumbAsync(h.ivThumb, file);
        h.itemView.setOnClickListener(v -> fireClick(a));
        h.btnRemove.setOnClickListener(v -> fireRemove(a));
    }

    private void bindAudio(AudioHolder h, NoteAttachment a) {
        h.tvLabel.setText(a.getFilePath() != null && a.getFilePath().contains("/")
                ? "Voice note"
                : "Audio");
        h.tvDuration.setText(formatDuration(a.getDurationMs()));
        h.itemView.setOnClickListener(v -> fireClick(a));
        h.btnPlay.setOnClickListener(v -> fireClick(a));
        h.btnRemove.setOnClickListener(v -> fireRemove(a));
    }

    private void bindDrawing(DrawingHolder h, NoteAttachment a) {
        File file = resolveBestImageFile(a);
        loadThumbAsync(h.ivDrawingPreview, file);
        h.itemView.setOnClickListener(v -> fireClick(a));
        h.btnRemove.setOnClickListener(v -> fireRemove(a));
    }

    private File resolveBestImageFile(NoteAttachment a) {
        if (a.getThumbnailPath() != null && !a.getThumbnailPath().isEmpty()) {
            File thumb = fileManager.resolve(a.getThumbnailPath());
            if (thumb != null && thumb.exists()) return thumb;
        }
        return fileManager.resolve(a.getFilePath());
    }

    private void loadThumbAsync(ImageView target, File file) {
        target.setImageDrawable(null);
        if (file == null || !file.exists()) return;
        target.setTag(file.getAbsolutePath());
        executors.diskIO().execute(() -> {
            final Bitmap bmp = ImageLoader.decodeSampled(file, THUMB_DIMEN_PX, THUMB_DIMEN_PX);
            executors.mainThread().execute(() -> {
                if (bmp == null) return;
                Object tag = target.getTag();
                if (tag instanceof String && ((String) tag).equals(file.getAbsolutePath())) {
                    target.setImageBitmap(bmp);
                }
            });
        });
    }

    private void fireClick(NoteAttachment a) {
        if (clickListener != null) clickListener.onAttachmentClick(a);
    }

    private void fireRemove(NoteAttachment a) {
        if (removeListener != null) removeListener.onAttachmentRemove(a);
    }

    private String formatDuration(long ms) {
        if (ms <= 0) return "";
        long totalSec = ms / 1000;
        long minutes = totalSec / 60;
        long seconds = totalSec % 60;
        return String.format(Locale.US, "%d:%02d", minutes, seconds);
    }


    static class ImageHolder extends RecyclerView.ViewHolder {
        final ImageView ivThumb;
        final ImageButton btnRemove;
        ImageHolder(@NonNull View itemView) {
            super(itemView);
            ivThumb = itemView.findViewById(R.id.ivThumb);
            btnRemove = itemView.findViewById(R.id.btnRemove);
        }
    }

    static class AudioHolder extends RecyclerView.ViewHolder {
        final ImageButton btnPlay;
        final ImageButton btnRemove;
        final TextView tvLabel;
        final TextView tvDuration;
        AudioHolder(@NonNull View itemView) {
            super(itemView);
            btnPlay = itemView.findViewById(R.id.btnPlay);
            btnRemove = itemView.findViewById(R.id.btnRemove);
            tvLabel = itemView.findViewById(R.id.tvLabel);
            tvDuration = itemView.findViewById(R.id.tvDuration);
        }
    }

    static class DrawingHolder extends RecyclerView.ViewHolder {
        final ImageView ivDrawingPreview;
        final ImageButton btnRemove;
        DrawingHolder(@NonNull View itemView) {
            super(itemView);
            ivDrawingPreview = itemView.findViewById(R.id.ivDrawingPreview);
            btnRemove = itemView.findViewById(R.id.btnRemove);
        }
    }
}
