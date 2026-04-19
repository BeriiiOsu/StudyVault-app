package com.beriii.studyvault.utils;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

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
import com.google.gson.reflect.TypeToken;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class JsonImporter {

    public static boolean importData(Context context, InputStream inputStream) {
        BufferedInputStream buffered = new BufferedInputStream(inputStream);
        try {
            ImportFormatDetector.Format format = ImportFormatDetector.detect(buffered);
            switch (format) {
                case V2_ZIP:
                    return importV2Zip(context, buffered);
                case V1_JSON:
                    return importV1Json(context, buffered);
                case UNKNOWN:
                default:
                    return false;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private static boolean importV1Json(Context context, InputStream in) {
        try {
            Gson gson = new Gson();
            InputStreamReader reader = new InputStreamReader(in);
            Type mapType = new TypeToken<Map<String, Object>>(){}.getType();
            Map<String, Object> data = gson.fromJson(reader, mapType);
            if (data == null || !data.containsKey("version")) return false;

            List<Folder> folders = jsonToList(gson, data.get("folders"), Folder.class);
            List<Note> notes = jsonToList(gson, data.get("notes"), Note.class);
            List<FlashcardDeck> decks = jsonToList(gson, data.get("flashcard_decks"), FlashcardDeck.class);

            return mergeEntities(context, folders, notes, decks, null, null);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
    private static boolean importV2Zip(Context context, InputStream in) {
        File scratch = new File(context.getCacheDir(),
                "import_" + System.currentTimeMillis());
        scratch.mkdirs();
        try {
            Gson gson = new Gson();
            Map<String, Object> manifest = null;
            Map<String, File> staged = new HashMap<>();

            ZipInputStream zip = new ZipInputStream(in);
            try {
                ZipEntry entry;
                while ((entry = zip.getNextEntry()) != null) {
                    String name = entry.getName();
                    if (entry.isDirectory()) {
                        zip.closeEntry();
                        continue;
                    }
                    if (name.equals("manifest.json")) {
                        ByteArrayOutputStream bos = new ByteArrayOutputStream();
                        byte[] buf = new byte[8 * 1024];
                        int n;
                        while ((n = zip.read(buf)) > 0) bos.write(buf, 0, n);
                        String json = bos.toString("UTF-8");
                        Type mapType = new TypeToken<Map<String, Object>>(){}.getType();
                        manifest = gson.fromJson(json, mapType);
                    } else if (name.startsWith("attachments/")) {
                        String rel = name.substring("attachments/".length());
                        File out = new File(scratch, rel.replace('/', File.separatorChar));
                        if (out.getParentFile() != null) out.getParentFile().mkdirs();
                        try (FileOutputStream fos = new FileOutputStream(out)) {
                            byte[] buf = new byte[8 * 1024];
                            int n;
                            while ((n = zip.read(buf)) > 0) fos.write(buf, 0, n);
                        }
                        staged.put(rel, out);
                    }
                    zip.closeEntry();
                }
            } finally {
                try { zip.close(); } catch (Exception ignored) { }
            }

            if (manifest == null) return false;

            List<Folder> folders = jsonToList(gson, manifest.get("folders"), Folder.class);
            List<Note> notes = jsonToList(gson, manifest.get("notes"), Note.class);
            List<FlashcardDeck> decks = jsonToList(gson, manifest.get("flashcard_decks"),
                    FlashcardDeck.class);
            List<NoteAttachment> attachments = jsonToList(gson,
                    manifest.get("note_attachments"), NoteAttachment.class);

            return mergeEntities(context, folders, notes, decks, attachments, staged);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            deleteRecursive(scratch);
        }
    }
    private static boolean mergeEntities(Context context,
                                         List<Folder> folders,
                                         List<Note> notes,
                                         List<FlashcardDeck> decks,
                                         List<NoteAttachment> attachments,
                                         Map<String, File> attachmentZipEntries) {
        Database dbHelper = Database.getInstance(context);
        AttachmentFileManager fm = new AttachmentFileManager(context);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        Map<Long, Long> folderMap = new HashMap<>();
        Map<Long, Long> noteMap = new HashMap<>();
        List<String> createdFiles = new ArrayList<>();

        db.beginTransaction();
        try {
            FolderDao folderDao = new FolderDao(dbHelper);
            if (folders != null) {
                for (Folder f : folders) {
                    long oldId = f.getId();
                    f.setId(0);
                    long newId = folderDao.insert(f);
                    if (newId > 0) folderMap.put(oldId, newId);
                }
            }

            NoteDao noteDao = new NoteDao(dbHelper);
            if (notes != null) {
                for (Note n : notes) {
                    long oldId = n.getId();
                    long newFolderId = folderMap.getOrDefault(n.getFolderId(), 0L);
                    n.setId(0);
                    n.setFolderId(newFolderId);
                    long newId = noteDao.insert(n);
                    if (newId > 0) noteMap.put(oldId, newId);
                }
            }

            if (attachments != null) {
                NoteAttachmentDao aDao = new NoteAttachmentDao(dbHelper);
                for (NoteAttachment a : attachments) {
                    Long newNoteId = noteMap.get(a.getNoteId());
                    if (newNoteId == null || newNoteId <= 0) continue;

                    String newPath = rehydrateFile(fm, a.getFilePath(),
                            attachmentZipEntries, createdFiles);
                    if (newPath == null) continue;
                    a.setFilePath(newPath);

                    String newThumb = rehydrateFile(fm, a.getThumbnailPath(),
                            attachmentZipEntries, createdFiles);
                    a.setThumbnailPath(newThumb);

                    a.setId(0);
                    a.setNoteId(newNoteId);
                    aDao.insert(a);
                }
            }

            if (decks != null) {
                FlashcardDeckDao deckDao = new FlashcardDeckDao(dbHelper);
                for (FlashcardDeck d : decks) {
                    Long newNoteId = noteMap.get(d.getNoteId());
                    if (newNoteId == null || newNoteId <= 0) continue;
                    d.setId(0);
                    d.setNoteId(newNoteId);
                    deckDao.insert(d);
                }
            }

            db.setTransactionSuccessful();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            for (String rel : createdFiles) {
                File f = fm.resolve(rel);
                if (f != null && f.exists()) f.delete();
            }
            return false;
        } finally {
            db.endTransaction();
        }
    }

    private static String rehydrateFile(AttachmentFileManager fm,
                                        String oldRelativePath,
                                        Map<String, File> staged,
                                        List<String> createdOut) {
        if (oldRelativePath == null || oldRelativePath.isEmpty()) return null;
        if (staged == null) return null;
        File source = staged.get(oldRelativePath);
        if (source == null || !source.exists()) return null;
        String subdir = subdirFromPath(oldRelativePath);
        String ext = extensionFromPath(oldRelativePath);
        String newRel = fm.copyFileToAttachment(source, subdir, ext);
        if (newRel != null) createdOut.add(newRel);
        return newRel;
    }

    private static String subdirFromPath(String rel) {
        int slash = rel.indexOf('/');
        if (slash < 0) return AttachmentFileManager.SUBDIR_IMAGES;
        String dir = rel.substring(0, slash);
        switch (dir) {
            case AttachmentFileManager.SUBDIR_IMAGES:
            case AttachmentFileManager.SUBDIR_AUDIO:
            case AttachmentFileManager.SUBDIR_DRAWINGS:
            case AttachmentFileManager.SUBDIR_THUMBS:
                return dir;
            default:
                return AttachmentFileManager.SUBDIR_IMAGES;
        }
    }

    private static String extensionFromPath(String rel) {
        int dot = rel.lastIndexOf('.');
        if (dot < 0 || dot == rel.length() - 1) return "bin";
        return rel.substring(dot + 1);
    }

    private static <T> List<T> jsonToList(Gson gson, Object raw, Class<T> cls) {
        if (raw == null) return new ArrayList<>();
        String reencoded = gson.toJson(raw);
        Type t = TypeToken.getParameterized(List.class, cls).getType();
        List<T> list = gson.fromJson(reencoded, t);
        return list != null ? list : new ArrayList<>();
    }

    private static void deleteRecursive(File f) {
        if (f == null) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteRecursive(k);
        }
        f.delete();
    }
}
