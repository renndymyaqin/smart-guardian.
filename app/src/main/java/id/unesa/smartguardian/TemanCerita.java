package id.unesa.smartguardian;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Teman Cerita: pendamping jurnal yang merespons sesuai kondisi pengguna.
 *
 * Berjalan sepenuhnya di perangkat (tanpa internet, tanpa mengirim tulisan ke server):
 *  1. normalisasi bahasa sehari-hari (gk/ga/ndak → tidak, bgt → banget, dst.)
 *  2. pengenalan kondisi dengan leksikon berbobot + penanganan negasi + intensitas
 *  3. pengenalan topik (sekolah, teman, keluarga, …) untuk mencerminkan cerita
 *  4. penyusunan respons bertahap: validasi → refleksi → langkah kecil
 *  5. jalur keselamatan: kata krisis selalu didahulukan dan diarahkan ke bantuan manusia.
 *
 * Bukan alat diagnosis dan bukan pengganti konselor/psikolog.
 */
public final class TemanCerita {
    private TemanCerita() {}

    public enum Cond {
        KRISIS("Butuh bantuan sekarang"), KEKERASAN("Tidak aman"), PERUNDUNGAN("Dirundung"),
        SEDIH("Sedih"), CEMAS("Cemas"), MARAH("Kesal"), LELAH("Lelah"), SEPI("Kesepian"),
        GAGAL("Kecewa pada diri"), SENANG("Senang"), NETRAL("Netral");
        public final String label;
        Cond(String l) { label = l; }
        public boolean heavy() { return this != SENANG && this != NETRAL; }
        public boolean safety() { return this == KRISIS || this == KEKERASAN; }
    }

    public static final class Reading {
        public Cond cond = Cond.NETRAL;
        public int intensity;           // 0 ringan, 1 sedang, 2 berat
        public String topic = "";       // mis. "sekolah", "teman"
        public String echo = "";        // potongan kalimat pengguna untuk dicerminkan
        public boolean plan;            // pengguna menyebut rencana/langkah
        public String need = "";        // DENGAR / TENANG / SOLUSI — apa yang diminta pengguna
        public boolean moodOnly;        // kondisi hanya dari pilihan perasaan, tulisannya tidak bermuatan emosi
        public String raw = "";         // tulisan terakhir pengguna
        public String act = "";         // tanggapan untuk kegiatan yang disebut (tidur, makan, teman, …)
        public Map<Cond, Integer> scores = new LinkedHashMap<>();
    }

    // ------------------------------------------------------------------ leksikon

    /** Frasa krisis: selalu memicu jalur keselamatan, apa pun skor lain. */
    private static final String[] KRISIS = {
            "bunuh diri", "ingin mati", "pengen mati", "pingin mati", "mau mati aja", "mati aja", "lebih baik mati",
            "mengakhiri hidup", "akhiri hidup", "tidak mau hidup", "tidak ingin hidup", "capek hidup", "lelah hidup",
            "menyakiti diri", "melukai diri", "nyakitin diri", "self harm", "selfharm", "cutting", "silet tangan",
            "tidak ada gunanya hidup", "hilang dari dunia", "menghilang selamanya", "tidak usah ada", "suicide", "kill myself",
            "want to die", "gantung diri", "loncat dari"
    };
    private static final String[] KEKERASAN = {
            "dipukul", "dipukuli", "ditampar", "ditendang", "dianiaya", "disiksa", "dilecehkan", "pelecehan", "dicabuli",
            "diancam", "disakiti", "kekerasan", "dikunci di", "tidak boleh pulang", "takut pulang", "dipaksa"
    };

    private static final Object[][] LEX = {
            {Cond.PERUNDUNGAN, new String[]{"dibully", "dirundung", "bully", "diejek", "diolok", "dikucilkan", "dijauhi", "dihina", "diledek",
                    "difitnah", "disebarin", "dipermalukan", "diomongin", "digosipin", "dijadikan bahan tertawaan"}},
            {Cond.SEDIH, new String[]{"sedih", "nangis", "menangis", "kecewa", "hancur", "patah hati", "putus", "kehilangan", "meninggal",
                    "sakit hati", "terluka", "galau", "down", "hampa", "kosong", "murung", "pilu", "terpuruk", "nyesek", "sesak", "hal buruk", "buruk banget"}},
            {Cond.CEMAS, new String[]{"cemas", "khawatir", "takut", "panik", "deg-degan", "gelisah", "overthinking", "kepikiran", "was-was",
                    "tegang", "stres", "stress", "tertekan", "ujian besok", "tidak bisa tidur", "susah tidur", "insecure"}},
            {Cond.MARAH, new String[]{"marah", "kesal", "kesel", "jengkel", "emosi", "benci", "muak", "dongkol", "sebel", "sebal", "geram", "bete", "bt"}},
            {Cond.LELAH, new String[]{"capek", "lelah", "letih", "ngantuk", "burnout", "kelelahan", "penat", "jenuh", "bosan", "tidak semangat",
                    "malas", "lemas", "kecapekan", "begadang", "kurang tidur"}},
            {Cond.SEPI, new String[]{"kesepian", "sendirian", "sepi", "tidak punya teman", "tidak ada yang peduli", "tidak dianggap", "diabaikan",
                    "tidak ada yang ngerti", "tidak ada yang mengerti", "sendiri terus", "terasing"}},
            {Cond.GAGAL, new String[]{"gagal", "nilai jelek", "nilaiku jelek", "remidi", "remedi", "tidak lulus", "bodoh", "malu", "tidak berguna",
                    "tidak becus", "mengecewakan", "payah", "salah terus", "kalah", "ditolak", "tidak diterima", "minder"}},
            {Cond.SENANG, new String[]{"senang", "bahagia", "gembira", "bangga", "bersyukur", "lega", "seru", "asik", "asyik", "berhasil", "menang",
                    "juara", "dapat nilai bagus", "nilai bagus", "excited", "semangat", "puas", "happy", "alhamdulillah"}}
    };

    private static final String[][] TOPICS = {
            {"sekolah", "sekolah", "kelas", "guru", "pelajaran", "ujian", "ulangan", "tugas", "pr ", "nilai", "remidi", "remedi", "belajar", "kuliah", "dosen", "skripsi"},
            {"teman", "teman", "temen", "sahabat", "geng", "circle", "kawan"},
            {"keluarga", "ayah", "ibu", "bapak", "mama", "papa", "orang tua", "ortu", "kakak", "adik", "keluarga", "rumah"},
            {"hubungan", "pacar", "doi", "gebetan", "crush", "putus", "mantan"},
            {"HP", "hp", "handphone", "game", "main game", "scroll", "tiktok", "instagram", "medsos", "sosmed", "youtube"},
            {"tubuh", "sakit", "badan", "pusing", "tidur", "makan"}
    };

    private static final String[] INTENS = {"banget", "sekali", "sangat", "parah", "terus", "selalu", "tidak kuat", "tidak tahan", "hancur",
            "pengen nyerah", "ingin menyerah", "setiap hari", "berhari-hari", "tidak sanggup", "capek banget"};
    private static final String[] PLAN = {"besok", "mau coba", "akan coba", "aku akan", "rencana", "nanti aku", "mau mulai", "ingin mencoba", "mau belajar"};
    private static final String[] NEG = {"tidak", "bukan", "belum", "jangan"};

    /** Kegiatan yang sering muncul sebagai jawaban singkat → tanggapan yang nyambung. */
    private static final String[][] ACTS = {
            {"Istirahat yang cukup memang bikin hati dan pikiran lebih ringan.", "tidur", "istirahat", "rebahan", "bobo"},
            {"Makan dengan tenang juga bentuk merawat diri.", "makan", "jajan", "sarapan"},
            {"Bergerak memang ampuh membuat pikiran segar.", "olahraga", "jalan", "lari", "main bola", "sepeda", "renang"},
            {"Teman yang tepat bisa membuat hari jauh lebih baik.", "teman", "sahabat", "temen"},
            {"Keluarga sering jadi tempat pulang yang paling hangat.", "keluarga", "ibu", "ayah", "mama", "papa", "adik", "kakak"},
            {"Usahamu itu ada artinya, sekecil apa pun.", "belajar", "tugas", "kerja", "latihan", "berusaha"},
            {"Hiburan secukupnya memang perlu untuk mengisi ulang energi.", "game", "main", "nonton", "musik", "lagu", "film", "youtube"},
            {"Ibadah memang bisa menenangkan hati.", "doa", "salat", "sholat", "shalat", "ngaji", "ibadah", "dzikir"}
    };

    private static final String[][] NEEDS = {
            {"DENGAR", "didengar", "dengerin", "dengarkan", "cerita aja", "curhat", "cuma ingin", "cuma mau"},
            {"TENANG", "tenang", "napas", "nafas", "rileks", "lebih baik"},
            {"SOLUSI", "cari jalan", "solusi", "gimana", "bagaimana", "harus apa", "bantu aku", "caranya"}
    };

    // ------------------------------------------------------------------ normalisasi

    static String norm(String raw) {
        String t = " " + raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s-]", " ").replaceAll("\\s+", " ") + " ";
        String[][] slang = {
                {" gk ", " tidak "}, {" ga ", " tidak "}, {" gak ", " tidak "}, {" nggak ", " tidak "}, {" ngga ", " tidak "}, {" enggak ", " tidak "},
                {" ndak ", " tidak "}, {" tak ", " tidak "}, {" g ", " tidak "}, {" kagak ", " tidak "}, {" bgt ", " banget "}, {" bngt ", " banget "},
                {" aq ", " aku "}, {" gw ", " aku "}, {" gue ", " aku "}, {" gua ", " aku "}, {" sy ", " saya "}, {" cape ", " capek "},
                {" pengen ", " pengen "}, {" pgn ", " pengen "}, {" pingin ", " pengen "}, {" sm ", " sama "}, {" yg ", " yang "},
                {" udh ", " sudah "}, {" udah ", " sudah "}, {" dah ", " sudah "}, {" tdk ", " tidak "}, {" org ", " orang "}, {" ortu ", " orang tua "},
                {" bete ", " bete "}, {" sedi ", " sedih "}, {" sdh ", " sudah "}, {" krn ", " karena "}, {" jd ", " jadi "}, {" lg ", " lagi "}
        };
        for (int k = 0; k < 2; k++) for (String[] s : slang) t = t.replace(s[0], s[1]);
        return t;
    }

    private static boolean negated(String t, int idx) {
        String before = t.substring(Math.max(0, idx - 12), idx);
        for (String n : NEG) if (before.contains(" " + n + " ")) return true;
        return false;
    }

    private static int count(String t, String w) {
        int n = 0, from = 0;
        String key = w.endsWith(" ") ? w : w;
        while (true) {
            int i = t.indexOf(key, from);
            if (i < 0) break;
            boolean startOk = i == 0 || !Character.isLetter(t.charAt(i - 1));
            if (startOk && !negated(t, i)) n++;
            from = i + key.length();
        }
        return n;
    }

    // ------------------------------------------------------------------ membaca kondisi

    public static Reading read(String raw, String mood) {
        Reading r = new Reading();
        String t = norm(raw);
        for (String k : KRISIS) if (t.contains(k)) { r.cond = Cond.KRISIS; r.intensity = 2; r.echo = echo(raw, k); return r; }
        for (String k : KEKERASAN) if (count(t, k) > 0) { r.cond = Cond.KEKERASAN; r.intensity = 2; r.echo = echo(raw, k); topic(r, t); return r; }

        r.raw = raw.trim();
        String hit = "";
        int best = 0, textSignal = 0;
        for (Object[] row : LEX) {
            Cond c = (Cond) row[0];
            int s = 0;
            for (String w : (String[]) row[1]) {
                int n = count(t, w);
                if (n > 0 && hit.isEmpty()) hit = w;
                s += n * (w.contains(" ") ? 3 : 2);
            }
            textSignal = Math.max(textSignal, s);
            s += moodBoost(mood, c);
            r.scores.put(c, s);
            if (s > best) { best = s; r.cond = c; }
        }
        // sapaan "tidak apa-apa" / "baik-baik saja" tanpa kata emosi lain → netral
        if (best <= 1) r.cond = Cond.NETRAL;
        // tulisan tanpa muatan emosi: kondisi hanya berasal dari pilihan perasaan → jangan menyimpulkan berlebihan
        r.moodOnly = textSignal == 0 && r.cond != Cond.NETRAL;
        for (String[] ac : ACTS) for (int i = 1; i < ac.length; i++) if (t.contains(" " + ac[i])) { r.act = ac[0]; break; }
        // emosi berat mengalahkan "senang" bila skornya mirip (mis. "senang tapi capek banget")
        if (r.cond == Cond.SENANG) {
            for (Map.Entry<Cond, Integer> e : r.scores.entrySet())
                if (e.getKey().heavy() && e.getValue() >= best - 1 && e.getValue() > 0) { r.cond = e.getKey(); break; }
        }
        int in = 0;
        for (String w : INTENS) if (t.contains(" " + w)) in++;
        r.intensity = Math.min(2, (best >= 6 ? 1 : 0) + in);
        for (String p : PLAN) if (t.contains(p)) { r.plan = true; break; }
        outer:
        for (String[] nd : NEEDS) for (int i = 1; i < nd.length; i++) if (t.contains(nd[i])) { r.need = nd[0]; break outer; }
        topic(r, t);
        // cerminkan potongan kalimat hanya bila ceritanya panjang (kalau pendek, terdengar seperti membeo)
        if (raw.trim().split("\\s+").length > 12) {
            String w = strongestWord(t, r.cond);
            r.echo = echo(raw, w.isEmpty() ? hit : w);
        }
        return r;
    }

    private static int moodBoost(String mood, Cond c) {
        if (mood == null) return 0;
        String m = mood.toLowerCase(Locale.ROOT);
        if (m.contains("sedih") && c == Cond.SEDIH) return 3;
        if ((m.contains("khawatir") || m.contains("cemas")) && c == Cond.CEMAS) return 3;
        if (m.contains("frustrasi") && (c == Cond.MARAH || c == Cond.GAGAL)) return 2;
        if ((m.contains("lelah") || m.contains("ngantuk")) && c == Cond.LELAH) return 3;
        if ((m.contains("senang") || m.contains("semangat")) && c == Cond.SENANG) return 3;
        if (m.contains("tenang") && c == Cond.SENANG) return 1;
        return 0;
    }

    private static String strongestWord(String t, Cond c) {
        for (Object[] row : LEX) if (row[0] == c) for (String w : (String[]) row[1]) if (count(t, w) > 0) return w;
        return "";
    }

    private static void topic(Reading r, String t) {
        for (String[] tp : TOPICS) for (int i = 1; i < tp.length; i++) if (t.contains(" " + tp[i])) { r.topic = tp[0]; return; }
    }

    /** Mengambil potongan kalimat asli (≤ 10 kata) yang memuat kata kunci, untuk dicerminkan. */
    static String echo(String raw, String key) {
        if (key == null || key.isEmpty()) return "";
        String[] sent = raw.split("(?<=[.!?\\n])");
        for (String s : sent) {
            if (norm(s).contains(key)) {
                String[] w = s.trim().split("\\s+");
                if (w.length <= 10) return s.trim().replaceAll("[.!?]+$", "");
                // ambil jendela di sekitar kata kunci
                int at = 0;
                for (int i = 0; i < w.length; i++) if (norm(w[i]).contains(key.split(" ")[0])) { at = i; break; }
                int a = Math.max(0, at - 4), b = Math.min(w.length, a + 9);
                StringBuilder sb = new StringBuilder();
                for (int i = a; i < b; i++) sb.append(i > a ? " " : "").append(w[i]);
                return (a > 0 ? "…" : "") + sb.toString().replaceAll("[.!?,]+$", "") + (b < w.length ? "…" : "");
            }
        }
        return "";
    }

    // ------------------------------------------------------------------ menyusun respons

    private static final Random R = new Random();
    private static String pick(String... s) { return s[R.nextInt(s.length)]; }

    private static String topicPhrase(String topic) {
        switch (topic) {
            case "sekolah": return "urusan sekolah";
            case "teman": return "hubungan dengan teman";
            case "keluarga": return "keadaan di rumah";
            case "hubungan": return "hubunganmu dengan seseorang";
            case "HP": return "waktu di HP";
            case "tubuh": return "kondisi badanmu";
            default: return "";
        }
    }

    /**
     * Balasan untuk giliran ke-{@code turn} (0 = cerita pertama).
     * @param heavyWeek jumlah jurnal berat dalam 7 hari terakhir (untuk saran bicara dengan orang lain).
     */
    public static String reply(Reading r, int turn, String name, int heavyWeek) {
        String n = name == null || name.isEmpty() ? "" : name;
        String tp = topicPhrase(r.topic);
        String echo = r.echo.isEmpty() ? "" : "“" + r.echo + "”";
        StringBuilder sb = new StringBuilder();
        switch (r.cond) {
            case KRISIS:
                if (turn > 0) return pick("Aku masih di sini bersamamu. Apakah kamu sudah bisa menghubungi seseorang? Kalau belum, tombol telepon di atas bisa langsung menyambungkanmu. Hidupmu berharga.",
                        "Terima kasih masih mau menulis. Tolong jangan sendirian malam ini: ajak seseorang menemanimu, atau hubungi 119 ekstensi 8. Kamu layak mendapat pertolongan.");
                sb.append(n.isEmpty() ? "" : n + ", ").append("terima kasih sudah mau menuliskannya. Aku membaca ini dengan serius, dan aku peduli kamu tetap aman. ")
                        .append("Perasaan seberat ini terlalu besar untuk ditanggung sendirian, dan kamu pantas didampingi orang yang bisa hadir langsung.\n\n")
                        .append("Bisakah sekarang kamu menghubungi seseorang yang kamu percaya, atau konselor di 119 ekstensi 8? ")
                        .append("Kalau kamu dalam bahaya saat ini, telepon 112 atau minta orang di dekatmu menemanimu.");
                return sb.toString();
            case KEKERASAN:
                if (turn > 0) return "Aku mendengarmu. Kamu tidak salah. Kalau ada orang dewasa yang kamu percaya, ceritakan hari ini juga. Kalau merasa terancam sekarang, hubungi 112.";
                sb.append("Terima kasih sudah berani menceritakan ini. Apa yang kamu alami tidak boleh terjadi, dan itu bukan salahmu. ")
                        .append("Keselamatanmu yang paling penting.\n\n")
                        .append("Ceritakan ke orang dewasa yang kamu percaya, misalnya guru BK, wali kelas, atau kerabat. ")
                        .append("Kamu juga bisa menghubungi SAPA 129 untuk perlindungan anak, atau 112 kalau sedang dalam bahaya.");
                return sb.toString();
            default:
        }
        if (turn == 0 && r.moodOnly) {
            sb.append(n.isEmpty() ? "" : n + ", ").append("kamu memilih perasaan ").append(r.cond.label.toLowerCase(Locale.ROOT)).append(" hari ini. ");
            if (r.raw.split("\\s+").length <= 8) sb.append("Kamu menulis \u201C").append(r.raw).append("\u201D. ");
            sb.append(r.cond == Cond.SENANG ? "Apa yang membuat harimu terasa baik?" : "Boleh ceritakan sedikit, apa yang membuatmu merasa begitu?");
        } else if (turn == 0 && r.cond == Cond.NETRAL && r.raw.split("\\s+").length <= 8) {
            sb.append(n.isEmpty() ? "" : n + ", ").append("\u201C").append(r.raw).append("\u201D. ")
                    .append(pick("Singkat, tapi terasa ada sesuatu di baliknya. ", "Kalimat yang dalam. "))
                    .append(pick("Apa yang sedang kamu pikirkan waktu menulisnya?", "Boleh ceritakan maksudnya buatmu hari ini?"));
        } else if (turn == 0) {
            sb.append(validate(r, n, tp, echo));
            sb.append("\n\n").append(firstQuestion(r));
        } else if (turn == 1) {
            if (r.need.equals("DENGAR")) {
                sb.append(pick("Baik, aku di sini mendengarkan. Tulis sebanyak yang kamu mau, tidak akan kunilai.",
                        "Tentu. Kamu tidak perlu solusi sekarang. Ceritakan saja, aku membaca semuanya."));
            } else if (r.need.equals("TENANG")) {
                sb.append("Yuk pelan-pelan. Tarik napas lewat hidung 4 hitungan, tahan sebentar, lalu hembuskan 6 hitungan. Ulangi 3 kali. Tombol di bawah bisa menemanimu bernapas satu menit.");
            } else if (!r.act.isEmpty() && r.raw.split("\\s+").length <= 6) {
                // jawaban singkat berupa kegiatan → tanggapi kegiatannya, bukan kalimat umum
                sb.append(r.act);
                sb.append("\n\n").append(r.cond.heavy() ? smallStep(r)
                        : pick("Apa yang ingin kamu lakukan lagi besok supaya harimu tetap terasa baik?", "Ada hal lain yang ingin kamu ceritakan?"));
            } else if (r.cond == Cond.NETRAL || r.moodOnly) {
                sb.append(pick("Terima kasih sudah cerita. ", "Aku menyimak. "))
                        .append(r.act.isEmpty() ? "" : r.act + " ")
                        .append("\n\n").append(pick("Bagaimana perasaanmu setelah menuliskannya?", "Ada hal lain yang sedang mengganggu atau menyenangkan hatimu?"));
            } else {
                sb.append(reflect(r, tp));
                sb.append("\n\n").append(smallStep(r));
            }
        } else {
            if (r.plan) sb.append(pick("Itu langkah yang bagus. Kecil pun tetap langkah. ", "Aku suka rencanamu. Kamu tidak harus menyelesaikan semuanya hari ini. "));
            else if (r.cond.heavy()) sb.append(pick("Pelan-pelan saja, tidak ada yang perlu buru-buru. ", "Tidak apa-apa kalau belum terasa lebih baik sekarang. "));
            else sb.append(pick("Senang mendengarnya. ", "Terima kasih sudah berbagi. "));
            sb.append(pick("Kalau sudah cukup, kamu bisa menutup cerita hari ini. Tulisanmu tersimpan hanya di HP ini.",
                    "Aku tetap di sini kalau kamu mau menulis lagi. Untuk sekarang, jaga dirimu baik-baik ya."));
        }
        if (r.cond.heavy() && (heavyWeek >= 3 || r.intensity >= 2) && turn == 1) {
            sb.append("\n\n").append(heavyWeek >= 3
                    ? "Aku perhatikan beberapa hari ini ceritamu terasa berat. Mungkin ini saat yang baik untuk berbagi dengan orang yang kamu percaya, atau guru BK. Kamu tidak harus menanggungnya sendiri."
                    : "Kalau rasa ini terus berat, ceritakan juga ke orang yang kamu percaya. Bercerita bukan tanda lemah.");
        }
        return sb.toString();
    }

    private static String validate(Reading r, String n, String tp, String echo) {
        String hi = n.isEmpty() ? "" : n + ", ";
        String about = tp.isEmpty() ? "" : " soal " + tp;
        switch (r.cond) {
            case SEDIH: return hi + pick("terima kasih sudah jujur menulis ini. ", "aku ikut merasakan beratnya. ")
                    + (echo.isEmpty() ? "" : "Waktu kamu menulis " + echo + ", kedengarannya itu benar-benar menyakitkan. ")
                    + pick("Wajar sekali merasa sedih" + about + ". Kamu tidak perlu buru-buru merasa baik-baik saja.",
                    "Sedih itu bukan kelemahan. Itu tanda ada hal yang penting bagimu" + about + ".");
            case CEMAS: return hi + pick("kedengarannya pikiranmu sedang penuh. ", "rasa cemas memang melelahkan. ")
                    + "Rasa khawatir" + about + " itu nyata, dan wajar muncul ketika sesuatu terasa penting. Coba rasakan napasmu sebentar: kamu sedang di sini, sekarang.";
            case MARAH: return hi + "kedengarannya ada yang benar-benar membuatmu kesal" + about + ". Marah itu wajar, apalagi kalau kamu merasa tidak diperlakukan adil. Menuliskannya di sini adalah cara yang aman untuk mengeluarkannya.";
            case LELAH: return hi + pick("kamu kedengarannya capek sekali. ", "badan dan pikiranmu sepertinya butuh jeda. ")
                    + "Lelah bukan berarti kamu kurang berusaha. Bisa jadi kamu sudah berusaha terlalu keras" + about + ".";
            case SEPI: return hi + "merasa sendirian itu berat sekali. Terima kasih sudah menuliskannya di sini. Perasaanmu penting, dan kamu layak punya orang yang mendengarkan.";
            case GAGAL: return hi + "kecewa pada diri sendiri itu rasanya tidak enak. "
                    + (echo.isEmpty() ? "" : "Kamu menulis " + echo + ". ")
                    + "Satu hasil tidak menentukan siapa dirimu. Rasa kecewa ini justru menunjukkan kamu peduli.";
            case PERUNDUNGAN: return hi + "diperlakukan seperti itu tidak adil, dan itu bukan salahmu. Terima kasih sudah berani menceritakannya.";
            case SENANG: return hi + pick("ikut senang membacanya! ", "wah, kabar baik! ")
                    + (echo.isEmpty() ? "" : "Kamu menulis " + echo + ". ") + "Momen seperti ini layak dirayakan dan diingat.";
            default: return hi + "terima kasih sudah menulis hari ini. Menulis apa adanya, sekecil apa pun, sudah langkah yang baik.";
        }
    }

    private static String firstQuestion(Reading r) {
        switch (r.cond) {
            case SEDIH: return pick("Kalau kamu mau, ceritakan lagi: bagian mana yang paling terasa berat?", "Apa yang paling kamu butuhkan sekarang: didengar, ditenangkan, atau dibantu mencari jalan?");
            case CEMAS: return pick("Apa yang paling kamu khawatirkan akan terjadi?", "Dari semua yang ada di pikiranmu, mana yang paling mengganggu sekarang?");
            case MARAH: return "Apa yang sebenarnya kamu harapkan terjadi waktu itu?";
            case LELAH: return "Kapan terakhir kali kamu benar-benar istirahat tanpa HP?";
            case SEPI: return "Adakah satu orang, sekecil apa pun kedekatannya, yang biasanya membuatmu merasa sedikit lebih baik?";
            case GAGAL: return "Kalau sahabatmu mengalami hal yang sama, apa yang akan kamu katakan padanya?";
            case PERUNDUNGAN: return "Apakah ada orang dewasa di sekolah atau di rumah yang sudah tahu soal ini?";
            case SENANG: return "Apa yang kamu lakukan sampai hal baik ini terjadi?";
            default: return pick("Apa satu hal yang ingin kamu ingat dari hari ini?", "Apa yang sedang paling banyak ada di pikiranmu?");
        }
    }

    private static String reflect(Reading r, String tp) {
        String echo = "";
        switch (r.cond) {
            case SEDIH: case SEPI: return "Aku mendengarmu." + echo + " Perasaanmu masuk akal.";
            case CEMAS: return "Terima kasih sudah menjelaskannya." + echo + " Sering kali yang kita takutkan terasa lebih besar di kepala daripada kenyataannya.";
            case MARAH: return "Masuk akal kalau kamu merasa begitu." + echo;
            case LELAH: return "Aku paham." + echo + " Istirahat juga bagian dari belajar.";
            case GAGAL: return "Kata-kata itu terdengar lebih lembut, ya? Coba juga ucapkan ke dirimu sendiri." + echo;
            case PERUNDUNGAN: return "Kamu tidak harus menghadapinya sendirian." + echo;
            case SENANG: return "Keren!" + echo + " Itu bukti usahamu berarti.";
            default: return "Terima kasih sudah bercerita." + echo;
        }
    }

    private static String smallStep(Reading r) {
        switch (r.cond) {
            case SEDIH: return "Kalau mau, coba satu hal kecil: tarik napas pelan bersamaku selama satu menit, atau minum air dulu. Tidak harus memperbaiki semuanya sekarang.";
            case CEMAS: return "Coba ini: sebutkan 3 hal yang kamu lihat, 2 yang kamu dengar, 1 yang kamu rasakan di tubuhmu. Lalu pilih satu hal kecil yang bisa kamu kendalikan hari ini.";
            case MARAH: return "Sebelum membalas siapa pun, beri jeda 10 menit. Jalan sebentar atau napas panjang bisa membantu emosi turun dulu, baru kamu putuskan langkahnya.";
            case LELAH: return "Bagaimana kalau malam ini HP ditaruh jauh 30 menit sebelum tidur? Tugas yang belum selesai bisa dipecah jadi satu langkah kecil besok.";
            case SEPI: return "Coba kirim satu pesan singkat ke orang itu, cukup “Hai, lagi apa?”. Kadang koneksi dimulai dari hal sesederhana itu.";
            case GAGAL: return "Kalau sudah siap, pilih satu bagian kecil yang bisa kamu perbaiki atau tanyakan ke guru. Belajar memang berisi jatuh-bangun, dan kamu sedang di tengahnya.";
            case PERUNDUNGAN: return "Ceritakan ke guru BK, wali kelas, atau orang tua. Simpan juga bukti seperti tangkapan layar kalau ada. Kamu berhak merasa aman di sekolah.";
            case SENANG: return "Simpan perasaan ini. Apa satu hal yang bisa kamu ulangi besok supaya hari baik ini terulang?";
            default: return "Apa satu langkah kecil yang ingin kamu lakukan setelah ini?";
        }
    }

    /** Pilihan balasan cepat agar pengguna mudah melanjutkan. */
    public static String[] quickReplies(Reading r, int turn) {
        if (r.cond.safety()) return new String[0];
        if (turn >= 2) return new String[]{"Sudah, terima kasih", "Aku mau cerita lagi"};
        if (r.moodOnly || r.cond == Cond.NETRAL) return turn == 0 ? new String[]{"Aku lanjut cerita", "Sudah cukup"} : new String[]{"Lega", "Biasa saja", "Masih kepikiran"};
        switch (r.cond) {
            case SEDIH: return turn == 0 ? new String[]{"Aku cuma ingin didengar", "Aku ingin lebih tenang", "Bantu aku cari jalan"} : new String[]{"Aku coba napas dulu", "Masih berat"};
            case CEMAS: return turn == 0 ? new String[]{"Takut gagal", "Takut mengecewakan orang", "Pikiranku penuh"} : new String[]{"Aku coba latihannya", "Masih cemas"};
            case LELAH: return turn == 0 ? new String[]{"Sudah lama sekali", "Tadi malam begadang"} : new String[]{"Oke, aku coba", "Tugasku banyak"};
            case SENANG: return new String[]{"Aku berusaha keras", "Dibantu teman"};
            default: return turn == 0 ? new String[]{"Aku lanjut cerita", "Sudah cukup"} : new String[]{"Oke, aku coba", "Masih kepikiran"};
        }
    }

    /** Kalimat singkat untuk jurnal pagi. */
    public static String morningLine(Reading r, String name) {
        switch (r.cond) {
            case KRISIS: case KEKERASAN: return "Terima kasih sudah jujur. Yuk, ceritakan lebih lanjut. Kamu tidak sendirian.";
            case SEDIH: return "Pagi yang berat ya. Tidak apa-apa pelan-pelan hari ini. Satu langkah kecil sudah cukup.";
            case CEMAS: return "Tarik napas panjang dulu. Kamu tidak harus menyelesaikan semuanya sekaligus.";
            case LELAH: return "Kamu kedengarannya lelah. Mulai dari langkah paling ringan, dan jangan lupa istirahat.";
            case MARAH: return "Rasa kesal itu valid. Beri jeda sebentar sebelum memulai harimu.";
            case SENANG: return "Semangatmu menular! Semoga harimu berjalan sebaik niatmu.";
            default: return "Tersimpan. Semoga harimu berjalan baik, " + (name == null ? "" : name) + ".";
        }
    }

    // ------------------------------------------------------------------ pola mingguan (privat, di perangkat)

    public static int heavyThisWeek(Context c) {
        int n = 0;
        try {
            JSONArray a = new JSONArray(Store.p(c).getString("journal", "[]"));
            String cut = HeartRate.dayKey(-6);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                if (o.optString("day").compareTo(cut) >= 0 && o.optBoolean("heavy")) n++;
            }
        } catch (Exception ignored) {}
        return n;
    }

    public static List<String> resources(Cond c) {
        List<String> l = new ArrayList<>();
        l.add("Healing119 (Kemenkes): telepon 119 ekstensi 8, gratis 24 jam, atau healing119.id");
        if (c == Cond.KEKERASAN || c == Cond.PERUNDUNGAN) l.add("SAPA 129 (KemenPPPA): layanan pengaduan kekerasan pada perempuan dan anak");
        l.add("Darurat: 112");
        return l;
    }
}
