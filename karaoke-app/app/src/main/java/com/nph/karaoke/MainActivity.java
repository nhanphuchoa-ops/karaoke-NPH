package com.nph.karaoke;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.AsyncTask;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.vxm.karaoke.core.SongItem;
import com.vxm.karaoke.core.SongQueue;
import com.vxm.karaoke.core.YouTubeVideoIdParser;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

public final class MainActivity extends Activity {
    private static final int BG = Color.rgb(14, 18, 26);
    private static final int PANEL = Color.rgb(26, 36, 50);
    private static final int TEXT = Color.rgb(238, 243, 250);
    private static final int MUTED = Color.rgb(169, 187, 208);
    private static final int ACCENT = Color.rgb(35, 112, 166);
    private static final String PREFS = "karaoke_nph_state";
    private static final String QUEUE_KEY = "queue_v1";

    private final SongQueue<SongItem> queue = new SongQueue<SongItem>(
            new SongQueue.IdProvider<SongItem>() {
                @Override public String getId(SongItem item) {
                    return item.getQueueId();
                }
            });

    private EditText searchInput;
    private Button searchButton;
    private TextView statusView;
    private TextView currentView;
    private TextView keyView;
    private TextView queueCountView;
    private LinearLayout queueRows;
    private LinearLayout resultCards;
    private HorizontalScrollView resultScroll;
    private WebView playerView;
    private SearchTask searchTask;
    private boolean paused = false;
    private boolean playerReady = false;
    private int remoteKeyCount = 0;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        buildScreen();
        restoreQueue();
        renderQueue();
        SongItem current = queue.getCurrent();
        if (current == null) {
            showPlayerPlaceholder();
            showStatus("San sang. Tim ten bai hat hoac dan link YouTube.");
        } else {
            currentView.setText("DA LUU: " + current.getTitle() + " | Bam PHAT de tiep tuc");
            showStatus("Da khoi phuc hang cho tu lan truoc.");
        }
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(10), dp(5), dp(10), dp(4));
        root.setBackgroundColor(BG);
        setContentView(root);

        TextView title = new TextView(this);
        title.setText("KARAOKE NPH  |  PHIEN BAN THU 0.2.0");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(31)));

        statusView = new TextView(this);
        statusView.setTextColor(Color.rgb(145, 226, 174));
        statusView.setTextSize(12);
        statusView.setGravity(Gravity.CENTER_VERTICAL);
        statusView.setSingleLine(true);
        statusView.setEllipsize(TextUtils.TruncateAt.END);
        statusView.setPadding(dp(8), 0, dp(8), 0);
        statusView.setBackgroundColor(PANEL);
        root.addView(statusView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(23)));

        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(43));
        searchParams.topMargin = dp(4);
        root.addView(searchRow, searchParams);

        searchInput = new EditText(this);
        searchInput.setSingleLine(true);
        searchInput.setTextColor(TEXT);
        searchInput.setHintTextColor(MUTED);
        searchInput.setTextSize(15);
        searchInput.setHint("Tim ten bai hat / dan link YouTube");
        searchInput.setPadding(dp(10), 0, dp(10), 0);
        searchInput.setBackgroundColor(Color.rgb(35, 48, 65));
        searchInput.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        inputParams.rightMargin = dp(6);
        searchRow.addView(searchInput, inputParams);

        searchButton = makeButton("TIM KIEM");
        searchRow.addView(searchButton, new LinearLayout.LayoutParams(dp(140),
                ViewGroup.LayoutParams.MATCH_PARENT));
        searchButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                searchOrAddLink();
            }
        });
        searchInput.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView view, int actionId,
                                                    android.view.KeyEvent event) {
                searchOrAddLink();
                return true;
            }
        });

        resultScroll = new HorizontalScrollView(this);
        resultScroll.setHorizontalScrollBarEnabled(false);
        resultCards = new LinearLayout(this);
        resultCards.setOrientation(LinearLayout.HORIZONTAL);
        resultCards.setPadding(dp(2), dp(2), dp(2), dp(4));
        resultScroll.addView(resultCards);
        LinearLayout.LayoutParams resultParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(154));
        resultParams.topMargin = dp(2);
        root.addView(resultScroll, resultParams);
        resultScroll.setVisibility(View.GONE);

        currentView = new TextView(this);
        currentView.setTextColor(Color.WHITE);
        currentView.setTextSize(13);
        currentView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        currentView.setGravity(Gravity.CENTER_VERTICAL);
        currentView.setSingleLine(true);
        currentView.setEllipsize(TextUtils.TruncateAt.END);
        root.addView(currentView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(25)));

        playerView = new WebView(this);
        playerView.setBackgroundColor(Color.BLACK);
        WebSettings settings = playerView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(false);
        playerView.addJavascriptInterface(new PlayerBridge(), "KaraokeNPH");
        playerView.setWebChromeClient(new WebChromeClient());
        playerView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                playerReady = false;
            }

            @SuppressWarnings("deprecation")
            @Override
            public void onReceivedError(WebView view, int errorCode,
                                        String description, String failingUrl) {
                showStatus("Loi WebView: " + description);
            }
        });
        root.addView(playerView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(190)));

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams controlsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(40));
        controlsParams.topMargin = dp(3);
        root.addView(controls, controlsParams);

        Button playButton = makeButton("PHAT / TAI LAI");
        controls.addView(playButton, weightParams(1, dp(38), dp(3)));
        playButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                SongItem current = queue.getCurrent();
                if (current == null) {
                    showStatus("Hay tim hoac them mot bai hat truoc.");
                    return;
                }
                loadVideo(current);
            }
        });

        Button pauseButton = makeButton("TAM DUNG");
        controls.addView(pauseButton, weightParams(1, dp(38), dp(3)));
        pauseButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                togglePlayback();
                pauseButton.setText(paused ? "TIEP TUC" : "TAM DUNG");
            }
        });

        Button nextButton = makeButton("BAI TIEP");
        controls.addView(nextButton, weightParams(1, dp(38), dp(3)));
        nextButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                advanceToNext();
            }
        });

        LinearLayout queueHeader = new LinearLayout(this);
        queueHeader.setOrientation(LinearLayout.HORIZONTAL);
        queueHeader.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(queueHeader, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(23)));

        TextView queueTitle = new TextView(this);
        queueTitle.setText("HANG CHO");
        queueTitle.setTextColor(MUTED);
        queueTitle.setTextSize(13);
        queueTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        queueHeader.addView(queueTitle, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        queueCountView = new TextView(this);
        queueCountView.setTextColor(MUTED);
        queueCountView.setTextSize(12);
        queueHeader.addView(queueCountView);

        ScrollView queueScroll = new ScrollView(this);
        queueScroll.setFillViewport(false);
        queueScroll.setBackgroundColor(PANEL);
        queueRows = new LinearLayout(this);
        queueRows.setOrientation(LinearLayout.VERTICAL);
        queueRows.setPadding(dp(5), dp(2), dp(5), dp(2));
        queueScroll.addView(queueRows);
        root.addView(queueScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        keyView = new TextView(this);
        keyView.setTextColor(Color.rgb(255, 210, 116));
        keyView.setTextSize(11);
        keyView.setGravity(Gravity.CENTER_VERTICAL);
        keyView.setText("Remote: chua nhan phim dieu huong.");
        root.addView(keyView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(18)));
    }

    private void searchOrAddLink() {
        String raw = searchInput.getText() == null ? "" : searchInput.getText().toString().trim();
        if (raw.length() == 0) {
            showStatus("Nhap ten bai hat hoac dan link YouTube.");
            return;
        }
        try {
            String videoId = YouTubeVideoIdParser.parse(raw);
            SearchResult simple = new SearchResult(videoId,
                    "YouTube video " + videoId, "", "", "",
                    "https://i.ytimg.com/vi/" + videoId + "/hqdefault.jpg");
            addSearchResult(simple, false);
            searchInput.setText("");
        } catch (IllegalArgumentException notALink) {
            startSearch(raw);
        }
    }

    private void startSearch(String query) {
        if (searchTask != null) searchTask.cancel(true);
        resultCards.removeAllViews();
        resultScroll.setVisibility(View.VISIBLE);
        TextView loading = new TextView(this);
        loading.setText("Dang tim kiem YouTube...");
        loading.setTextColor(MUTED);
        loading.setGravity(Gravity.CENTER_VERTICAL);
        loading.setPadding(dp(12), 0, dp(12), 0);
        resultCards.addView(loading, new LinearLayout.LayoutParams(dp(260),
                ViewGroup.LayoutParams.MATCH_PARENT));
        searchButton.setEnabled(false);
        searchButton.setText("DANG TIM");
        showStatus("Dang tim: " + query);
        searchTask = new SearchTask();
        searchTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, query);
    }

    private final class SearchTask extends AsyncTask<String, Void, SearchOutcome> {
        @Override
        protected SearchOutcome doInBackground(String... params) {
            SearchOutcome outcome = new SearchOutcome();
            try {
                outcome.results = YouTubeSearchClient.search(params[0]);
            } catch (Exception error) {
                outcome.error = error.getMessage() == null
                        ? error.getClass().getSimpleName() : error.getMessage();
            }
            return outcome;
        }

        @Override
        protected void onPostExecute(SearchOutcome outcome) {
            searchButton.setEnabled(true);
            searchButton.setText("TIM KIEM");
            searchTask = null;
            resultCards.removeAllViews();
            if (outcome.error != null) {
                resultScroll.setVisibility(View.GONE);
                showStatus(outcome.error);
                Toast.makeText(MainActivity.this, outcome.error, Toast.LENGTH_LONG).show();
                return;
            }
            if (outcome.results == null || outcome.results.isEmpty()) {
                resultScroll.setVisibility(View.GONE);
                showStatus("Khong tim thay ket qua.");
                return;
            }
            resultScroll.setVisibility(View.VISIBLE);
            showStatus("Tim thay " + outcome.results.size() + " video. Chon THEM hoac PHAT.");
            for (YouTubeSearchClient.SearchResult result : outcome.results) {
                addResultCard(result);
            }
        }

        @Override
        protected void onCancelled() {
            searchButton.setEnabled(true);
            searchButton.setText("TIM KIEM");
            searchTask = null;
        }
    }

    private void addResultCard(final YouTubeSearchClient.SearchResult result) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(5), dp(4), dp(5), dp(4));
        card.setBackgroundColor(Color.rgb(36, 49, 65));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(dp(224),
                ViewGroup.LayoutParams.MATCH_PARENT);
        cardParams.rightMargin = dp(6);
        resultCards.addView(card, cardParams);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        card.addView(top, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(82)));

        ImageView thumbnail = new ImageView(this);
        thumbnail.setBackgroundColor(Color.BLACK);
        thumbnail.setScaleType(ImageView.ScaleType.CENTER_CROP);
        top.addView(thumbnail, new LinearLayout.LayoutParams(dp(106), dp(76)));
        thumbnail.setTag(result.thumbnailUrl);
        new ThumbnailTask(thumbnail).executeOnExecutor(
                AsyncTask.THREAD_POOL_EXECUTOR, result.thumbnailUrl);

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setPadding(dp(5), 0, 0, 0);
        top.addView(details, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        TextView title = new TextView(this);
        title.setText(result.title);
        title.setTextColor(TEXT);
        title.setTextSize(11);
        title.setMaxLines(3);
        title.setEllipsize(TextUtils.TruncateAt.END);
        details.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView meta = new TextView(this);
        String line = result.channel;
        if (result.duration.length() > 0) line += "  " + result.duration;
        meta.setText(line);
        meta.setTextColor(MUTED);
        meta.setTextSize(9);
        meta.setSingleLine(true);
        meta.setEllipsize(TextUtils.TruncateAt.END);
        details.addView(meta);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(34));
        actionParams.topMargin = dp(3);
        card.addView(actions, actionParams);

        Button add = makeButton("THEM");
        actions.addView(add, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                addSearchResult(result, false);
            }
        });

        Button play = makeButton("PHAT");
        LinearLayout.LayoutParams playParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        playParams.leftMargin = dp(4);
        actions.addView(play, playParams);
        play.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                addSearchResult(result, true);
            }
        });
    }

    private void addSearchResult(YouTubeSearchResult result, boolean playNow) {
        SongItem item;
        try {
            item = new SongItem(result.videoId, result.title, result.channel, result.duration);
        } catch (IllegalArgumentException error) {
            showStatus("Video ID khong hop le.");
            return;
        }
        boolean noCurrent = queue.getCurrent() == null;
        queue.add(item);
        if (playNow && !noCurrent) queue.playNow(item.getQueueId());
        persistQueue();
        renderQueue();
        SongItem current = queue.getCurrent();
        if (current != null && (noCurrent || playNow)) {
            paused = false;
            loadVideo(current);
            searchInput.setText("");
            resultScroll.setVisibility(View.GONE);
        } else {
            showStatus("Da them vao hang cho: " + result.title);
        }
    }

    private void addSearchResult(YouTubeSearchClient.SearchResult result, boolean playNow) {
        addSearchResult(new YouTubeSearchResult(result.videoId, result.title,
                result.channel, result.duration), playNow);
    }

    private void togglePlayback() {
        if (queue.getCurrent() == null) {
            showStatus("Chua co bai hat.");
            return;
        }
        paused = !paused;
        String js = paused
                ? "if(window.player){window.player.pauseVideo();}"
                : "if(window.player){window.player.playVideo();}";
        if (android.os.Build.VERSION.SDK_INT >= 19) {
            playerView.evaluateJavascript(js, null);
        } else {
            playerView.loadUrl("javascript:" + js);
        }
        showStatus(paused ? "Da gui lenh tam dung." : "Da gui lenh tiep tuc.");
    }

    private void advanceToNext() {
        SongItem next = queue.advance();
        paused = false;
        persistQueue();
        renderQueue();
        if (next == null) {
            showPlayerPlaceholder();
            showStatus("Hang cho da het.");
        } else {
            loadVideo(next);
        }
    }

    private void loadVideo(SongItem item) {
        currentView.setText("DANG PHAT: " + item.getTitle());
        paused = false;
        playerReady = false;
        playerView.loadDataWithBaseURL("https://www.youtube.com/",
                playerHtml(item.getVideoId()), "text/html", "UTF-8", null);
        persistQueue();
        showStatus("Dang tai video " + item.getVideoId() + "...");
    }

    private String playerHtml(String id) {
        return "<!doctype html><html><head><meta name=\"viewport\" "
                + "content=\"width=device-width,initial-scale=1,maximum-scale=1\">"
                + "<style>html,body,#player{margin:0;width:100%;height:100%;"
                + "background:#000;overflow:hidden}</style></head><body>"
                + "<div id=\"player\"></div><script>var player;"
                + "function onYouTubeIframeAPIReady(){"
                + "player=new YT.Player('player',{height:'100%',width:'100%',"
                + "videoId:'" + id + "',playerVars:{autoplay:1,controls:1,rel:0,"
                + "playsinline:1},events:{"
                + "onReady:function(e){window.player=e.target;KaraokeNPH.onPlayerReady();},"
                + "onStateChange:function(e){if(e.data===0){KaraokeNPH.onVideoEnded();}},"
                + "onError:function(e){KaraokeNPH.onPlayerError(e.data);}"
                + "}});}"
                + "</script><script src=\"https://www.youtube.com/iframe_api\"></script>"
                + "</body></html>";
    }

    private void showPlayerPlaceholder() {
        playerReady = false;
        playerView.loadDataWithBaseURL(null,
                "<html><body style='margin:0;background:#000;color:#ddd;"
                        + "font:18px sans-serif;display:flex;align-items:center;"
                        + "justify-content:center;height:100%'>"
                        + "Tim ten bai hat hoac dan link YouTube de bat dau</body></html>",
                "text/html", "UTF-8", null);
        currentView.setText("CHUA CO BAI DANG PHAT");
    }

    private final class PlayerBridge {
        @JavascriptInterface
        public void onPlayerReady() {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    playerReady = true;
                    showStatus("Trinh phat da san sang.");
                }
            });
        }

        @JavascriptInterface
        public void onVideoEnded() {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    showStatus("Bai hat ket thuc. Dang chuyen bai tiep theo...");
                    advanceToNext();
                }
            });
        }

        @JavascriptInterface
        public void onPlayerError(final int code) {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    showStatus("YouTube Player bao loi " + code
                            + ". Thu link/video khac hoac kiem tra WebView.");
                }
            });
        }
    }

    private void renderQueue() {
        if (queueRows == null) return;
        queueRows.removeAllViews();
        SongItem current = queue.getCurrent();
        List<SongItem> items = queue.getPendingSnapshot();
        queueCountView.setText(String.valueOf(items.size()) + " bai cho");
        if (current != null) {
            TextView now = new TextView(this);
            now.setText("DANG PHAT: " + current.getTitle());
            now.setTextColor(Color.rgb(136, 225, 165));
            now.setTextSize(12);
            now.setPadding(dp(5), dp(3), dp(5), dp(3));
            queueRows.addView(now);
        }
        if (items.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(current == null ? "Hang cho dang trong."
                    : "Chua co bai tiep theo. Tim kiem de them bai.");
            empty.setTextColor(MUTED);
            empty.setTextSize(12);
            empty.setPadding(dp(5), dp(4), dp(5), dp(4));
            queueRows.addView(empty);
            return;
        }
        for (final SongItem item : items) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(3), dp(1), dp(3), dp(1));

            TextView name = new TextView(this);
            name.setText(item.getTitle());
            name.setTextColor(TEXT);
            name.setTextSize(12);
            name.setSingleLine(true);
            name.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(name, new LinearLayout.LayoutParams(0, dp(34), 1f));

            Button play = makeButton("PHAT");
            row.addView(play, new LinearLayout.LayoutParams(dp(67), dp(32)));
            play.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    queue.playNow(item.getQueueId());
                    paused = false;
                    persistQueue();
                    renderQueue();
                    SongItem selected = queue.getCurrent();
                    if (selected != null) loadVideo(selected);
                }
            });

            Button priority = makeButton("UU TIEN");
            row.addView(priority, new LinearLayout.LayoutParams(dp(76), dp(32)));
            priority.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    queue.prioritize(item.getQueueId());
                    persistQueue();
                    renderQueue();
                    showStatus("Da dua bai len dau hang cho.");
                }
            });

            Button remove = makeButton("XOA");
            row.addView(remove, new LinearLayout.LayoutParams(dp(58), dp(32)));
            remove.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    queue.remove(item.getQueueId());
                    persistQueue();
                    renderQueue();
                    showStatus("Da xoa bai khoi hang cho.");
                }
            });
            queueRows.addView(row);
        }
    }

    private void persistQueue() {
        try {
            JSONObject root = new JSONObject();
            SongItem current = queue.getCurrent();
            if (current != null) root.put("current", songToJson(current));
            JSONArray waiting = new JSONArray();
            for (SongItem item : queue.getPendingSnapshot()) waiting.put(songToJson(item));
            root.put("waiting", waiting);
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString(QUEUE_KEY, root.toString()).apply();
        } catch (Exception ignored) {
            showStatus("Khong the luu hang cho.");
        }
    }

    private JSONObject songToJson(SongItem item) throws Exception {
        JSONObject object = new JSONObject();
        object.put("id", item.getVideoId());
        object.put("title", item.getTitle());
        object.put("channel", item.getChannel());
        object.put("duration", item.getDuration());
        return object;
    }

    private void restoreQueue() {
        String saved = getSharedPreferences(PREFS, MODE_PRIVATE)
                .getString(QUEUE_KEY, null);
        if (saved == null) return;
        try {
            JSONObject root = new JSONObject(saved);
            JSONObject current = root.optJSONObject("current");
            if (current != null) queue.add(songFromJson(current));
            JSONArray waiting = root.optJSONArray("waiting");
            if (waiting != null) {
                for (int i = 0; i < waiting.length(); i++) {
                    JSONObject item = waiting.optJSONObject(i);
                    if (item != null) queue.add(songFromJson(item));
                }
            }
        } catch (Exception error) {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().remove(QUEUE_KEY).apply();
        }
    }

    private SongItem songFromJson(JSONObject object) {
        return new SongItem(object.optString("id"),
                object.optString("title"), object.optString("channel"),
                object.optString("duration"));
    }

    private final class ThumbnailTask extends AsyncTask<String, Void, Bitmap> {
        private final ImageView target;
        private final String targetUrl;

        ThumbnailTask(ImageView target) {
            this.target = target;
            this.targetUrl = (String) target.getTag();
        }

        @Override
        protected Bitmap doInBackground(String... params) {
            HttpURLConnection connection = null;
            InputStream input = null;
            try {
                connection = (HttpURLConnection) new URL(params[0]).openConnection();
                connection.setConnectTimeout(7000);
                connection.setReadTimeout(7000);
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 Android");
                input = connection.getInputStream();
                return BitmapFactory.decodeStream(input);
            } catch (Exception ignored) {
                return null;
            } finally {
                if (input != null) try { input.close(); } catch (Exception ignored) { }
                if (connection != null) connection.disconnect();
            }
        }

        @Override
        protected void onPostExecute(Bitmap bitmap) {
            if (bitmap != null && targetUrl.equals(target.getTag())) {
                target.setImageBitmap(bitmap);
            }
        }
    }

    private Button makeButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(11);
        button.setTextColor(Color.WHITE);
        button.setAllCaps(false);
        button.setFocusable(true);
        button.setBackgroundColor(ACCENT);
        button.setPadding(dp(3), 0, dp(3), 0);
        return button;
    }

    private LinearLayout.LayoutParams weightParams(float weight, int height, int margin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, height, weight);
        p.leftMargin = margin;
        p.rightMargin = margin;
        return p;
    }

    private void showStatus(String message) {
        if (statusView != null) statusView.setText(message);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            String key = keyName(event.getKeyCode());
            if (key != null && keyView != null) {
                remoteKeyCount++;
                keyView.setText("Remote: " + key + " | So phim nhan: " + remoteKeyCount);
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private String keyName(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP: return "LEN";
            case KeyEvent.KEYCODE_DPAD_DOWN: return "XUONG";
            case KeyEvent.KEYCODE_DPAD_LEFT: return "TRAI";
            case KeyEvent.KEYCODE_DPAD_RIGHT: return "PHAI";
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER: return "OK";
            default: return null;
        }
    }

    @Override
    protected void onDestroy() {
        if (searchTask != null) searchTask.cancel(true);
        persistQueue();
        if (playerView != null) {
            playerView.stopLoading();
            playerView.removeJavascriptInterface("KaraokeNPH");
            playerView.destroy();
            playerView = null;
        }
        super.onDestroy();
    }

    private static final class SearchOutcome {
        List<YouTubeSearchClient.SearchResult> results;
        String error;
    }

    private static final class SearchResult {
        final String videoId;
        final String title;
        final String channel;
        final String duration;
        final String views;
        final String thumbnailUrl;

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

    private static final class YouTubeSearchResult {
        final String videoId;
        final String title;
        final String channel;
        final String duration;

        YouTubeSearchResult(String videoId, String title, String channel, String duration) {
            this.videoId = videoId;
            this.title = title;
            this.channel = channel;
            this.duration = duration;
        }
    }
}
