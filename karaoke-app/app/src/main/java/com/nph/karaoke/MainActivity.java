package com.nph.karaoke;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.vxm.karaoke.core.SongItem;
import com.vxm.karaoke.core.SongQueue;
import com.vxm.karaoke.core.YouTubeVideoIdParser;

import java.util.List;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int BG = Color.rgb(16, 22, 31);
    private static final int PANEL = Color.rgb(27, 39, 54);
    private static final int TEXT = Color.rgb(235, 241, 248);
    private static final int MUTED = Color.rgb(174, 194, 216);
    private static final int ACCENT = Color.rgb(57, 130, 180);

    private final SongQueue<SongItem> queue = new SongQueue<SongItem>(
            new SongQueue.IdProvider<SongItem>() {
                @Override public String getId(SongItem item) {
                    return item.getQueueId();
                }
            });

    private EditText linkInput;
    private TextView statusView;
    private TextView currentView;
    private TextView keyView;
    private LinearLayout queueRows;
    private WebView playerView;
    private boolean paused = false;
    private int remoteKeyCount = 0;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        buildScreen();
        renderQueue();
        showStatus("San sang. Dan link YouTube hoac ID video de them bai.");
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(10), dp(7), dp(10), dp(5));
        root.setBackgroundColor(BG);
        setContentView(root);

        TextView title = new TextView(this);
        title.setText("KARAOKE NPH  |  BAN THU NGHIEM 0.1.0");
        title.setTextColor(Color.WHITE);
        title.setTextSize(21);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(35)));

        statusView = new TextView(this);
        statusView.setTextColor(Color.rgb(143, 225, 171));
        statusView.setTextSize(13);
        statusView.setGravity(Gravity.CENTER_VERTICAL);
        statusView.setPadding(dp(8), 0, dp(8), 0);
        statusView.setBackgroundColor(PANEL);
        root.addView(statusView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(25)));

        LinearLayout addRow = new LinearLayout(this);
        addRow.setOrientation(LinearLayout.HORIZONTAL);
        addRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        addParams.topMargin = dp(4);
        root.addView(addRow, addParams);

        linkInput = new EditText(this);
        linkInput.setSingleLine(true);
        linkInput.setTextColor(TEXT);
        linkInput.setHintTextColor(MUTED);
        linkInput.setTextSize(15);
        linkInput.setHint("Dan link YouTube hoac ID 11 ky tu");
        linkInput.setSelectAllOnFocus(false);
        linkInput.setPadding(dp(10), 0, dp(10), 0);
        linkInput.setBackgroundColor(Color.rgb(35, 48, 65));
        linkInput.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        inputParams.rightMargin = dp(6);
        addRow.addView(linkInput, inputParams);

        Button addButton = makeButton("THEM BAI");
        addRow.addView(addButton, new LinearLayout.LayoutParams(dp(150),
                ViewGroup.LayoutParams.MATCH_PARENT));
        addButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                addSongFromInput();
            }
        });

        currentView = new TextView(this);
        currentView.setTextColor(Color.WHITE);
        currentView.setTextSize(14);
        currentView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        currentView.setGravity(Gravity.CENTER_VERTICAL);
        currentView.setSingleLine(true);
        currentView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        root.addView(currentView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(29)));

        playerView = new WebView(this);
        playerView.setBackgroundColor(Color.BLACK);
        WebSettings settings = playerView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(false);
        playerView.setWebChromeClient(new WebChromeClient());
        playerView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (queue.getCurrent() != null) {
                    showStatus("Da mo trinh phat nhung. Bam PLAY neu video chua tu chay.");
                }
            }

            @SuppressWarnings("deprecation")
            @Override
            public void onReceivedError(WebView view, int errorCode,
                                        String description, String failingUrl) {
                showStatus("Loi WebView: " + description);
            }
        });
        LinearLayout.LayoutParams playerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(215));
        root.addView(playerView, playerParams);
        showPlayerPlaceholder();

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams controlsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
        controlsParams.topMargin = dp(3);
        root.addView(controls, controlsParams);

        Button playButton = makeButton("PHAT / TAI LAI");
        controls.addView(playButton, weightParams(1, dp(40), dp(3)));
        playButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                SongItem current = queue.getCurrent();
                if (current == null) {
                    showStatus("Hay them mot link YouTube truoc.");
                    return;
                }
                loadVideo(current);
            }
        });

        Button pauseButton = makeButton("TAM DUNG");
        controls.addView(pauseButton, weightParams(1, dp(40), dp(3)));
        pauseButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                togglePlayback();
            }
        });

        Button nextButton = makeButton("BAI TIEP");
        controls.addView(nextButton, weightParams(1, dp(40), dp(3)));
        nextButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                SongItem next = queue.advance();
                paused = false;
                renderQueue();
                if (next == null) {
                    showPlayerPlaceholder();
                    showStatus("Hang cho da het.");
                } else {
                    loadVideo(next);
                }
            }
        });

        TextView queueTitle = new TextView(this);
        queueTitle.setText("HANG CHO  |  Chon PHAT, UU TIEN hoac XOA");
        queueTitle.setTextColor(MUTED);
        queueTitle.setTextSize(13);
        queueTitle.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(queueTitle, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(25)));

        ScrollView queueScroll = new ScrollView(this);
        queueScroll.setFillViewport(false);
        queueScroll.setBackgroundColor(PANEL);
        queueRows = new LinearLayout(this);
        queueRows.setOrientation(LinearLayout.VERTICAL);
        queueRows.setPadding(dp(5), dp(3), dp(5), dp(3));
        queueScroll.addView(queueRows);
        root.addView(queueScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        keyView = new TextView(this);
        keyView.setTextColor(Color.rgb(255, 210, 116));
        keyView.setTextSize(12);
        keyView.setGravity(Gravity.CENTER_VERTICAL);
        keyView.setText("Remote: chua nhan phim dieu huong.");
        root.addView(keyView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(22)));
        addButton.requestFocus();
    }

    private void addSongFromInput() {
        String raw = linkInput.getText() == null ? "" : linkInput.getText().toString();
        try {
            String videoId = YouTubeVideoIdParser.parse(raw);
            SongItem item = new SongItem(videoId,
                    "YouTube video " + videoId, "", "");
            boolean wasEmpty = queue.getCurrent() == null;
            queue.add(item);
            linkInput.setText("");
            renderQueue();
            if (wasEmpty) {
                paused = false;
                loadVideo(item);
            } else {
                showStatus("Da them vao hang cho: " + videoId);
            }
        } catch (IllegalArgumentException error) {
            Toast.makeText(this, error.getMessage(), Toast.LENGTH_LONG).show();
            showStatus("Link khong hop le. Hay dan link YouTube hoac ID 11 ky tu.");
        }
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
        playerView.evaluateJavascript(js, null);
        showStatus(paused ? "Da gui lenh tam dung." : "Da gui lenh tiep tuc.");
    }

    private void loadVideo(SongItem item) {
        currentView.setText("DANG PHAT / CHON: " + item.getTitle());
        paused = false;
        playerView.loadDataWithBaseURL("https://www.youtube.com/",
                playerHtml(item.getVideoId()), "text/html", "UTF-8", null);
        showStatus("Dang tai video " + item.getVideoId()
                + ". Neu khong phat, kiem tra WebView/YouTube tren firmware nay.");
    }

    private String playerHtml(String id) {
        return "<!doctype html><html><head><meta name=\"viewport\" "
                + "content=\"width=device-width,initial-scale=1,maximum-scale=1\">"
                + "<style>html,body,#player{margin:0;width:100%;height:100%;"
                + "background:#000;overflow:hidden}</style></head><body>"
                + "<div id=\"player\"></div><script>"
                + "var player;"
                + "function onYouTubeIframeAPIReady(){"
                + "player=new YT.Player('player',{height:'100%',width:'100%',"
                + "videoId:'" + id + "',playerVars:{autoplay:1,controls:1,rel:0,"
                + "playsinline:1},events:{onReady:function(e){window.player=e.target;}}});"
                + "}"
                + "</script><script src=\"https://www.youtube.com/iframe_api\"></script>"
                + "</body></html>";
    }

    private void showPlayerPlaceholder() {
        playerView.loadDataWithBaseURL(null,
                "<html><body style='margin:0;background:#000;color:#ddd;"
                        + "font:18px sans-serif;display:flex;align-items:center;"
                        + "justify-content:center;height:100%'>"
                        + "Dan link YouTube de bat dau thu nghiem</body></html>",
                "text/html", "UTF-8", null);
        currentView.setText("CHUA CO BAI DANG PHAT");
    }

    private void renderQueue() {
        if (queueRows == null) return;
        queueRows.removeAllViews();
        SongItem current = queue.getCurrent();
        if (current != null) {
            TextView now = new TextView(this);
            now.setText("DANG PHAT: " + current.getTitle());
            now.setTextColor(Color.rgb(136, 225, 165));
            now.setTextSize(13);
            now.setPadding(dp(5), dp(5), dp(5), dp(5));
            queueRows.addView(now);
        }
        List<SongItem> items = queue.getPendingSnapshot();
        if (items.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(current == null ? "Hang cho dang trong."
                    : "Chua co bai tiep theo. Dan link de them bai.");
            empty.setTextColor(MUTED);
            empty.setTextSize(13);
            empty.setPadding(dp(5), dp(5), dp(5), dp(5));
            queueRows.addView(empty);
            return;
        }
        for (final SongItem item : items) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(3), dp(2), dp(3), dp(2));

            TextView name = new TextView(this);
            name.setText(item.getTitle());
            name.setTextColor(TEXT);
            name.setTextSize(13);
            name.setSingleLine(true);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(name, new LinearLayout.LayoutParams(0,
                    dp(38), 1f));

            Button play = makeButton("PHAT");
            row.addView(play, new LinearLayout.LayoutParams(dp(78), dp(36)));
            play.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    queue.playNow(item.getQueueId());
                    paused = false;
                    renderQueue();
                    SongItem selected = queue.getCurrent();
                    if (selected != null) loadVideo(selected);
                }
            });

            Button priority = makeButton("UU TIEN");
            row.addView(priority, new LinearLayout.LayoutParams(dp(88), dp(36)));
            priority.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    queue.prioritize(item.getQueueId());
                    renderQueue();
                    showStatus("Da dua bai len dau hang cho.");
                }
            });

            Button remove = makeButton("XOA");
            row.addView(remove, new LinearLayout.LayoutParams(dp(68), dp(36)));
            remove.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) {
                    queue.remove(item.getQueueId());
                    renderQueue();
                    showStatus("Da xoa bai khoi hang cho.");
                }
            });
            queueRows.addView(row);
        }
    }

    private Button makeButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(12);
        button.setTextColor(Color.WHITE);
        button.setAllCaps(false);
        button.setFocusable(true);
        button.setBackgroundColor(ACCENT);
        button.setPadding(dp(4), 0, dp(4), 0);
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
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        String key = null;
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP: key = "LEN"; break;
            case KeyEvent.KEYCODE_DPAD_DOWN: key = "XUONG"; break;
            case KeyEvent.KEYCODE_DPAD_LEFT: key = "TRAI"; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: key = "PHAI"; break;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER: key = "OK"; break;
        }
        if (key != null && event.getAction() == KeyEvent.ACTION_DOWN
                && event.getRepeatCount() == 0) {
            remoteKeyCount++;
            keyView.setText("Remote: " + key + " | So phim nhan: " + remoteKeyCount);
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onDestroy() {
        if (playerView != null) {
            playerView.stopLoading();
            playerView.destroy();
            playerView = null;
        }
        super.onDestroy();
    }
}
