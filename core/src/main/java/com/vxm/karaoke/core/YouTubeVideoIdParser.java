package com.vxm.karaoke.core;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLDecoder;
import java.io.UnsupportedEncodingException;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Extracts an 11-character YouTube video ID from a raw ID or supported URL.
 *
 * Behavior is reconstructed from MainActivity.t(String) in the supplied APK.
 * No Android classes are required, so this utility is testable off-device.
 */
public final class YouTubeVideoIdParser {
    private static final Pattern VIDEO_ID = Pattern.compile("[A-Za-z0-9_-]{11}");
    private static final String INVALID_LINK = "Dán link video YouTube hợp lệ";

    private YouTubeVideoIdParser() {
        // Utility class.
    }

    public static String parse(String input) {
        if (input == null) {
            throw invalidLink();
        }

        String value = input.trim();
        if (VIDEO_ID.matcher(value).matches()) {
            return value;
        }

        final URI uri;
        try {
            uri = new URI(value);
        } catch (URISyntaxException ex) {
            throw invalidLink();
        }

        String host = uri.getHost();
        String videoId = null;

        if (host != null) {
            String normalizedHost = host.toLowerCase(Locale.US);
            if ("youtu.be".equals(normalizedHost)) {
                videoId = lastPathSegment(uri.getRawPath());
            } else if ("youtube.com".equals(normalizedHost)
                    || normalizedHost.endsWith(".youtube.com")) {
                videoId = queryParameter(uri.getRawQuery(), "v");
                String path = uri.getPath();
                if (videoId == null && path != null
                        && (path.startsWith("/shorts/") || path.startsWith("/embed/"))) {
                    videoId = lastPathSegment(path);
                }
            }
        }

        if (videoId == null || !VIDEO_ID.matcher(videoId).matches()) {
            throw invalidLink();
        }
        return videoId;
    }

    private static String lastPathSegment(String path) {
        if (path == null || path.length() == 0) {
            return null;
        }
        int end = path.length();
        while (end > 0 && path.charAt(end - 1) == '/') {
            end--;
        }
        if (end == 0) {
            return null;
        }
        int slash = path.lastIndexOf('/', end - 1);
        String segment = path.substring(slash + 1, end);
        return decode(segment);
    }

    private static String queryParameter(String query, String wantedName) {
        if (query == null || query.length() == 0) {
            return null;
        }
        String[] pairs = query.split("&");
        for (String pair : pairs) {
            int equals = pair.indexOf('=');
            String rawName = equals >= 0 ? pair.substring(0, equals) : pair;
            if (wantedName.equals(decode(rawName))) {
                return equals >= 0 ? decode(pair.substring(equals + 1)) : "";
            }
        }
        return null;
    }

    private static String decode(String value) {
        try {
            return URLDecoder.decode(value, "UTF-8");
        } catch (UnsupportedEncodingException impossible) {
            // UTF-8 is required on every Android/Java runtime.
            throw new IllegalStateException("UTF-8 is unavailable", impossible);
        }
    }

    private static IllegalArgumentException invalidLink() {
        return new IllegalArgumentException(INVALID_LINK);
    }
}
