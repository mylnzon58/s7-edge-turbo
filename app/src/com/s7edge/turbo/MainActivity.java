package com.s7edge.turbo;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.provider.Settings;
import android.text.format.Formatter;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final String PREFS_NAME = "s7_edge_turbo_prefs";
    private static final String KEY_DARK = "oled_dark";
    private static final String ADB_GRANT_CMD =
            "adb shell pm grant com.s7edge.turbo android.permission.WRITE_SECURE_SETTINGS";

    // Dual palette: Light default & Pure OLED Dark
    private int cCanvas, cSurface, cTrack, cHairline, cTextPrimary, cTextSecondary, cAccent, cOk, cWarn;
    private boolean isDark = true; // OLED pure black default for Galaxy S7 Edge Super AMOLED

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private TextView tvStatusBadge;
    private TextView tvRamValue, tvRamSub;
    private ProgressBar pbRam;
    private TextView tvStorageValue, tvStorageSub;
    private ProgressBar pbStorage;
    private TextView tvWifiValue, tvWifiSub;
    private TextView tvTempValue, tvTempSub;
    private TextView tvLog;
    private Button btnOptimizeAll, btnWifiTurbo, btnQuickClean, btnThemeToggle, btnSystemStorage;
    private Button btnAnim0, btnAnim025, btnAnim05, btnAnim1;
    private Button btnTo1m, btnTo2m, btnTo5m;
    private ProgressBar pbBusy;

    private volatile boolean isRunning = false;
    private String lastLogText = "Listo. Pulsa Optimizar todo para limpiar RAM, cachés, re-aplicar ajustes nativos y medir tu red.";

    private static final Set<String> KEEP_ALIVE_PKGS = new HashSet<>(Arrays.asList(
            "com.s7edge.turbo",
            "android",
            "com.android.systemui",
            "com.sec.android.app.launcher",
            "com.sec.android.inputmethod",
            "com.android.phone",
            "com.android.settings",
            "com.google.android.gms",
            "com.google.android.gsf",
            "com.google.android.apps.kids.familylinkhelper",
            "com.google.android.apps.kids.familylinkmanager",
            "com.whatsapp"
    ));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        isDark = prefs.getBoolean(KEY_DARK, true);
        applyThemeTokens();
        renderScreen();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isRunning) {
            refreshDashboard();
            highlightCurrentAnimButton();
            highlightCurrentTimeoutButton();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    private void applyThemeTokens() {
        if (isDark) {
            cCanvas = 0xFF000000;
            cSurface = 0xFF1C1C1E;
            cTrack = 0xFF2C2C2E;
            cHairline = 0xFF2C2C2E;
            cTextPrimary = 0xFFF5F5F7;
            cTextSecondary = 0xFF98989D;
            cAccent = 0xFF0A84FF;
            cOk = 0xFF30D158;
            cWarn = 0xFFFF9F0A;
        } else {
            cCanvas = 0xFFF5F5F7;
            cSurface = 0xFFFFFFFF;
            cTrack = 0xFFE5E5EA;
            cHairline = 0xFFE5E5EA;
            cTextPrimary = 0xFF1D1D1F;
            cTextSecondary = 0xFF6E6E73;
            cAccent = 0xFF007AFF;
            cOk = 0xFF248A3D;
            cWarn = 0xFFB25000;
        }
        Window w = getWindow();
        w.setStatusBarColor(cCanvas);
        w.setNavigationBarColor(cCanvas);
        View decor = w.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (!isDark) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        } else {
            flags &= ~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }
        decor.setSystemUiVisibility(flags);
    }

    private void renderScreen() {
        setContentView(buildUI());
        tvLog.setText(lastLogText);
        refreshDashboard();
        highlightCurrentAnimButton();
        highlightCurrentTimeoutButton();
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private GradientDrawable roundBox(int fill, int stroke, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        if (stroke != 0) {
            d.setStroke(dp(1), stroke);
        }
        return d;
    }

    private View buildUI() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(cCanvas);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(16), dp(16), dp(24));
        scroll.addView(root);

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, dp(14));

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvTitle = new TextView(this);
        tvTitle.setText("S7 Edge Turbo");
        tvTitle.setTextColor(cTextPrimary);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        titleCol.addView(tvTitle);

        TextView tvSubtitle = new TextView(this);
        tvSubtitle.setText("v2.0 • Android 8.0 • SM-G935F");
        tvSubtitle.setTextColor(cTextSecondary);
        tvSubtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        titleCol.addView(tvSubtitle);
        header.addView(titleCol);

        btnThemeToggle = new Button(this);
        btnThemeToggle.setText(isDark ? "Claro" : "OLED");
        btnThemeToggle.setTextColor(cTextPrimary);
        btnThemeToggle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btnThemeToggle.setAllCaps(false);
        btnThemeToggle.setBackground(roundBox(cSurface, cHairline, 10));
        LinearLayout.LayoutParams themeLp = new LinearLayout.LayoutParams(dp(64), dp(36));
        themeLp.rightMargin = dp(8);
        btnThemeToggle.setLayoutParams(themeLp);
        btnThemeToggle.setPadding(0, 0, 0, 0);
        btnThemeToggle.setOnClickListener(v -> {
            isDark = !isDark;
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().putBoolean(KEY_DARK, isDark).apply();
            applyThemeTokens();
            renderScreen();
        });
        header.addView(btnThemeToggle);

        tvStatusBadge = new TextView(this);
        tvStatusBadge.setText("NATIVO OK");
        tvStatusBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tvStatusBadge.setTypeface(Typeface.DEFAULT_BOLD);
        tvStatusBadge.setPadding(dp(10), dp(6), dp(10), dp(6));
        tvStatusBadge.setOnClickListener(v -> {
            if (!hasSecureSettingsPerm()) {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("adb", ADB_GRANT_CMD));
                }
                setLog("Permiso nativo pendiente. Ejecuta desde tu PC:\n" + ADB_GRANT_CMD + "\n(Comando copiado al portapapeles)");
                Toast.makeText(this, "Comando ADB copiado", Toast.LENGTH_SHORT).show();
            } else {
                refreshDashboard();
                Toast.makeText(this, "Permisos nativos activos", Toast.LENGTH_SHORT).show();
            }
        });
        header.addView(tvStatusBadge);
        root.addView(header);

        // Metrics Row 1: RAM & Storage
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setPadding(0, 0, 0, dp(10));

        LinearLayout cardRam = makeMetricCard("RAM disponible");
        tvRamValue = (TextView) cardRam.getChildAt(1);
        tvRamSub = (TextView) cardRam.getChildAt(2);
        pbRam = makeBar(cAccent);
        cardRam.addView(pbRam);
        LinearLayout.LayoutParams lpLeft = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        lpLeft.rightMargin = dp(5);
        cardRam.setLayoutParams(lpLeft);
        row1.addView(cardRam);

        LinearLayout cardStorage = makeMetricCard("Espacio libre");
        tvStorageValue = (TextView) cardStorage.getChildAt(1);
        tvStorageSub = (TextView) cardStorage.getChildAt(2);
        pbStorage = makeBar(cAccent);
        cardStorage.addView(pbStorage);
        LinearLayout.LayoutParams lpRight = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        lpRight.leftMargin = dp(5);
        cardStorage.setLayoutParams(lpRight);
        row1.addView(cardStorage);
        root.addView(row1);

        // Metrics Row 2: Wi-Fi & Thermal/CPU
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setPadding(0, 0, 0, dp(14));

        LinearLayout cardWifi = makeMetricCard("Wi-Fi");
        tvWifiValue = (TextView) cardWifi.getChildAt(1);
        tvWifiSub = (TextView) cardWifi.getChildAt(2);
        cardWifi.setLayoutParams(lpLeft);
        row2.addView(cardWifi);

        LinearLayout cardTemp = makeMetricCard("Batería / CPU");
        tvTempValue = (TextView) cardTemp.getChildAt(1);
        tvTempSub = (TextView) cardTemp.getChildAt(2);
        cardTemp.setLayoutParams(lpRight);
        row2.addView(cardTemp);
        root.addView(row2);

        // Primary CTA (Hick's law: single unmistakable primary button)
        btnOptimizeAll = new Button(this);
        btnOptimizeAll.setText("Optimizar todo ahora");
        btnOptimizeAll.setTextColor(0xFFFFFFFF);
        btnOptimizeAll.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        btnOptimizeAll.setTypeface(Typeface.DEFAULT_BOLD);
        btnOptimizeAll.setAllCaps(false);
        btnOptimizeAll.setBackground(roundBox(cAccent, 0, 14));
        LinearLayout.LayoutParams mainBtnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(54));
        mainBtnLp.bottomMargin = dp(10);
        btnOptimizeAll.setLayoutParams(mainBtnLp);
        btnOptimizeAll.setOnClickListener(v -> runFullOptimization());
        root.addView(btnOptimizeAll);

        // Secondary Actions
        LinearLayout actRow = new LinearLayout(this);
        actRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actRowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        actRowLp.bottomMargin = dp(12);
        actRow.setLayoutParams(actRowLp);

        btnWifiTurbo = makeSecondaryButton("Turbo Wi-Fi + Mbps");
        btnWifiTurbo.setLayoutParams(lpLeft);
        btnWifiTurbo.setOnClickListener(v -> runWifiTurboAndSpeedTest());
        actRow.addView(btnWifiTurbo);

        btnQuickClean = makeSecondaryButton("Limpiar RAM y cachés");
        btnQuickClean.setLayoutParams(lpRight);
        btnQuickClean.setOnClickListener(v -> runQuickCleanOnly());
        actRow.addView(btnQuickClean);
        root.addView(actRow);

        // Controls Card: Animations + Screen Timeout
        LinearLayout ctrlCard = new LinearLayout(this);
        ctrlCard.setOrientation(LinearLayout.VERTICAL);
        ctrlCard.setBackground(roundBox(cSurface, cHairline, 14));
        ctrlCard.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout.LayoutParams ctrlCardLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ctrlCardLp.bottomMargin = dp(12);
        ctrlCard.setLayoutParams(ctrlCardLp);

        ctrlCard.addView(makeSectionLabel("Velocidad de animaciones"));
        LinearLayout animRow = new LinearLayout(this);
        animRow.setOrientation(LinearLayout.HORIZONTAL);
        animRow.setPadding(0, 0, 0, dp(10));
        btnAnim0 = makeChipButton("0x");
        btnAnim025 = makeChipButton("0.25x");
        btnAnim05 = makeChipButton("0.5x");
        btnAnim1 = makeChipButton("1x");
        addEqualRow(animRow, btnAnim0, btnAnim025, btnAnim05, btnAnim1);
        btnAnim0.setOnClickListener(v -> setAnimationSpeed("0"));
        btnAnim025.setOnClickListener(v -> setAnimationSpeed("0.25"));
        btnAnim05.setOnClickListener(v -> setAnimationSpeed("0.5"));
        btnAnim1.setOnClickListener(v -> setAnimationSpeed("1"));
        ctrlCard.addView(animRow);

        ctrlCard.addView(makeSectionLabel("Apagado de pantalla"));
        LinearLayout toRow = new LinearLayout(this);
        toRow.setOrientation(LinearLayout.HORIZONTAL);
        btnTo1m = makeChipButton("1 min");
        btnTo2m = makeChipButton("2 min");
        btnTo5m = makeChipButton("5 min");
        addEqualRow(toRow, btnTo1m, btnTo2m, btnTo5m);
        btnTo1m.setOnClickListener(v -> setScreenTimeout(60000, "1 min"));
        btnTo2m.setOnClickListener(v -> setScreenTimeout(120000, "2 min"));
        btnTo5m.setOnClickListener(v -> setScreenTimeout(300000, "5 min"));
        ctrlCard.addView(toRow);
        root.addView(ctrlCard);

        // Busy indicator
        pbBusy = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pbBusy.setIndeterminate(true);
        pbBusy.setVisibility(View.GONE);
        LinearLayout.LayoutParams busyLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(6));
        busyLp.bottomMargin = dp(8);
        pbBusy.setLayoutParams(busyLp);
        root.addView(pbBusy);

        // Live Report Card
        LinearLayout logCard = new LinearLayout(this);
        logCard.setOrientation(LinearLayout.VERTICAL);
        logCard.setBackground(roundBox(cSurface, cHairline, 14));
        logCard.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout.LayoutParams logCardLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        logCardLp.bottomMargin = dp(12);
        logCard.setLayoutParams(logCardLp);

        logCard.addView(makeSectionLabel("Resultado"));
        tvLog = new TextView(this);
        tvLog.setTextColor(cTextPrimary);
        tvLog.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tvLog.setTypeface(Typeface.MONOSPACE);
        tvLog.setFontFeatureSettings("tnum");
        tvLog.setLineSpacing(dp(2), 1.0f);
        logCard.addView(tvLog);
        root.addView(logCard);

        // System Storage Shortcut
        btnSystemStorage = new Button(this);
        btnSystemStorage.setText("Abrir almacenamiento del sistema");
        btnSystemStorage.setTextColor(cTextSecondary);
        btnSystemStorage.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        btnSystemStorage.setAllCaps(false);
        btnSystemStorage.setBackground(roundBox(cSurface, cHairline, 12));
        btnSystemStorage.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));
        btnSystemStorage.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS));
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            }
        });
        root.addView(btnSystemStorage);

        return scroll;
    }

    private TextView makeSectionLabel(String title) {
        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextColor(cTextSecondary);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(0, 0, 0, dp(6));
        return tv;
    }

    private void addEqualRow(LinearLayout row, Button... buttons) {
        for (int i = 0; i < buttons.length; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(44), 1f);
            if (i < buttons.length - 1) lp.rightMargin = dp(6);
            buttons[i].setLayoutParams(lp);
            row.addView(buttons[i]);
        }
    }

    private LinearLayout makeMetricCard(String label) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundBox(cSurface, cHairline, 14));
        card.setPadding(dp(12), dp(10), dp(12), dp(12));

        TextView tLabel = new TextView(this);
        tLabel.setText(label);
        tLabel.setTextColor(cTextSecondary);
        tLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tLabel.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(tLabel);

        TextView tVal = new TextView(this);
        tVal.setText("--");
        tVal.setTextColor(cTextPrimary);
        tVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        tVal.setTypeface(Typeface.DEFAULT_BOLD);
        tVal.setFontFeatureSettings("tnum");
        tVal.setPadding(0, dp(4), 0, dp(2));
        card.addView(tVal);

        TextView tSub = new TextView(this);
        tSub.setText("...");
        tSub.setTextColor(cTextSecondary);
        tSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        tSub.setFontFeatureSettings("tnum");
        card.addView(tSub);

        return card;
    }

    private ProgressBar makeBar(int color) {
        ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setProgress(0);
        pb.getProgressDrawable().setTint(color);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(6));
        lp.topMargin = dp(8);
        pb.setLayoutParams(lp);
        return pb;
    }

    private Button makeSecondaryButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(cAccent);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setAllCaps(false);
        b.setBackground(roundBox(cSurface, cHairline, 12));
        b.setMinimumHeight(dp(48));
        b.setPadding(dp(8), dp(10), dp(8), dp(10));
        return b;
    }

    private Button makeChipButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(cTextSecondary);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setAllCaps(false);
        b.setBackground(roundBox(cTrack, 0, 10));
        b.setPadding(dp(4), 0, dp(4), 0);
        return b;
    }

    private boolean hasSecureSettingsPerm() {
        return checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS")
                == PackageManager.PERMISSION_GRANTED;
    }

    private void setBusy(boolean busy) {
        isRunning = busy;
        mainHandler.post(() -> {
            pbBusy.setVisibility(busy ? View.VISIBLE : View.GONE);
            btnOptimizeAll.setEnabled(!busy);
            btnWifiTurbo.setEnabled(!busy);
            btnQuickClean.setEnabled(!busy);
            btnOptimizeAll.setAlpha(busy ? 0.55f : 1f);
            btnWifiTurbo.setAlpha(busy ? 0.55f : 1f);
            btnQuickClean.setAlpha(busy ? 0.55f : 1f);
        });
    }

    private void setLog(String text) {
        lastLogText = text;
        mainHandler.post(() -> tvLog.setText(text));
    }

    private void appendLog(String line) {
        lastLogText = lastLogText + "\n" + line;
        mainHandler.post(() -> tvLog.append("\n" + line));
    }

    private long[] readMemInfoKb() {
        long total = 0, avail = 0;
        try (BufferedReader br = new BufferedReader(new FileReader("/proc/meminfo"))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith("MemTotal:")) total = parseKb(line);
                else if (line.startsWith("MemAvailable:")) avail = parseKb(line);
                if (total > 0 && avail > 0) break;
            }
        } catch (Exception ignored) {
        }
        return new long[]{avail, total};
    }

    private long parseKb(String line) {
        String[] parts = line.trim().split("\\s+");
        if (parts.length >= 2) {
            try { return Long.parseLong(parts[1]); } catch (NumberFormatException ignored) {}
        }
        return 0;
    }

    private long[] readStorageBytes() {
        StatFs sf = new StatFs(Environment.getDataDirectory().getPath());
        return new long[]{sf.getAvailableBytes(), sf.getTotalBytes()};
    }

    private String readCpuMhzSummary() {
        String little = readFreqMhz("/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq");
        String big = readFreqMhz("/sys/devices/system/cpu/cpu4/cpufreq/scaling_cur_freq");
        if (little != null && big != null) return little + "/" + big + " MHz";
        if (little != null) return little + " MHz";
        return null;
    }

    private String readFreqMhz(String path) {
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String s = br.readLine();
            if (s != null) {
                long khz = Long.parseLong(s.trim());
                return String.valueOf(khz / 1000);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private void refreshDashboard() {
        boolean secure = hasSecureSettingsPerm();
        if (secure) {
            tvStatusBadge.setText("NATIVO OK");
            tvStatusBadge.setBackground(roundBox(cSurface, cOk, 18));
            tvStatusBadge.setTextColor(cOk);
        } else {
            tvStatusBadge.setText("DAR ADB");
            tvStatusBadge.setBackground(roundBox(cSurface, cWarn, 18));
            tvStatusBadge.setTextColor(cWarn);
        }

        // RAM
        long[] mem = readMemInfoKb();
        long availMb = mem[0] / 1024;
        long totalMb = Math.max(1, mem[1] / 1024);
        int usedPct = (int) (100 - (availMb * 100 / totalMb));
        tvRamValue.setText(availMb + " MB");
        tvRamSub.setText("En uso " + usedPct + "% de " + totalMb + " MB");
        pbRam.setProgress(usedPct);

        // Storage
        long[] st = readStorageBytes();
        double availGb = st[0] / (1024.0 * 1024.0 * 1024.0);
        double totalGb = Math.max(0.1, st[1] / (1024.0 * 1024.0 * 1024.0));
        int stUsedPct = (int) (100 - (availGb * 100.0 / totalGb));
        tvStorageValue.setText(String.format(Locale.US, "%.2f GB", availGb));
        tvStorageSub.setText("Usado " + stUsedPct + "% de " + String.format(Locale.US, "%.1f GB", totalGb));
        pbStorage.setProgress(stUsedPct);

        // Wi-Fi
        WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        if (wm != null && wm.isWifiEnabled()) {
            WifiInfo wi = wm.getConnectionInfo();
            int link = wi.getLinkSpeed();
            int freq = wi.getFrequency();
            int rssi = wi.getRssi();
            String band = freq >= 4900 ? "5 GHz" : (freq > 0 ? "2.4 GHz" : "--");
            tvWifiValue.setText(link > 0 ? (link + " Mbps") : "Activo");
            tvWifiSub.setText(band + " • " + rssi + " dBm");
        } else {
            tvWifiValue.setText("Apagado");
            tvWifiSub.setText("Activa el Wi-Fi");
        }

        // Battery / Thermal / CPU
        Intent bat = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (bat != null) {
            int level = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int tempTenths = bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0);
            int pct = scale > 0 ? (level * 100 / scale) : level;
            double tempC = tempTenths / 10.0;
            String cpu = readCpuMhzSummary();
            tvTempValue.setText(String.format(Locale.US, "%.1f °C", tempC));
            tvTempSub.setText(cpu != null ? (pct + "% • " + cpu) : ("Batería " + pct + "%"));
        }
    }

    private void highlightCurrentAnimButton() {
        String val = "0.25";
        try {
            String cur = Settings.Global.getString(getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE);
            if (cur != null) val = cur;
        } catch (Exception ignored) {
        }
        styleChip(btnAnim0, val.startsWith("0.0") || val.equals("0"));
        styleChip(btnAnim025, val.startsWith("0.25"));
        styleChip(btnAnim05, val.startsWith("0.5"));
        styleChip(btnAnim1, val.startsWith("1"));
    }

    private void highlightCurrentTimeoutButton() {
        int ms = 300000;
        try {
            ms = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, 300000);
        } catch (Exception ignored) {
        }
        styleChip(btnTo1m, ms <= 60000);
        styleChip(btnTo2m, ms > 60000 && ms <= 120000);
        styleChip(btnTo5m, ms > 120000);
    }

    private void styleChip(Button b, boolean active) {
        if (active) {
            b.setBackground(roundBox(cAccent, 0, 10));
            b.setTextColor(0xFFFFFFFF);
        } else {
            b.setBackground(roundBox(cTrack, 0, 10));
            b.setTextColor(cTextSecondary);
        }
    }

    private void setAnimationSpeed(String scale) {
        if (!hasSecureSettingsPerm()) {
            setLog("Falta permiso WRITE_SECURE_SETTINGS.\nEjecuta:\n" + ADB_GRANT_CMD);
            return;
        }
        try {
            Settings.Global.putString(getContentResolver(), Settings.Global.WINDOW_ANIMATION_SCALE, scale);
            Settings.Global.putString(getContentResolver(), Settings.Global.TRANSITION_ANIMATION_SCALE, scale);
            Settings.Global.putString(getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, scale);
            highlightCurrentAnimButton();
            setLog("Animaciones fijadas en " + scale + "x.");
        } catch (Exception e) {
            setLog("Error al aplicar animaciones: " + e.getMessage());
        }
    }

    private void setScreenTimeout(int ms, String label) {
        try {
            Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, ms);
            highlightCurrentTimeoutButton();
            setLog("Apagado de pantalla ajustado a " + label + ".");
        } catch (Exception e) {
            setLog("Activa permiso de modificar ajustes o otorga WRITE_SETTINGS por ADB.");
        }
    }

    private int killBackgroundApps() {
        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        if (am == null) return 0;
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(0);
        int count = 0;
        for (ApplicationInfo ai : apps) {
            String pkg = ai.packageName;
            if (KEEP_ALIVE_PKGS.contains(pkg)) continue;
            if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0 &&
                    (pkg.startsWith("com.android.providers.") || pkg.startsWith("com.sec.ims"))) {
                continue;
            }
            try {
                am.killBackgroundProcesses(pkg);
                count++;
            } catch (Exception ignored) {
            }
        }
        System.gc();
        return count;
    }

    private long[] cleanCachesAndJunk() {
        long bytesFreed = 0;
        long filesDeleted = 0;

        File androidData = new File(Environment.getExternalStorageDirectory(), "Android/data");
        if (androidData.exists() && androidData.isDirectory()) {
            File[] pkgDirs = androidData.listFiles();
            if (pkgDirs != null) {
                for (File pkgDir : pkgDirs) {
                    if (!pkgDir.isDirectory()) continue;
                    long[] r1 = deleteDirContents(new File(pkgDir, "cache"));
                    bytesFreed += r1[0];
                    filesDeleted += r1[1];
                    long[] r2 = deleteDirContents(new File(pkgDir, "code_cache"));
                    bytesFreed += r2[0];
                    filesDeleted += r2[1];
                }
            }
        }

        File thumbs = new File(Environment.getExternalStorageDirectory(), "DCIM/.thumbnails");
        if (thumbs.exists() && thumbs.isDirectory()) {
            long[] r3 = deleteDirContents(thumbs);
            bytesFreed += r3[0];
            filesDeleted += r3[1];
        }

        long[] r4 = deleteDirContents(getCacheDir());
        bytesFreed += r4[0];
        filesDeleted += r4[1];

        try {
            PackageManager pm = getPackageManager();
            Method m = pm.getClass().getMethod("freeStorageAndNotify", long.class,
                    Class.forName("android.content.pm.IPackageDataObserver"));
            m.invoke(pm, Long.MAX_VALUE, null);
        } catch (Exception ignored) {
        }

        return new long[]{bytesFreed, filesDeleted};
    }

    private long[] deleteDirContents(File dir) {
        long bytes = 0;
        long files = 0;
        if (dir == null || !dir.exists() || !dir.isDirectory()) return new long[]{0, 0};
        File[] children = dir.listFiles();
        if (children == null) return new long[]{0, 0};
        for (File f : children) {
            if (f.isDirectory()) {
                long[] sub = deleteDirContents(f);
                bytes += sub[0];
                files += sub[1];
                f.delete();
            } else {
                long len = f.length();
                if (f.delete()) {
                    bytes += len;
                    files++;
                }
            }
        }
        return new long[]{bytes, files};
    }

    private int applyNativeTurboSettings() {
        if (!hasSecureSettingsPerm()) return -1;
        int applied = 0;
        try {
            Settings.Global.putInt(getContentResolver(), "wifi_verbose_logging_enabled", 0); applied++;
            Settings.Global.putInt(getContentResolver(), "wifi_scan_always_enabled", 0); applied++;
            Settings.Global.putInt(getContentResolver(), "ble_scan_always_enabled", 0); applied++;
            Settings.Global.putInt(getContentResolver(), "wifi_wakeup_enabled", 0); applied++;
            Settings.Global.putInt(getContentResolver(), "wifi_networks_available_notification_on", 0); applied++;
            Settings.Global.putInt(getContentResolver(), "wifi_sleep_policy", 2); applied++;
            Settings.Global.putInt(getContentResolver(), "wifi_watchdog_poor_network_test_enabled", 0); applied++;
            Settings.Global.putInt(getContentResolver(), "mobile_data_always_on", 0); applied++;
            Settings.Global.putInt(getContentResolver(), "network_recommendations_enabled", 0); applied++;

            Settings.Global.putString(getContentResolver(), "restricted_device_performance", "0, 0"); applied++;
            Settings.Global.putInt(getContentResolver(), "send_action_app_error", 0); applied++;
            Settings.Secure.putInt(getContentResolver(), "send_action_app_error", 0); applied++;
            Settings.Global.putInt(getContentResolver(), "activity_starts_logging_enabled", 0); applied++;
            Settings.Global.putInt(getContentResolver(), "app_standby_enabled", 1); applied++;
            Settings.Secure.putInt(getContentResolver(), "long_press_timeout", 300); applied++;
            Settings.Global.putInt(getContentResolver(), "edge_enable", 0); applied++;
        } catch (Exception ignored) {
        }
        return applied;
    }

    private String pingHost(String host) {
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"/system/bin/ping", "-c", "3", "-W", "2", host});
            BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line;
            String rtt = null;
            while ((line = br.readLine()) != null) {
                if (line.contains("rtt") || line.contains("avg")) {
                    int eq = line.indexOf('=');
                    if (eq > 0) {
                        String[] parts = line.substring(eq + 1).trim().split("/");
                        if (parts.length >= 2) rtt = parts[1] + " ms";
                    }
                }
            }
            p.waitFor();
            return rtt != null ? rtt : "sin respuesta";
        } catch (Exception e) {
            return "error";
        }
    }

    private String runQuickDownloadTestMbps() {
        HttpURLConnection conn = null;
        try {
            URL url = new URL("https://speed.cloudflare.com/__down?bytes=2000000");
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("Cache-Control", "no-cache");
            long start = System.nanoTime();
            long total = 0;
            byte[] buf = new byte[16384];
            try (InputStream is = conn.getInputStream()) {
                int n;
                while ((n = is.read(buf)) != -1) total += n;
            }
            double secs = (System.nanoTime() - start) / 1e9;
            if (secs <= 0 || total == 0) return "N/D";
            double mbps = (total * 8.0) / (secs * 1_000_000.0);
            return String.format(Locale.US, "%.1f Mbps", mbps);
        } catch (Exception e) {
            return "sin conexión";
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private void runFullOptimization() {
        if (isRunning) return;
        setBusy(true);
        executor.execute(() -> {
            long ramBefore = readMemInfoKb()[0] / 1024;
            long stBefore = readStorageBytes()[0];

            setLog("1/4 Cerrando procesos en segundo plano...");
            int killed = killBackgroundApps();

            appendLog("2/4 Limpiando cachés y miniaturas...");
            long[] cleaned = cleanCachesAndJunk();

            appendLog("3/4 Re-aplicando ajustes nativos CPU y Wi-Fi...");
            int tweaks = applyNativeTurboSettings();

            try { Thread.sleep(600); } catch (InterruptedException ignored) {}

            appendLog("4/4 Midiendo latencia (1.1.1.1 / 8.8.8.8)...");
            String p1 = pingHost("1.1.1.1");
            String p8 = pingHost("8.8.8.8");

            long ramAfter = readMemInfoKb()[0] / 1024;
            long stAfter = readStorageBytes()[0];
            long ramDiff = ramAfter - ramBefore;
            long stFreedBytes = Math.max(cleaned[0], Math.max(0, stAfter - stBefore));

            StringBuilder sb = new StringBuilder();
            sb.append("Optimización completa\n");
            sb.append("────────────────────\n");
            sb.append("Procesos cerrados: ").append(killed).append("\n");
            sb.append("RAM libre: ").append(ramBefore).append(" -> ").append(ramAfter).append(" MB");
            if (ramDiff > 0) sb.append(" (+").append(ramDiff).append(" MB)");
            sb.append("\n");
            sb.append("Caché borrada: ").append(Formatter.formatShortFileSize(this, stFreedBytes))
              .append(" (").append(cleaned[1]).append(" arch.)\n");
            sb.append("Ajustes nativos: ")
              .append(tweaks >= 0 ? (tweaks + " activos") : "pendiente ADB").append("\n");
            sb.append("Ping 1.1.1.1: ").append(p1).append("\n");
            sb.append("Ping 8.8.8.8: ").append(p8);

            setLog(sb.toString());
            mainHandler.post(this::refreshDashboard);
            setBusy(false);
        });
    }

    private void runQuickCleanOnly() {
        if (isRunning) return;
        setBusy(true);
        executor.execute(() -> {
            long ramBefore = readMemInfoKb()[0] / 1024;
            setLog("Limpiando RAM y cachés...");
            int killed = killBackgroundApps();
            long[] cleaned = cleanCachesAndJunk();
            try { Thread.sleep(500); } catch (InterruptedException ignored) {}
            long ramAfter = readMemInfoKb()[0] / 1024;
            long diff = ramAfter - ramBefore;

            String msg = "Limpieza rápida lista\n"
                    + "────────────────────\n"
                    + "Procesos cerrados: " + killed + "\n"
                    + "RAM libre: " + ramBefore + " -> " + ramAfter + " MB"
                    + (diff > 0 ? " (+" + diff + " MB)" : "") + "\n"
                    + "Caché borrada: " + Formatter.formatShortFileSize(this, cleaned[0])
                    + " (" + cleaned[1] + " arch.)";
            setLog(msg);
            mainHandler.post(this::refreshDashboard);
            setBusy(false);
        });
    }

    private void runWifiTurboAndSpeedTest() {
        if (isRunning) return;
        setBusy(true);
        executor.execute(() -> {
            setLog("Aplicando flags de baja latencia Wi-Fi...");
            int tweaks = applyNativeTurboSettings();

            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm != null && wm.isWifiEnabled()) {
                appendLog("Refrescando enlace Wi-Fi...");
                wm.reassociate();
                try { Thread.sleep(2500); } catch (InterruptedException ignored) {}
            }

            appendLog("Midiendo ping y descarga (2 MB)...");
            String p1 = pingHost("1.1.1.1");
            String p8 = pingHost("8.8.8.8");
            String speed = runQuickDownloadTestMbps();

            String linkInfo = "Sin Wi-Fi";
            String bandHint = "";
            if (wm != null && wm.isWifiEnabled()) {
                WifiInfo wi = wm.getConnectionInfo();
                int freq = wi.getFrequency();
                String band = freq >= 4900 ? "5 GHz" : "2.4 GHz";
                linkInfo = wi.getLinkSpeed() + " Mbps (" + band + ", " + wi.getRssi() + " dBm)";
                if (freq > 0 && freq < 4900) {
                    bandHint = "\nNota: conectado en 2.4 GHz; cambia a 5 GHz si tu router lo soporta.";
                }
            }

            String msg = "Turbo Wi-Fi completado\n"
                    + "────────────────────\n"
                    + "Enlace: " + linkInfo + "\n"
                    + "Descarga real: " + speed + "\n"
                    + "Ping 1.1.1.1: " + p1 + "\n"
                    + "Ping 8.8.8.8: " + p8 + "\n"
                    + "Flags red: " + (tweaks >= 0 ? "activos" : "pendiente ADB")
                    + bandHint;
            setLog(msg);
            mainHandler.post(this::refreshDashboard);
            setBusy(false);
        });
    }
}
