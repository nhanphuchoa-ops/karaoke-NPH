package com.nph.karaoke;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Searches YouTube's Vietnamese results page without requiring an API key.
 * The HTML response is parsed only for public video-result metadata.
 */
public final class YouTubeSearchClient {
    private static final int CONNECT_TIMEOUT_MS = 12000;
    private static final int READ_TIMEOUT_MS = 15000;
    private static final int MAX_RESPONSE_BYTES = 5 * 1024 * 1024;
    private static final int MAX_RESULTS = 20;

    private YouTubeSearchClient() { }

    public static List<SearchResult> search(String query) throws IOException {
        String clean = query == null ? "" : query.trim();
        if (clean.length() == 0) {
            throw new IOException("Vui long nhap ten bai hat.");
        }
        String searchText = clean.toLowerCase().contains("karaoke")
                ? clean : clean + " karaoke";
        String url = "https://www.youtube.com/results?hl=vi&gl=VN&search_query="
                + URLEncoder.encode(searchText, "UTF-8");

        HttpURLConnection connection = null;
        InputStream input = null;
        try {
            connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36");
            connection.setRequestProperty("Accept-Language", "vi-VN,vi;q=0.9,en;q=0.7");
            connection.setRequestProperty("Accept",
                    "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
            connection.setRequestProperty("Referer", "https://www.youtube.com/");

            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                throw new IOException("YouTube tra ve ma HTTP " + status);
            }
            input = connection.getInputStream();
            String html = readLimited(input, MAX_RESPONSE_BYTES);
            String json = extractInitialData(html);
            if (json == null) {
                throw new IOException("YouTube khong tra ve du lieu tim kiem. "
                        + "Co the trang dang yeu cau xac minh hoac WebView/mang khong tuong thich.");
            }

            try {
                JSONObject root = new JSONObject(json);
                ArrayList<SearchResult> results = new ArrayList<SearchResult>();
                findVideoRenderers(root, results, new HashSet<String>(), 0);
                if (results.isEmpty()) {
                    throw new IOException("Khong tim thay bai hat. Thu tu khoa khac.");
                }
                return results;
            } catch (JSONException error) {
                throw new IOException("Khong doc duoc ket qua tim kiem YouTube.", error);
            }
        } finally {
            if (input != null) {
                try { input.close(); } catch (IOException ignored) { }
            }
            if (connection != null) connection.disconnect();
        }
    }

    private static String readLimited(InputStream input, int maxBytes) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int total = 0;
        int count;
        while ((count = input.read(buffer)) != -1) {
            total += count;
            if (total > maxBytes) {
                throw new IOException("Trang ket qua YouTube qua lon.");
            }
            out.write(buffer, 0, count);
        }
        return new String(out.toByteArray(), Charset.forName("UTF-8"));
    }

    private static String extractInitialData(String html) {
        String[] markers = new String[] {
                "var ytInitialData =",
                "ytInitialData =",
                "window[\"ytInitialData\"] ="
        };
        for (String marker : markers) {
            int markerAt = html.indexOf(marker);
            if (markerAt < 0) continue;
            int start = html.indexOf('{', markerAt + marker.length());
            if (start < 0) continue;
            int end = findJsonObjectEnd(html, start);
            if (end > start) return html.substring(start, end + 1);
        }
        return null;
    }

    private static int findJsonObjectEnd(String text, int start) {
        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
            } else if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) return i;
            }
        }
        return -1;
    }

    private static void findVideoRenderers(Object node, List<SearchResult> output,
                                           Set<String> seen, int depth) {
        if (node == null || depth > 80 || output.size() >= MAX_RESULTS) return;
        if (node instanceof JSONObject) {
            JSONObject object = (JSONObject) node;
            JSONObject renderer = object.optJSONObject("videoRenderer");
            if (renderer != null) {
                SearchResult result = parseVideo(renderer);
                if (result != null && seen.add(result.videoId)) output.add(result);
                return;
            }
            JSONArray names = object.names();
            if (names == null) return;
            for (int i = 0; i < names.length() && output.size() < MAX_RESULTS; i++) {
                String name = names.optString(i, "");
                findVideoRenderers(object.opt(name), output, seen, depth + 1);
            }
        } else if (node instanceof JSONArray) {
            JSONArray array = (JSONArray) node;
            for (int i = 0; i < array.length() && output.size() < MAX_RESULTS; i++) {
                findVideoRenderers(array.opt(i), output, seen, depth + 1);
            }
        }
    }

    private static SearchResult parseVideo(JSONObject video) {
        String id = video.optString("videoId", "");
        if (!id.matches("[A-Za-z0-9_-]{11}")) return null;
        String title = text(video.optJSONObject("title"));
        if (title.length() == 0) title = "YouTube video " + id;
        String channel = text(video.optJSONObject("ownerText"));
        if (channel.length() == 0) channel = text(video.optJSONObject("longBylineText"));
        String duration = text(video.optJSONObject("lengthText"));
        String views = text(video.optJSONObject("viewCountText"));
        String thumbnail = "";
        JSONObject thumb = video.optJSONObject("thumbnail");
        JSONArray thumbnails = thumb == null ? null : thumb.optJSONArray("thumbnails");
        if (thumbnails != null && thumbnails.length() > 0) {
            JSONObject last = thumbnails.optJSONObject(thumbnails.length() - 1);
            if (last != null) thumbnail = last.optString("url", "");
        }
        if (thumbnail.startsWith("//")) thumbnail = "https:" + thumbnail;
        if (thumbnail.length() == 0) {
            thumbnail = "https://i.ytimg.com/vi/" + id + "/hqdefault.jpg";
        }
        return new SearchResult(id, title, channel, duration, views, thumbnail);
    }

    private static String text(JSONObject value) {
        if (value == null) return "";
        String simple = value.optString("simpleText", "");
        if (simple.length() > 0) return clean(simple);
        JSONArray runs = value.optJSONArray("runs");
        if (runs == null) return "";
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < runs.length(); i++) {
            JSONObject run = runs.optJSONObject(i);
            if (run != null) out.append(run.optString("text", ""));
        }
        return clean(out.toString());
    }

    private static String clean(String value) {
        return value == null ? "" : value.replace('\n', ' ').replace('\r', ' ').trim();
    }

    public static final class SearchResult {
        public final String videoId;
        public final String title;
        public final String channel;
        public final String duration;
        public final String views;
        public final String thumbnailUrl;

        SearchResult(String videoId, String title, String channel,
                     String duration, String views, String thumbnailUrl) {
            this.videoId = videoId;
            this.title = title;
            this.channel = channel;
            this.duration = duration;
            this.views = views;
            this.thumbnailUrl = thumbnailUrl;
        }
    }
}
