package com.vxm.karaoke.core;

/** Lightweight test runner; no external test framework required. */
public final class SongItemTest {
    private SongItemTest() { }

    public static void main(String[] args) {
        testQueueIdIsIndependentUuid();
        testMetadataIsTrimmed();
        testTitleFallback();
        testChannelAndDurationAreBounded();
        testInvalidVideoIdRejected();
        testDuplicateVideosGetDifferentQueueIds();
        System.out.println("SongItem: 6 tests passed");
    }

    private static void testQueueIdIsIndependentUuid() {
        SongItem song = new SongItem("dQw4w9WgXcQ", "Never Gonna Give You Up", "Rick Astley", "3:33");
        if (song.getQueueId().equals(song.getVideoId())) {
            throw new AssertionError("queue UUID must be distinct from YouTube video ID");
        }
        if (!song.getQueueId().matches("[0-9a-fA-F-]{36}")) {
            throw new AssertionError("queue ID must be a UUID string");
        }
    }

    private static void testMetadataIsTrimmed() {
        SongItem song = new SongItem("dQw4w9WgXcQ", "  Title  ", "  Channel  ", " 3:33 ");
        assertEquals("Title", song.getTitle(), "trim title");
        assertEquals("Channel", song.getChannel(), "trim channel");
        assertEquals("3:33", song.getDuration(), "trim duration");
    }

    private static void testTitleFallback() {
        SongItem song = new SongItem("dQw4w9WgXcQ", " ", null, null);
        assertEquals("YouTube · dQw4w9WgXcQ", song.getTitle(), "fallback title");
        assertEquals("", song.getChannel(), "empty channel");
        assertEquals("", song.getDuration(), "empty duration");
    }

    private static void testChannelAndDurationAreBounded() {
        SongItem song = new SongItem("dQw4w9WgXcQ",
                "Title",
                "1234567890" + "1234567890" + "1234567890" + "1234567890"
                        + "1234567890" + "1234567890" + "1234567890" + "1234567890"
                        + "1234567890" + "1234567890" + "1234567890" + "1234567890",
                "123456789012345");
        assertEquals(100, song.getChannel().length(), "channel max length");
        assertEquals(12, song.getDuration().length(), "duration max length");
    }

    private static void testInvalidVideoIdRejected() {
        try {
            new SongItem("not-a-video-id", "Title", "Channel", "3:33");
            throw new AssertionError("invalid video ID should be rejected");
        } catch (IllegalArgumentException expected) {
            assertEquals("Link YouTube không hợp lệ", expected.getMessage(), "error message");
        }
    }

    private static void testDuplicateVideosGetDifferentQueueIds() {
        SongItem first = new SongItem("dQw4w9WgXcQ", "First entry", "", "");
        SongItem second = new SongItem("dQw4w9WgXcQ", "Second entry", "", "");
        assertEquals(first.getVideoId(), second.getVideoId(), "same video ID");
        if (first.getQueueId().equals(second.getQueueId())) {
            throw new AssertionError("duplicate queue entries must get separate UUIDs");
        }
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + ": expected " + expected + " but was " + actual);
        }
    }
}
