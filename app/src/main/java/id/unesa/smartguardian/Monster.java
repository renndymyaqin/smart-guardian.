package id.unesa.smartguardian;

import android.app.Activity;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * "Kenali monstermu": saat pertama dipasang, aplikasi membaca riwayat pemakaian 14 hari,
 * menemukan aplikasi yang melewati ambang, lalu LANGSUNG memasang batas harian dan menyalakan penjaga.
 * Pengguna diberi tahu secara terbuka (bukan diminta memilih), karena banyak pengguna tidak pernah
 * menyalakan fitur blokir sendiri. Batas tetap bisa ditinjau di Aturan (dengan PIN pendamping bila ada).
 *
 * Aturan eksplisit:
 *  - baseline = data harian hingga 14 hari terakhir per aplikasi; hanya hari yang punya catatan (Android biasanya menyimpan ± 7 hari)
 *  - "monster" = aplikasi refleks (medsos/video/game/belanja) dengan median ≥ 30 menit/hari,
 *                atau aplikasi apa pun (kecuali belajar/kerja) dengan median ≥ 60 menit/hari
 *  - batas awal = 75% median (dibulatkan ke 5 menit), minimal 15 menit, maksimal 120 menit
 *    → dikurangi bertahap, bukan langsung dipotong habis
 */
public final class Monster {
    private Monster() {}

    public static final int DAYS = 14;
    public static final int REFLEX_MIN = 30, ANY_MIN = 60;
    public static final float CUT = 0.75f;

    public static final class Hit {
        public String pkg, label, cat;
        public int median, p90, limit;   // menit
        public double daysPerYear;
    }

    public static boolean done(Context c) { return Store.p(c).getBoolean("monsterDone", false); }

    /** Hari yang benar-benar punya data (Android umumnya hanya menyimpan data harian ± 7 hari). */
    static boolean[] dataDay = new boolean[DAYS];

    /** Pemakaian harian (menit) per aplikasi selama 14 hari terakhir, tanpa hari ini. */
    static Map<String, int[]> history(Context c) {
        Map<String, int[]> out = new HashMap<>();
        dataDay = new boolean[DAYS];
        if (!Usage.granted(c)) return out;
        UsageStatsManager usm = (UsageStatsManager) c.getSystemService(Context.USAGE_STATS_SERVICE);
        for (int d = 1; d <= DAYS; d++) {
            Calendar k = Calendar.getInstance();
            k.set(Calendar.HOUR_OF_DAY, 0); k.set(Calendar.MINUTE, 0); k.set(Calendar.SECOND, 0); k.set(Calendar.MILLISECOND, 0);
            k.add(Calendar.DAY_OF_YEAR, -d);
            long s = k.getTimeInMillis(), e = s + 86_400_000L;
            List<UsageStats> l = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, s, e);
            if (l == null) continue;
            Map<String, Long> day = new HashMap<>();
            for (UsageStats u : l) {
                if (u.getFirstTimeStamp() < s - 3_600_000L || u.getFirstTimeStamp() >= e) continue;
                day.put(u.getPackageName(), day.getOrDefault(u.getPackageName(), 0L) + u.getTotalTimeInForeground());
            }
            long dayTotal = 0;
            for (long v : day.values()) dayTotal += v;
            if (dayTotal > 60_000L) dataDay[d - 1] = true;
            for (Map.Entry<String, Long> x : day.entrySet()) {
                int[] arr = out.get(x.getKey());
                if (arr == null) out.put(x.getKey(), arr = new int[DAYS]);
                arr[d - 1] = (int) Math.min(1440, x.getValue() / 60_000L);
            }
        }
        return out;
    }

    /** Persentil hanya dari hari yang punya data, agar hari tanpa catatan tidak dihitung 0 menit. */
    static int pct(int[] v, double p) {
        int n = 0;
        for (int i = 0; i < v.length; i++) if (dataDay[i]) n++;
        int[] a = new int[Math.max(1, n)];
        int j = 0;
        for (int i = 0; i < v.length; i++) if (dataDay[i]) a[j++] = v[i];
        java.util.Arrays.sort(a);
        return a[(int) Math.round((a.length - 1) * p)];
    }

    public static List<Hit> scan(Context c) {
        List<Hit> hits = new ArrayList<>();
        Set<String> launch = Usage.launchers(c);
        String me = c.getPackageName();
        lastHistory = history(c);
        for (Map.Entry<String, int[]> e : lastHistory.entrySet()) {
            String pkg = e.getKey();
            if (pkg.equals(me) || !launch.contains(pkg) || pkg.contains("launcher") || pkg.contains("settings") || pkg.contains("dialer")
                    || pkg.contains("phone") || pkg.contains("contacts") || pkg.contains("camera") || pkg.contains("clock")) continue;
            String cat = Usage.category(pkg);
            if (cat.equals("Belajar")) continue;
            int med = pct(e.getValue(), 0.5);
            boolean monster = (cat.equals("Refleks") && med >= REFLEX_MIN) || med >= ANY_MIN;
            if (!monster) continue;
            Hit h = new Hit();
            h.pkg = pkg; h.cat = cat; h.label = Usage.label(c, pkg);
            h.median = med; h.p90 = pct(e.getValue(), 0.9);
            h.limit = Math.max(15, Math.min(120, Math.round(med * CUT / 5f) * 5));
            h.daysPerYear = med * 365.0 / 1440.0;
            hits.add(h);
        }
        Collections.sort(hits, (a, b) -> b.median - a.median);
        return hits.size() > 6 ? hits.subList(0, 6) : hits;
    }

    static Map<String, int[]> lastHistory = new HashMap<>();

    /** Memasang batas & menyalakan penjaga tanpa menunggu persetujuan per aplikasi. */
    public static void apply(Context c, List<Hit> hits) {
        Map<String, Integer> lim = new LinkedHashMap<>(Store.limits(c));
        for (Hit h : hits) if (!lim.containsKey(h.pkg)) lim.put(h.pkg, h.limit);
        Store.setLimits(c, lim);
        // Baseline (fase A) untuk alat ukur: median menit harian semua aplikasi berbatas, dari hari yang punya data
        if (!Store.p(c).contains("baseMin") && !lim.isEmpty()) {
            List<Integer> tot = new ArrayList<>();
            int nd = 0;
            for (int i = 0; i < DAYS; i++) {
                if (!dataDay[i]) continue;
                nd++;
                int t = 0;
                for (String pkg : lim.keySet()) { int[] a = lastHistory.get(pkg); if (a != null) t += a[i]; }
                tot.add(t);
            }
            if (nd > 0) Store.p(c).edit().putInt("baseMin", Behavior.median(tot)).putInt("baseDays", nd).putString("bStart", Store.today()).apply();
        }
        Store.p(c).edit().putBoolean("monsterDone", true).apply();
        if (!hits.isEmpty()) {
            Store.setEnabled(c, true);
            if (Perms.all(c)) {
                try { c.startForegroundService(new Intent(c, GuardService.class)); } catch (Exception ignored) {}
            }
            Store.log(c, "Batas otomatis dipasang untuk " + hits.size() + " aplikasi (monster waktu)");
        }
    }

    private static String hm(int min) {
        return min >= 60 ? (min / 60) + " jam " + (min % 60 > 0 ? (min % 60) + " menit" : "") : min + " menit";
    }

    // ------------------------------------------------------------------ tampilan

    /** Dipakai di onboarding dan saat izin baru diberikan. */
    public static void build(Activity a, LinearLayout c, Runnable next) {
        if (!Usage.granted(a)) {
            c.addView(Ui.hero(a, "Kenali monstermu", "Untuk menemukan aplikasi yang diam-diam menghabiskan waktumu, Smart Guardian perlu izin Akses Penggunaan.", R.drawable.il_doom, true));
            Button g = Ui.button(a, "Beri izin Akses Penggunaan", true);
            g.setOnClickListener(v -> { try { a.startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)); } catch (Exception ignored) {} });
            c.addView(g);
            Button s = Ui.button(a, "Nanti, saat izin sudah diberikan", false);
            s.setOnClickListener(v -> next.run());
            c.addView(s);
            return;
        }
        List<Hit> hits = scan(a);
        apply(a, hits);

        if (hits.isEmpty()) {
            c.addView(Ui.hero(a, "Belum ada monster", "Dari riwayat yang tersimpan di HP ini, tidak ada aplikasi yang melewati ambang. Smart Guardian akan tetap berjaga.", R.drawable.il_trophy, true));
            Button go = Ui.button(a, "Lanjut", true);
            go.setOnClickListener(v -> next.run());
            c.addView(go);
            return;
        }

        int total = 0;
        for (Hit h : hits) total += h.median;
        double yearDays = total * 365.0 / 1440.0;

        LinearLayout dark = Ui.column(a);
        dark.setBackground(Ui.round(Color.parseColor("#0B1220"), Ui.dp(a, 24)));
        int p = Ui.dp(a, 20);
        dark.setPadding(p, p, p, p);
        dark.addView(Ui.text(a, "MONSTER WAKTUMU", 12, Color.parseColor("#FCA5A5"), true));
        TextView big = Ui.text(a, hm(total), 40, Color.WHITE, true);
        dark.addView(big);
        dark.addView(Ui.text(a, "setiap hari habis di " + hits.size() + " aplikasi ini", 14, Color.parseColor("#CBD5E1"), false));
        TextView yr = Ui.text(a, "≈ " + Math.round(yearDays) + " hari penuh dalam setahun", 20, Color.parseColor("#FCA5A5"), true);
        yr.setPadding(0, Ui.dp(a, 12), 0, 0);
        dark.addView(yr);
        dark.addView(Ui.text(a, "Itu waktu yang bisa jadi " + Math.round(yearDays * 24 / 2) + " kali belajar 2 jam, atau " + Math.round(yearDays * 24 / 8) + " hari kerja penuh.", 13, Color.parseColor("#94A3B8"), false));
        c.addView(dark);
        dark.setAlpha(0f); dark.setScaleX(0.95f); dark.setScaleY(0.95f);
        dark.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(500).start();

        int nd = 0; for (boolean b : dataDay) if (b) nd++;
        c.addView(Ui.label(a, "YANG KAMI TEMUKAN (MEDIAN " + nd + " HARI TERCATAT)"));
        int i = 0;
        for (Hit h : hits) {
            LinearLayout k = Ui.card(a);
            LinearLayout r = Ui.row(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            TextView name = Ui.text(a, h.label, 16, Ui.NAVY, true);
            r.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView tag = Ui.text(a, "Dibatasi " + h.limit + " mnt", 12, Color.WHITE, true);
            tag.setBackground(Ui.round(Ui.WARN, Ui.dp(a, 12)));
            tag.setPadding(Ui.dp(a, 10), Ui.dp(a, 4), Ui.dp(a, 10), Ui.dp(a, 4));
            r.addView(tag);
            k.addView(r);
            k.addView(Ui.text(a, "Biasanya " + hm(h.median) + "/hari · hari terberat " + hm(h.p90) + " · ≈ " + Math.round(h.daysPerYear) + " hari/tahun", 13, Ui.MUTED, false));
            k.addView(Ui.bar(a, Math.min(1f, h.median / 240f), Ui.WARN));
            c.addView(k);
            k.setAlpha(0f); k.setTranslationY(Ui.dp(a, 16));
            k.animate().alpha(1f).translationY(0).setStartDelay(400 + i++ * 120L).setDuration(300).start();
        }

        LinearLayout info = Ui.card(a);
        info.addView(Ui.text(a, "Penjaga sudah aktif", 16, Ui.OK, true));
        info.addView(Ui.text(a, "Banyak orang tahu harus membatasi HP, tapi tidak pernah sempat menyalakan fiturnya. Jadi Smart Guardian langsung memasang batas di atas, mulai hari ini. "
                + "Batasnya 75% dari kebiasaanmu sekarang, jadi berkurang pelan-pelan, bukan dipotong habis.", 13.5f, Ui.NAVY, false));
        info.addView(Ui.text(a, "Kamu tetap bisa meninjau batas di menu Aturan. Kalau ada pendamping, perubahan butuh PIN-nya.", 12.5f, Ui.MUTED, false));
        c.addView(info);

        Button go = Ui.button(a, "Aku siap menjinakkan monsterku", true);
        go.setOnClickListener(v -> next.run());
        c.addView(go);
        if (!Perms.all(a)) {
            TextView w = Ui.text(a, "Satu langkah lagi: berikan izin tampil di atas aplikasi dan notifikasi agar pemblokiran bisa berjalan.", 12.5f, Ui.WARN, true);
            w.setPadding(0, Ui.dp(a, 8), 0, 0);
            c.addView(w);
        }
    }
}
