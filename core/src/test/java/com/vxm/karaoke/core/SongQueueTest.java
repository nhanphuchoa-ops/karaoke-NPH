package com.vxm.karaoke.core;

import java.util.List;

/** Lightweight test runner; no external test framework required. */
public final class SongQueueTest {
    private static final class Song {
        final String id;
        final String title;

        Song(String id, String title) {
            this.id = id;
            this.title = title;
        }
    }

    private static final SongQueue.IdProvider<Song> IDS = new SongQueue.IdProvider<Song>() {
        @Override public String getId(Song song) { return song.id; }
    };

    private SongQueueTest() { }

    public static void main(String[] args) {
        testFirstSongBecomesCurrent();
        testPlayNow();
        testPrioritize();
        testRemoveAllMatchingIds();
        testAdvanceAndEmptyQueue();
        testUnknownIdDoesNotChangeQueue();
        testSnapshotCannotBeMutated();
        testSongQueueUsesQueueUuidNotVideoId();
        System.out.println("SongQueue: 8 tests passed");
    }

    private static void testFirstSongBecomesCurrent() {
        SongQueue<Song> queue = new SongQueue<Song>(IDS);
        Song first = new Song("a", "first");
        Song second = new Song("b", "second");
        queue.add(first);
        queue.add(second);
        assertSame(first, queue.getCurrent(), "first current");
        assertEquals(1, queue.size(), "pending size");
        assertSame(second, queue.getPendingSnapshot().get(0), "second pending");
    }

    private static void testPlayNow() {
        SongQueue<Song> queue = sample();
        Song selected = queue.playNow("c");
        assertEquals("c", selected.id, "selected now playing");
        assertEquals(2, queue.size(), "selected removed from waiting");
        assertEquals("a", queue.getPendingSnapshot().get(0).id, "remaining first");
    }

    private static void testPrioritize() {
        SongQueue<Song> queue = sample();
        if (!queue.prioritize("c")) throw new AssertionError("expected a move");
        assertEquals("c", queue.getPendingSnapshot().get(0).id, "priority at head");
        assertEquals("a", queue.getPendingSnapshot().get(1).id, "preserve relative order");
    }

    private static void testRemoveAllMatchingIds() {
        SongQueue<Song> queue = new SongQueue<Song>(IDS);
        queue.add(new Song("playing", "playing"));
        queue.add(new Song("dup", "one"));
        queue.add(new Song("keep", "keep"));
        queue.add(new Song("dup", "two"));
        assertEquals(2, queue.remove("dup"), "removed duplicate entries");
        assertEquals(1, queue.size(), "one pending remains");
        assertEquals("keep", queue.getPendingSnapshot().get(0).id, "remaining id");
    }

    private static void testAdvanceAndEmptyQueue() {
        SongQueue<Song> queue = sample();
        Song next = queue.advance();
        assertEquals("a", next.id, "next song promoted");
        assertEquals(2, queue.size(), "one item promoted");
        queue.advance();
        queue.advance();
        queue.advance();
        assertEquals(null, queue.getCurrent(), "current cleared after final song");
        assertEquals(0, queue.size(), "queue empty");
    }

    private static void testUnknownIdDoesNotChangeQueue() {
        SongQueue<Song> queue = sample();
        Song current = queue.getCurrent();
        assertSame(current, queue.playNow("missing"), "unknown play");
        if (queue.prioritize("missing")) throw new AssertionError("unknown item moved");
        assertEquals(3, queue.size(), "unknown operations preserve queue");
    }

    private static void testSnapshotCannotBeMutated() {
        List<Song> snapshot = sample().getPendingSnapshot();
        try {
            snapshot.clear();
            throw new AssertionError("snapshot must be unmodifiable");
        } catch (UnsupportedOperationException expected) {
            // Expected.
        }
    }

    private static void testSongQueueUsesQueueUuidNotVideoId() {
        SongQueue<SongItem> queue = new SongQueue<SongItem>(new SongQueue.IdProvider<SongItem>() {
            @Override public String getId(SongItem item) { return item.getQueueId(); }
        });
        SongItem current = new SongItem("dQw4w9WgXcQ", "Current", "", "");
        SongItem firstDuplicate = new SongItem("dQw4w9WgXcQ", "First duplicate", "", "");
        SongItem secondDuplicate = new SongItem("dQw4w9WgXcQ", "Second duplicate", "", "");
        queue.add(current);
        queue.add(firstDuplicate);
        queue.add(secondDuplicate);
        assertSame(secondDuplicate, queue.playNow(secondDuplicate.getQueueId()), "select exact queue item");
        assertSame(firstDuplicate, queue.getPendingSnapshot().get(0), "other duplicate remains queued");
    }

    private static SongQueue<Song> sample() {
        SongQueue<Song> queue = new SongQueue<Song>(IDS);
        queue.add(new Song("current", "current"));
        queue.add(new Song("a", "a"));
        queue.add(new Song("b", "b"));
        queue.add(new Song("c", "c"));
        return queue;
    }

    private static void assertSame(Object expected, Object actual, String message) {
        if (expected != actual) throw new AssertionError(message);
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + ": expected " + expected + " but was " + actual);
        }
    }
}
