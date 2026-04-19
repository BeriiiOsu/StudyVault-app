package com.beriii.studyvault.utils;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public class ImageLoader {

    private static final int MAX_THUMB_BYTES = 200 * 1024;

    private ImageLoader() {}

    public static Bitmap decodeSampled(File file, int reqWidth, int reqHeight) {
        if (file == null || !file.exists()) return null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
            int sample = calcInSampleSize(bounds, reqWidth, reqHeight);
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            opts.inPreferredConfig = Bitmap.Config.RGB_565;
            return BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
        } catch (OutOfMemoryError | Exception e) {
            return null;
        }
    }

    public static Bitmap decodePreview(File file, int maxDimen) {
        return decodeSampled(file, maxDimen, maxDimen);
    }

    public static boolean writeThumbnail(File source, File dest, int targetDimen) {
        Bitmap bmp = decodeSampled(source, targetDimen, targetDimen);
        if (bmp == null) return false;
        int quality = 85;
        try (FileOutputStream out = new FileOutputStream(dest)) {
            if (!bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)) return false;
            out.flush();
            if (dest.length() > MAX_THUMB_BYTES) {
                try (FileOutputStream retry = new FileOutputStream(dest)) {
                    bmp.compress(Bitmap.CompressFormat.JPEG, 60, retry);
                }
            }
            return true;
        } catch (IOException e) {
            return false;
        } finally {
            bmp.recycle();
        }
    }

    private static int calcInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
        final int height = options.outHeight;
        final int width = options.outWidth;
        int inSampleSize = 1;
        if (reqWidth <= 0 || reqHeight <= 0) return inSampleSize;
        if (height > reqHeight || width > reqWidth) {
            final int halfHeight = height / 2;
            final int halfWidth = width / 2;
            while ((halfHeight / inSampleSize) >= reqHeight
                    && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }
}
