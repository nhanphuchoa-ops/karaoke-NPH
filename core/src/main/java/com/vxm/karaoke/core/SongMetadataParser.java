package com.vxm.karaoke.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts vocal-style and musical-key tags from song titles.
 *
 * The patterns and output labels mirror the behavior recovered from the
 * LW0/u class in the supplied Karaoke NPH APK. This class has no Android
 * dependency and uses Java APIs available on the Android 4.4 baseline.
 */
public final class SongMetadataParser {
    private static final Pattern FEMALE_TONE = Pattern.compile("tone\\s*n(ữ|ư|u)");
    private static final Pattern MALE_TONE = Pattern.compile("tone\\s*nam");
    private static final Pattern DUET = Pattern.compile("song\\s*ca");
    private static final Pattern NAMED_KEY = Pattern.compile(
            "(?:[Tt]one|TONE|[Kk]ey|KEY|[Gg]iọng|GIỌNG)\\s+([A-G][#b]?m?)(?![\\p{L}0-9#])");
    private static final Pattern BRACKETED_KEY = Pattern.compile(
            "[(\\[]\\s*([A-G][#b]?m?)\\s*[)\\]]");

    private SongMetadataParser() {
        // Utility class.
    }

    /** Parse a title into zero or more ordered metadata tags. */
    public static List<Tag> parse(String title) {
        if (title == null || title.length() == 0) {
            return Collections.emptyList();
        }

        List<Tag> tags = new ArrayList<Tag>();
        String lower = title.toLowerCase(Locale.ROOT);

        if (FEMALE_TONE.matcher(lower).find()) {
            tags.add(new Tag("Tone Nữ", "nu"));
        }
        if (MALE_TONE.matcher(lower).find()) {
            tags.add(new Tag("Tone Nam", "nam"));
        }
        if (DUET.matcher(lower).find()) {
            tags.add(new Tag("Song ca", "ca"));
        }

        // The original DEX lower-cases the vocal labels, while key patterns
        // retain uppercase note letters A-G. Match key labels against raw text.
        Matcher keyMatcher = NAMED_KEY.matcher(title);
        if (!keyMatcher.find()) {
            keyMatcher = BRACKETED_KEY.matcher(title);
            if (keyMatcher.find()) {
                tags.add(new Tag("key", keyMatcher.group(1)));
            }
        } else {
            tags.add(new Tag("key", keyMatcher.group(1)));
        }

        return Collections.unmodifiableList(tags);
    }

    public static final class Tag {
        private final String label;
        private final String value;

        public Tag(String label, String value) {
            if (label == null || value == null) {
                throw new IllegalArgumentException("Tag label and value must not be null");
            }
            this.label = label;
            this.value = value;
        }

        public String getLabel() {
            return label;
        }

        public String getValue() {
            return value;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Tag)) return false;
            Tag that = (Tag) other;
            return label.equals(that.label) && value.equals(that.value);
        }

        @Override
        public int hashCode() {
            return 31 * label.hashCode() + value.hashCode();
        }

        @Override
        public String toString() {
            return label + ": " + value;
        }
    }
}
