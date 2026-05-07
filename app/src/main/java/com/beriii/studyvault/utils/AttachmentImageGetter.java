package com.beriii.studyvault.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.text.Html;

import androidx.core.content.ContextCompat;

import com.beriii.studyvault.R;
import com.beriii.studyvault.model.dao.NoteAttachmentDao;
import com.beriii.studyvault.model.entity.NoteAttachment;

import java.io.File;

public class AttachmentImageGetter implements Html.ImageGetter {

    private final Context context;
    private final NoteAttachmentDao dao;
    private final AttachmentFileManager fileManager;
    private final int maxEdgePx;

    public AttachmentImageGetter(Context context, NoteAttachmentDao dao,
                                 AttachmentFileManager fileManager) {
        this.context = context.getApplicationContext();
        this.dao = dao;
        this.fileManager = fileManager;
        this.maxEdgePx = (int) (context.getResources().getDisplayMetrics().density * 200);
    }

    @Override
    public Drawable getDrawable(String source) {
        if (source == null || !source.startsWith(SpannableHelper.ATTACHMENT_SRC_PREFIX)) {
            return placeholder();
        }
        long id;
        try {
            id = Long.parseLong(source.substring(
                    SpannableHelper.ATTACHMENT_SRC_PREFIX.length()));
        } catch (NumberFormatException e) {
            return placeholder();
        }
        NoteAttachment att = dao.getById(id);
        if (att == null) return placeholder();

        if (att.isAudio()) return audioPlaceholder(att);

        File f = fileManager.resolve(att.getFilePath());
        if (f == null || !f.exists()) return placeholder();
        Bitmap bmp = decodeScaled(f.getAbsolutePath(), maxEdgePx);
        if (bmp == null) return placeholder();
        BitmapDrawable d = new BitmapDrawable(context.getResources(), bmp);
        d.setBounds(0, 0, bmp.getWidth(), bmp.getHeight());
        return d;
    }

    private Drawable placeholder() {
        Drawable d = ContextCompat.getDrawable(context, R.drawable.ic_image);
        if (d != null) {
            int size = (int) (context.getResources().getDisplayMetrics().density * 48);
            d.setBounds(0, 0, size, size);
        }
        return d;
    }

    private Drawable audioPlaceholder(NoteAttachment att) {
        Drawable d = ContextCompat.getDrawable(context, R.drawable.ic_speaker);
        if (d != null) {
            int size = (int) (context.getResources().getDisplayMetrics().density * 48);
            d.setBounds(0, 0, size, size);
        }
        return d;
    }

    private static Bitmap decodeScaled(String path, int maxEdge) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            int w = bounds.outWidth, h = bounds.outHeight;
            if (w <= 0 || h <= 0) return null;
            int sample = 1;
            while (Math.max(w, h) / (sample * 2) >= maxEdge) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            opts.inPreferredConfig = Bitmap.Config.RGB_565;
            return BitmapFactory.decodeFile(path, opts);
        } catch (OutOfMemoryError | Exception e) {
            return null;
        }
    }
}
