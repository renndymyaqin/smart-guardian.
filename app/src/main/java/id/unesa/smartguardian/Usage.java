package id.unesa.smartguardian;

import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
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
        String cur = null; long since = 0;
        while (ev.hasNextEvent()) {
            ev.getNextEvent(e);
            int t = e.getEventType();
            if (t == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                if (cur != null) out.put(cur, out.getOrDefault(cur, 0L) + (e.getTimeStamp() - since));
                cur = e.getPackageName(); since = e.getTimeStamp();
            } else if ((t == UsageEvents.Event.MOVE_TO_BACKGROUND && e.getPackageName().equals(cur)) || t == 16 /* SCREEN_NON_INTERACTIVE */) {
                if (cur != null) out.put(cur, out.getOrDefault(cur, 0L) + (e.getTimeStamp() - since));
                cur = null;
            }
        }
        if (cur != null) out.put(cur, out.getOrDefault(cur, 0L) + (now - since));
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
}
