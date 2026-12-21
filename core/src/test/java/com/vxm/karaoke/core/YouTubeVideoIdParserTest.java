package com.vxm.karaoke.core;

/** Lightweight test runner; no external test framework required. */
public final class YouTubeVideoIdParserTest {
    private YouTubeVideoIdParserTest() { }

    public static void main(String[] args) {
        assertId("dQw4w9WgXcQ", "dQw4w9WgXcQ");
        assertId("  dQw4w9WgXcQ  ", "dQw4w9WgXcQ");
        assertId("https://youtu.be/dQw4w9WgXcQ?t=12", "dQw4w9WgXcQ");
        assertId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=PL1", "dQw4w9WgXcQ");
        assertId("https://youtube.com/shorts/dQw4w9WgXcQ", "dQw4w9WgXcQ");
        assertId("https://youtube.com/embed/dQw4w9WgXcQ", "dQw4w9WgXcQ");
        assertId("https://music.youtube.com/watch?v=dQw4w9WgXcQ", "dQw4w9WgXcQ");
        assertInvalid(null);
        assertInvalid("");
        assertInvalid("https://example.com/watch?v=dQw4w9WgXcQ");
        assertInvalid("https://youtu.be/not-a-video-id");
        assertInvalid("https://youtube.com/watch?v=short");
        System.out.println("YouTubeVideoIdParser: 12 tests passed");
    }

    private static void assertId(String input, String expected) {
        String actual = YouTubeVideoIdParser.parse(input);
        if (!expected.equals(actual)) {
            throw new AssertionError("Expected " + expected + " but was " + actual + " for " + input);
        }
    }

    private static void assertInvalid(String input) {
        try {
            YouTubeVideoIdParser.parse(input);
            throw new AssertionError("Expected invalid link for " + input);
        } catch (IllegalArgumentException expected) {
            if (!"Dán link video YouTube hợp lệ".equals(expected.getMessage())) {
                throw new AssertionError("Unexpected error message: " + expected.getMessage());
            }
        }
    }
}
