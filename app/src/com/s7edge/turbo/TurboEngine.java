package com.s7edge.turbo;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;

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

public final class TurboEngine {

    public static final String ADB_GRANT_CMD =
            "adb shell pm grant com.s7edge.turbo android.permission.WRITE_SECURE_SETTINGS";

    private static final String DOZE_AGGRESSIVE =
            "light_after_inactive_to=60000,light_pre_idle_to=60000,inactive_to=300000,sensing_to=0,locating_to=0,motion_inactive_to=60000";
    private static final String AM_TURBO =
            "max_cached_processes=16,background_settle_time=10000,bg_start_timeout=15000";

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

    private TurboEngine() {}

    public static boolean hasSecureSettingsPerm(Context ctx) {
        return ctx.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS")
                == PackageManager.PERMISSION_GRANTED;
    }

    public static long[] readMemInfoKb() {
        long total = 0, avail = 0;
        try (BufferedReader br = new BufferedReader(new FileReader("/proc/meminfo"))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith("MemTotal:")) total = parseKb(line);
                else if (line.startsWith("MemAvailable:")) avail = parseKb(line);
                if (total > 0 && avail > 0) break;
            }
        } catch (Exception ignored) {}
        return new long[]{avail, total};
    }

    private static long parseKb(String line) {
        String[] parts = line.trim().split("\\s+");
        if (parts.length >= 2) {
            try { return Long.parseLong(parts[1]); } catch (NumberFormatException ignored) {}
        }
        return 0;
    }

    public static long[] readStorageBytes() {
        StatFs sf = new StatFs(Environment.getDataDirectory().getPath());
        return new long[]{sf.getAvailableBytes(), sf.getTotalBytes()};
    }

    public static String readCpuMhzSummary() {
        String little = readFreqMhz("/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq");
        String big = readFreqMhz("/sys/devices/system/cpu/cpu4/cpufreq/scaling_cur_freq");
        if (little != null && big != null) return little + "/" + big + " MHz";
        if (little != null) return little + " MHz";
        return null;
    }

    private static String readFreqMhz(String path) {
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String s = br.readLine();
            if (s != null) return String.valueOf(Long.parseLong(s.trim()) / 1000);
        } catch (Exception ignored) {}
        return null;
    }

    public static int killBackgroundApps(Context ctx, String excludePkg) {
        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        if (am == null) return 0;
        PackageManager pm = ctx.getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(0);
        int count = 0;
        for (ApplicationInfo ai : apps) {
            String pkg = ai.packageName;
            if (KEEP_ALIVE_PKGS.contains(pkg)) continue;
            if (excludePkg != null && excludePkg.equals(pkg)) continue;
            if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0 &&
                    (pkg.startsWith("com.android.providers.") || pkg.startsWith("com.sec.ims"))) {
                continue;
            }
            try {
                am.killBackgroundProcesses(pkg);
                count++;
            } catch (Exception ignored) {}
        }
        System.gc();
        return count;
    }

    public static long[] cleanCachesAndJunk(Context ctx) {
        long bytesFreed = 0;
        long filesDeleted = 0;

        File androidData = new File(Environment.getExternalStorageDirectory(), "Android/data");
        if (androidData.exists() && androidData.isDirectory()) {
            File[] pkgDirs = androidData.listFiles();
            if (pkgDirs != null) {
                for (File pkgDir : pkgDirs) {
                    if (!pkgDir.isDirectory()) continue;
                    long[] r1 = deleteDirContents(new File(pkgDir, "cache"));
                    bytesFreed += r1[0]; filesDeleted += r1[1];
                    long[] r2 = deleteDirContents(new File(pkgDir, "code_cache"));
                    bytesFreed += r2[0]; filesDeleted += r2[1];
                }
            }
        }

        File thumbs = new File(Environment.getExternalStorageDirectory(), "DCIM/.thumbnails");
        if (thumbs.exists() && thumbs.isDirectory()) {
            long[] r3 = deleteDirContents(thumbs);
            bytesFreed += r3[0]; filesDeleted += r3[1];
        }

        long[] r4 = deleteDirContents(ctx.getCacheDir());
        bytesFreed += r4[0]; filesDeleted += r4[1];

        try {
            PackageManager pm = ctx.getPackageManager();
            Method m = pm.getClass().getMethod("freeStorageAndNotify", long.class,
                    Class.forName("android.content.pm.IPackageDataObserver"));
            m.invoke(pm, Long.MAX_VALUE, null);
        } catch (Exception ignored) {}

        return new long[]{bytesFreed, filesDeleted};
    }

    private static long[] deleteDirContents(File dir) {
        long bytes = 0, files = 0;
        if (dir == null || !dir.exists() || !dir.isDirectory()) return new long[]{0, 0};
        File[] children = dir.listFiles();
        if (children == null) return new long[]{0, 0};
        for (File f : children) {
            if (f.isDirectory()) {
                long[] sub = deleteDirContents(f);
                bytes += sub[0]; files += sub[1];
                f.delete();
            } else {
                long len = f.length();
                if (f.delete()) { bytes += len; files++; }
            }
        }
        return new long[]{bytes, files};
    }

    public static int applyNativeOsTurbo(Context ctx, boolean aggressiveOsProfile) {
        if (!hasSecureSettingsPerm(ctx)) return -1;
        int applied = 0;
        try {
            // Wi-Fi & TCP low-latency stack
            Settings.Global.putInt(ctx.getContentResolver(), "wifi_verbose_logging_enabled", 0); applied++;
            Settings.Global.putInt(ctx.getContentResolver(), "wifi_scan_always_enabled", 0); applied++;
            Settings.Global.putInt(ctx.getContentResolver(), "ble_scan_always_enabled", 0); applied++;
            Settings.Global.putInt(ctx.getContentResolver(), "wifi_wakeup_enabled", 0); applied++;
            Settings.Global.putInt(ctx.getContentResolver(), "wifi_networks_available_notification_on", 0); applied++;
            Settings.Global.putInt(ctx.getContentResolver(), "wifi_sleep_policy", 2); applied++;
            Settings.Global.putInt(ctx.getContentResolver(), "wifi_watchdog_poor_network_test_enabled", 0); applied++;
            Settings.Global.putInt(ctx.getContentResolver(), "mobile_data_always_on", 0); applied++;
            Settings.Global.putInt(ctx.getContentResolver(), "network_recommendations_enabled", 0); applied++;
            Settings.Global.putInt(ctx.getContentResolver(), "wifi_max_dhcp_retry_count", 3); applied++;
            Settings.Global.putInt(ctx.getContentResolver(), "tcp_default_init_rwnd", 60); applied++;

            // CPU, memory & touch responsiveness
            Settings.Global.putString(ctx.getContentResolver(), "restricted_device_performance", "0, 0"); applied++;
            Settings.Global.putInt(ctx.getContentResolver(), "send_action_app_error", 0); applied++;
            Settings.Secure.putInt(ctx.getContentResolver(), "send_action_app_error", 0); applied++;
            Settings.Global.putInt(ctx.getContentResolver(), "activity_starts_logging_enabled", 0); applied++;
            Settings.Global.putInt(ctx.getContentResolver(), "app_standby_enabled", 1); applied++;
            Settings.Secure.putInt(ctx.getContentResolver(), "long_press_timeout", 250); applied++;
            Settings.Secure.putInt(ctx.getContentResolver(), "multi_press_timeout", 250); applied++;
            Settings.Global.putInt(ctx.getContentResolver(), "edge_enable", 0); applied++;

            if (aggressiveOsProfile) {
                Settings.Global.putString(ctx.getContentResolver(), "device_idle_constants", DOZE_AGGRESSIVE); applied++;
                Settings.Global.putString(ctx.getContentResolver(), "activity_manager_constants", AM_TURBO); applied++;
            }
        } catch (Exception ignored) {}
        return applied;
    }

    public static boolean isAggressiveOsActive(Context ctx) {
        try {
            String am = Settings.Global.getString(ctx.getContentResolver(), "activity_manager_constants");
            return am != null && am.contains("max_cached_processes=16");
        } catch (Exception e) {
            return false;
        }
    }

    public static void setBalancedOsProfile(Context ctx) {
        if (!hasSecureSettingsPerm(ctx)) return;
        try {
            Settings.Global.putString(ctx.getContentResolver(), "device_idle_constants", null);
            Settings.Global.putString(ctx.getContentResolver(), "activity_manager_constants", null);
        } catch (Exception ignored) {}
    }

    public static String pingHost(String host) {
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"/system/bin/ping", "-c", "3", "-W", "2", host});
            BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line, rtt = null;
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

    public static String runQuickDownloadTestMbps() {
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
            return String.format(Locale.US, "%.1f Mbps", (total * 8.0) / (secs * 1_000_000.0));
        } catch (Exception e) {
            return "sin conexión";
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}

