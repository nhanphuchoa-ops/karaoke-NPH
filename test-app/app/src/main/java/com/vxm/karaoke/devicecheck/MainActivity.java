package com.vxm.karaoke.devicecheck;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.hardware.display.DisplayManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Bundle;
import android.view.Display;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.util.DisplayMetrics;
import android.graphics.Color;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import android.media.MediaCodecInfo;
import android.media.MediaCodecList;

import java.util.Locale;

public final class MainActivity extends Activity {
    private TextView reportView;
    private TextView keyView;
    private TextView statusView;
    private int keyCount = 0;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildScreen();
        refreshReport();
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(18), dp(22), dp(18));
        root.setBackgroundColor(Color.rgb(16, 22, 31));
        setContentView(root);

        TextView title = new TextView(this);
        title.setText("KARAOKE NPH  |  KIEM TRA TV BOX");
        title.setTextColor(Color.WHITE);
        title.setTextSize(23);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setPadding(0, 0, 0, dp(8));
        root.addView(title, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));

        TextView sub = new TextView(this);
        sub.setText("Ban thu nghiem nen tang - Android 4.4 / ARMv7 / HDMI / MediaCodec");
        sub.setTextColor(Color.rgb(176, 193, 213));
        sub.setTextSize(14);
        root.addView(sub, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(32)));

        statusView = new TextView(this);
        statusView.setTextColor(Color.rgb(139, 230, 167));
        statusView.setTextSize(16);
        statusView.setPadding(dp(12), dp(8), dp(12), dp(8));
        statusView.setBackgroundColor(Color.rgb(31, 47, 55));
        statusView.setText("Dang doc thong tin thiet bi...");
        root.addView(statusView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(42)));

        Button refresh = new Button(this);
        refresh.setText("KIEM TRA LAI");
        refresh.setTextSize(15);
        refresh.setFocusable(true);
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                refreshReport();
            }
        });
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                dp(220), dp(52));
        buttonParams.topMargin = dp(8);
        buttonParams.bottomMargin = dp(8);
        root.addView(refresh, buttonParams);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        reportView = new TextView(this);
        reportView.setTextColor(Color.rgb(228, 235, 244));
        reportView.setTextSize(14);
        reportView.setTypeface(android.graphics.Typeface.MONOSPACE);
        reportView.setPadding(dp(12), dp(12), dp(12), dp(12));
        reportView.setTextIsSelectable(true);
        reportView.setFocusable(true);
        reportView.setBackgroundColor(Color.rgb(25, 34, 46));
        scroll.addView(reportView);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        keyView = new TextView(this);
        keyView.setTextColor(Color.rgb(255, 211, 116));
        keyView.setTextSize(13);
        keyView.setPadding(0, dp(8), 0, 0);
        keyView.setText("Thu dieu khien D-pad: chua co phim nao duoc nhan.");
        root.addView(keyView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(32)));

        refresh.setNextFocusDownId(View.NO_ID);
        refresh.requestFocus();
    }

    private void refreshReport() {
        StringBuilder out = new StringBuilder();
        out.append("THONG TIN HE THONG\n");
        out.append("----------------------------------------\n");
        out.append(line("Nha san xuat", Build.MANUFACTURER));
        out.append(line("Model", Build.MODEL));
        out.append(line("Device", Build.DEVICE));
        out.append(line("Board", Build.BOARD));
        out.append(line("Hardware", Build.HARDWARE));
        out.append(line("Android", Build.VERSION.RELEASE));
        out.append(line("API level", String.valueOf(Build.VERSION.SDK_INT)));
        out.append(line("CPU ABI", Build.CPU_ABI));
        out.append(line("CPU ABI 2", Build.CPU_ABI2));
        out.append(line("32-bit ABI mong doi", "armeabi-v7a"));
        if (Build.VERSION.SDK_INT >= 21) {
            String[] abis = Build.SUPPORTED_ABIS;
            StringBuilder abiList = new StringBuilder();
            for (int i = 0; i < abis.length; i++) {
                if (i > 0) abiList.append(", ");
                abiList.append(abis[i]);
            }
            out.append(line("Supported ABIs", abiList.toString()));
        }

        out.append("\nBO NHO\n----------------------------------------\n");
        ActivityManager activityManager =
                (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        activityManager.getMemoryInfo(memory);
        out.append(line("RAM con trong", formatMb(memory.availMem)));
        if (Build.VERSION.SDK_INT >= 16) {
            out.append(line("Tong RAM", formatMb(memory.totalMem)));
        }
        out.append(line("Low memory", String.valueOf(memory.lowMemory)));

        out.append("\nMAN HINH / HDMI\n----------------------------------------\n");
        WindowManager wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        Display display = wm.getDefaultDisplay();
        DisplayMetrics metrics = new DisplayMetrics();
        display.getMetrics(metrics);
        out.append(line("Default display ID", String.valueOf(display.getDisplayId())));
        out.append(line("Default resolution",
                metrics.widthPixels + " x " + metrics.heightPixels));
        out.append(line("Density", String.format(Locale.US, "%.2f", metrics.density)));
        out.append(line("Refresh rate",
                String.format(Locale.US, "%.2f Hz", display.getRefreshRate())));
        if (Build.VERSION.SDK_INT >= 17) {
            DisplayManager dm = (DisplayManager) getSystemService(Context.DISPLAY_SERVICE);
            Display[] displays = dm.getDisplays();
            out.append(line("So display Android nhan", String.valueOf(displays.length)));
            for (int i = 0; i < displays.length; i++) {
                Display d = displays[i];
                out.append("  #").append(i)
                        .append(" ID=").append(d.getDisplayId())
                        .append(" - ").append(d.getName())
                        .append(d.getDisplayId() == display.getDisplayId()
                                ? " [DEFAULT]" : " [EXTERNAL/OTHER]")
                        .append("\n");
            }
        }

        out.append("\nBO GIAI MA VIDEO (MediaCodec)\n");
        out.append("----------------------------------------\n");
        appendCodecReport(out);

        out.append("\nKET NOI MANG\n----------------------------------------\n");
        ConnectivityManager cm =
                (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo network = cm == null ? null : cm.getActiveNetworkInfo();
        out.append(line("Network connected",
                String.valueOf(network != null && network.isConnected())));
        out.append(line("Network type",
                network == null ? "khong co" : network.getTypeName()));

        out.append("\nKIEM TRA UNG DUNG\n----------------------------------------\n");
        out.append(line("Application ID", getPackageName()));
        out.append(line("App version", "0.1.1-test"));
        out.append(line("Native JNI bundled", "Khong - ban nay chi kiem tra ART/MediaCodec"));
        out.append(line("D-pad test", "Nhan phim len/xuong/trai/phai/OK tren remote"));

        reportView.setText(out.toString());
        statusView.setText("DA DOC XONG - Hay chup anh gui lai neu co loi.");
    }

    private void appendCodecReport(StringBuilder out) {
        try {
            int count = MediaCodecList.getCodecCount();
            out.append(line("Tong codec Android liet ke", String.valueOf(count)));
            int shown = 0;
            for (int i = 0; i < count && shown < 30; i++) {
                MediaCodecInfo info = MediaCodecList.getCodecInfoAt(i);
                if (info.isEncoder()) continue;
                String[] types = info.getSupportedTypes();
                boolean hasVideo = false;
                for (int j = 0; j < types.length; j++) {
                    String type = types[j].toLowerCase(Locale.US);
                    if (!type.startsWith("video/")) continue;
                    hasVideo = true;
                    out.append("  ").append(info.getName()).append("\n");
                    out.append("    MIME: ").append(type).append("\n");
                    try {
                        MediaCodecInfo.CodecCapabilities caps =
                                info.getCapabilitiesForType(types[j]);
                        if (caps.profileLevels != null && caps.profileLevels.length > 0) {
                            out.append("    Profile/level:");
                            for (int k = 0; k < caps.profileLevels.length; k++) {
                                out.append(" ")
                                        .append(caps.profileLevels[k].profile)
                                        .append("/")
                                        .append(caps.profileLevels[k].level);
                            }
                            out.append("\n");
                        } else {
                            out.append("    Profile/level: khong duoc firmware bao cao\n");
                        }
                        if (caps.colorFormats != null && caps.colorFormats.length > 0) {
                            out.append("    Color formats:");
                            int limit = Math.min(caps.colorFormats.length, 8);
                            for (int k = 0; k < limit; k++) {
                                out.append(" 0x")
                                        .append(Integer.toHexString(caps.colorFormats[k]));
                            }
                            if (caps.colorFormats.length > limit) out.append(" ...");
                            out.append("\n");
                        }
                    } catch (Throwable capabilityError) {
                        out.append("    Capability query: ")
                                .append(capabilityError.getClass().getSimpleName())
                                .append("\n");
                    }
                }
                if (hasVideo) shown++;
            }
            if (shown == 0) out.append("  Khong tim thay video decoder trong danh sach.\n");
        } catch (Throwable error) {
            out.append("  Loi khi doc codec: ")
                    .append(error.getClass().getSimpleName())
                    .append(": ").append(error.getMessage()).append("\n");
        }
    }

    private String line(String label, String value) {
        return label + ": " + (value == null ? "(khong co)" : value) + "\n";
    }

    private String formatMb(long bytes) {
        return String.format(Locale.US, "%.0f MB", bytes / (1024.0 * 1024.0));
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        String name = keyName(event.getKeyCode());
        if (name != null) {
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                keyCount++;
                if (keyView != null) {
                    keyView.setText("D-pad: " + name + "  |  So lan nhan: "
                            + keyCount + "  |  keyCode=" + event.getKeyCode());
                }
            }
            // Capture navigation keys before a focused child view can consume them.
            return true;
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
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER: return "OK / ENTER";
            default: return null;
        }
    }
}
