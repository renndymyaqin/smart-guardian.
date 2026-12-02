package id.unesa.smartguardian;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Penyimpanan lokal sederhana. Semua data tetap di ponsel. */
public final class Store {
    private static final String NAME = "smart_guardian";
    private Store() {}

    public static SharedPreferences p(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static Set<String> blocked(Context c) {
        return new HashSet<>(p(c).getStringSet("blocked", new HashSet<>()));
    }

    public static void setBlocked(Context c, Set<String> s) {
        p(c).edit().putStringSet("blocked", new HashSet<>(s)).apply();
    }

    public static boolean demo(Context c) { return p(c).getBoolean("demo", true); }
    public static void setDemo(Context c, boolean v) { p(c).edit().putBoolean("demo", v).apply(); }

    public static boolean enabled(Context c) { return p(c).getBoolean("enabled", false); }
    public static void setEnabled(Context c, boolean v) { p(c).edit().putBoolean("enabled", v).apply(); }

    /** Lama jeda yang disepakati (menit). */
    public static int pauseMin(Context c) { return p(c).getInt("pauseMin", 5); }
    public static void setPauseMin(Context c, int v) { p(c).edit().putInt("pauseMin", v).apply(); }

    /** Ambang menit untuk tingkat 1, 2, 3. Mode demo: 1, 2, 3 menit. Mode normal: 40, 55, 70 menit. */
    public static long[] thresholdsMs(Context c) {
        if (demo(c)) return new long[]{60_000L, 120_000L, 180_000L};
        return new long[]{40 * 60_000L, 55 * 60_000L, 70 * 60_000L};
    }

    public static void inc(Context c, String key) {
        String day = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
        SharedPreferences sp = p(c);
        if (!day.equals(sp.getString("statDay", ""))) {
            sp.edit().putString("statDay", day).putInt("nudge", 0).putInt("pause", 0).putInt("lock", 0).putInt("breath", 0).apply();
        }
        sp.edit().putInt(key, sp.getInt(key, 0) + 1).apply();
    }

    public static int stat(Context c, String key) {
        String day = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
        if (!day.equals(p(c).getString("statDay", ""))) return 0;
        return p(c).getInt(key, 0);
    }

    public static void log(Context c, String msg) {
        String t = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        String old = p(c).getString("log", "");
        String all = t + "  " + msg + "\n" + old;
        if (all.length() > 4000) all = all.substring(0, 4000);
        p(c).edit().putString("log", all).apply();
    }

    public static String logText(Context c) { return p(c).getString("log", ""); }
}
