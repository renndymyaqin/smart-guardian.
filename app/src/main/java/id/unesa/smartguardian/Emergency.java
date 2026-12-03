package id.unesa.smartguardian;

import android.content.Context;

/**
 * Kuota "buka darurat" harian, dihitung dari parameter model pada artikel Smart Guardian
 * (Briliant 11(4), 2026):
 *  - Penyimpangan dihitung di atas persentil ke-90 baseline 14 hari → ruang toleransi = 10% teratas.
 *    Maka total waktu darurat per hari = 10% dari batas harian yang disepakati (min 2, maks 15 menit).
 *  - Keluaran sistem berupa tingkat intervensi 0–3 → buka darurat paling banyak 3 kali sehari.
 *  - Sebelum membuka, pengguna menjalani jeda mindfulness satu menit (60 detik).
 *  - Satu kali buka paling lama 5 menit (atau sisa kuota bila lebih kecil).
 * Setelah kuota menit atau jumlah kali habis, aplikasi tidak bisa dibuka sama sekali sampai besok,
 * termasuk dengan PIN — sesuai prinsip "tidak mengunci tanpa kesepakatan": batas ini disepakati di awal.
 */
public final class Emergency {
    private Emergency() {}
    public static final double TAIL = 0.10;
    public static final int MAX_TIMES = 3, MIN_Q = 2, MAX_Q = 15, SESSION = 5, MINDFUL_SEC = 60;

    public static int quotaMin(int limitMin) {
        return Math.max(MIN_Q, Math.min(MAX_Q, (int) Math.ceil(limitMin * TAIL)));
    }
    public static int usedMin(Context c, String pkg) { return Store.p(c).getInt("em" + Store.today() + "_" + pkg, 0); }
    public static int count(Context c, String pkg) { return Store.p(c).getInt("ec" + Store.today() + "_" + pkg, 0); }
    public static int leftMin(Context c, String pkg, int limitMin) { return Math.max(0, quotaMin(limitMin) - usedMin(c, pkg)); }
    public static int leftTimes(Context c, String pkg) { return Math.max(0, MAX_TIMES - count(c, pkg)); }
    public static boolean exhausted(Context c, String pkg, int limitMin) { return leftMin(c, pkg, limitMin) <= 0 || leftTimes(c, pkg) <= 0; }

    /** Catat satu kali buka darurat; kembalikan lama (menit) yang diberikan. */
    public static int grant(Context c, String pkg, int limitMin) {
        int m = Math.min(SESSION, leftMin(c, pkg, limitMin));
        if (m <= 0 || leftTimes(c, pkg) <= 0) return 0;
        Store.p(c).edit().putInt("em" + Store.today() + "_" + pkg, usedMin(c, pkg) + m)
                .putInt("ec" + Store.today() + "_" + pkg, count(c, pkg) + 1).apply();
        return m;
    }

    public static String rule(int limitMin) {
        int q = quotaMin(limitMin);
        return "Batas " + limitMin + " mnt → kuota darurat " + q + " mnt/hari (10% di atas persentil ke-90), maks " + MAX_TIMES
                + " kali, " + SESSION + " mnt sekali buka, didahului jeda napas 1 menit.";
    }
}
