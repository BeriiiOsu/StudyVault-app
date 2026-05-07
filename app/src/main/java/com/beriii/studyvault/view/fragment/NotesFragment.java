package com.beriii.studyvault.view.fragment;

import static com.beriii.studyvault.utils.DataConstants.AUTH_HIDDEN_NOTES;
import static com.beriii.studyvault.utils.DataConstants.EXTRA_AUTH_PURPOSE;
import static com.beriii.studyvault.utils.DataConstants.EXTRA_NOTE_ID;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.beriii.studyvault.R;
import com.beriii.studyvault.controller.FolderController;
import com.beriii.studyvault.controller.NoteController;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Folder;
import com.beriii.studyvault.model.entity.Note;
import com.beriii.studyvault.utils.GameEngine;
import com.beriii.studyvault.utils.NoteColorHelper;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.utils.ThemeManager;
import com.beriii.studyvault.view.activity.AuthenticationActivity;
import com.beriii.studyvault.view.activity.HiddenNotesActivity;
import com.beriii.studyvault.view.activity.NoteEditorActivity;
import com.beriii.studyvault.view.activity.SettingsActivity;
import com.beriii.studyvault.view.adapter.NoteAdapter;
import com.beriii.studyvault.view.selection.NoteSelectionTracker;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class NotesFragment extends Fragment implements NoteController.NoteView, FolderController.FolderView{

    private NoteController noteController;
    private FolderController folderController;
    private NoteAdapter adapter;
    private RecyclerView recyclerView;
    private LinearLayout emptyState;
    private ChipGroup chipGroupFolders;
    private long selectedFolderId = -1;
    private List<Folder> currentFolders = new java.util.ArrayList<>();

    private NoteSelectionTracker selectionTracker;
    private MaterialToolbar toolbar;
    private MaterialToolbar toolbarSelection;
    private OnBackPressedCallback selectionBackCallback;

    public NotesFragment() {
    }
    public long getSelectedFolderId() {
        return selectedFolderId;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ThemeManager.applyFont(getActivity(), PrefManager.getInstance().getFontStyle());
        Database db = Database.getInstance(requireContext());
        noteController = new NoteController(db);
        noteController.attachView(this);
        folderController = new FolderController(db);
        folderController.attachView(this);

        recyclerView = view.findViewById(R.id.recyclerViewNotes);
        emptyState = view.findViewById(R.id.emptyState);
        chipGroupFolders = view.findViewById(R.id.chipGroupFolders);

        adapter = new NoteAdapter(requireContext(), note -> {
            Intent intent = new Intent(requireContext(), NoteEditorActivity.class);
            intent.putExtra(EXTRA_NOTE_ID, note.getId());
            startActivity(intent);
        });

        adapter.setOnLongClickListener(this::showNoteOptionsDialog);

        selectionTracker = new NoteSelectionTracker();
        selectionTracker.setListener(count -> {
            if (count == 0) {
                exitSelectionMode();
            } else {
                toolbarSelection.setTitle(count + " selected");
            }
        });
        adapter.setSelectionTracker(selectionTracker, this::enterSelectionMode);

        applyNoteLayout(recyclerView, PrefManager.getInstance().getNoteLayout());
        recyclerView.setAdapter(adapter);

        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh, @NonNull RecyclerView.ViewHolder target) { return false; }
            @Override
            public int getSwipeDirs(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh) {
                if (selectionTracker != null && !selectionTracker.isEmpty()) return 0;
                return super.getSwipeDirs(rv, vh);
            }
            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                Note note = adapter.getNoteAt(position);

                adapter.removeAt(position);
                Snackbar.make(recyclerView, "Note deleted", Snackbar.LENGTH_LONG)
                        .setAction("Undo", v -> {
                            refreshNotes();
                        })
                        .addCallback(new Snackbar.Callback() {
                            @Override
                            public void onDismissed(Snackbar snackbar, int event) {
                                if (event != Snackbar.Callback.DISMISS_EVENT_ACTION) {
                                    noteController.deleteNote(note.getId());
                                }
                            }
                        }).show();
            }
        }).attachToRecyclerView(recyclerView);

        toolbar = view.findViewById(R.id.toolbar);
        toolbarSelection = view.findViewById(R.id.toolbarSelection);
        toolbarSelection.setNavigationOnClickListener(v -> exitSelectionMode());
        toolbarSelection.setOnMenuItemClickListener(this::onSelectionMenuClick);
        toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_search) {
                return true;
            } else if (id == R.id.action_toggle_layout) {
                toggleNoteLayout();
                return true;
            } else if (id == R.id.action_sort) {
                showSortDialog();
                return true;
            } else if (id == R.id.action_hidden) {
                openHiddenNotes();
                return true;
            } else if (id == R.id.action_archive) {
                startActivity(new Intent(requireContext(),
                        com.beriii.studyvault.view.activity.ArchiveNotesActivity.class));
                return true;
            } else if (id == R.id.action_trash) {
                startActivity(new Intent(requireContext(),
                        com.beriii.studyvault.view.activity.TrashNotesActivity.class));
                return true;
            } else if (id == R.id.action_settings) {
                startActivity(new Intent(requireContext(), SettingsActivity.class));
                return true;
            }
            return false;
        });
        updateLayoutToggleIcon(PrefManager.getInstance().getNoteLayout());
        MenuItem searchItem = toolbar.getMenu().findItem(R.id.action_search);
        SearchView searchView = (SearchView) searchItem.getActionView();
        if (searchView != null) {
            searchView.setQueryHint("Search notes...");
            searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                @Override
                public boolean onQueryTextSubmit(String query) {
                    noteController.searchNotes(query);
                    return true;
                }

                @Override
                public boolean onQueryTextChange(String newText) {
                    if (newText.isEmpty()) {
                        refreshNotes();
                    } else if (newText.length() >= 2) {
                        noteController.searchNotes(newText);
                    }
                    return true;
                }
            });
            searchView.setOnCloseListener(() -> {
                refreshNotes();
                return false;
            });
        }

        folderController.loadFolders();
        noteController.loadAllNotes();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_notes, container, false);
    }

    private void showNoteOptionsDialog(Note note) {
        String[] options = {"Pin/Unpin", "Change Color", "Hide Note", "Delete"};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(note.getTitle() != null ? note.getTitle() : "Note")
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            noteController.togglePin(note.getId(), !note.isPinned());
                            refreshNotes();
                            break;
                        case 1:
                            showColorPickerForNote(note);
                            break;
                        case 2:
                            GameEngine.onNoteHidden(getActivity());
                            noteController.toggleHidden(note.getId(), true);
                            refreshNotes();
                            break;
                        case 3:
                            int position = adapter.getNotes().indexOf(note);
                            if (position != -1) {
                                adapter.removeAt(position);

                                Snackbar.make(recyclerView, "Note deleted", Snackbar.LENGTH_LONG)
                                        .setAction("Undo", v -> refreshNotes())
                                        .addCallback(new Snackbar.Callback() {
                                            @Override
                                            public void onDismissed(Snackbar snackbar, int event) {
                                                if (event != Snackbar.Callback.DISMISS_EVENT_ACTION) {
                                                    noteController.deleteNote(note.getId());
                                                }
                                            }
                                        }).show();
                            }
                            break;
                    }
                })
                .show();
    }
    public void refreshNotes() {
        if (selectedFolderId > 0) {
            noteController.loadNotesByFolder(selectedFolderId);
        } else {
            noteController.loadAllNotes();
        }
    }

    private void applyNoteLayout(RecyclerView rv, String layout) {
        if (com.beriii.studyvault.utils.DataConstants.NOTE_LAYOUT_LIST.equals(layout)) {
            rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        } else {
            rv.setLayoutManager(new StaggeredGridLayoutManager(
                    2, StaggeredGridLayoutManager.VERTICAL));
        }
        if (adapter != null) adapter.setListLayout(
                com.beriii.studyvault.utils.DataConstants.NOTE_LAYOUT_LIST.equals(layout));
    }

    private void toggleNoteLayout() {
        String current = PrefManager.getInstance().getNoteLayout();
        String next = com.beriii.studyvault.utils.DataConstants.NOTE_LAYOUT_LIST.equals(current)
                ? com.beriii.studyvault.utils.DataConstants.NOTE_LAYOUT_GRID
                : com.beriii.studyvault.utils.DataConstants.NOTE_LAYOUT_LIST;
        PrefManager.getInstance().setNoteLayout(next);
        applyNoteLayout(recyclerView, next);
        updateLayoutToggleIcon(next);
    }

    private void updateLayoutToggleIcon(String layout) {
        if (toolbar == null) return;
        MenuItem item = toolbar.getMenu().findItem(R.id.action_toggle_layout);
        if (item == null) return;
        boolean isList = com.beriii.studyvault.utils.DataConstants.NOTE_LAYOUT_LIST.equals(layout);
        item.setIcon(isList ? R.drawable.ic_view_grid : R.drawable.ic_view_list);
        item.setTitle(isList ? "Grid view" : "List view");
    }

    private void showColorPickerForNote(Note note){
        String currentColor = note.getColorKey() != null ? note.getColorKey() : "Default";
        com.beriii.studyvault.view.fragment.NoteColorBottomSheet sheet =
                com.beriii.studyvault.view.fragment.NoteColorBottomSheet.newInstance(currentColor);
        sheet.setListener(key -> {
            note.setColorKey(key);
            note.setUpdatedAt(System.currentTimeMillis());
            noteController.saveNote(note);
        });
        sheet.show(getChildFragmentManager(), "color_picker");
    }
    private void showSortDialog() {
        String[] options = {"Last Modified", "Date Created", "Title"};
        String[] values = {"updated", "created", "title"};

        int checkedItem = 0;
        String currentSort =PrefManager.getInstance().getNoteSort();

        if (currentSort == null) currentSort = "updated";
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(currentSort)) {
                checkedItem = i;
                break;
            }
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Sort By")
                .setSingleChoiceItems(options, checkedItem, (dialog, which) -> {
                    PrefManager.getInstance().setNoteSort(values[which]);
                    refreshNotes();
                    dialog.dismiss();
                })
                .show();
    }
    private void openHiddenNotes() {
        if (PrefManager.getInstance().isLockEnabled()) {
            Intent intent = new Intent(requireContext(), AuthenticationActivity.class);
            intent.putExtra(EXTRA_AUTH_PURPOSE, AUTH_HIDDEN_NOTES);
            startActivity(intent);
        } else {
            startActivity(new Intent(requireContext(), HiddenNotesActivity.class));
        }
    }
    @Override
    public void onFoldersLoaded(List<Folder> folders) {
        currentFolders = folders;
        chipGroupFolders.removeAllViews();

        Chip allChip = new Chip(requireContext());
        allChip.setText("All Notes");
        allChip.setCheckable(true);
        allChip.setChecked(true);
        allChip.setOnClickListener(v -> {
            selectedFolderId = -1;
            noteController.loadAllNotes();
        });
        chipGroupFolders.addView(allChip);

        for (Folder folder : folders) {
            Chip chip = new Chip(requireContext());
            chip.setText(folder.getName());
            chip.setCheckable(true);
            chip.setOnClickListener(v -> {
                selectedFolderId = folder.getId();
                noteController.loadNotesByFolder(folder.getId());
            });

            chip.setOnLongClickListener(v -> {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Delete Folder")
                        .setMessage("Delete \"" + folder.getName() + "\"? Notes inside will not be deleted.")
                        .setPositiveButton("Delete", (d, w) -> {
                            folderController.deleteFolder(folder.getId());
                            if (selectedFolderId == folder.getId()) {
                                selectedFolderId = -1;
                                noteController.loadAllNotes();
                            }
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                return true;
            });

            chipGroupFolders.addView(chip);
        }

        Chip addChip = new Chip(requireContext());
        addChip.setText("+ Folder");
        addChip.setCheckable(false);
        addChip.setOnClickListener(v -> showCreateFolderDialog());
        chipGroupFolders.addView(addChip);
    }
    private void showCreateFolderDialog() {
        android.widget.EditText input = new android.widget.EditText(requireContext());
        input.setHint("Folder name");
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("New Folder")
                .setView(input)
                .setPositiveButton("Create", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (!name.isEmpty()) {
                        Folder folder = new Folder();
                        folder.setName(name);
                        folderController.saveFolder(folder, currentFolders);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
    @Override
    public void onFolderSaved(long folderId) { folderController.loadFolders(); }
    @Override
    public void onFolderDeleted() { folderController.loadFolders(); }
    @Override
    public void onNotesLoaded(List<Note> notes) {
        adapter.setNotes(notes);
        if (NoteEditorActivity.pendingDeleteNoteId != -1) {
            long idToDelete = NoteEditorActivity.pendingDeleteNoteId;
            NoteEditorActivity.pendingDeleteNoteId = -1;
            int position = -1;
            Note noteToDelete = null;
            for (int i = 0; i < adapter.getNotes().size(); i++) {
                if (adapter.getNotes().get(i).getId() == idToDelete) {
                    position = i;
                    noteToDelete = adapter.getNotes().get(i);
                    break;
                }
            }
            if (position != -1 && noteToDelete != null) {
                adapter.removeAt(position);
                Note finalNote = noteToDelete;
                Snackbar.make(recyclerView, "Note deleted", Snackbar.LENGTH_LONG)
                        .setAction("Undo", v -> refreshNotes())
                        .addCallback(new Snackbar.Callback() {
                            @Override
                            public void onDismissed(Snackbar snackbar, int event) {
                                if (event != Snackbar.Callback.DISMISS_EVENT_ACTION) {
                                    noteController.deleteNote(finalNote.getId());
                                }
                            }
                        }).show();
            }
        }
        emptyState.setVisibility(adapter.getNotes().isEmpty() ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(adapter.getNotes().isEmpty() ? View.GONE : View.VISIBLE);
    }
    @Override
    public void onNoteLoaded(Note note) {}
    @Override
    public void onNoteSaved(long noteId) { refreshNotes(); }
    @Override
    public void onNoteDeleted() { refreshNotes();}

    @Override
    public void onBulkActionComplete(int affected) {
        int beforeCount = selectionTracker != null ? selectionTracker.count() : 0;
        exitSelectionMode();
        refreshNotes();
        int count = affected > 0 ? affected : beforeCount;
        if (count > 0) {
            Toast.makeText(requireContext(), count + " note" + (count == 1 ? "" : "s") + " updated",
                    Toast.LENGTH_SHORT).show();
            GameEngine.onBulkAction(getActivity(), count);
        }
    }

    private void enterSelectionMode() {
        if (toolbarSelection.getVisibility() == View.VISIBLE) return;
        toolbar.setVisibility(View.GONE);
        toolbarSelection.setVisibility(View.VISIBLE);
        toolbarSelection.setTitle(selectionTracker.count() + " selected");
        if (selectionBackCallback == null) {
            selectionBackCallback = new OnBackPressedCallback(true) {
                @Override public void handleOnBackPressed() { exitSelectionMode(); }
            };
            requireActivity().getOnBackPressedDispatcher().addCallback(
                    getViewLifecycleOwner(), selectionBackCallback);
        } else {
            selectionBackCallback.setEnabled(true);
        }
    }

    private void exitSelectionMode() {
        if (selectionTracker != null) selectionTracker.clear();
        if (toolbarSelection != null) toolbarSelection.setVisibility(View.GONE);
        if (toolbar != null) toolbar.setVisibility(View.VISIBLE);
        if (adapter != null) adapter.refreshSelection();
        if (selectionBackCallback != null) selectionBackCallback.setEnabled(false);
    }

    private boolean onSelectionMenuClick(MenuItem item) {
        if (selectionTracker == null || selectionTracker.isEmpty()) return false;
        List<Long> ids = selectionTracker.snapshotList();
        int id = item.getItemId();
        if (id == R.id.action_sel_pin) {
            boolean anyUnpinned = anyMatch(ids, n -> !n.isPinned());
            noteController.bulkTogglePin(ids, anyUnpinned);
            return true;
        } else if (id == R.id.action_sel_color) {
            showBulkColorPicker(ids);
            return true;
        } else if (id == R.id.action_sel_archive) {
            noteController.bulkToggleArchive(ids, true);
            return true;
        } else if (id == R.id.action_sel_trash) {
            noteController.bulkMoveToTrash(ids);
            return true;
        } else if (id == R.id.action_sel_hide) {
            GameEngine.onNoteHidden(getActivity());
            noteController.bulkToggleHidden(ids, true);
            return true;
        } else if (id == R.id.action_sel_folder) {
            showBulkFolderPicker(ids);
            return true;
        } else if (id == R.id.action_sel_select_all) {
            for (Note n : adapter.getNotes()) selectionTracker.add(n.getId());
            adapter.refreshSelection();
            return true;
        }
        return false;
    }

    private interface NotePredicate { boolean test(Note n); }
    private boolean anyMatch(List<Long> ids, NotePredicate p) {
        for (Note n : adapter.getNotes()) {
            if (ids.contains(n.getId()) && p.test(n)) return true;
        }
        return false;
    }

    private void showBulkColorPicker(List<Long> ids) {
        com.beriii.studyvault.view.fragment.NoteColorBottomSheet sheet =
                com.beriii.studyvault.view.fragment.NoteColorBottomSheet.newInstance(null);
        sheet.setListener(key -> noteController.bulkSetColor(ids, key));
        sheet.show(getChildFragmentManager(), "bulk_color_picker");
    }

    private void showBulkFolderPicker(List<Long> ids) {
        List<String> labels = new ArrayList<>();
        List<Long> folderIds = new ArrayList<>();
        labels.add("No Folder");
        folderIds.add(-1L);
        for (Folder f : currentFolders) {
            labels.add(f.getName());
            folderIds.add(f.getId());
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Move to Folder")
                .setItems(labels.toArray(new String[0]), (d, which) ->
                        noteController.bulkMoveToFolder(ids, folderIds.get(which)))
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (selectionBackCallback != null) {
            selectionBackCallback.remove();
            selectionBackCallback = null;
        }
        noteController.detachView();
        folderController.detachView();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshNotes();
    }
}