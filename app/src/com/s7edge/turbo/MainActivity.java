package com.s7edge.turbo;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.text.format.Formatter;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final String PREFS_NAME = "s7_edge_turbo_prefs";
    private static final String KEY_DARK = "oled_dark";

    private int cCanvas, cSurface, cTrack, cHairline, cTextPrimary, cTextSecondary, cAccent, cOk, cWarn;
    private boolean isDark = true;
    private int activeTab = 0; // 0 = Motor OS, 1 = Juegos Booster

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
    private Button btnOptimizeAll, btnWifiTurbo, btnQuickClean, btnThemeToggle;
    private Button btnTabOs, btnTabGames;
    private Button btnAnim0, btnAnim025, btnAnim05, btnAnim1;
    private Button btnTo1m, btnTo2m, btnTo5m;
    private Button btnOsTurbo, btnOsBalanced;
    private LinearLayout panelOs, panelGames, gamesListContainer;
    private ProgressBar pbBusy;

    private volatile boolean isRunning = false;
    private String lastLogText = "Listo. Pulsa Optimizar todo ahora o usa el acceso S7 Turbo en la barra superior desde cualquier juego.";

    private static final Set<String> NON_GAME_3P = new HashSet<>();
    static {
        NON_GAME_3P.add("com.s7edge.turbo");
        NON_GAME_3P.add("com.elon.s7turbo");
        NON_GAME_3P.add("com.google.android.apps.kids.familylinkhelper");
        NON_GAME_3P.add("com.google.android.apps.kids.familylinkmanager");
        NON_GAME_3P.add("com.google.android.calculator");
        NON_GAME_3P.add("com.google.android.verifier");
        NON_GAME_3P.add("com.google.ar.core");
        NON_GAME_3P.add("com.whatsapp");
        NON_GAME_3P.add("com.facebook.katana");
        NON_GAME_3P.add("com.instagram.android");
        NON_GAME_3P.add("com.microsoft.skydrive");
        NON_GAME_3P.add("de.mdiener.rain.usa");
    }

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
            highlightControls();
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
        highlightControls();
        updateTabVisibility();
        if (activeTab == 1) populateGamesGrid();
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private GradientDrawable roundBox(int fill, int stroke, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private View buildUI() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(cCanvas);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(14), dp(16), dp(24));
        scroll.addView(root);

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, dp(12));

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
        tvSubtitle.setText("v3.0 • Motor OS + Game Booster");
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
        LinearLayout.LayoutParams themeLp = new LinearLayout.LayoutParams(dp(60), dp(36));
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
        tvStatusBadge.setText("OS OK");
        tvStatusBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tvStatusBadge.setTypeface(Typeface.DEFAULT_BOLD);
        tvStatusBadge.setPadding(dp(10), dp(6), dp(10), dp(6));
        tvStatusBadge.setOnClickListener(v -> {
            if (!TurboEngine.hasSecureSettingsPerm(this)) {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("adb", TurboEngine.ADB_GRANT_CMD));
                setLog("Permiso nativo pendiente. Ejecuta desde PC:\n" + TurboEngine.ADB_GRANT_CMD + "\n(Copiado)");
                Toast.makeText(this, "Comando ADB copiado", Toast.LENGTH_SHORT).show();
            } else {
                refreshDashboard();
                Toast.makeText(this, "Motor OS nativo activo", Toast.LENGTH_SHORT).show();
            }
        });
        header.addView(tvStatusBadge);
        root.addView(header);

        // Segmented Tabs (Motor OS | Juegos Booster)
        LinearLayout tabTrack = new LinearLayout(this);
        tabTrack.setOrientation(LinearLayout.HORIZONTAL);
        tabTrack.setBackground(roundBox(cTrack, 0, 12));
        tabTrack.setPadding(dp(4), dp(4), dp(4), dp(4));
        LinearLayout.LayoutParams tabTrackLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tabTrackLp.bottomMargin = dp(12);
        tabTrack.setLayoutParams(tabTrackLp);

        btnTabOs = makeSegmentTab("Motor OS");
        btnTabGames = makeSegmentTab("Juegos Booster");
        addEqualRow(tabTrack, btnTabOs, btnTabGames);
        btnTabOs.setOnClickListener(v -> { activeTab = 0; updateTabVisibility(); });
        btnTabGames.setOnClickListener(v -> { activeTab = 1; updateTabVisibility(); populateGamesGrid(); });
        root.addView(tabTrack);

        // ================= TAB 0: MOTOR OS =================
        panelOs = new LinearLayout(this);
        panelOs.setOrientation(LinearLayout.VERTICAL);

        // Metrics Row 1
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
        panelOs.addView(row1);

        // Metrics Row 2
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
        panelOs.addView(row2);

        // Primary CTA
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
        panelOs.addView(btnOptimizeAll);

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
        panelOs.addView(actRow);

        // OS Tuning Card
        LinearLayout ctrlCard = new LinearLayout(this);
        ctrlCard.setOrientation(LinearLayout.VERTICAL);
        ctrlCard.setBackground(roundBox(cSurface, cHairline, 14));
        ctrlCard.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout.LayoutParams ctrlCardLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ctrlCardLp.bottomMargin = dp(12);
        ctrlCard.setLayoutParams(ctrlCardLp);

        ctrlCard.addView(makeSectionLabel("Perfil nativo del OS (Doze + RAM + TCP)"));
        LinearLayout osRow = new LinearLayout(this);
        osRow.setOrientation(LinearLayout.HORIZONTAL);
        osRow.setPadding(0, 0, 0, dp(10));
        btnOsTurbo = makeChipButton("Turbo Gaming");
        btnOsBalanced = makeChipButton("Equilibrado");
        addEqualRow(osRow, btnOsTurbo, btnOsBalanced);
        btnOsTurbo.setOnClickListener(v -> {
            int n = TurboEngine.applyNativeOsTurbo(this, true);
            highlightControls();
            setLog(n >= 0 ? "Perfil Turbo OS activo: Doze 5x, tope 16 apps zombi y TCP rwnd=60."
                          : "Falta permiso ADB WRITE_SECURE_SETTINGS.");
        });
        btnOsBalanced.setOnClickListener(v -> {
            TurboEngine.setBalancedOsProfile(this);
            highlightControls();
            setLog("Perfil OS cambiado a valores equilibrados.");
        });
        ctrlCard.addView(osRow);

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
        panelOs.addView(ctrlCard);

        // Busy bar
        pbBusy = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pbBusy.setIndeterminate(true);
        pbBusy.setVisibility(View.GONE);
        LinearLayout.LayoutParams busyLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(6));
        busyLp.bottomMargin = dp(8);
        pbBusy.setLayoutParams(busyLp);
        panelOs.addView(pbBusy);

        // Live Report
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
        panelOs.addView(logCard);

        Button btnSysStorage = new Button(this);
        btnSysStorage.setText("Abrir almacenamiento del sistema");
        btnSysStorage.setTextColor(cTextSecondary);
        btnSysStorage.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        btnSysStorage.setAllCaps(false);
        btnSysStorage.setBackground(roundBox(cSurface, cHairline, 12));
        btnSysStorage.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));
        btnSysStorage.setOnClickListener(v -> {
            try { startActivity(new Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)); }
            catch (Exception e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
        });
        panelOs.addView(btnSysStorage);
        root.addView(panelOs);

        // ================= TAB 1: JUEGOS BOOSTER =================
        panelGames = new LinearLayout(this);
        panelGames.setOrientation(LinearLayout.VERTICAL);

        TextView tvGamesNote = new TextView(this);
        tvGamesNote.setText("Toca cualquier juego para liberar RAM, limpiar cachés, activar Turbo OS y abrirlo al instante.");
        tvGamesNote.setTextColor(cTextSecondary);
        tvGamesNote.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvGamesNote.setPadding(0, 0, 0, dp(12));
        panelGames.addView(tvGamesNote);

        gamesListContainer = new LinearLayout(this);
        gamesListContainer.setOrientation(LinearLayout.VERTICAL);
        panelGames.addView(gamesListContainer);
        root.addView(panelGames);

        return scroll;
    }

    private void updateTabVisibility() {
        panelOs.setVisibility(activeTab == 0 ? View.VISIBLE : View.GONE);
        panelGames.setVisibility(activeTab == 1 ? View.VISIBLE : View.GONE);
        styleSegment(btnTabOs, activeTab == 0);
        styleSegment(btnTabGames, activeTab == 1);
    }

    private Button makeSegmentTab(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setAllCaps(false);
        b.setPadding(0, 0, 0, 0);
        return b;
    }

    private void styleSegment(Button b, boolean active) {
        if (active) {
            b.setBackground(roundBox(cSurface, 0, 9));
            b.setTextColor(cTextPrimary);
        } else {
            b.setBackgroundColor(0x00000000);
            b.setTextColor(cTextSecondary);
        }
    }

    private void populateGamesGrid() {
        gamesListContainer.removeAllViews();
        PackageManager pm = getPackageManager();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = pm.queryIntentActivities(mainIntent, 0);

        List<ResolveInfo> games = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ResolveInfo ri : resolved) {
            String pkg = ri.activityInfo.packageName;
            if (seen.contains(pkg) || NON_GAME_3P.contains(pkg)) continue;
            ApplicationInfo ai = ri.activityInfo.applicationInfo;
            boolean isUserApp = (ai.flags & ApplicationInfo.FLAG_SYSTEM) == 0;
            boolean isGameFlag = (ai.flags & ApplicationInfo.FLAG_IS_GAME) != 0
                    || ai.category == ApplicationInfo.CATEGORY_GAME;
            if (isUserApp || isGameFlag) {
                seen.add(pkg);
                games.add(ri);
            }
        }
        Collections.sort(games, Comparator.comparing(ri -> ri.loadLabel(pm).toString().toLowerCase(Locale.ROOT)));

        int cols = 3;
        LinearLayout currentRow = null;
        for (int i = 0; i < games.size(); i++) {
            if (i % cols == 0) {
                currentRow = new LinearLayout(this);
                currentRow.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = dp(8);
                currentRow.setLayoutParams(rlp);
                gamesListContainer.addView(currentRow);
            }
            ResolveInfo ri = games.get(i);
            String pkg = ri.activityInfo.packageName;
            String label = ri.loadLabel(pm).toString();
            Drawable icon = ri.loadIcon(pm);

            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER_HORIZONTAL);
            tile.setBackground(roundBox(cSurface, cHairline, 12));
            tile.setPadding(dp(8), dp(12), dp(8), dp(10));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            if (i % cols != cols - 1) tlp.rightMargin = dp(8);
            tile.setLayoutParams(tlp);

            ImageView iv = new ImageView(this);
            iv.setImageDrawable(icon);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(48), dp(48));
            ilp.bottomMargin = dp(6);
            iv.setLayoutParams(ilp);
            tile.addView(iv);

            TextView tv = new TextView(this);
            tv.setText(label);
            tv.setTextColor(cTextPrimary);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            tv.setMaxLines(2);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            tv.setGravity(Gravity.CENTER);
            tile.addView(tv);

            tile.setOnClickListener(v -> boostAndLaunchGame(pkg, label));
            currentRow.addView(tile);
        }

        // Fill trailing empty slots for symmetry
        if (currentRow != null && games.size() % cols != 0) {
            int rem = cols - (games.size() % cols);
            for (int r = 0; r < rem; r++) {
                View spacer = new View(this);
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, dp(1), 1f);
                if (r < rem - 1) slp.rightMargin = dp(8);
                spacer.setLayoutParams(slp);
                currentRow.addView(spacer);
            }
        }
    }

    private void boostAndLaunchGame(String pkg, String label) {
        Toast.makeText(this, "Optimizando para " + label + "...", Toast.LENGTH_SHORT).show();
        executor.execute(() -> {
            long before = TurboEngine.readMemInfoKb()[0] / 1024;
            TurboEngine.killBackgroundApps(this, pkg);
            TurboEngine.cleanCachesAndJunk(this);
            TurboEngine.applyNativeOsTurbo(this, true);
            long after = TurboEngine.readMemInfoKb()[0] / 1024;
            long diff = after - before;

            mainHandler.post(() -> {
                String msg = label + " · " + after + " MB RAM libres" + (diff > 0 ? " (+" + diff + " MB)" : "");
                Toast.makeText(getApplicationContext(), msg, Toast.LENGTH_SHORT).show();
                Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(launch);
                }
            });
        });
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
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(42), 1f);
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

    private void refreshDashboard() {
        boolean secure = TurboEngine.hasSecureSettingsPerm(this);
        if (secure) {
            tvStatusBadge.setText("OS OK");
            tvStatusBadge.setBackground(roundBox(cSurface, cOk, 18));
            tvStatusBadge.setTextColor(cOk);
        } else {
            tvStatusBadge.setText("DAR ADB");
            tvStatusBadge.setBackground(roundBox(cSurface, cWarn, 18));
            tvStatusBadge.setTextColor(cWarn);
        }

        long[] mem = TurboEngine.readMemInfoKb();
        long availMb = mem[0] / 1024;
        long totalMb = Math.max(1, mem[1] / 1024);
        int usedPct = (int) (100 - (availMb * 100 / totalMb));
        tvRamValue.setText(availMb + " MB");
        tvRamSub.setText("En uso " + usedPct + "% de " + totalMb + " MB");
        pbRam.setProgress(usedPct);

        long[] st = TurboEngine.readStorageBytes();
        double availGb = st[0] / (1024.0 * 1024.0 * 1024.0);
        double totalGb = Math.max(0.1, st[1] / (1024.0 * 1024.0 * 1024.0));
        int stUsedPct = (int) (100 - (availGb * 100.0 / totalGb));
        tvStorageValue.setText(String.format(Locale.US, "%.2f GB", availGb));
        tvStorageSub.setText("Usado " + stUsedPct + "% de " + String.format(Locale.US, "%.1f GB", totalGb));
        pbStorage.setProgress(stUsedPct);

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

        Intent bat = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (bat != null) {
            int level = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int tempTenths = bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0);
            int pct = scale > 0 ? (level * 100 / scale) : level;
            double tempC = tempTenths / 10.0;
            String cpu = TurboEngine.readCpuMhzSummary();
            tvTempValue.setText(String.format(Locale.US, "%.1f °C", tempC));
            tvTempSub.setText(cpu != null ? (pct + "% • " + cpu) : ("Batería " + pct + "%"));
        }
    }

    private void highlightControls() {
        boolean agg = TurboEngine.isAggressiveOsActive(this);
        styleChip(btnOsTurbo, agg);
        styleChip(btnOsBalanced, !agg);

        String val = "0.25";
        try {
            String cur = Settings.Global.getString(getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE);
            if (cur != null) val = cur;
        } catch (Exception ignored) {}
        styleChip(btnAnim0, val.startsWith("0.0") || val.equals("0"));
        styleChip(btnAnim025, val.startsWith("0.25"));
        styleChip(btnAnim05, val.startsWith("0.5"));
        styleChip(btnAnim1, val.startsWith("1"));

        int ms = 300000;
        try { ms = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, 300000); }
        catch (Exception ignored) {}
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
        if (!TurboEngine.hasSecureSettingsPerm(this)) {
            setLog("Falta permiso WRITE_SECURE_SETTINGS.\nEjecuta:\n" + TurboEngine.ADB_GRANT_CMD);
            return;
        }
        try {
            Settings.Global.putString(getContentResolver(), Settings.Global.WINDOW_ANIMATION_SCALE, scale);
            Settings.Global.putString(getContentResolver(), Settings.Global.TRANSITION_ANIMATION_SCALE, scale);
            Settings.Global.putString(getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, scale);
            highlightControls();
            setLog("Animaciones fijadas en " + scale + "x.");
        } catch (Exception e) {
            setLog("Error al aplicar animaciones: " + e.getMessage());
        }
    }

    private void setScreenTimeout(int ms, String label) {
        try {
            Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, ms);
            highlightControls();
            setLog("Apagado de pantalla ajustado a " + label + ".");
        } catch (Exception e) {
            setLog("Otorga permiso WRITE_SETTINGS para cambiar el apagado de pantalla.");
        }
    }

    private void runFullOptimization() {
        if (isRunning) return;
        setBusy(true);
        executor.execute(() -> {
            long ramBefore = TurboEngine.readMemInfoKb()[0] / 1024;
            long stBefore = TurboEngine.readStorageBytes()[0];

            setLog("1/4 Cerrando procesos en segundo plano...");
            int killed = TurboEngine.killBackgroundApps(this, null);

            appendLog("2/4 Limpiando cachés y miniaturas...");
            long[] cleaned = TurboEngine.cleanCachesAndJunk(this);

            appendLog("3/4 Aplicando 21 ajustes nativos OS (CPU, Doze, RAM, TCP)...");
            int tweaks = TurboEngine.applyNativeOsTurbo(this, true);

            try { Thread.sleep(600); } catch (InterruptedException ignored) {}

            appendLog("4/4 Midiendo latencia real...");
            String p1 = TurboEngine.pingHost("1.1.1.1");
            String p8 = TurboEngine.pingHost("8.8.8.8");

            long ramAfter = TurboEngine.readMemInfoKb()[0] / 1024;
            long stAfter = TurboEngine.readStorageBytes()[0];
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
            sb.append("Ajustes OS nativos: ")
              .append(tweaks >= 0 ? (tweaks + " activos") : "pendiente ADB").append("\n");
            sb.append("Ping 1.1.1.1: ").append(p1).append("\n");
            sb.append("Ping 8.8.8.8: ").append(p8);

            setLog(sb.toString());
            mainHandler.post(() -> { refreshDashboard(); highlightControls(); });
            setBusy(false);
        });
    }

    private void runQuickCleanOnly() {
        if (isRunning) return;
        setBusy(true);
        executor.execute(() -> {
            long ramBefore = TurboEngine.readMemInfoKb()[0] / 1024;
            setLog("Limpiando RAM y cachés...");
            int killed = TurboEngine.killBackgroundApps(this, null);
            long[] cleaned = TurboEngine.cleanCachesAndJunk(this);
            try { Thread.sleep(450); } catch (InterruptedException ignored) {}
            long ramAfter = TurboEngine.readMemInfoKb()[0] / 1024;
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
            setLog("Aplicando stack TCP y Wi-Fi baja latencia...");
            int tweaks = TurboEngine.applyNativeOsTurbo(this, true);

            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm != null && wm.isWifiEnabled()) {
                appendLog("Refrescando enlace Wi-Fi...");
                wm.reassociate();
                try { Thread.sleep(2500); } catch (InterruptedException ignored) {}
            }

            appendLog("Midiendo ping y descarga real (2 MB)...");
            String p1 = TurboEngine.pingHost("1.1.1.1");
            String p8 = TurboEngine.pingHost("8.8.8.8");
            String speed = TurboEngine.runQuickDownloadTestMbps();

            String linkInfo = "Sin Wi-Fi";
            String bandHint = "";
            if (wm != null && wm.isWifiEnabled()) {
                WifiInfo wi = wm.getConnectionInfo();
                int freq = wi.getFrequency();
                String band = freq >= 4900 ? "5 GHz" : "2.4 GHz";
                linkInfo = wi.getLinkSpeed() + " Mbps (" + band + ", " + wi.getRssi() + " dBm)";
                if (freq > 0 && freq < 4900) {
                    bandHint = "\nNota: estás en 2.4 GHz; pasa a 5 GHz si tu router lo soporta.";
                }
            }

            String msg = "Turbo Wi-Fi completado\n"
                    + "────────────────────\n"
                    + "Enlace: " + linkInfo + "\n"
                    + "Descarga real: " + speed + "\n"
                    + "Ping 1.1.1.1: " + p1 + "\n"
                    + "Ping 8.8.8.8: " + p8 + "\n"
                    + "Stack TCP/Wi-Fi: " + (tweaks >= 0 ? "activo" : "pendiente ADB")
                    + bandHint;
            setLog(msg);
            mainHandler.post(this::refreshDashboard);
            setBusy(false);
        });
    }
}
