package com.beriii.studyvault.view.selection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NoteSelectionTracker {

    public interface Listener {
        void onSelectionChanged(int count);
    }

    private final Set<Long> selected = new HashSet<>();
    private Listener listener;

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void toggle(long id) {
        if (!selected.remove(id)) selected.add(id);
        notifyChanged();
    }

    public void add(long id) {
        if (selected.add(id)) notifyChanged();
    }

    public void clear() {
        if (!selected.isEmpty()) {
            selected.clear();
            notifyChanged();
        }
    }

    public boolean contains(long id) {
        return selected.contains(id);
    }
    public int count() {
        return selected.size();
    }
    public boolean isEmpty() {
        return selected.isEmpty();
    }

    public List<Long> snapshotList() {
        return new ArrayList<>(selected);
    }

    private void notifyChanged() {
        if (listener != null) listener.onSelectionChanged(selected.size());
    }
}
