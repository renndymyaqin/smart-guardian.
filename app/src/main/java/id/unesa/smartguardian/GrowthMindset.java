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
    /** {pertanyaan, jawaban bertumbuh 1, jawaban bertumbuh 2, jawaban tetap, jawaban menghindar} */
    public static final String[][] QUESTIONS = {
            {"Kalau tugas terasa sulit, apa yang biasanya kamu pikirkan?", "Aku belum bisa, tapi bisa belajar", "Aku coba pecah jadi langkah kecil", "Aku memang tidak berbakat", "Nanti saja, buka HP dulu"},
            {"Tadi kamu lama di aplikasi ini. Menurutmu, kendali diri itu…", "Bisa dilatih sedikit demi sedikit", "Seperti otot, makin dilatih makin kuat", "Bawaan sejak lahir, susah diubah", "Tidak penting buatku"},
            {"Saat nilaimu jelek, langkah terbaik adalah…", "Cari tahu bagian yang salah lalu coba lagi", "Minta masukan guru atau teman", "Terima saja, memang segitu kemampuanku", "Lupakan dan scroll media sosial"},
            {"Teman lebih cepat paham pelajaran. Kamu berpikir…", "Aku bisa tanya caranya dan berlatih", "Kecepatan orang beda, yang penting aku maju", "Dia memang pintar, aku tidak", "Malas memikirkannya"},
            {"Kalau gagal menahan diri main HP hari ini, besok kamu…", "Coba strategi baru, misal HP di luar kamar", "Belajar dari jam berapa aku paling sering tergoda", "Pasti gagal lagi, percuma", "Tidak usah dipikirkan"},
            {"Kamu melihat video orang lain yang sukses. Reaksimu…", "Aku cari tahu proses dan usahanya", "Itu inspirasi untuk targetku sendiri", "Hidupku tidak akan seperti itu", "Scroll terus cari video lain"},
            {"Ada kritik pada tugasmu. Kamu memilih…", "Melihatnya sebagai petunjuk untuk memperbaiki", "Bertanya bagian mana yang bisa ditingkatkan", "Merasa diserang dan kesal", "Mengabaikannya"},
            {"Belajar materi baru yang susah itu…", "Kesempatan otak untuk tumbuh", "Wajar kalau awalnya bingung", "Tanda aku bukan orang pintar", "Lebih baik dihindari"},
            {"Kamu salah menjawab di depan kelas. Kamu berpikir…", "Salah itu bagian dari belajar", "Sekarang aku tahu jawaban yang benar", "Aku memalukan, tidak mau mencoba lagi", "Pura-pura tidak peduli"},
            {"Target belajar hari ini belum tercapai. Kamu…", "Menyusun ulang target yang lebih realistis", "Mencatat apa yang menghambat", "Merasa memang tidak mampu", "Membiarkan saja"},
            {"Saat merasa bosan, kebiasaan yang ingin kamu latih adalah…", "Jalan sebentar atau minum air dulu", "Mengerjakan satu hal kecil yang berguna", "Bosan itu pasti harus buka HP", "Rebahan sambil scroll sampai larut"},
            {"Usaha keras tapi hasil belum terlihat. Artinya…", "Prosesnya sedang berjalan, terus konsisten", "Mungkin strateginya perlu diganti", "Usaha itu sia-sia", "Lebih baik berhenti"},
            {"Temanmu mengajak belajar bareng tantangan baru. Kamu…", "Ikut, karena bisa belajar dari dia", "Mencoba walau belum yakin bisa", "Menolak karena takut terlihat bodoh", "Pura-pura sibuk main HP"},
            {"Kamu ingin jago menggambar/musik/olahraga. Yang paling menentukan adalah…", "Latihan rutin dan sabar", "Belajar dari kesalahan saat latihan", "Bakat sejak lahir", "Keberuntungan"},
            {"Konten media sosial membuatmu merasa kurang. Langkah sehat adalah…", "Ingat bahwa itu hanya potongan terbaik hidup orang", "Bandingkan diriku dengan diriku yang kemarin", "Aku memang selalu kalah dari orang lain", "Terus scroll sampai perasaan hilang"},
            {"Mengerjakan PR sambil membuka notifikasi membuat…", "Fokus terpecah, lebih baik notifikasi dimatikan dulu", "Aku bisa coba teknik 25 menit fokus", "Aku memang tidak bisa fokus", "Tidak apa-apa, sudah biasa"},
            {"Saat gagal ujian, kalimat yang tepat untuk dirimu adalah…", "Aku belum menguasainya, belum", "Aku bisa belajar dengan cara berbeda", "Aku bodoh", "Aku tidak peduli"},
            {"Kamu baru saja menahan diri tidak membuka aplikasi. Itu berarti…", "Kendali diriku sedang tumbuh", "Aku bisa melakukannya lagi lain kali", "Cuma kebetulan", "Tidak berarti apa-apa"},
            {"Kalau ada pelajaran yang tidak kamu sukai, kamu…", "Mencari sisi menarik dari pelajaran itu", "Meminta cara belajar yang berbeda", "Menganggap aku memang tidak bisa", "Menghindarinya terus"},
            {"Orang yang hebat menurutmu adalah orang yang…", "Terus belajar dan tidak takut salah", "Mau mencoba lagi setelah gagal", "Lahir dengan bakat", "Selalu beruntung"},
            {"Ketika sedang malas, kalimat apa yang membantumu?", "Mulai lima menit saja dulu", "Satu langkah kecil lebih baik dari tidak sama sekali", "Aku memang pemalas", "Nanti juga ada waktu"},
            {"Waktu malam sebaiknya dipakai untuk…", "Istirahat cukup supaya otak siap belajar", "Merencanakan hal baik untuk besok", "Scroll sampai mengantuk", "Main game sampai tengah malam"},
            {"Kamu kalah lomba. Pikiran yang paling membantu adalah…", "Aku dapat pengalaman dan bahan perbaikan", "Aku bisa lihat karya pemenang untuk belajar", "Aku tidak akan pernah menang", "Lomba itu tidak adil"},
            {"Kalau kamu belum paham penjelasan guru, kamu…", "Bertanya atau mencari sumber lain", "Mencoba menjelaskan ulang dengan kata sendiri", "Diam karena merasa bodoh", "Menyalin jawaban teman"},
            {"Menurutmu, kecerdasan itu…", "Bisa berkembang lewat belajar", "Tumbuh saat menghadapi tantangan", "Sudah tetap sejak lahir", "Tidak bisa diubah apa pun"},
            {"Melihat video yang bikin emosi, langkah yang tepat adalah…", "Berhenti dan cari konten yang bermanfaat", "Tarik napas dulu sebelum berkomentar", "Ikut marah di kolom komentar", "Terus menonton video serupa"},
            {"Kamu merasa capek setelah lama di HP. Kamu…", "Istirahatkan mata dan bergerak sebentar", "Ganti dengan aktivitas di luar layar", "Tetap lanjut walau capek", "Tidur sambil memegang HP"},
            {"Hal yang membuatmu makin terampil adalah…", "Latihan yang disengaja dan rutin", "Umpan balik dari orang lain", "Menunggu bakat muncul sendiri", "Menonton orang lain saja"},
            {"Saat tantangan offline terasa berat, kamu…", "Mulai dari versi yang paling ringan", "Ajak teman atau keluarga menemani", "Bilang tidak mungkin bisa", "Kembali membuka HP"},
            {"Satu kebiasaan kecil yang bisa kamu ubah mulai hari ini adalah…", "Menaruh HP jauh saat belajar", "Menentukan jam bebas layar", "Tidak ada, aku memang begini", "Belum terpikir dan tidak mau"}
    };
    /** Indeks jawaban 1 dan 2 adalah jawaban bertumbuh. */
    public static boolean isGrowth(int idx) { return idx == 1 || idx == 2; }
    public static final String[] GROWTH_FEEDBACK = {
            "Tepat. Kemampuan tumbuh lewat usaha dan strategi.",
            "Itu pola pikir bertumbuh. Setiap jeda kecil adalah latihan kendali diri.",
            "Keren. Kamu memilih belajar dari keadaan, bukan menyerah padanya.",
            "Mantap. Langkah kecil yang konsisten membentuk kebiasaan besar.",
            "Benar. Otak membentuk jalur baru setiap kali kamu berlatih.",
            "Pilihan yang dewasa. Kamu sedang melatih kendali dirimu sendiri.",
            "Bagus. Gagal hari ini adalah bahan belajar untuk besok."
    };
    public static final String FIXED_FEEDBACK = "Wajar berpikir begitu saat lelah. Tapi otak berkembang setiap kali kita berlatih. Coba ganti dengan kata \"belum\".";
    public static final String AVOID_FEEDBACK = "Menghindar memang terasa nyaman sebentar, tapi tidak membuat kita tumbuh. Coba satu langkah kecil dulu.";

    public static String[] randomQuestion() { return QUESTIONS[new Random().nextInt(QUESTIONS.length)]; }

    public static final String[] MINDSET_CARDS = {
            "Fokus bukan soal menghindari dunia digital, tapi memasukinya dengan caramu sendiri.",
            "Kata \"belum\" mengubah \"aku tidak bisa\" menjadi \"aku sedang belajar\".",
            "Setiap kali kamu berhenti sejenak, kamu sedang melatih otot kendali diri.",
            "Kesalahan adalah data, bukan vonis.",
            "Kemajuan kecil yang konsisten mengalahkan semangat besar yang sesaat."
    };
}
