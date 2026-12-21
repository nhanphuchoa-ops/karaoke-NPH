package com.vxm.karaoke.core;

/** Lightweight test runner; no external test framework required. */
public final class YouTubeSearchRequestBuilderTest {
    private YouTubeSearchRequestBuilderTest() { }

    public static void main(String[] args) {
        testHtmlEndpointAndVietnameseQuery();
        testApiEndpointParameters();
        testApiKeyIsEncoded();
        testQueryIsTrimmed();
        testEmptyQueryRejected();
        testMissingApiKeyRejected();
        System.out.println("YouTubeSearchRequestBuilder: 6 tests passed");
    }

    private static void testHtmlEndpointAndVietnameseQuery() {
        String url = YouTubeSearchRequestBuilder.buildHtmlSearchUrl("  Mưa chiều miền Trung  ");
        assertContains(url, "https://www.youtube.com/results?hl=vi&search_query=");
        assertContains(url, "M%C6%B0a+chi%E1%BB%81u+mi%E1%BB%81n+Trung+karaoke");
    }

    private static void testApiEndpointParameters() {
        String url = YouTubeSearchRequestBuilder.buildDataApiSearchUrl("bolero", "test-key");
        assertContains(url, "https://www.googleapis.com/youtube/v3/search");
        assertContains(url, "part=snippet&type=video&videoEmbeddable=true&maxResults=12");
        assertContains(url, "&relevanceLanguage=vi&q=bolero+karaoke&key=");
    }

    private static void testApiKeyIsEncoded() {
        String url = YouTubeSearchRequestBuilder.buildDataApiSearchUrl("nhạc trẻ", "key + /=");
        assertContains(url, "&key=key+%2B+%2F%3D");
    }

    private static void testQueryIsTrimmed() {
        String url = YouTubeSearchRequestBuilder.buildHtmlSearchUrl("   ca sĩ A   ");
        assertContains(url, "search_query=ca+s%C4%A9+A+karaoke");
    }

    private static void testEmptyQueryRejected() {
        expectIllegalArgument(new Runnable() {
            @Override public void run() {
                YouTubeSearchRequestBuilder.buildHtmlSearchUrl("   ");
            }
        });
    }

    private static void testMissingApiKeyRejected() {
        expectIllegalArgument(new Runnable() {
            @Override public void run() {
                YouTubeSearchRequestBuilder.buildDataApiSearchUrl("bolero", " ");
            }
        });
    }

    private static void assertContains(String actual, String expectedPart) {
        if (actual == null || !actual.contains(expectedPart)) {
            throw new AssertionError("Expected <" + actual + "> to contain <" + expectedPart + ">");
        }
    }

    private static void expectIllegalArgument(Runnable action) {
        try {
            action.run();
            throw new AssertionError("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // Expected.
        }
    }
}
