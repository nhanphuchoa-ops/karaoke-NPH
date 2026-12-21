package com.vxm.karaoke.core;

import java.util.List;

/** Lightweight test runner; no external test framework required. */
public final class SongMetadataParserTest {
    private SongMetadataParserTest() { }

    public static void main(String[] args) {
        testFemaleTone();
        testMaleToneAndNamedKey();
        testDuetAndBracketedFlatKey();
        testNoMetadata();
        testNullAndEmptyTitles();
        testUnmodifiableResult();
        System.out.println("SongMetadataParser: 6 tests passed");
    }

    private static void testFemaleTone() {
        List<SongMetadataParser.Tag> tags = SongMetadataParser.parse("Liên khúc Tone Nữ karaoke");
        assertEquals(1, tags.size(), "female tag count");
        assertTag(tags.get(0), "Tone Nữ", "nu");
    }

    private static void testMaleToneAndNamedKey() {
        List<SongMetadataParser.Tag> tags = SongMetadataParser.parse("Tone Nam - Key D#m - Beat chuẩn");
        assertEquals(2, tags.size(), "male/key tag count");
        assertTag(tags.get(0), "Tone Nam", "nam");
        assertTag(tags.get(1), "key", "D#m");
    }

    private static void testDuetAndBracketedFlatKey() {
        List<SongMetadataParser.Tag> tags = SongMetadataParser.parse("Song ca nam nữ [Bb]");
        assertEquals(2, tags.size(), "duet/key tag count");
        assertTag(tags.get(0), "Song ca", "ca");
        assertTag(tags.get(1), "key", "Bb");
    }

    private static void testNoMetadata() {
        assertEquals(0, SongMetadataParser.parse("Nhạc karaoke trữ tình").size(), "no metadata");
    }

    private static void testNullAndEmptyTitles() {
        assertEquals(0, SongMetadataParser.parse(null).size(), "null title");
        assertEquals(0, SongMetadataParser.parse("").size(), "empty title");
    }

    private static void testUnmodifiableResult() {
        List<SongMetadataParser.Tag> tags = SongMetadataParser.parse("Tone Nam");
        try {
            tags.clear();
            throw new AssertionError("result list should be unmodifiable");
        } catch (UnsupportedOperationException expected) {
            // Expected.
        }
    }

    private static void assertTag(SongMetadataParser.Tag actual, String label, String value) {
        assertEquals(label, actual.getLabel(), "tag label");
        assertEquals(value, actual.getValue(), "tag value");
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }
}
