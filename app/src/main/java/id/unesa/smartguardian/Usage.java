package id.unesa.smartguardian;

import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.os.PowerManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Process;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Membaca statistik pemakaian aplikasi dari Android (hanya di perangkat). */
public final class Usage {
    private Usage() {}

    public static boolean granted(Context c) {
        AppOpsManager ops = (AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE);
        return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.getPackageName()) == AppOpsManager.MODE_ALLOWED;
    }

    public static long startOfDay() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    /** Waktu layar per aplikasi hari ini (ms), dihitung dari event buka/tutup aplikasi. */
    public static Map<String, Long> today(Context c) {
        Map<String, Long> out = new HashMap<>();
        if (!granted(c)) return out;
        UsageStatsManager usm = (UsageStatsManager) c.getSystemService(Context.USAGE_STATS_SERVICE);
        long now = System.currentTimeMillis(), from = startOfDay();
        UsageEvents ev = usm.queryEvents(from, now);
        UsageEvents.Event e = new UsageEvents.Event();
        FgTracker tr = new FgTracker();
        long since = from;
        while (ev.hasNextEvent()) {
            ev.getNextEvent(e);
            String cur = tr.current();
            if (cur != null) out.put(cur, out.getOrDefault(cur, 0L) + Math.max(0, e.getTimeStamp() - since));
            since = e.getTimeStamp();
            tr.feed(e);
        }
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        boolean on = pm == null || pm.isInteractive();
        if (tr.current() != null && on) out.put(tr.current(), out.getOrDefault(tr.current(), 0L) + Math.max(0, now - since));
        // cadangan bila event kosong
        if (out.isEmpty()) {
            List<UsageStats> l = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, from, now);
            if (l != null) for (UsageStats s : l) if (s.getTotalTimeInForeground() > 0) out.put(s.getPackageName(), s.getTotalTimeInForeground());
        }
        return out;
    }

    /** Jumlah layar dinyalakan hari ini (perkiraan berapa kali membuka HP). */
    public static int pickups(Context c) {
        if (!granted(c)) return 0;
        UsageStatsManager usm = (UsageStatsManager) c.getSystemService(Context.USAGE_STATS_SERVICE);
        UsageEvents ev = usm.queryEvents(startOfDay(), System.currentTimeMillis());
        UsageEvents.Event e = new UsageEvents.Event();
        int n = 0;
        while (ev.hasNextEvent()) { ev.getNextEvent(e); if (e.getEventType() == 15 /* SCREEN_INTERACTIVE */) n++; }
        return n;
    }

    public static Set<String> launchers(Context c) {
        Set<String> s = new HashSet<>();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo ri : c.getPackageManager().queryIntentActivities(i, 0)) s.add(ri.activityInfo.packageName);
        return s;
    }

    public static List<ResolveInfo> launcherApps(Context c) {
        PackageManager pm = c.getPackageManager();
        List<ResolveInfo> list = new ArrayList<>(pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0));
        list.sort((a, b) -> String.valueOf(a.loadLabel(pm)).compareToIgnoreCase(String.valueOf(b.loadLabel(pm))));
        return list;
    }

    public static String label(Context c, String pkg) {
        try {
            PackageManager pm = c.getPackageManager();
            return String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)));
        } catch (Exception e) { return pkg; }
    }

    /** Kategori kasar untuk keseimbangan digital. */
    public static String category(String pkg) {
        String p = pkg.toLowerCase();
        if (p.contains("tiktok") || p.contains("musically") || p.contains("instagram") || p.contains("facebook") || p.contains("twitter")
                || p.contains("youtube") || p.contains("snapchat") || p.contains("game") || p.contains("mobile.legends") || p.contains("moonton")
                || p.contains("tencent") || p.contains("netflix") || p.contains("shopee") || p.contains("reddit")) return "Refleks";
        if (p.contains("classroom") || p.contains("docs") || p.contains("quizizz") || p.contains("duolingo") || p.contains("ruangguru")
                || p.contains("zenius") || p.contains("brainly") || p.contains("office") || p.contains("pdf") || p.contains("wikipedia") || p.contains("notion")) return "Belajar";
        if (p.contains("canva") || p.contains("capcut") || p.contains("camera") || p.contains("photo") || p.contains("draw") || p.contains("music") || p.contains("spotify")) return "Kreatif";
        return "Lainnya";
    }

    /** Total waktu di depan layar untuk sekumpulan aplikasi pada satu hari (mundur n hari dari hari ini). */
    public static long dayTotal(Context c, int daysAgo, java.util.Set<String> pkgs) {
        if (!granted(c)) return 0;
        java.util.Calendar k = java.util.Calendar.getInstance();
        k.set(java.util.Calendar.HOUR_OF_DAY, 0); k.set(java.util.Calendar.MINUTE, 0); k.set(java.util.Calendar.SECOND, 0); k.set(java.util.Calendar.MILLISECOND, 0);
        k.add(java.util.Calendar.DAY_OF_YEAR, -daysAgo);
        long s = k.getTimeInMillis(), e = s + 86_400_000L;
        if (daysAgo == 0) { long t = 0; for (java.util.Map.Entry<String, Long> x : today(c).entrySet()) if (pkgs == null || pkgs.contains(x.getKey())) t += x.getValue(); return t; }
        UsageStatsManager usm = (UsageStatsManager) c.getSystemService(Context.USAGE_STATS_SERVICE);
        long t = 0;
        for (android.app.usage.UsageStats u : usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, s, e)) {
            if (u.getFirstTimeStamp() < s - 3_600_000L || u.getFirstTimeStamp() >= e) continue;
            if (pkgs == null || pkgs.contains(u.getPackageName())) t += u.getTotalTimeInForeground();
        }
        return t;
    }
}
