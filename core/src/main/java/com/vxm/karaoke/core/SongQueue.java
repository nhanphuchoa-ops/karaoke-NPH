package com.vxm.karaoke.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * Thread-safe current-song plus waiting-queue model reconstructed from the APK.
 *
 * The original app stores the currently playing song separately from the
 * pending ArrayList. Queue actions identify an entry by its unique UUID, not
 * by the YouTube video ID. All operations are synchronized on this object.
 */
public final class SongQueue<T> {
    public interface IdProvider<T> {
        String getId(T item);
    }

    private final IdProvider<T> idProvider;
    private final ArrayList<T> pending = new ArrayList<T>();
    private T current;

    public SongQueue(IdProvider<T> idProvider) {
        if (idProvider == null) {
            throw new IllegalArgumentException("IdProvider must not be null");
        }
        this.idProvider = idProvider;
    }

    /**
     * The first added song becomes current when nothing is playing; later
     * songs are appended to the waiting list.
     */
    public synchronized void add(T item) {
        requireItem(item);
        if (current == null) {
            current = item;
        } else {
            pending.add(item);
        }
    }

    /**
     * PHÁT: remove the selected pending song and make it the current song.
     * If the queue-item UUID is not found, the current song is left unchanged.
     */
    public synchronized T playNow(String queueItemId) {
        if (queueItemId == null) {
            return current;
        }
        for (int index = 0; index < pending.size(); index++) {
            T item = pending.get(index);
            if (queueItemId.equals(idProvider.getId(item))) {
                current = pending.remove(index);
            }
        }
        return current;
    }

    /**
     * ƯU TIÊN: move the selected pending song to the front of the waiting list.
     */
    public synchronized boolean prioritize(String queueItemId) {
        if (queueItemId == null) {
            return false;
        }
        boolean moved = false;
        for (int index = 0; index < pending.size(); index++) {
            T item = pending.get(index);
            if (queueItemId.equals(idProvider.getId(item))) {
                pending.add(0, pending.remove(index));
                moved = true;
            }
        }
        return moved;
    }

    /**
     * XÓA: remove every pending entry whose queue-item UUID matches the selected entry.
     */
    public synchronized int remove(String queueItemId) {
        if (queueItemId == null) {
            return 0;
        }
        int removed = 0;
        Iterator<T> iterator = pending.iterator();
        while (iterator.hasNext()) {
            T item = iterator.next();
            if (queueItemId.equals(idProvider.getId(item))) {
                iterator.remove();
                removed++;
            }
        }
        return removed;
    }

    /**
     * Called when the current song finishes: promote the first waiting song,
     * or set current to null when the waiting list is empty.
     */
    public synchronized T advance() {
        current = pending.isEmpty() ? null : pending.remove(0);
        return current;
    }

    public synchronized T getCurrent() {
        return current;
    }

    public synchronized List<T> getPendingSnapshot() {
        return Collections.unmodifiableList(new ArrayList<T>(pending));
    }

    public synchronized int size() {
        return pending.size();
    }

    public synchronized boolean isEmpty() {
        return pending.isEmpty();
    }

    private static void requireItem(Object item) {
        if (item == null) {
            throw new IllegalArgumentException("Song item must not be null");
        }
    }
}
