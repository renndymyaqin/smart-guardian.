package id.unesa.smartguardian;

/** Isi game "Petualangan Pikiran Bertumbuh": tantangan monster, misi minat, dan peta level. */
public final class GameData {
    private GameData() {}

    /** Tantangan merangkai: judul, pernyataan/situasi, token benar (urut), token pengecoh. */
    public static final class Puzzle {
        public final String title, prompt; public final String[] answer, decoys; public final String lesson;
        Puzzle(String title, String prompt, String[] answer, String[] decoys, String lesson) {
            this.title = title; this.prompt = prompt; this.answer = answer; this.decoys = decoys; this.lesson = lesson;
        }
    }

    /** Monster Pikiran Tetap: ubah kalimatnya menjadi kalimat bertumbuh. */
    public static final Puzzle[] GOLEM = {
            new Puzzle("Monster Pikiran Tetap", "“Aku memang bodoh matematika.”",
                    new String[]{"Aku", "BELUM", "paham,", "tapi", "aku", "bisa", "berlatih"}, new String[]{"memang", "tidak berbakat"},
                    "Kata “belum” mengubah tembok menjadi tangga."),
            new Puzzle("Monster Pikiran Tetap", "“Percuma belajar, pasti gagal.”",
                    new String[]{"Gagal", "itu", "bagian", "dari", "belajar"}, new String[]{"percuma", "menyerah"},
                    "Kegagalan adalah data, bukan vonis."),
            new Puzzle("Monster Pikiran Tetap", "“Dia pintar dari lahir, aku tidak.”",
                    new String[]{"Kemampuan", "tumbuh", "lewat", "latihan"}, new String[]{"bawaan", "nasib"},
                    "Otak berkembang setiap kali kamu berlatih."),
            new Puzzle("Monster Pikiran Tetap", "“Kalau salah, aku malu.”",
                    new String[]{"Salah", "membantu", "otakku", "berkembang"}, new String[]{"malu", "sembunyi"},
                    "Kesalahan adalah bagian alami dari belajar."),
            new Puzzle("Monster Pikiran Tetap", "“Tugas ini terlalu sulit untukku.”",
                    new String[]{"Aku", "mulai", "dari", "bagian", "yang", "kecil"}, new String[]{"mustahil", "nanti saja"},
                    "Yang sulit bisa dipecah menjadi langkah kecil."),
            new Puzzle("Monster Pikiran Tetap", "“Kritik guru berarti aku jelek.”",
                    new String[]{"Masukan", "membantuku", "jadi", "lebih", "baik"}, new String[]{"benci", "berhenti"},
                    "Masukan adalah peta menuju versi terbaikmu."),
            new Puzzle("Monster Pikiran Tetap", "“Aku tidak berbakat menggambar.”",
                    new String[]{"Dengan", "latihan,", "gambarku", "akan", "membaik"}, new String[]{"bakat", "berhenti"},
                    "Keahlian dibangun, bukan ditunggu."),
            new Puzzle("Monster Pikiran Tetap", "“Temanku lebih cepat, aku kalah.”",
                    new String[]{"Aku", "bandingkan", "diriku", "dengan", "aku", "kemarin"}, new String[]{"iri", "menyerah"},
                    "Lawan terbaikmu adalah dirimu kemarin.")
    };

    /** Lingkaran Setan: susun rantai pemutus kebiasaan buruk. */
    public static final Puzzle[] VORTEX = {
            new Puzzle("Lingkaran Setan", "Bosan → buka HP → scroll → makin bosan → buka HP lagi",
                    new String[]{"Sadari rasa bosan", "Tarik napas 3 kali", "Taruh HP jauh", "Pilih kegiatan 5 menit"}, new String[]{"Scroll sebentar saja"},
                    "Lingkaran putus saat kamu sadar, lalu memilih."),
            new Puzzle("Lingkaran Setan", "Tugas berat → menunda → cemas → main game → tugas makin berat",
                    new String[]{"Pecah tugas jadi kecil", "Kerjakan 2 menit", "Istirahat sebentar", "Lanjut lagi"}, new String[]{"Tunda sampai besok"},
                    "Mulai kecil lebih kuat daripada menunggu semangat."),
            new Puzzle("Lingkaran Setan", "Begadang main HP → ngantuk di kelas → nilai turun → stres → begadang lagi",
                    new String[]{"HP di luar kamar", "Tidur lebih awal", "Sarapan", "Fokus di kelas"}, new String[]{"Main sampai larut"},
                    "Tidur cukup adalah fondasi belajar."),
            new Puzzle("Lingkaran Setan", "Lihat medsos teman → minder → scroll terus → makin minder",
                    new String[]{"Sadari perasaanku", "Tutup aplikasinya", "Tulis 3 hal syukur", "Sapa teman langsung"}, new String[]{"Bandingkan lagi"},
                    "Bandingkan dirimu dengan dirimu kemarin, bukan dengan unggahan orang lain.")
    };

    /** Misi minat (praktik RIASEC). Huruf tipe tidak ditampilkan sebelum misi selesai. */
    public static final String[][] MISSION_META = {
            // {tipe, nama tempat, ikon, nama tipe}
            {"R", "Bengkel", "🔧", "Realistic: suka praktik dan alat"},
            {"I", "Lab Teka-teki", "🔬", "Investigative: suka menyelidiki"},
            {"A", "Studio", "🎨", "Artistic: suka berkarya"},
            {"S", "Pos Bantu", "🤝", "Social: suka membantu orang"},
            {"E", "Markas Tim", "🚩", "Enterprising: suka memimpin"},
            {"C", "Ruang Arsip", "🗂", "Conventional: suka keteraturan"}
    };
    public static final Puzzle[] MISSION = {
            new Puzzle("Bengkel", "Rantai sepeda temanmu lepas. Susun langkah memperbaikinya!",
                    new String[]{"Balik sepeda", "Pasang rantai di gir depan", "Putar pedal pelan", "Rantai masuk ke gir belakang"}, new String[]{"Lepas roda"}, ""),
            new Puzzle("Lab Teka-teki", "Lanjutkan polanya: 2, 4, 8, …",
                    new String[]{"16", "32", "64", "128"}, new String[]{"10", "24"}, ""),
            new Puzzle("Studio", "Rangkai warna pelangi dari paling atas!",
                    new String[]{"Merah", "Jingga", "Kuning", "Hijau", "Biru", "Nila", "Ungu"}, new String[]{}, ""),
            new Puzzle("Pos Bantu", "Temanmu sedih karena nilainya turun. Susun cara menemaninya!",
                    new String[]{"Dengarkan ceritanya", "Akui perasaannya", "Tawarkan belajar bareng", "Semangati usahanya"}, new String[]{"Bilang itu salahnya"}, ""),
            new Puzzle("Markas Tim", "Kamu memimpin tim pentas kelas. Susun langkahnya!",
                    new String[]{"Tentukan tujuan", "Bagi tugas tim", "Atur jadwal latihan", "Evaluasi bersama"}, new String[]{"Kerjakan sendirian"}, ""),
            new Puzzle("Ruang Arsip", "Urutkan berkas dari tanggal paling awal!",
                    new String[]{"3 Jan", "14 Feb", "9 Mar", "21 Apr", "5 Mei"}, new String[]{}, "")
    };

    // ------------------------------------------------------------------ level

    /**
     * Peta level dalam satuan petak (1 petak = 1/11 tinggi layar).
     * ground: {x mulai, x akhir} (celah = jurang); plat: {x, y atas, lebar}; star/spring/shield: {x, y};
     * golem: {x, batas kiri, batas kanan}; vortex: {x, y}; boss: {x}; sign: x checkpoint; goal: x.
     */
    public static final class Level {
        public String name, intro;
        public float[][] ground, plat, star, spring, shield, golem, vortex;
        public float[] sign;
        public float boss = -1, goal;
        /** Tokoh yang ditemui: {x} dan perannya (lihat JelajahActivity.NAME). */
        public float[] npcX = new float[0];
        public String[] npcRole = new String[0];
    }

    public static Level level(int i) {
        Level l = new Level();
        switch (i) {
            case 0:
                l.name = "Hutan Ragu";
                l.intro = "Monster Pikiran Tetap berkeliaran di hutan. Kalahkan dengan menyusun kalimat bertumbuh!";
                l.ground = new float[][]{{-4, 22}, {25, 52}, {55, 90}};
                l.plat = new float[][]{{9, 6.5f, 4}, {16, 5, 3}, {30, 6.5f, 4}, {38, 4.5f, 4}, {46, 6, 3}, {62, 6.5f, 5}, {72, 5, 4}};
                l.star = new float[][]{{6, 8}, {7, 8}, {10.5f, 5}, {11.5f, 5}, {17, 3.5f}, {18, 3.5f}, {23.5f, 6}, {31, 5}, {32, 5}, {39, 3}, {40, 3}, {47, 4.5f}, {53.5f, 6}, {63, 5}, {65, 5}, {73, 3.5f}, {74, 3.5f}, {80, 8}, {81, 8}};
                l.spring = new float[][]{{35, 9}};
                l.shield = new float[][]{{40, 3}};
                l.golem = new float[][]{{20, 14, 21}, {50, 44, 51}, {68, 60, 76}};
                l.vortex = new float[][]{};
                l.sign = new float[]{26, 56};
                l.npcX = new float[]{11, 56};
                l.npcRole = new String[]{"kakek", "teman1"};
                l.goal = 86;
                break;
            case 1:
                l.name = "Lembah Lingkaran Setan";
                l.intro = "Pusaran Lingkaran Setan menarik siapa pun ke kebiasaan buruk. Putuskan rantainya!";
                l.ground = new float[][]{{-4, 16}, {20, 34}, {38, 50}, {54, 70}, {74, 100}};
                l.plat = new float[][]{{8, 6, 3}, {16.5f, 7, 3}, {26, 5.5f, 4}, {34.5f, 6.5f, 3}, {44, 5, 4}, {50.5f, 6.5f, 3}, {60, 5, 4}, {70.5f, 6.5f, 3}, {82, 5.5f, 5}};
                l.star = new float[][]{{9, 4.5f}, {10, 4.5f}, {17.5f, 5.5f}, {27, 4}, {28, 4}, {35.5f, 5}, {45, 3.5f}, {46, 3.5f}, {51.5f, 5}, {61, 3.5f}, {62, 3.5f}, {71.5f, 5}, {83, 4}, {85, 4}, {92, 8}};
                l.spring = new float[][]{{41, 9}, {78, 9}};
                l.shield = new float[][]{{61.5f, 3.5f}};
                l.golem = new float[][]{{66, 56, 69}};
                l.vortex = new float[][]{{24, 6.5f}, {47, 6.5f}, {88, 6.5f}};
                l.sign = new float[]{21, 55};
                l.npcX = new float[]{30, 81};
                l.npcRole = new String[]{"pembimbing", "anakmuda"};
                l.goal = 96;
                break;
            default:
                l.name = "Puncak Bertumbuh";
                l.intro = "Raja Pikiran Tetap menjaga gerbang puncak. Butuh dua kalimat bertumbuh untuk menembusnya!";
                l.ground = new float[][]{{-4, 14}, {18, 30}, {34, 46}, {50, 62}, {66, 110}};
                l.plat = new float[][]{{7, 6, 3}, {14.5f, 7, 3}, {22, 5, 4}, {30.5f, 6.5f, 3}, {38, 4.5f, 4}, {46.5f, 6.5f, 3}, {54, 5, 4}, {62.5f, 6.5f, 3}, {72, 5, 4}, {80, 4, 4}};
                l.star = new float[][]{{8, 4.5f}, {9, 4.5f}, {15.5f, 5.5f}, {23, 3.5f}, {24, 3.5f}, {31.5f, 5}, {39, 3}, {40, 3}, {47.5f, 5}, {55, 3.5f}, {56, 3.5f}, {63.5f, 5}, {73, 3.5f}, {81, 2.5f}, {82, 2.5f}, {90, 8}};
                l.spring = new float[][]{{26, 9}, {58, 9}};
                l.shield = new float[][]{{39.5f, 3}};
                l.golem = new float[][]{{12, 7, 13}, {42, 35, 45}, {70, 67, 78}};
                l.vortex = new float[][]{{27, 6}, {58, 6}, {84, 7}};
                l.boss = 98;
                l.sign = new float[]{19, 51, 67};
                l.npcX = new float[]{5, 52, 92};
                l.npcRole = new String[]{"mentor", "teman2", "buguru"};
                l.goal = 106;
        }
        return l;
    }

    public static final int LEVELS = 3;
}
