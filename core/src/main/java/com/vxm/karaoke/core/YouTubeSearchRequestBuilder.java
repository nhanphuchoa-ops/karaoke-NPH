package com.vxm.karaoke.core;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

/**
 * Builds the two search URLs recovered from the supplied APK.
 *
 * The query gets the original " karaoke" suffix. API keys are supplied by the
 * caller and are never stored or logged by this class.
 */
public final class YouTubeSearchRequestBuilder {
    private static final String UTF_8 = "UTF-8";
    private static final String QUERY_SUFFIX = " karaoke";
    private static final String HTML_BASE =
            "https://www.youtube.com/results?hl=vi&search_query=";
    private static final String API_BASE =
            "https://www.googleapis.com/youtube/v3/search"
            + "?part=snippet&type=video&videoEmbeddable=true&maxResults=12"
            + "&relevanceLanguage=vi&q=";

    private YouTubeSearchRequestBuilder() {
        // Utility class.
    }

    public static String buildHtmlSearchUrl(String query) {
        return HTML_BASE + encode(normalizeQuery(query));
    }

    public static String buildDataApiSearchUrl(String query, String apiKey) {
        if (apiKey == null || apiKey.trim().length() == 0) {
            throw new IllegalArgumentException("API key is missing");
        }
        return API_BASE + encode(normalizeQuery(query))
                + "&key=" + encode(apiKey.trim());
    }

    private static String normalizeQuery(String query) {
        if (query == null || query.trim().length() == 0) {
            throw new IllegalArgumentException("Search query is empty");
        }
        return query.trim() + QUERY_SUFFIX;
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value, UTF_8);
        } catch (UnsupportedEncodingException impossible) {
            // UTF-8 is required on every Java/Android runtime.
            throw new IllegalStateException("UTF-8 is unavailable", impossible);
        }
    }
}
