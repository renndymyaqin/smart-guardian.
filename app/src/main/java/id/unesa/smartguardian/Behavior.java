package id.unesa.smartguardian;

import android.content.Context;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Alat ukur perubahan perilaku (data objektif dari perangkat, tanpa isi konten).
 * Desain yang didukung: deret waktu terputus (interrupted time series) / single-case A-B:
 *  A = baseline (median pemakaian harian sebelum intervensi, dari riwayat Android ± 7 hari terakhir)
 *  B = intervensi (rekaman harian sejak Smart Guardian aktif)
 * Variabel harian: menit di aplikasi berbatas, pelanggaran, jawaban pola pikir, pemakaian fitur.
 */
public final class Behavior {
    private Behavior() {}

    /** Jenis kejadian yang dihitung sebagai pelanggaran (melewati batas atau perilaku berisiko). */
    public static final String[] VIOLATION = {"pause", "lock", "doom", "adult", "gamble", "strict", "media", "emergency"};
    public static final int GAME_INVITE_AT = 3;

    public static int violationsOn(Context c, String day) {
        int n = 0;
        for (String k : VIOLATION) n += Store.statOn(c, day, k);
        return n;
    }

    public static int violationsToday(Context c) { return violationsOn(c, Store.today()); }

    public static String day(int offset) {
        Calendar k = Calendar.getInstance();
        k.add(Calendar.DAY_OF_YEAR, offset);
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(k.getTime());
    }

    public static String pid(Context c) {
        String p = Store.p(c).getString("pid", "");
        if (p.isEmpty()) {
            String ch = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
            StringBuilder b = new StringBuilder("SG-");
            Random r = new Random();
            for (int i = 0; i < 6; i++) b.append(ch.charAt(r.nextInt(ch.length())));
            p = b.toString();
            Store.p(c).edit().putString("pid", p).apply();
        }
        return p;
    }

    public static String startDay(Context c) {
        String s = Store.p(c).getString("bStart", "");
        if (s.isEmpty()) { s = Store.today(); Store.p(c).edit().putString("bStart", s).apply(); }
        return s;
    }

    /** Menyimpan menit harian aplikasi berbatas untuk hari-hari yang belum tercatat (Android hanya menyimpan ± 1 minggu). */
    public static void snapshot(Context c) {
        if (!Usage.granted(c)) return;
        startDay(c);
        Set<String> lim = Store.limits(c).keySet();
        if (lim.isEmpty()) return;
        android.content.SharedPreferences.Editor e = Store.p(c).edit();
        for (int i = 1; i <= 6; i++) {
            String d = day(-i);
            if (d.compareTo(startDay(c)) < 0) continue;      // sebelum intervensi = baseline, bukan fase B
            if (Store.p(c).contains("dt_" + d)) continue;
            try { e.putInt("dt_" + d, (int) (Usage.dayTotal(c, i, lim) / 60_000L)); } catch (Exception ignored) {}
        }
        e.apply();
    }

    /** Menit hari itu (hari ini dihitung langsung). -1 bila tidak ada data. */
    public static int minutesOn(Context c, int offset) {
        if (offset == 0) {
            Set<String> lim = Store.limits(c).keySet();
            return lim.isEmpty() || !Usage.granted(c) ? -1 : (int) (Usage.dayTotal(c, 0, lim) / 60_000L);
        }
        return Store.p(c).getInt("dt_" + day(offset), -1);
    }

    public static int baseline(Context c) { return Store.p(c).getInt("baseMin", -1); }
    public static int baselineDays(Context c) { return Store.p(c).getInt("baseDays", 0); }

    public static int totalLimit(Context c) { int t = 0; for (int v : Store.limits(c).values()) t += v; return t; }

    /** Ringkasan per minggu sejak mulai: {minggu, rata-rata menit, hari patuh, hari tercatat, pelanggaran/hari×10, %growth}. */
    public static List<int[]> weekly(Context c) {
        List<int[]> out = new ArrayList<>();
        String start = startDay(c);
        int lim = totalLimit(c);
        int days = daysSince(start);
        for (int w = 0; w * 7 <= days && w < 12; w++) {
            int sum = 0, n = 0, ok = 0, viol = 0, g = 0, f = 0, dd = 0;
            for (int i = 0; i < 7; i++) {
                int idx = w * 7 + i;
                if (idx > days) break;
                int offset = idx - days;   // 0 = hari ini
                String d = day(offset);
                int m = minutesOn(c, offset);
                if (m >= 0) { sum += m; n++; if (lim > 0 && m <= lim) ok++; }
                viol += violationsOn(c, d);
                g += Store.statOn(c, d, "mG"); f += Store.statOn(c, d, "mF");
                dd++;
            }
            out.add(new int[]{w + 1, n == 0 ? -1 : Math.round(sum / (float) n), ok, n, dd == 0 ? 0 : Math.round(viol * 10f / dd), g + f == 0 ? -1 : Math.round(g * 100f / (g + f))});
        }
        return out;
    }

    public static int daysSince(String start) {
        try {
            SimpleDateFormat f = new SimpleDateFormat("yyyyMMdd", Locale.US);
            long a = f.parse(start).getTime(), b = f.parse(Store.today()).getTime();
            return (int) Math.max(0, Math.round((b - a) / 86_400_000.0));
        } catch (Exception e) { return 0; }
    }

    /** CSV harian untuk analisis (tanpa nama, tanpa isi konten). */
    public static String csv(Context c) {
        StringBuilder sb = new StringBuilder("kode,tanggal,fase,menit_aplikasi_berbatas,batas_total,pelanggaran,pengingat,jeda,kunci,doomscroll,konten_dewasa,buka_darurat,jawaban_bertumbuh,jawaban_tetap,jurnal,napas_tenang,tantangan_game_berhasil,tantangan_game_dicoba,tugas_selesai,undangan_game,undangan_diterima\n");
        String id = pid(c);
        int base = baseline(c);
        sb.append(id).append(",baseline,A,").append(base).append(',').append(totalLimit(c)).append(",,,,,,,,,,,,,,,,\n");
        int days = daysSince(startDay(c));
        for (int i = days; i >= 0; i--) {
            String d = day(-i);
            sb.append(id).append(',').append(d).append(",B,").append(minutesOn(c, -i)).append(',').append(totalLimit(c)).append(',')
                    .append(violationsOn(c, d)).append(',').append(Store.statOn(c, d, "nudge")).append(',').append(Store.statOn(c, d, "pause")).append(',')
                    .append(Store.statOn(c, d, "lock")).append(',').append(Store.statOn(c, d, "doom")).append(',').append(Store.statOn(c, d, "adult")).append(',')
                    .append(Store.statOn(c, d, "emergency")).append(',').append(Store.statOn(c, d, "mG")).append(',').append(Store.statOn(c, d, "mF")).append(',')
                    .append(Store.statOn(c, d, "journal")).append(',').append(Store.statOn(c, d, "breath")).append(',')
                    .append(Store.statOn(c, d, "jOk") + Store.statOn(c, d, "gMonster")).append(',')
                    .append(Store.statOn(c, d, "jOk") + Store.statOn(c, d, "jTry") + Store.statOn(c, d, "gMonster") + Store.statOn(c, d, "gMistake")).append(',')
                    .append(Store.statOn(c, d, "taskDone")).append(',').append(Store.statOn(c, d, "gInvite")).append(',').append(Store.statOn(c, d, "gInviteGo")).append('\n');
        }
        return sb.toString();
    }

    static int median(List<Integer> v) {
        if (v.isEmpty()) return -1;
        List<Integer> s = new ArrayList<>(v);
        Collections.sort(s);
        return s.get(s.size() / 2);
    }
}
