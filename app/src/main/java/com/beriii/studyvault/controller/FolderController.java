package com.beriii.studyvault.controller;

import com.beriii.studyvault.model.dao.FolderDao;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Folder;
import com.beriii.studyvault.utils.AppExecutors;

import java.util.List;

public class FolderController {
    public interface FolderView {
        void onFoldersLoaded(List<Folder> folders);
        void onFolderSaved(long folderId);
        void onFolderDeleted();
    }
    private FolderView view;
    private final FolderDao folderDao;
    private final AppExecutors executors;

    public FolderController(Database db) {
        this.folderDao = new FolderDao(db);
        this.executors = AppExecutors.getInstance();
    }
    public void attachView(FolderView view) {
        this.view = view;
    }
    public void detachView() {
        this.view = null;
    }
    public void loadFolders() {
        executors.diskIO().execute(() -> {
            List<Folder> folders = folderDao.getAll();
            executors.mainThread().execute(() -> {
                if (view != null) view.onFoldersLoaded(folders);
            });
        });
    }

    public void saveFolder(Folder folder) {
        executors.diskIO().execute(() -> {
            long id;
            if (folder.getId() > 0) {
                folderDao.update(folder);
                id = folder.getId();
            } else {
                id = folderDao.insert(folder);
            }
            executors.mainThread().execute(() -> {
                if (view != null) view.onFolderSaved(id);
            });
        });
    }

    public void deleteFolder(long folderId) {
        executors.diskIO().execute(() -> {
            folderDao.delete(folderId);
            executors.mainThread().execute(() -> {
                if (view != null) view.onFolderDeleted();
            });
        });
    }

    public void saveFolder(Folder folder, List<Folder> existingFolders) {
        String uniqueName = getUniqueName(folder.getName(), existingFolders);
        folder.setName(uniqueName);
        saveFolder(folder);
    }

    private String getUniqueName(String name, List<Folder> existingFolders) {
        List<String> existingNames = new java.util.ArrayList<>();
        for (Folder f : existingFolders) {
            existingNames.add(f.getName());
        }

        if (!existingNames.contains(name)) return name;

        int count = 1;
        String newName;
        do {
            newName = name + "(" + count + ")";
            count++;
        } while (existingNames.contains(newName));

        return newName;
    }
}
