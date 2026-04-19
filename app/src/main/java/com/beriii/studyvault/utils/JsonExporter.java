package com.beriii.studyvault.utils;

import android.content.Context;

import com.beriii.studyvault.model.dao.FlashcardDeckDao;
import com.beriii.studyvault.model.dao.FolderDao;
import com.beriii.studyvault.model.dao.NoteAttachmentDao;
import com.beriii.studyvault.model.dao.NoteDao;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.FlashcardDeck;
import com.beriii.studyvault.model.entity.Folder;
import com.beriii.studyvault.model.entity.Note;
import com.beriii.studyvault.model.entity.NoteAttachment;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class JsonExporter {

    public static final int EXPORT_VERSION = 2;
    public static boolean export(Context context, OutputStream outputStream) {
        try {
            Database dbHelper = Database.getInstance(context);
            AttachmentFileManager fm = new AttachmentFileManager(context);

            Gson gson = new GsonBuilder().setPrettyPrinting().create();

            List<Folder> folders = new FolderDao(dbHelper).getAll();
            List<Note> notes = new NoteDao(dbHelper).getAll();
            List<FlashcardDeck> decks = new FlashcardDeckDao(dbHelper).getAll();
            List<NoteAttachment> attachments = new NoteAttachmentDao(dbHelper).getAll();

            Map<String, Object> manifest = new LinkedHashMap<>();
            manifest.put("version", EXPORT_VERSION);
            manifest.put("exported_at", System.currentTimeMillis());
            manifest.put("folders", folders);
            manifest.put("notes", notes);
            manifest.put("flashcard_decks", decks);
            manifest.put("note_attachments", attachments);

            ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(outputStream));
            try {
                zip.putNextEntry(new ZipEntry("manifest.json"));
                byte[] manifestBytes = gson.toJson(manifest).getBytes("UTF-8");
                zip.write(manifestBytes);
                zip.closeEntry();

                Set<String> seen = new HashSet<>();
                for (NoteAttachment att : attachments) {
                    writeAttachmentFile(zip, fm, att.getFilePath(), seen);
                    writeAttachmentFile(zip, fm, att.getThumbnailPath(), seen);
                }

                zip.flush();
            } finally {
                zip.close();
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static long estimateSize(Context context) {
        try {
            Database dbHelper = Database.getInstance(context);
            AttachmentFileManager fm = new AttachmentFileManager(context);
            List<NoteAttachment> attachments = new NoteAttachmentDao(dbHelper).getAll();
            long total = 0;
            Set<String> seen = new HashSet<>();
            for (NoteAttachment a : attachments) {
                total += safeFileSize(fm, a.getFilePath(), seen);
                total += safeFileSize(fm, a.getThumbnailPath(), seen);
            }
            return total;
        } catch (Exception e) {
            return 0;
        }
    }

    private static long safeFileSize(AttachmentFileManager fm, String relative, Set<String> seen) {
        if (relative == null || relative.isEmpty()) return 0;
        if (!seen.add(relative)) return 0;
        File f = fm.resolve(relative);
        return (f != null && f.exists()) ? f.length() : 0;
    }

    private static void writeAttachmentFile(ZipOutputStream zip, AttachmentFileManager fm,
                                            String relative, Set<String> seen) throws IOException {
        if (relative == null || relative.isEmpty()) return;
        if (!seen.add(relative)) return;
        File source = fm.resolve(relative);
        if (source == null || !source.exists() || !source.isFile()) return;

        zip.putNextEntry(new ZipEntry("attachments/" + relative));
        try (FileInputStream fis = new FileInputStream(source)) {
            byte[] buf = new byte[8 * 1024];
            int n;
            while ((n = fis.read(buf)) > 0) {
                zip.write(buf, 0, n);
            }
        } finally {
            zip.closeEntry();
        }
    }
}
