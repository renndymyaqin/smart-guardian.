package id.unesa.smartguardian;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Penyimpanan lokal. Semua data hanya ada di ponsel ini. */
public final class Store {
    private Store() {}

    public static SharedPreferences p(Context c) { return c.getSharedPreferences("smart_guardian", Context.MODE_PRIVATE); }

    public static String today() { return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date()); }

    // ---------- profil & onboarding ----------
    public static boolean onboarded(Context c) { return p(c).getBoolean("onboarded", false); }
    public static void setOnboarded(Context c, boolean v) { p(c).edit().putBoolean("onboarded", v).apply(); }
    public static String name(Context c) { return p(c).getString("name", "Kamu"); }
    public static void setName(Context c, String v) { p(c).edit().putString("name", v).apply(); }
    public static Set<String> goals(Context c) { return new HashSet<>(p(c).getStringSet("goals", new HashSet<>())); }
    public static void setGoals(Context c, Set<String> s) { p(c).edit().putStringSet("goals", new HashSet<>(s)).apply(); }

    /** Skor RIASEC 0-100 per tipe (R, I, A, S, E, C). */
    public static Map<String, Integer> riasec(Context c) {
        Map<String, Integer> m = new LinkedHashMap<>();
        try {
            JSONObject o = new JSONObject(p(c).getString("riasec", "{}"));
            for (String k : new String[]{"R", "I", "A", "S", "E", "C"}) m.put(k, o.optInt(k, 0));
        } catch (Exception e) { for (String k : new String[]{"R", "I", "A", "S", "E", "C"}) m.put(k, 0); }
        return m;
    }
    public static void setRiasec(Context c, Map<String, Integer> m) { p(c).edit().putString("riasec", new JSONObject(m).toString()).apply(); }

    // ---------- aturan pemakaian ----------
    public static boolean enabled(Context c) { return p(c).getBoolean("enabled", false); }
    public static void setEnabled(Context c, boolean v) { p(c).edit().putBoolean("enabled", v).apply(); }
    /** Jarak antar tingkat pengingat (menit). Bawaan 1 menit: tingkat 1, 2, 3 muncul di menit 1, 2, 3. */
    public static int step(Context c) { return p(c).getInt("step", 1); }
    public static void setStep(Context c, int v) { p(c).edit().putInt("step", v).apply(); }
    public static int pauseMin(Context c) { return p(c).getInt("pauseMin", 1); }
    public static void setPauseMin(Context c, int v) { p(c).edit().putInt("pauseMin", v).apply(); }
    public static String pin(Context c) { return p(c).getString("pin", ""); }
    public static void setPin(Context c, String v) { p(c).edit().putString("pin", v).apply(); }
    public static String agreedBy(Context c) { return p(c).getString("agreedBy", ""); }
    public static void setAgreed(Context c, String who) {
        p(c).edit().putString("agreedBy", who).putString("agreedAt", new SimpleDateFormat("d MMM yyyy", new Locale("id")).format(new Date())).apply();
    }
    /** Jendela waktu resmi untuk menghapus aplikasi / mematikan perlindungan (setelah PIN). */
    public static void allowUninstall(Context c, long ms) { p(c).edit().putLong("allowUntil", System.currentTimeMillis() + ms).apply(); }
    public static boolean uninstallAllowed(Context c) { return System.currentTimeMillis() < p(c).getLong("allowUntil", 0); }
    public static String agreedAt(Context c) { return p(c).getString("agreedAt", ""); }

    /** Batas harian per aplikasi, dalam menit. Kunci = nama paket. */
    public static Map<String, Integer> limits(Context c) {
        Map<String, Integer> m = new LinkedHashMap<>();
        try {
            JSONObject o = new JSONObject(p(c).getString("limits", "{}"));
            Iterator<String> it = o.keys();
            while (it.hasNext()) { String k = it.next(); m.put(k, o.getInt(k)); }
        } catch (Exception ignored) { }
        return m;
    }
    public static void setLimits(Context c, Map<String, Integer> m) { p(c).edit().putString("limits", new JSONObject(m).toString()).apply(); }

    /** Ambang pemakaian tanpa jeda untuk tingkat 1, 2, 3. */
    public static long[] tiersMs(Context c) {
        long s = step(c) * 60_000L;
        return new long[]{s, 2 * s, 3 * s};
    }

    // ---------- statistik harian ----------
    public static void inc(Context c, String key) { inc(c, key, 1); }
    public static void inc(Context c, String key, int by) {
        SharedPreferences sp = p(c);
        String k = "d" + today() + "_" + key;
        sp.edit().putInt(k, sp.getInt(k, 0) + by).apply();
    }
    public static int stat(Context c, String key) { return p(c).getInt("d" + today() + "_" + key, 0); }

    // ---------- XP & quest ----------
    public static int xp(Context c) { return p(c).getInt("xp", 0); }
    public static void addXp(Context c, int v) { p(c).edit().putInt("xp", xp(c) + v).apply(); }
    public static int level(Context c) { return 1 + xp(c) / 250; }
    public static String rank(int lvl) {
        String[] r = {"Focus Starter", "Focus Learner", "Focus Explorer", "Focus Artisan", "Focus Guardian", "Focus Mentor"};
        return r[Math.min(lvl - 1, r.length - 1)];
    }
    public static boolean claimed(Context c, String q) { return p(c).getBoolean("q" + today() + "_" + q, false); }
    public static void claim(Context c, String q, int xp) { p(c).edit().putBoolean("q" + today() + "_" + q, true).apply(); addXp(c, xp); }

    // ---------- pola pikir ----------
    public static void mindsetAnswer(Context c, boolean growth) {
        p(c).edit().putInt(growth ? "mGrowth" : "mFixed", p(c).getInt(growth ? "mGrowth" : "mFixed", 0) + 1).apply();
        inc(c, growth ? "mG" : "mF");   // per hari, untuk alat ukur perubahan
    }
    public static int mGrowth(Context c) { return p(c).getInt("mGrowth", 0); }
    public static int mFixed(Context c) { return p(c).getInt("mFixed", 0); }

    // ---------- jurnal ----------
    public static JSONArray journal(Context c) {
        try { return new JSONArray(p(c).getString("journal", "[]")); } catch (Exception e) { return new JSONArray(); }
    }
    public static void addJournal(Context c, String mood, String text, GrowthMindset.Result r) {
        addJournal(c, mood, text, r, "", false);
    }

    /** Jurnal + kondisi dari Teman Cerita. Hanya di perangkat; tidak pernah ditampilkan ke orang tua/guru. */
    public static void addJournal(Context c, String mood, String text, GrowthMindset.Result r, String cond, boolean heavy) {
        try {
            JSONArray a = journal(c);
            JSONObject o = new JSONObject();
            o.put("t", new SimpleDateFormat("d MMM, HH:mm", new Locale("id")).format(new Date()));
            o.put("day", today());
            o.put("mood", mood);
            o.put("text", text);
            o.put("score", r.score);
            o.put("label", r.label);
            if (!cond.isEmpty()) o.put("cond", cond);
            o.put("heavy", heavy);
            a.put(o);
            while (a.length() > 60) a.remove(0);
            p(c).edit().putString("journal", a.toString()).apply();
        } catch (Exception ignored) { }
    }

    // ---------- log ----------
    public static void log(Context c, String msg) {
        String t = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        String all = t + "  " + msg + "\n" + p(c).getString("log", "");
        if (all.length() > 5000) all = all.substring(0, 5000);
        p(c).edit().putString("log", all).apply();
    }
    public static String logText(Context c) { return p(c).getString("log", ""); }

    // ---------- filter konten & doomscrolling ----------
    public static boolean filterOn(Context c) { return p(c).getBoolean("filterOn", true); }
    public static void setFilterOn(Context c, boolean v) { p(c).edit().putBoolean("filterOn", v).apply(); }
    public static boolean dnsLocked(Context c) { return p(c).getBoolean("dnsLocked", false); }
    public static void setDnsLocked(Context c, boolean v) { p(c).edit().putBoolean("dnsLocked", v).apply(); }
    /** Pemblokiran otomatis seharian untuk aplikasi yang 2x terdeteksi konten dewasa. */
    public static boolean autoStrict(Context c, String pkg) { return p(c).getBoolean("as" + today() + "_" + pkg, false); }
    public static int adultHit(Context c, String pkg) {
        int n = p(c).getInt("ah" + today() + "_" + pkg, 0) + 1;
        p(c).edit().putInt("ah" + today() + "_" + pkg, n).apply();
        if (n >= 2) p(c).edit().putBoolean("as" + today() + "_" + pkg, true).apply();
        return n;
    }
    public static boolean strictOn(Context c) { return p(c).getBoolean("strictOn", false); }
    public static void setStrictOn(Context c, boolean v) { p(c).edit().putBoolean("strictOn", v).apply(); }
    /** Kunci video/foto layar penuh di X/Telegram/Reddit (aktif bawaan). */
    public static boolean mediaLock(Context c) { return p(c).getBoolean("mediaLock", true); }
    public static void setMediaLock(Context c, boolean v) { p(c).edit().putBoolean("mediaLock", v).apply(); }
    public static boolean doomOn(Context c) { return p(c).getBoolean("doomOn", true); }
    public static void setDoomOn(Context c, boolean v) { p(c).edit().putBoolean("doomOn", v).apply(); }
    /** Waktu konten positif hari ini per aplikasi (tidak memakan kuota harian). */
    public static long posMs(Context c, String pkg) { return p(c).getLong("pos" + today() + "_" + pkg, 0); }
    public static void addPosMs(Context c, String pkg, long ms) { p(c).edit().putLong("pos" + today() + "_" + pkg, posMs(c, pkg) + ms).apply(); }

    // ---------- tantangan offline ----------
    public static String chId(Context c) { return p(c).getString("chId", ""); }
    public static long chEnd(Context c) { return p(c).getLong("chEnd", 0); }
    public static boolean chRunning(Context c) { return !chId(c).isEmpty() && System.currentTimeMillis() < chEnd(c); }
    public static void startChallenge(Context c, String id, long ms) { p(c).edit().putString("chId", id).putLong("chEnd", System.currentTimeMillis() + ms).putLong("chStart", System.currentTimeMillis()).apply(); }
    public static long chStart(Context c) { return p(c).getLong("chStart", 0); }
    public static void stopChallenge(Context c) { p(c).edit().putString("chId", "").putLong("chEnd", 0).apply(); }

    // ---------- kenalan awal ----------
    public static String age(Context c) { return p(c).getString("age", ""); }
    public static void setAge(Context c, String v) { p(c).edit().putString("age", v).apply(); }
    public static Set<String> troubles(Context c) { return new HashSet<>(p(c).getStringSet("troubles", new HashSet<>())); }
    public static void setTroubles(Context c, Set<String> s) { p(c).edit().putStringSet("troubles", new HashSet<>(s)).apply(); }
    public static Set<String> uses(Context c) { return new HashSet<>(p(c).getStringSet("uses", new HashSet<>())); }
    public static void setUses(Context c, Set<String> s) { p(c).edit().putStringSet("uses", new HashSet<>(s)).apply(); }

    // ---------- jurnal pagi ----------
    public static boolean morningDone(Context c) { return p(c).getBoolean("mj" + today(), false); }
    public static void setMorningDone(Context c) { p(c).edit().putBoolean("mj" + today(), true).apply(); }
    public static boolean morningSnoozed(Context c) { return System.currentTimeMillis() < p(c).getLong("mjSnooze", 0); }
    public static void snoozeMorning(Context c, long ms) { p(c).edit().putLong("mjSnooze", System.currentTimeMillis() + ms).apply(); }
    /** Jam pagi: jurnal pagi ditawarkan pukul 04.00–13.59. */
    public static boolean morningWindow() { int h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY); return h >= 4 && h < 14; }
    public static boolean shouldAskMorning(Context c) { return onboarded(c) && morningWindow() && !morningDone(c) && !morningSnoozed(c); }

    // ---------- suara meditasi ----------
    public static String track(Context c) { return p(c).getString("track", "pad"); }
    public static void setTrack(Context c, String v) { p(c).edit().putString("track", v).apply(); }
    public static boolean soundOn(Context c) { return p(c).getBoolean("soundOn", true); }
    public static void setSoundOn(Context c, boolean v) { p(c).edit().putBoolean("soundOn", v).apply(); }

    /** Statistik harian pada tanggal tertentu (yyyyMMdd). */
    public static int statOn(Context c, String day, String key) { return p(c).getInt("d" + day + "_" + key, 0); }
}
