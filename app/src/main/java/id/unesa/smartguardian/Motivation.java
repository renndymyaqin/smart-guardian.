package id.unesa.smartguardian;

import android.content.Context;

import java.util.Calendar;

/**
 * Pesan motivasi yang menyentuh, dipasangkan dengan adegan sinematik.
 * Ditulis personal (menyapa nama), hangat, dan berorientasi growth mindset:
 * menghargai proses, kata "belum", dan keberanian untuk berhenti sejenak.
 */
public final class Motivation {
    private Motivation() {}

    /** {gambar, kalimat utama, kalimat pendukung} — {n} diganti nama pengguna. */
    static final Object[][] DAILY = {
            {R.drawable.cine_fajar, "Hari ini belum tertulis, {n}. Kamu yang memegang penanya.", "Mulai dari satu langkah kecil. Itu sudah cukup."},
            {R.drawable.cine_tunas, "Tunas tidak pernah terburu-buru, tapi ia tidak pernah berhenti tumbuh.", "Kata “belum” adalah janji, bukan kegagalan."},
            {R.drawable.cine_pendaki, "Puncak tidak didaki dalam sehari. Ia didaki satu langkah setiap hari.", "Lihat seberapa jauh kamu sudah berjalan, {n}."},
            {R.drawable.cine_senja, "Berhenti sejenak bukan kalah. Matahari pun beristirahat.", "Dunia nyata sedang menunggumu."},
            {R.drawable.cine_hutan, "Tenang bukan tempat yang dicari. Ia napas yang kamu pilih.", "Tarik napas pelan. Kamu aman di sini."},
            {R.drawable.cine_bintang, "Bintang hanya terlihat saat layar dimatikan.", "Istirahatlah, {n}. Besok kamu tumbuh lagi."}
    };

    public static String fill(Context c, String s) { return s.replace("{n}", Store.name(c)); }

    public static Object[] today() { return DAILY[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % DAILY.length]; }

    /** Pesan untuk kartu jeda/blokir sesuai kejadian. {gambar, label, kalimat, pendukung} */
    public static Object[] forEvent(String icon) {
        switch (icon) {
            case "🌱": return new Object[]{R.drawable.cine_tunas, "PENGINGAT LEMBUT", "Kamu tidak sedang dilarang. Kamu sedang belajar memilih.", "Satu jeda kecil menumbuhkan kendali diri."};
            case "🧭": case "⏸": return new Object[]{R.drawable.cine_senja, "WAKTUNYA JEDA", "Berhenti sejenak bukan kalah. Matahari pun beristirahat.", "Layar akan tetap ada. Momen ini tidak."};
            case "🔒": return new Object[]{R.drawable.cine_bintang, "BATAS HARI INI", "Layar sudah cukup hari ini. Sisa harimu milik hal yang kamu niatkan.", "Ketuk tugasmu di bawah untuk mulai dari langkah kecil."};
            case "🌀": return new Object[]{R.drawable.cine_hutan, "SEJENAK SAJA", "Scroll tanpa arah melelahkan pikiran yang sebenarnya hebat.", "Ayo isi dengan hal yang membuatmu tumbuh."};
            case "⛔": case "🚫": return new Object[]{R.drawable.cine_fajar, "KAMU BERHARGA", "Perhatianmu terlalu berharga untuk konten yang merampasnya.", "Pilih hal yang membuatmu bangga besok pagi."};
            case "☀️": return new Object[]{R.drawable.cine_fajar, "HARI BARU", "Hari ini belum tertulis. Kamu yang memegang penanya.", "Tulis satu niat kecil untuk dirimu."};
            case "🛡": return new Object[]{R.drawable.cine_pendaki, "INGAT ALASANMU", "Dulu kamu membuat janji ini untuk dirimu yang lebih baik.", "Pendaki yang lelah boleh istirahat, bukan berbalik."};
            default: return new Object[]{R.drawable.cine_pendaki, "TERUS MELANGKAH", "Tidak harus cepat. Yang penting tidak berhenti.", "Kamu sedang menuju versi terbaikmu."};
        }
    }

    /** Pesan setelah menjawab pertanyaan growth mindset. */
    public static Object[] afterAnswer(boolean growth) {
        return growth
                ? new Object[]{R.drawable.cine_tunas, "POLA PIKIR BERTUMBUH", "Begitulah tunas menembus tanah: pelan, tapi pasti.", "Jawabanmu barusan adalah bukti kamu sedang tumbuh."}
                : new Object[]{R.drawable.cine_pendaki, "TIDAK APA-APA", "Setiap pendaki pernah ingin berhenti. Yang hebat memilih satu langkah lagi.", "Coba ganti “aku tidak bisa” dengan “aku belum bisa”."};
    }
}
