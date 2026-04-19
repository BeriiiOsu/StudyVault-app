package com.beriii.studyvault.utils;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;

import androidx.core.content.FileProvider;

import com.beriii.studyvault.model.entity.NoteAttachment;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class AttachmentFileManager {

    public static final String ROOT_DIR = "attachments";
    public static final String SUBDIR_IMAGES = "images";
    public static final String SUBDIR_AUDIO = "audio";
    public static final String SUBDIR_DRAWINGS = "drawings";
    public static final String SUBDIR_THUMBS = "thumbs";

    private static final String FILE_PROVIDER_SUFFIX = ".fileprovider";
    private static final int COPY_BUFFER = 8 * 1024;

    private final Context appContext;

    public AttachmentFileManager(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public File rootDir() {
        File root = new File(appContext.getFilesDir(), ROOT_DIR);
        if (!root.exists()) root.mkdirs();
        return root;
    }

    public File subDir(String subdir) {
        File dir = new File(rootDir(), subdir);
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public File resolve(String relativePath) {
        if (relativePath == null || relativePath.isEmpty()) return null;
        return new File(rootDir(), relativePath);
    }

    public String newRelativePath(String subdir, String extension) {
        String safeExt = (extension == null || extension.isEmpty())
                ? "bin"
                : extension.replaceAll("[^a-zA-Z0-9]", "");
        return subdir + "/" + UUID.randomUUID().toString() + "." + safeExt;
    }
    public String copyUriToAttachment(Uri source, String subdir, String extension) {
        String relative = newRelativePath(subdir, extension);
        File dest = resolve(relative);
        if (dest.getParentFile() != null) dest.getParentFile().mkdirs();
        ContentResolver cr = appContext.getContentResolver();
        try (InputStream in = cr.openInputStream(source);
             OutputStream out = new FileOutputStream(dest)) {
            if (in == null) return null;
            byte[] buf = new byte[COPY_BUFFER];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.flush();
            return relative;
        } catch (IOException e) {
            if (dest.exists()) dest.delete();
            return null;
        }
    }
    public File createEmptyAttachmentFile(String subdir, String extension) {
        String rel = newRelativePath(subdir, extension);
        File f = resolve(rel);
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        return f;
    }
    public String relativize(File file) {
        String rootPath = rootDir().getAbsolutePath();
        String abs = file.getAbsolutePath();
        if (!abs.startsWith(rootPath)) return null;
        String rel = abs.substring(rootPath.length());
        if (rel.startsWith(File.separator)) rel = rel.substring(1);
        return rel.replace(File.separatorChar, '/');
    }

    public Uri uriFor(File file) {
        return FileProvider.getUriForFile(appContext,
                appContext.getPackageName() + FILE_PROVIDER_SUFFIX, file);
    }
    public void deleteAttachmentFile(NoteAttachment attachment) {
        if (attachment == null) return;
        File f = resolve(attachment.getFilePath());
        if (f != null && f.exists()) f.delete();
        if (attachment.getThumbnailPath() != null) {
            File thumb = resolve(attachment.getThumbnailPath());
            if (thumb != null && thumb.exists()) thumb.delete();
        }
    }

    public void deleteAll(List<NoteAttachment> attachments) {
        if (attachments == null) return;
        for (NoteAttachment a : attachments) deleteAttachmentFile(a);
    }
    public int sweepOrphans(Set<String> referencedRelativePaths) {
        if (referencedRelativePaths == null) referencedRelativePaths = new HashSet<>();
        int removed = 0;
        File root = rootDir();
        removed += sweepDir(root, referencedRelativePaths);
        return removed;
    }

    private int sweepDir(File dir, Set<String> refs) {
        int removed = 0;
        File[] children = dir.listFiles();
        if (children == null) return 0;
        for (File f : children) {
            if (f.isDirectory()) {
                removed += sweepDir(f, refs);
            } else {
                String rel = relativize(f);
                if (rel != null && !refs.contains(rel)) {
                    if (f.delete()) removed++;
                }
            }
        }
        return removed;
    }

    public String copyFileToAttachment(File src, String subdir, String extension) {
        String relative = newRelativePath(subdir, extension);
        File dest = resolve(relative);
        if (dest.getParentFile() != null) dest.getParentFile().mkdirs();
        try (InputStream in = new FileInputStream(src);
             OutputStream out = new FileOutputStream(dest)) {
            byte[] buf = new byte[COPY_BUFFER];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.flush();
            return relative;
        } catch (IOException e) {
            if (dest.exists()) dest.delete();
            return null;
        }
    }

    public static String extensionFromMime(String mime) {
        if (mime == null) return "bin";
        switch (mime.toLowerCase()) {
            case "image/jpeg":
            case "image/jpg":   return "jpg";
            case "image/png":   return "png";
            case "image/webp":  return "webp";
            case "image/gif":   return "gif";
            case "image/heic":  return "heic";
            case "audio/mp4":
            case "audio/mpeg":
            case "audio/aac":   return "m4a";
            case "audio/ogg":   return "ogg";
            case "audio/wav":   return "wav";
            default:            return "bin";
        }
    }
}
