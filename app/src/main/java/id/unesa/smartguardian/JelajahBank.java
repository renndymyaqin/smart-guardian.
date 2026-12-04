package id.unesa.smartguardian;

import java.util.ArrayList;
import java.util.List;

/**
 * Bank 100 tantangan Mode Jelajah (Rumah 33, Sekolah 34, Masyarakat 33).
 * Tidak ada pilihan ganda. Empat bentuk:
 *  K = Sortir kendali (dikotomi kendali Stoa: Epictetus, Enchiridion 1) → pilah tiap hal ke "bisa kukendalikan" / "di luar kendaliku"
 *  R = Rangkai langkah (urutan strategi growth mindset / regulasi diri)
 *  T = Tulis ulang pikiran (reappraisal) → jawaban bebas, dinilai rubrik kata kunci
 *  P = Kasus (problem-based learning) → kumpulkan petunjuk dari tokoh lain, lalu rangkai solusi + refleksi bebas
 */
public final class JelajahBank {
    private JelajahBank() {}

    public static final class Q {
        public final char type, place;
        public final String npc, title, prompt, lesson;
        public final String[] items;      // K: "teks+" / "teks-";  R/P: langkah benar (urut)
        public final String[] decoys;     // R/P
        public final String[] clues;      // P: "peran|petunjuk"
        public final String model;        // T/P: contoh jawaban
        public int id;
        Q(char type, char place, String npc, String title, String prompt, String[] items, String[] decoys, String[] clues, String model, String lesson) {
            this.type = type; this.place = place; this.npc = npc; this.title = title; this.prompt = prompt;
            this.items = items; this.decoys = decoys; this.clues = clues; this.model = model; this.lesson = lesson;
        }
    }

    private static final String L_K = "Dikotomi kendali: usahamu, sikapmu, dan pilihanmu ada di tanganmu. Hasil, pendapat orang, dan keadaan tidak. Arahkan tenaga ke yang bisa kamu kendalikan.";

    private static Q K(char pl, String npc, String title, String prompt, String items) {
        return new Q('K', pl, npc, title, prompt, items.split(";"), new String[0], new String[0], "", L_K);
    }
    private static Q R(char pl, String npc, String title, String prompt, String steps, String decoys, String lesson) {
        return new Q('R', pl, npc, title, prompt, steps.split(";"), decoys.isEmpty() ? new String[0] : decoys.split(";"), new String[0], "", lesson);
    }
    private static Q T(char pl, String npc, String title, String thought, String model, String lesson) {
        return new Q('T', pl, npc, title, thought, new String[0], new String[0], new String[0], model, lesson);
    }
    private static Q P(char pl, String npc, String title, String problem, String clues, String steps, String decoys, String model, String lesson) {
        return new Q('P', pl, npc, title, problem, steps.split(";"), decoys.split(";"), clues.split(";"), model, lesson);
    }

    public static final Q[] ALL = {
            // ===================================================== RUMAH (33)
            K('R', "kakek", "Pagi yang Kacau", "Kamu bangun kesiangan dan listrik padam. Pilah mana yang bisa kamu kendalikan:",
                    "Listrik padam-;Cara aku bersiap cepat+;Hujan deras di luar-;Sikapku ke adik+;Jam masuk sekolah-;Pesan maaf ke guru+"),
            K('R', "anakmuda", "Kakak Lagi Kesal", "Kakakmu membentakmu karena lelah. Pilah:",
                    "Suasana hati kakak-;Nada bicaraku+;Kata-kata yang sudah ia ucapkan-;Memilih menunggu ia tenang+;Pekerjaan kakak yang berat-;Menawarkan bantuan+"),
            K('R', "warga", "HP Disita", "Orang tuamu menyita HP seminggu. Pilah:",
                    "Keputusan orang tua-;Cara aku mengisi waktu+;Lama penyitaan-;Menjelaskan dengan sopan+;Teman yang menunggu balasan-;Menunjukkan aku bisa dipercaya+"),
            K('R', "teman1", "Lomba Gagal", "Karyamu tidak menang lomba. Pilah:",
                    "Keputusan juri-;Belajar dari karya pemenang+;Jumlah peserta-;Mencoba lagi tahun depan+;Komentar orang lain-;Memperbaiki satu bagian karyaku+"),
            K('R', "petani", "Panen Paman", "Panen paman rusak karena banjir. Kamu membantu. Pilah:",
                    "Cuaca dan banjir-;Membantu membersihkan sawah+;Harga pupuk-;Menghibur paman+;Hama yang datang-;Belajar cara menanam yang tahan banjir+"),
            K('R', "perawat", "Adik Sakit", "Adikmu demam dan rencana jalan-jalan batal. Pilah:",
                    "Demam adik-;Menemani adik dengan sabar+;Rencana yang batal-;Mencari kegiatan lain di rumah+;Jadwal dokter-;Menjaga kebersihan tangan+"),
            K('R', "kakek", "Pindah Rumah", "Keluargamu harus pindah kota. Pilah:",
                    "Keputusan pindah-;Cara aku berpamitan+;Sekolah baru yang asing-;Berani berkenalan duluan+;Jarak dengan sahabat lama-;Tetap berkabar dengan sahabat+"),
            K('R', "anakmuda", "Dibandingkan", "Saudara membandingkan nilaimu dengan sepupu. Pilah:",
                    "Nilai sepupu-;Rencana belajarku+;Ucapan saudara-;Cara aku menanggapi+;Pendapat keluarga besar-;Membandingkan diriku dengan aku kemarin+"),
            K('R', "warga", "Malam Sebelum Ujian", "Besok ujian dan kamu cemas. Pilah:",
                    "Soal yang akan keluar-;Jam tidurku malam ini+;Tingkat kesulitan ujian-;Mengulang ringkasan 20 menit+;Nilai teman-teman-;Menaruh HP jauh dari kasur+"),

            R('R', "kakek", "Bangun Pagi", "Kamu ingin bangun pagi tapi selalu gagal. Susun strateginya:",
                    "Pasang alarm jauh dari kasur;Taruh HP di luar kamar;Tidur pukul 21.30;Langsung buka jendela saat bangun", "Main HP sampai ngantuk;Tunda alarm 5 kali",
                    "Kebiasaan kecil yang diulang lebih kuat dari tekad sesaat."),
            R('R', "anakmuda", "Berdamai dengan Kakak", "Kamu bertengkar dengan kakak. Susun langkah berbaikan:",
                    "Tenangkan diri dulu;Akui bagianku yang salah;Ucapkan maaf dengan jelas;Ajak cari jalan tengah", "Menunggu kakak minta maaf duluan;Mengadu ke semua orang",
                    "Stoa: kita mengendalikan respons kita sendiri, bukan respons orang lain."),
            R('R', "warga", "Kamar Berantakan", "Kamarmu sangat berantakan dan kamu malas. Susun langkahnya:",
                    "Setel waktu 10 menit;Ambil sampah dulu;Kumpulkan baju kotor;Rapikan meja belajar", "Tunggu mood bagus;Bersihkan semua sekaligus",
                    "Mulai kecil: setelah mulai, semangat biasanya menyusul."),
            R('R', "teman1", "Kecanduan Game", "Main game kebablasan sampai lupa tugas. Susun rencana:",
                    "Tulis tugas hari ini;Kerjakan tugas paling penting dulu;Main game sebagai hadiah 30 menit;Matikan game saat alarm berbunyi", "Main dulu baru tugas;Hapus semua aplikasi selamanya",
                    "Atur urutan: penting dulu, hiburan sebagai hadiah."),
            R('R', "perawat", "Saat Marah Memuncak", "Kamu sangat marah pada adik. Susun langkah menenangkan diri:",
                    "Berhenti bicara sejenak;Tarik napas 4 hitungan;Sebutkan perasaanku;Bicara saat sudah tenang", "Membanting pintu;Membalas lebih keras",
                    "Seneca: obat terbaik untuk marah adalah menunda."),
            R('R', "petani", "Menanam Kebiasaan", "Paman bilang kebiasaan seperti menanam. Susun urutannya:",
                    "Pilih satu kebiasaan kecil;Tempelkan pada kegiatan rutin;Lakukan setiap hari;Rayakan kemajuan kecil", "Langsung lima kebiasaan sekaligus;Berhenti saat bolong sehari",
                    "Pertumbuhan butuh waktu, seperti benih."),
            R('R', "kakek", "Menabung", "Kamu ingin membeli sepatu dengan uang sendiri. Susun langkahnya:",
                    "Tentukan target harga;Sisihkan uang saku tiap hari;Catat tabungan;Tahan godaan jajan berlebih", "Pinjam uang teman;Beli dulu bayar nanti",
                    "Disiplin kecil yang konsisten membangun hasil besar."),
            R('R', "anakmuda", "Belajar dari Kesalahan", "Kamu memecahkan gelas kesayangan ibu. Susun respons terbaik:",
                    "Jujur pada ibu;Minta maaf;Bersihkan pecahannya dengan aman;Tawarkan cara menggantinya", "Menyembunyikan pecahan;Menyalahkan kucing",
                    "Kejujuran adalah tindakan yang sepenuhnya dalam kendalimu."),

            T('R', "kakek", "Suara di Kepala", "“Aku memang anak paling payah di keluarga.”",
                    "Aku sedang belajar dengan caraku sendiri. Aku bisa memperbaiki satu hal kecil hari ini.", "Label “payah” adalah penilaian, bukan fakta. Ganti dengan langkah."),
            T('R', "anakmuda", "Kalah Main Catur", "“Aku tidak akan pernah bisa mengalahkan kakak.”",
                    "Aku belum bisa mengalahkan kakak. Aku akan belajar satu strategi baru.", "Kata “belum” membuka pintu yang ditutup kata “tidak akan pernah”."),
            T('R', "warga", "Lupa PR", "“Hari ini hancur karena aku lupa PR.”",
                    "Aku lupa PR, itu satu kejadian. Aku bisa minta maaf dan membuat pengingat besok.", "Stoa: pisahkan kejadian dari penilaian kita tentang kejadian itu."),
            T('R', "teman1", "Ditolak Bergabung", "“Tidak ada yang mau berteman denganku.”",
                    "Hari ini aku belum diajak, tapi aku bisa mencoba menyapa satu orang besok.", "Hindari kata “tidak ada” dan “selalu”. Cari satu bukti lain."),
            T('R', "perawat", "Takut Sakit", "“Aku pasti sakit parah, badanku lemas.”",
                    "Badanku lemas, aku bisa istirahat, minum air, dan bilang ke orang tua.", "Fokus pada tindakan merawat diri yang bisa kamu lakukan sekarang."),
            T('R', "petani", "Gagal Menanam", "“Tanamanku mati, aku tidak berbakat merawat apa pun.”",
                    "Tanamanku mati, aku bisa belajar berapa banyak air yang dibutuhkan lalu mencoba lagi.", "Bakat tumbuh lewat percobaan dan perbaikan."),
            T('R', "kakek", "Rindu Teman Lama", "“Sejak pindah, hidupku tidak akan bahagia lagi.”",
                    "Aku rindu teman lama. Aku bisa tetap berkabar dan pelan-pelan berkenalan dengan teman baru.", "Perasaan sedih wajar. Masa depan belum tertulis."),
            T('R', "anakmuda", "Disuruh Terus", "“Kenapa selalu aku yang disuruh? Tidak adil!”",
                    "Aku merasa lelah disuruh. Aku bisa menyampaikannya dengan sopan dan menawarkan jadwal bergantian.", "Ubah keluhan menjadi permintaan yang jelas."),
            T('R', "warga", "Tidak Bisa Tidur", "“Pikiranku tidak bisa berhenti, besok pasti kacau.”",
                    "Aku bisa menulis yang kupikirkan, menaruh HP jauh, dan bernapas pelan sampai tenang.", "Menulis pikiran memindahkannya dari kepala ke kertas."),

            P('R', "kakek", "Kasus: Raka Tidak Mau Keluar Kamar",
                    "Sahabatmu Raka mengurung diri dan main HP terus sejak nilainya turun. Bagaimana membantunya?",
                    "anakmuda|Raka bilang ia merasa bodoh sejak nilai matematikanya merah.;warga|Raka main HP sampai larut, jadi pagi selalu lemas.;teman1|Raka paling senang kalau diajak main bola sore hari.",
                    "Dengarkan perasaan Raka;Ingatkan nilai bukan ukuran dirinya;Ajak main bola sore hari;Tawarkan belajar matematika bareng",
                    "Bilang ia memang malas;Biarkan saja sampai sembuh sendiri",
                    "Yang bisa kulakukan adalah hadir, mendengar, dan mengajaknya bergerak, bukan memaksanya berubah.",
                    "Menyelamatkan teman dimulai dari mendengar, lalu mengajak bertindak kecil bersama."),
            P('R', "perawat", "Kasus: Adik Takut ke Dokter",
                    "Adikmu menangis dan menolak periksa ke dokter. Cari tahu dan bantu!",
                    "kakek|Dulu adik pernah disuntik dan kesakitan.;anakmuda|Adik suka sekali bermain dokter-dokteran.;warga|Klinik dekat rumah punya ruang tunggu dengan buku cerita.",
                    "Akui rasa takutnya;Ceritakan apa yang akan terjadi;Ajak main dokter-dokteran dulu;Temani dan bawa buku cerita",
                    "Bilang ia cengeng;Paksa tanpa penjelasan",
                    "Aku tidak bisa menghapus rasa takutnya, tapi aku bisa membuatnya merasa aman dan siap.",
                    "Rasa takut berkurang saat dipahami, bukan saat dipaksa."),
            P('R', "petani", "Kasus: Kebun Keluarga",
                    "Kebun sayur keluarga layu. Paman ingin menyerah. Cari penyebab dan solusinya!",
                    "kakek|Kebun disiram siang hari saat matahari terik.;warga|Tetangga yang kebunnya subur memakai pupuk kompos.;anakmuda|Ada sisa sayur dapur yang bisa jadi kompos.",
                    "Siram pagi atau sore;Buat kompos dari sisa dapur;Beri kompos ke tanaman;Catat perubahan tiap minggu",
                    "Cabut semua tanaman;Salahkan cuaca saja",
                    "Cuaca di luar kendali, tapi cara menyiram dan merawat ada di tangan kita.",
                    "Gagal panen adalah data untuk percobaan berikutnya."),
            P('R', "anakmuda", "Kasus: Uang Jajan Selalu Habis",
                    "Kakakmu Bima selalu kehabisan uang jajan di hari Rabu. Bantu ia!",
                    "warga|Bima sering membeli jajan karena ikut-ikutan teman.;kakek|Kakek dulu memakai tiga amplop: belanja, tabung, berbagi.;teman1|Bima ingin membeli bola baru bulan depan.",
                    "Catat pengeluaran seminggu;Bagi uang ke tiga amplop;Tulis target membeli bola;Belajar menolak ajakan jajan",
                    "Minta tambahan uang terus;Pinjam ke teman",
                    "Pilihan membelanjakan uang ada dalam kendali Bima, bukan ajakan teman.",
                    "Tujuan yang jelas membantu menahan dorongan sesaat."),
            P('R', "warga", "Kasus: Tetangga Berisik",
                    "Tetangga sering memutar musik keras saat kamu belajar. Temukan solusi yang bijak!",
                    "kakek|Tetangga baru pindah dan belum kenal aturan kampung.;anakmuda|Musik biasanya diputar pukul 19.00 sampai 21.00.;teman1|Perpustakaan desa buka sampai pukul 20.00.",
                    "Tetap tenang dan tidak membalas;Sapa tetangga dengan ramah;Sampaikan jam belajar dengan sopan;Pakai perpustakaan desa bila perlu",
                    "Ikut menyalakan musik lebih keras;Menulis keluhan di grup kampung",
                    "Aku tidak bisa mengatur tetangga, tapi aku bisa memilih cara bicara dan tempat belajarku.",
                    "Respons yang tenang membuka jalan keluar yang lebih baik."),
            P('R', "teman1", "Kasus: Lingkaran Begadang",
                    "Kamu dan sepupumu terjebak begadang main game, lalu mengantuk di sekolah. Putuskan lingkarannya bersama!",
                    "anakmuda|Kalian biasanya main setelah pukul 22.00.;perawat|Remaja butuh tidur sekitar 8 sampai 10 jam.;kakek|Kakek menaruh radio di luar kamar agar tidak tergoda.",
                    "Sepakati jam selesai main;Taruh HP di luar kamar;Saling mengingatkan;Main di akhir pekan saja",
                    "Main sampai level selesai;Minum kopi agar kuat begadang",
                    "Kami bisa saling menjaga: aku mengingatkan dia, dia mengingatkan aku.",
                    "Saling menyelamatkan: kebiasaan baik lebih mudah dijaga berdua."),
            P('R', "kakek", "Kasus: Kakek Tersesat di HP",
                    "Kakek mendapat pesan hadiah palsu dan ingin mengirim uang. Selamatkan Kakek!",
                    "anakmuda|Pesan itu meminta kode OTP.;warga|Tetangga pernah tertipu pesan serupa.;teman1|Bank tidak pernah meminta kode OTP lewat pesan.",
                    "Minta kakek tenang dulu;Jelaskan ciri pesan palsu;Jangan berikan kode OTP;Laporkan dan blokir nomornya",
                    "Kirim sedikit uang dulu;Abaikan tanpa menjelaskan",
                    "Aku bisa memeriksa fakta sebelum bertindak, dan membantu kakek melakukan hal yang sama.",
                    "Berpikir tenang sebelum bertindak melindungi kita dari jebakan."),

            // ===================================================== SEKOLAH (34)
            K('S', "buguru", "Nilai Ulangan", "Nilai ulanganmu 55. Pilah:",
                    "Nilai yang sudah keluar-;Cara belajarku ke depan+;Soal yang sulit-;Bertanya pada guru+;Nilai teman sebangku-;Mengerjakan ulang soal yang salah+"),
            K('S', "pakguru", "Presentasi Grogi", "Kamu harus presentasi di depan kelas. Pilah:",
                    "Reaksi teman sekelas-;Latihan di depan cermin+;Detak jantung yang cepat-;Menyiapkan catatan kecil+;Pertanyaan yang mungkin muncul-;Bernapas pelan sebelum mulai+"),
            K('S', "teman2", "Tugas Kelompok", "Anggota kelompokmu tidak mengerjakan bagiannya. Pilah:",
                    "Sikap anggota lain-;Menyelesaikan bagianku+;Tenggat dari guru-;Mengajak diskusi pembagian tugas+;Kebiasaan malas temanku-;Melapor dengan jujur bila perlu+"),
            K('S', "pembimbing", "Diejek di Kelas", "Ada yang mengejek logat bicaramu. Pilah:",
                    "Ucapan pengejek-;Rasa hormatku pada diri sendiri+;Tawa orang lain-;Melapor ke guru BK+;Pikiran mereka tentangku-;Berkumpul dengan teman yang mendukung+"),
            K('S', "satpam", "Terlambat", "Gerbang ditutup karena kamu terlambat. Pilah:",
                    "Aturan sekolah-;Mengakui keterlambatan+;Macet di jalan-;Berangkat lebih awal besok+;Hukuman yang diberikan-;Sikap sopan pada satpam+"),
            K('S', "pustakawan", "Buku Hilang", "Buku perpustakaan yang kamu pinjam hilang. Pilah:",
                    "Buku yang sudah hilang-;Melapor jujur+;Aturan denda-;Mencari di tempat terakhir+;Siapa yang mungkin mengambil-;Menawarkan mengganti+"),
            K('S', "teman1", "Tidak Terpilih", "Kamu tidak terpilih masuk tim inti futsal. Pilah:",
                    "Keputusan pelatih-;Latihan tambahan+;Kemampuan pemain lain-;Bertanya apa yang perlu ditingkatkan+;Jumlah kursi tim-;Tetap mendukung tim+"),
            K('S', "koki", "Antre Kantin", "Antrean kantin panjang dan waktu istirahat singkat. Pilah:",
                    "Panjang antrean-;Membawa bekal besok+;Kecepatan penjual-;Bersabar dan tidak menyerobot+;Menu yang habis-;Memilih menu yang ada+"),
            K('S', "buguru", "Gagal Remedial", "Remedialmu belum lulus. Pilah:",
                    "Nilai remedial-;Meminta jadwal bimbingan+;Tingkat kesulitan materi-;Membuat jadwal belajar+;Komentar teman-;Mengulang materi dasar+"),

            R('S', "buguru", "Belajar untuk Ujian", "Ujian dua minggu lagi. Susun strategi belajar:",
                    "Buat jadwal belajar;Pelajari sedikit setiap hari;Latihan soal dan cek kesalahan;Tanya bagian yang belum paham", "Belajar semalam suntuk sebelum ujian;Hanya membaca ulang tanpa latihan",
                    "Belajar tersebar dan latihan menguji diri lebih efektif daripada belajar mendadak."),
            R('S', "pakguru", "Menghadapi Soal Sulit", "Kamu menemui soal yang sangat sulit. Susun langkahnya:",
                    "Baca soal pelan-pelan;Tulis apa yang diketahui;Coba satu strategi;Jika buntu, minta petunjuk", "Langsung lewati selamanya;Menyontek jawaban teman",
                    "Kesulitan adalah tanda otak sedang tumbuh."),
            R('S', "pembimbing", "Grogi Presentasi", "Susun cara mengatasi grogi sebelum presentasi:",
                    "Latihan tiga kali;Tarik napas perut;Fokus pada pesan, bukan penilaian;Tatap wajah yang ramah", "Membayangkan semua orang menertawakan;Membaca slide tanpa melihat audiens",
                    "Grogi adalah energi. Arahkan ke persiapan."),
            R('S', "teman2", "Kerja Kelompok Kompak", "Susun langkah kerja kelompok yang adil:",
                    "Tentukan tujuan bersama;Bagi tugas sesuai kemampuan;Buat tenggat kecil;Saling cek hasil", "Satu orang mengerjakan semua;Tunggu hari terakhir",
                    "Kerja sama yang jelas mencegah konflik."),
            R('S', "pustakawan", "Membaca Efektif", "Kamu harus memahami satu bab panjang. Susun langkahnya:",
                    "Lihat judul dan subjudul;Tulis pertanyaan;Baca dan cari jawabannya;Rangkum dengan kata sendiri", "Menghafal kata per kata;Membaca sambil scroll medsos",
                    "Bertanya sebelum membaca membuat otak aktif mencari."),
            R('S', "satpam", "Datang Tepat Waktu", "Susun rencana agar tidak terlambat lagi:",
                    "Siapkan tas malam hari;Tidur cukup;Bangun dengan alarm pertama;Berangkat 15 menit lebih awal", "Bangun mepet lalu ngebut;Sarapan di jalan sambil main HP",
                    "Persiapan malam memudahkan pagi."),
            R('S', "teman1", "Bangkit Setelah Kalah", "Tim futsalmu kalah telak. Susun langkah bangkit:",
                    "Akui rasa kecewa;Evaluasi tanpa menyalahkan;Pilih satu hal untuk dilatih;Latihan bersama lagi", "Menyalahkan wasit;Keluar dari tim",
                    "Kekalahan adalah guru bila kita mau belajar."),
            R('S', "koki", "Fokus Setelah Istirahat", "Setelah istirahat kamu sulit fokus. Susun langkahnya:",
                    "Minum air;Rapikan meja;Tulis satu target pelajaran;Matikan notifikasi", "Lanjut main HP di bawah meja;Tidur di kelas",
                    "Transisi kecil membantu otak kembali fokus."),
            R('S', "buguru", "Menerima Masukan", "Gurumu memberi banyak coretan di tugasmu. Susun respons terbaik:",
                    "Tarik napas dulu;Baca semua masukan;Tanya yang belum jelas;Perbaiki satu per satu", "Merobek tugasnya;Menganggap guru membencimu",
                    "Masukan adalah peta, bukan serangan."),

            T('S', "buguru", "Nilai Merah", "“Aku bodoh, nilaiku merah lagi.”",
                    "Nilaiku belum bagus. Aku bisa mencari bagian yang salah dan berlatih lagi.", "Nilai menunjukkan posisi sekarang, bukan batas kemampuanmu."),
            T('S', "pakguru", "Takut Bertanya", "“Kalau aku bertanya, pasti dianggap bodoh.”",
                    "Bertanya adalah cara belajar. Aku bisa bertanya sopan saat istirahat.", "Orang yang bertanya sedang belajar lebih cepat."),
            T('S', "pembimbing", "Diejek", "“Mereka benar, aku memang aneh.”",
                    "Ucapan mereka adalah pilihan mereka. Aku tetap berharga dan bisa melapor ke guru BK.", "Marcus Aurelius: pendapat orang lain ada di luar dirimu."),
            T('S', "teman2", "Kelompok Bermasalah", "“Percuma, kelompok ini pasti gagal.”",
                    "Aku bisa mengerjakan bagianku dengan baik dan mengajak teman berdiskusi.", "Mulai dari bagianmu sendiri."),
            T('S', "satpam", "Dihukum", "“Satpam itu jahat menghukumku.”",
                    "Aku terlambat dan menerima konsekuensinya. Besok aku bisa berangkat lebih awal.", "Menerima konsekuensi adalah tanda kedewasaan."),
            T('S', "pustakawan", "Malas Membaca", "“Aku memang tidak suka membaca, dari dulu begitu.”",
                    "Aku belum menemukan bacaan yang cocok. Aku bisa mencoba buku bergambar atau topik favoritku.", "Minat bisa tumbuh lewat pengalaman baru."),
            T('S', "teman1", "Tidak Masuk Tim", "“Aku tidak akan pernah jadi pemain inti.”",
                    "Aku belum jadi pemain inti. Aku akan latihan tambahan dan bertanya pada pelatih.", "Masa depan ditentukan oleh latihan, bukan satu keputusan."),
            T('S', "koki", "Iri pada Teman", "“Temanku selalu lebih hebat dariku.”",
                    "Temanku hebat di bidangnya. Aku bisa belajar darinya dan fokus pada kemajuanku.", "Keberhasilan orang lain bisa jadi inspirasi, bukan ancaman."),
            T('S', "buguru", "Takut Salah Menjawab", "“Lebih baik diam daripada salah.”",
                    "Salah menjawab membantu aku belajar. Aku akan mencoba menjawab satu pertanyaan hari ini.", "Salah adalah bagian alami dari belajar."),

            P('S', "pembimbing", "Kasus: Nadia Menghilang dari Grup",
                    "Nadia tiba-tiba keluar dari grup kelas dan murung. Selidiki dan bantu!",
                    "teman2|Ada yang menyebarkan foto Nadia dengan caption mengejek.;pustakawan|Nadia sering menyendiri di perpustakaan saat istirahat.;buguru|Sekolah punya prosedur melapor perundungan lewat guru BK.",
                    "Temui Nadia dan dengarkan;Katakan itu bukan salahnya;Simpan bukti tangkapan layar;Laporkan ke guru BK bersama",
                    "Balas mengejek pelaku;Sebarkan masalah ke grup lain",
                    "Aku tidak bisa mengubah pelaku, tapi aku bisa menemani Nadia dan memakai jalur yang benar.",
                    "Menolong teman dari perundungan butuh keberanian dan cara yang tepat."),
            P('S', "buguru", "Kasus: Nilai Matematika Kelas Anjlok",
                    "Setengah kelas gagal ulangan matematika. Bu Guru butuh bantuan menemukan penyebabnya!",
                    "teman1|Banyak yang begadang main game sebelum ulangan.;teman2|Materi pecahan dari kelas sebelumnya belum dikuasai.;pustakawan|Perpustakaan punya buku latihan pecahan bergambar.",
                    "Ulang materi dasar pecahan;Bentuk kelompok belajar;Pakai buku latihan bergambar;Sepakati tidur cukup sebelum ulangan",
                    "Salahkan soal yang sulit;Menyerah pada matematika",
                    "Kami bisa mengendalikan cara belajar dan kebiasaan tidur, bukan tingkat kesulitan soal.",
                    "Masalah besar sering berakar pada dasar yang belum kuat."),
            P('S', "satpam", "Kasus: Antrean Gerbang Kacau",
                    "Setiap pagi gerbang sekolah macet dan banyak siswa terlambat. Temukan solusinya!",
                    "teman1|Banyak siswa datang bersamaan pukul 06.55.;koki|Kantin buka pukul 06.15 dan sepi.;pakguru|Ada gerbang samping yang jarang dipakai.",
                    "Usulkan datang lebih awal;Ajak sarapan di kantin dulu;Buka gerbang samping;Pasang pengingat jadwal di kelas",
                    "Memanjat pagar;Marah pada satpam",
                    "Aku bisa mengubah kebiasaan datangku dan mengusulkan ide dengan sopan.",
                    "Masalah bersama diselesaikan dengan ide bersama."),
            P('S', "pustakawan", "Kasus: Lingkaran Menunda Tugas",
                    "Dimas selalu menunda tugas, lalu panik, lalu main HP untuk kabur. Putuskan lingkarannya!",
                    "teman2|Dimas bilang tugasnya terasa terlalu besar.;buguru|Tugas bisa dicicil per bagian setiap hari.;pembimbing|Teknik 5 menit: mulai saja 5 menit, boleh berhenti setelahnya.",
                    "Pecah tugas jadi bagian kecil;Mulai 5 menit saja;Taruh HP di tas;Rayakan bagian yang selesai",
                    "Menunggu ada mood;Kerjakan semua di malam terakhir",
                    "Perasaan malas di luar kendali, tapi memulai 5 menit ada di tangan Dimas.",
                    "Lingkaran menunda putus saat kita memulai dari langkah terkecil."),
            P('S', "koki", "Kasus: Sampah Kantin Menumpuk",
                    "Sampah plastik kantin menumpuk. Bu Koki kewalahan. Bantu cari solusi!",
                    "teman1|Banyak siswa membeli minuman gelas plastik.;satpam|Tempat sampah hanya ada satu di ujung kantin.;pakguru|Kelas lain sukses dengan gerakan bawa tumbler.",
                    "Ajak gerakan bawa tumbler;Tambah tempat sampah terpilah;Buat poster pengingat;Pantau hasil tiap minggu",
                    "Membuang sampah di kolong meja;Menyalahkan penjual",
                    "Aku bisa mulai dari kebiasaanku sendiri lalu mengajak teman.",
                    "Perubahan besar dimulai dari kebiasaan kecil satu orang."),
            P('S', "pakguru", "Kasus: Raka Takut Lomba",
                    "Raka terpilih ikut lomba sains tapi ingin mundur karena takut gagal. Bantu dia!",
                    "teman2|Raka pernah kalah lomba tahun lalu dan malu.;buguru|Juri menilai proses berpikir, bukan hanya hasil.;pustakawan|Ada catatan percobaan pemenang lomba tahun lalu.",
                    "Akui rasa takut Raka;Ingatkan bahwa yang dinilai proses;Pelajari catatan pemenang;Latihan bersama tiap sore",
                    "Bilang ia pasti menang;Biarkan ia mundur tanpa bicara",
                    "Hasil lomba di luar kendali, persiapan dan keberanian mencoba ada di tangan Raka.",
                    "Berani mencoba lebih penting daripada takut kalah."),
            P('S', "teman2", "Kasus: Grup Kelas Panas",
                    "Grup WhatsApp kelas ribut saling sindir soal tugas. Redakan dengan bijak!",
                    "teman1|Masalah dimulai dari pembagian tugas yang tidak jelas.;pembimbing|Pesan yang ditulis saat marah sering disesali.;buguru|Bu Guru bisa membantu membagi tugas secara adil.",
                    "Tahan diri tidak membalas sindiran;Ajak bertemu langsung;Usulkan pembagian tugas tertulis;Minta bantuan Bu Guru bila perlu",
                    "Membalas dengan stiker mengejek;Keluar grup diam-diam",
                    "Aku mengendalikan pesan yang kukirim, bukan pesan orang lain.",
                    "Menunda membalas saat emosi adalah tanda kendali diri."),

            // ===================================================== MASYARAKAT (33)
            K('M', "pedagang", "Dagangan Sepi", "Dagangan Pak Pedagang sepi pembeli. Pilah:",
                    "Jumlah pembeli hari ini-;Keramahan melayani+;Cuaca mendung-;Kebersihan lapak+;Harga bahan naik-;Mencoba menu baru+"),
            K('M', "polisi", "Kena Tilang", "Ayahmu kena tilang karena lupa membawa SIM. Pilah:",
                    "Aturan lalu lintas-;Sikap sopan pada polisi+;Denda yang ditetapkan-;Membuat daftar periksa sebelum berangkat+;Antrean sidang-;Mengakui kesalahan+"),
            K('M', "dokter", "Hasil Pemeriksaan", "Dokter bilang kamu harus mengurangi gula. Pilah:",
                    "Hasil pemeriksaan-;Pilihan minumanku+;Iklan minuman manis-;Membawa air putih+;Kebiasaan teman jajan-;Mengganti camilan dengan buah+"),
            K('M', "nelayan", "Badai Datang", "Badai membuat nelayan tidak bisa melaut. Pilah:",
                    "Cuaca badai-;Memperbaiki jaring+;Harga ikan di pasar-;Menabung untuk musim sulit+;Arah angin-;Saling membantu sesama nelayan+"),
            K('M', "petani", "Hama Datang", "Hama menyerang sawah. Pilah:",
                    "Datangnya hama-;Belajar cara alami mengusir hama+;Cuaca lembap-;Bertanya ke penyuluh+;Panen tetangga-;Bekerja sama membersihkan sawah+"),
            K('M', "warga", "Berita Viral", "Berita mengejutkan viral di grup warga. Pilah:",
                    "Isi berita yang beredar-;Memeriksa sumbernya+;Reaksi warga lain-;Tidak ikut menyebarkan+;Siapa pembuat berita-;Mengingatkan dengan sopan+"),
            K('M', "pemilik", "Toko Kecurian", "Toko kecil milik tetangga kecurian. Pilah:",
                    "Uang yang hilang-;Melapor ke polisi+;Niat pencuri-;Memasang kunci lebih kuat+;Gosip warga-;Tetap ramah pada pembeli+"),
            K('M', "anakmuda", "Ditolak Kerja Bakti", "Idemu untuk kerja bakti ditolak rapat RT. Pilah:",
                    "Keputusan rapat-;Memperbaiki usulanku+;Pendapat warga lain-;Mendengarkan alasan penolakan+;Waktu rapat-;Tetap ikut kerja bakti+"),
            K('M', "penjual", "Jajanan Tidak Laku", "Jajanan buatanmu untuk bazar kurang laku. Pilah:",
                    "Selera pembeli-;Rasa dan tampilan jajanan+;Lokasi stan dari panitia-;Cara menawarkan+;Banyaknya pesaing-;Mencatat masukan pembeli+"),

            R('M', "polisi", "Menyeberang dengan Aman", "Susun langkah menyeberang jalan raya dengan aman:",
                    "Cari zebra cross;Lihat kanan dan kiri;Tunggu kendaraan berhenti;Menyeberang tanpa main HP", "Lari sambil menunduk ke HP;Menyeberang di tikungan",
                    "Kehati-hatian adalah bentuk menghargai diri."),
            R('M', "dokter", "Gaya Hidup Sehat", "Susun kebiasaan sehat harian:",
                    "Sarapan bergizi;Minum air putih cukup;Bergerak 30 menit;Tidur 8 sampai 10 jam", "Begadang tiap malam;Jajan manis setiap jam",
                    "Tubuh yang dirawat memudahkan pikiran tenang."),
            R('M', "warga", "Cek Fakta", "Ada pesan berantai yang meresahkan. Susun langkah cek fakta:",
                    "Tahan diri untuk tidak meneruskan;Cari sumber aslinya;Bandingkan dengan media tepercaya;Beri tahu dengan sopan bila hoaks", "Langsung sebarkan agar cepat;Percaya karena banyak yang kirim",
                    "Stoa: periksa kesan pertama sebelum menyetujuinya."),
            R('M', "pedagang", "Belajar Berdagang", "Kamu ingin berjualan di bazar sekolah. Susun langkahnya:",
                    "Tentukan produk;Hitung modal dan harga;Buat contoh dan minta masukan;Jual dan catat hasilnya", "Pinjam modal besar dulu;Meniru produk orang tanpa izin",
                    "Mulai kecil, ukur, lalu perbaiki."),
            R('M', "nelayan", "Siaga Bencana", "Susun langkah siaga saat ada peringatan banjir:",
                    "Simpan dokumen penting di tas;Siapkan senter dan air;Ikuti arahan petugas;Bantu tetangga lansia", "Menonton banjir dari dekat;Menyebar video tanpa membantu",
                    "Persiapan mengubah panik menjadi tindakan."),
            R('M', "petani", "Menanam dari Biji", "Susun langkah menanam cabai dari biji:",
                    "Rendam biji semalam;Semai di media tanah;Siram pagi dan sore;Pindahkan saat berdaun empat", "Tanam langsung di terik matahari;Siram sebanyak-banyaknya sekali saja",
                    "Kesabaran adalah bagian dari pertumbuhan."),
            R('M', "anakmuda", "Memulai Kegiatan Pemuda", "Kamu ingin membuat kelas belajar gratis untuk anak kampung. Susun langkahnya:",
                    "Tanya kebutuhan anak-anak;Ajak dua teman relawan;Minta izin ketua RT;Mulai satu kali seminggu", "Langsung buka setiap hari;Menunggu sampai semuanya sempurna",
                    "Kebaikan kecil yang konsisten mengubah lingkungan."),
            R('M', "koki", "Antre dengan Sabar", "Antrean warung panjang dan kamu lapar. Susun sikap terbaik:",
                    "Sadari rasa tidak sabar;Tarik napas;Gunakan waktu untuk hal kecil;Bersikap ramah saat dilayani", "Menyerobot antrean;Mengomel pada penjual",
                    "Kesabaran adalah latihan kendali diri."),

            T('M', "pedagang", "Takut Rugi", "“Percuma jualan, pasti rugi lagi.”",
                    "Aku belum untung, tapi aku bisa mencatat penyebabnya dan mencoba cara baru.", "Kerugian adalah data untuk perbaikan."),
            T('M', "polisi", "Kesal Ditegur", "“Polisi itu cari-cari kesalahan saja.”",
                    "Aturan dibuat untuk keselamatan. Aku bisa lebih teliti dan sopan.", "Ganti prasangka dengan tanggung jawab."),
            T('M', "dokter", "Malas Hidup Sehat", "“Aku memang tidak bisa hidup sehat.”",
                    "Aku bisa mulai dari satu kebiasaan, misalnya minum air putih setiap pagi.", "Satu kebiasaan kecil membuka jalan ke kebiasaan lain."),
            T('M', "nelayan", "Musim Paceklik", "“Hidup kami tidak akan pernah membaik.”",
                    "Musim ini sulit. Kami bisa saling membantu dan menyiapkan rencana untuk musim berikutnya.", "Keadaan berubah. Fokus pada yang bisa disiapkan."),
            T('M', "warga", "Malu Tampil", "“Kalau aku bicara di rapat, aku pasti ditertawakan.”",
                    "Aku bisa menyiapkan poin singkat dan berbicara dengan tenang. Pendapatku berharga.", "Takut dinilai wajar, tapi tidak harus menghentikanmu."),
            T('M', "pemilik", "Toko Kalah Saing", "“Toko besar pasti mematikan usahaku.”",
                    "Aku bisa unggul lewat keramahan, layanan antar, dan mengenal pelanggan.", "Bandingkan pilihanmu, bukan ketakutanmu."),
            T('M', "anakmuda", "Ide Ditolak", "“Ideku ditolak, berarti aku tidak berguna.”",
                    "Ideku ditolak kali ini. Aku bisa bertanya alasannya dan memperbaikinya.", "Penolakan pada ide bukan penolakan pada dirimu."),
            T('M', "petani", "Gagal Panen", "“Aku petani gagal.”",
                    "Panen kali ini gagal. Aku bisa belajar dari penyuluh dan mencoba cara baru.", "Kegagalan satu musim bukan identitas."),
            T('M', "penjual", "Dibandingkan Pembeli", "“Jajanan orang lain selalu lebih enak dariku.”",
                    "Aku bisa mencicipi, belajar resep, dan membuat jajananku lebih baik setiap minggu.", "Belajar dari orang lain mempercepat pertumbuhan."),

            P('M', "polisi", "Kasus: Anak Hilang di Pasar",
                    "Seorang anak kecil menangis terpisah dari ibunya di pasar. Bantu temukan ibunya!",
                    "pedagang|Tadi seorang ibu berkerudung hijau mencari anak di blok sayur.;penjual|Anak itu tadi membeli es dan bilang ibunya belanja ikan.;nelayan|Lapak ikan ada di ujung timur pasar.",
                    "Tenangkan anak itu;Ajak ke pos polisi pasar;Umumkan lewat pengeras suara;Antar ke lapak ikan bersama petugas",
                    "Membawa anak pulang ke rumahmu;Membiarkan anak menunggu sendirian",
                    "Aku tidak bisa langsung menemukan ibunya, tapi aku bisa menjaga anak itu tetap aman dan memakai jalur yang benar.",
                    "Menolong orang lain dengan tenang dan lewat jalur yang tepat."),
            P('M', "dokter", "Kasus: Warga Terkena Demam Berdarah",
                    "Beberapa warga terkena demam berdarah. Dokter butuh bantuanmu mencari sumbernya!",
                    "warga|Banyak ban bekas berisi air hujan di belakang pos ronda.;anakmuda|Bak mandi rumah warga jarang dikuras.;petani|Selokan dekat sawah tersumbat sampah.",
                    "Buang air di ban bekas;Ajak warga menguras bak mandi;Bersihkan selokan bersama;Ajak periksa ke puskesmas bila demam",
                    "Panik dan menyalahkan tetangga;Menunggu pemerintah saja",
                    "Kami tidak bisa mengendalikan nyamuk sepenuhnya, tapi bisa menghilangkan tempatnya berkembang biak.",
                    "Pencegahan adalah tindakan yang sepenuhnya dalam kendali kita."),
            P('M', "nelayan", "Kasus: Laut Penuh Sampah",
                    "Jaring nelayan sering tersangkut sampah plastik. Temukan akar masalah dan solusinya!",
                    "warga|Banyak warga membuang sampah ke sungai.;pemilik|Toko masih memakai kantong plastik untuk semua belanjaan.;anakmuda|Pemuda kampung siap membuat bank sampah.",
                    "Ajak warga tidak membuang ke sungai;Usulkan kantong belanja kain;Dirikan bank sampah;Bersih pantai sebulan sekali",
                    "Membakar semua sampah;Pindah tempat melaut saja",
                    "Kami bisa mengubah kebiasaan kampung sendiri sambil mengajak yang lain.",
                    "Masalah lingkungan butuh kerja sama, bukan saling menyalahkan."),
            P('M', "pedagang", "Kasus: Harga Naik, Pembeli Kabur",
                    "Harga bahan naik dan pembeli Pak Pedagang berkurang. Bantu cari jalan!",
                    "penjual|Pembeli suka porsi kecil dengan harga terjangkau.;pemilik|Toko grosir memberi potongan bila membeli bersama.;anakmuda|Anak muda sering memesan lewat pesan singkat.",
                    "Tawarkan porsi kecil;Beli bahan bersama pedagang lain;Terima pesanan lewat pesan;Catat menu yang paling laku",
                    "Menaikkan harga dua kali lipat;Menyerah dan tutup",
                    "Harga bahan di luar kendali, tapi cara berjualan bisa diubah.",
                    "Beradaptasi adalah wujud pola pikir bertumbuh."),
            P('M', "warga", "Kasus: Hoaks Penculikan",
                    "Pesan berantai tentang penculikan membuat warga panik. Selidiki kebenarannya!",
                    "polisi|Polisi belum menerima laporan penculikan di wilayah ini.;anakmuda|Foto di pesan itu ternyata dari kejadian lama di kota lain.;pemilik|Banyak orang tua jadi takut mengizinkan anak sekolah.",
                    "Tahan diri tidak menyebarkan;Tanyakan ke polisi;Cek asal foto;Sampaikan klarifikasi dengan tenang",
                    "Sebarkan ke semua grup agar waspada;Menuduh orang asing",
                    "Aku mengendalikan apa yang kupercaya dan kusebarkan.",
                    "Pikiran tenang dan cek fakta mencegah kepanikan."),
            P('M', "anakmuda", "Kasus: Pemuda Kecanduan Judi Online",
                    "Kak Dimas, pemuda kampung, terjerat judi online dan berutang. Bantu ia keluar!",
                    "warga|Dimas mulai karena iklan yang menjanjikan untung cepat.;polisi|Judi online melanggar hukum dan merugikan.;dokter|Kecanduan bisa dibantu konselor atau layanan kesehatan.",
                    "Dengarkan tanpa menghakimi;Bantu menghapus aplikasi dan memblokir situsnya;Ajak bicara dengan keluarga;Hubungkan ke konselor",
                    "Pinjamkan uang untuk menutup utang;Menyebarkan aibnya",
                    "Aku tidak bisa memaksanya berhenti, tapi aku bisa menjadi teman yang menunjukkan jalan pulang.",
                    "Saling menyelamatkan: dukungan teman membantu orang keluar dari lingkaran setan."),
            P('M', "petani", "Kasus: Sawah Kekeringan",
                    "Musim kemarau membuat sawah retak. Petani bingung. Temukan solusi bersama!",
                    "nelayan|Ada embung kecil di dekat desa yang masih berisi air.;warga|Dulu warga bergotong royong membuat saluran air.;anakmuda|Ada tanaman yang lebih tahan kering, seperti jagung.",
                    "Gotong royong membuat saluran dari embung;Atur jadwal pembagian air;Tanam jagung di musim kemarau;Simpan air hujan di musim berikutnya",
                    "Menunggu hujan tanpa berbuat apa-apa;Berebut air",
                    "Musim di luar kendali, tapi rencana dan kerja sama ada di tangan kami.",
                    "Gotong royong membuat beban lebih ringan.")
    };

    static {
        for (int i = 0; i < ALL.length; i++) ALL[i].id = i;
    }

    public static List<Q> of(char place) {
        List<Q> l = new ArrayList<>();
        for (Q q : ALL) if (q.place == place) l.add(q);
        return l;
    }

    // ------------------------------------------------------------------ rubrik jawaban bebas

    private static final String[] GOOD = {"belum", "belajar", "coba", "mencoba", "latih", "berlatih", "usaha", "perbaiki", "memperbaiki", "tanya", "bertanya",
            "minta bantuan", "langkah", "bisa", "kendali", "fokus", "pilih", "memilih", "tenang", "sabar", "terima", "menerima", "lakukan", "kerjakan",
            "mulai", "besok", "pelan", "satu", "rencana", "jujur", "maaf", "istirahat", "napas", "cek", "periksa", "bantu", "dengar", "ajak", "catat"};
    private static final String[] BAD = {"pasti gagal", "tidak akan pernah", "memang bodoh", "aku bodoh", "percuma", "tidak berguna", "selalu gagal", "aku payah", "menyerah saja"};

    /** Skor 0..3 untuk jawaban bebas (tulis ulang / refleksi). ≥2 dianggap berhasil. */
    public static int score(String ans) {
        String t = " " + ans.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9\\s]", " ").replaceAll("\\s+", " ") + " ";
        int words = t.trim().isEmpty() ? 0 : t.trim().split(" ").length;
        if (words < 4) return 0;
        for (String b : BAD) if (t.contains(" " + b + " ") && !t.contains("belum")) return 0;
        int hit = 0;
        for (String g : GOOD) if (t.contains(" " + g)) hit++;
        int s = 1;
        if (hit >= 1) s++;
        if (hit >= 3 || (hit >= 2 && words >= 10)) s++;
        return s;
    }
}
