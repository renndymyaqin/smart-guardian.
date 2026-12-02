package id.unesa.smartguardian;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Pendeteksi pola pikir sederhana berbasis kata kunci (bahasa Indonesia sehari-hari).
 * Mengenali ungkapan pola pikir tetap dan bertumbuh, lalu memberi kalimat pengganti.
 * Ini alat refleksi, bukan alat diagnosis.
 */
public final class GrowthMindset {
    private GrowthMindset() {}

    public static final class Result {
        public int score;               // -100..100
        public String label;            // Bertumbuh / Campuran / Cenderung tetap / Netral
        public final List<String> growth = new ArrayList<>();
        public final List<String> fixed = new ArrayList<>();
        public final List<String> reframes = new ArrayList<>();
        public String feedback;
    }

    // ungkapan pola pikir tetap -> kalimat pengganti bertumbuh
    private static final String[][] FIXED = {
            {"memang bodoh", "Aku belum paham, dan bisa belajar pelan-pelan."},
            {"aku bodoh", "Aku belum paham bagian ini. Apa yang bisa kupelajari dulu?"},
            {"tidak berbakat", "Kemampuan tumbuh lewat latihan, bukan bawaan lahir."},
            {"bukan bakatku", "Ini belum jadi keahlianku. Dengan latihan, bisa berkembang."},
            {"nggak berbakat", "Kemampuan tumbuh lewat latihan, bukan bawaan lahir."},
            {"tidak bisa", "Aku BELUM bisa. Strategi apa yang bisa kucoba?"},
            {"nggak bisa", "Aku BELUM bisa. Strategi apa yang bisa kucoba?"},
            {"gak bisa", "Aku BELUM bisa. Strategi apa yang bisa kucoba?"},
            {"ga bisa", "Aku BELUM bisa. Strategi apa yang bisa kucoba?"},
            {"tidak mampu", "Aku sedang membangun kemampuan ini sedikit demi sedikit."},
            {"percuma", "Usaha kecil tetap menambah kemajuan."},
            {"menyerah", "Boleh istirahat dulu, lalu coba lagi dengan cara berbeda."},
            {"aku gagal", "Aku belum berhasil kali ini. Apa pelajaran dari kesalahan ini?"},
            {"selalu gagal", "Aku belum berhasil kali ini. Apa yang bisa kuubah?"},
            {"tidak akan pernah", "Mungkin belum sekarang, tapi bisa dengan latihan."},
            {"mustahil", "Ini sulit, dan yang sulit bisa dipecah jadi langkah kecil."},
            {"dari sananya", "Otak berkembang setiap kali kita berlatih."},
            {"terlalu sulit", "Ini menantang. Bagian mana yang bisa kumulai dulu?"},
            {"terlalu susah", "Ini menantang. Bagian mana yang bisa kumulai dulu?"},
            {"malas banget", "Wajar merasa lelah. Coba mulai 5 menit saja."},
            {"pasti salah", "Salah adalah bagian dari belajar."},
            {"orang pintar saja", "Orang pintar juga berlatih. Aku pun bisa berlatih."}
    };
    private static final String[] GROWTH = {
            "belum", "belajar", "mencoba", "coba lagi", "berlatih", "latihan", "berusaha", "usaha", "strategi",
            "perbaiki", "memperbaiki", "berkembang", "tantangan", "dari kesalahan", "bertanya", "minta bantuan",
            "progres", "kemajuan", "sedikit demi sedikit", "pelan-pelan", "lebih baik", "pantang menyerah",
            "tidak menyerah", "evaluasi", "fokus", "konsisten", "semangat", "bisa kalau", "pasti bisa", "terus mencoba"
    };

    public static Result analyze(String raw) {
        Result r = new Result();
        String t = " " + raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s-]", " ").replaceAll("\\s+", " ") + " ";
        int f = 0, g = 0;
        for (String[] fx : FIXED) {
            String k = fx[0];
            // "belum bisa" atau "bukan tidak bisa" tidak dihitung sebagai pola pikir tetap
            if (t.contains(" " + k)) {
                if (k.endsWith("bisa") && t.contains("belum bisa")) continue;
                f++;
                if (!r.fixed.contains(k)) { r.fixed.add(k); if (!r.reframes.contains(fx[1])) r.reframes.add(fx[1]); }
            }
        }
        for (String k : GROWTH) {
            if (t.contains(" " + k)) { g++; if (!r.growth.contains(k)) r.growth.add(k); }
        }
        if (f == 0 && g == 0) { r.score = 0; r.label = "Netral"; }
        else { r.score = Math.round(100f * (g - f) / (g + f)); r.label = r.score >= 40 ? "Bertumbuh" : r.score > -40 ? "Campuran" : "Cenderung tetap"; }
        switch (r.label) {
            case "Bertumbuh": r.feedback = "Kalimatmu menunjukkan pola pikir bertumbuh. Kamu melihat kemampuan sebagai sesuatu yang bisa dilatih."; break;
            case "Campuran": r.feedback = "Ada semangat belajar, tapi juga ada kalimat yang menutup peluang. Coba ganti kalimat itu dengan versi di bawah."; break;
            case "Cenderung tetap": r.feedback = "Kalimatmu terdengar seperti kemampuan tidak bisa berubah. Itu wajar saat lelah. Coba baca kalimat pengganti di bawah."; break;
            default: r.feedback = "Belum ada kata kunci pola pikir. Coba ceritakan apa yang sulit dan apa yang akan kamu coba berikutnya.";
        }
        return r;
    }

    /** Bank pertanyaan pola pikir untuk layar jeda. Opsi indeks 0 adalah jawaban bertumbuh. */
    public static final String[][] QUESTIONS = {
            {"Kalau tugas terasa sulit, apa yang biasanya kamu pikirkan?", "Aku belum bisa, tapi bisa belajar", "Aku memang tidak berbakat", "Nanti saja, buka HP dulu"},
            {"Tadi kamu lama di aplikasi ini. Menurutmu, kendali diri itu…", "Bisa dilatih sedikit demi sedikit", "Bawaan sejak lahir, susah diubah", "Tidak penting buatku"},
            {"Saat nilaimu jelek, langkah terbaik adalah…", "Cari tahu bagian yang salah lalu coba lagi", "Terima saja, memang segitu kemampuanku", "Lupakan dan scroll media sosial"},
            {"Teman lebih cepat paham pelajaran. Kamu berpikir…", "Aku bisa tanya caranya dan berlatih", "Dia memang pintar, aku tidak", "Malas memikirkannya"},
            {"Kalau gagal menahan diri main HP hari ini, besok kamu…", "Coba strategi baru, misal HP di luar kamar", "Pasti gagal lagi, percuma", "Tidak usah dipikirkan"}
    };
    public static final String[] GROWTH_FEEDBACK = {
            "Tepat. Kemampuan tumbuh lewat usaha dan strategi.",
            "Itu pola pikir bertumbuh. Setiap jeda kecil adalah latihan kendali diri.",
            "Keren. Kamu memilih belajar dari keadaan, bukan menyerah padanya."
    };
    public static final String FIXED_FEEDBACK = "Wajar berpikir begitu saat lelah. Tapi otak berkembang setiap kali kita berlatih. Coba ganti dengan kata \"belum\".";

    public static String[] randomQuestion() { return QUESTIONS[new Random().nextInt(QUESTIONS.length)]; }

    public static final String[] MINDSET_CARDS = {
            "Fokus bukan soal menghindari dunia digital, tapi memasukinya dengan caramu sendiri.",
            "Kata \"belum\" mengubah \"aku tidak bisa\" menjadi \"aku sedang belajar\".",
            "Setiap kali kamu berhenti sejenak, kamu sedang melatih otot kendali diri.",
            "Kesalahan adalah data, bukan vonis.",
            "Kemajuan kecil yang konsisten mengalahkan semangat besar yang sesaat."
    };
}
