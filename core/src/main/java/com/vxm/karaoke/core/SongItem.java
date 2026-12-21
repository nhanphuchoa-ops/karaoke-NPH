package com.vxm.karaoke.core;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Karaoke song entry reconstructed from LW0/t in the supplied APK.
 *
 * Every queue entry gets its own UUID, independent of the YouTube video ID.
 * This allows the same YouTube video to appear more than once in the queue.
 */
public final class SongItem {
    private static final Pattern VIDEO_ID = Pattern.compile("[A-Za-z0-9_-]{11}");
    private static final String INVALID_VIDEO_ID = "Link YouTube không hợp lệ";

    private final String queueId;
    private final String videoId;
    private final String title;
    private final String channel;
    private final String duration;

    public SongItem(String videoId, String title, String channel, String duration) {
        this.queueId = UUID.randomUUID().toString();

        if (videoId == null || !VIDEO_ID.matcher(videoId).matches()) {
            throw new IllegalArgumentException(INVALID_VIDEO_ID);
        }
        this.videoId = videoId;

        String cleanTitle = trim(title);
        this.title = cleanTitle.length() == 0 ? "YouTube · " + videoId : cleanTitle;
        this.channel = truncate(trim(channel), 100);
        this.duration = truncate(trim(duration), 12);
    }

    public String getQueueId() {
        return queueId;
    }

    public String getVideoId() {
        return videoId;
    }

    public String getTitle() {
        return title;
    }

    public String getChannel() {
        return channel;
    }

    public String getDuration() {
        return duration;
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
