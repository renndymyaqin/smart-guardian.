package id.unesa.smartguardian;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Alur pengaturan awal: sapaan, privasi, izin, tujuan, RIASEC, hasil, lalu kesepakatan aturan. */
public class OnboardingActivity extends Activity {

    private int step = 0;
    private boolean consent = false;
    private final Map<Integer, Integer> answers = new HashMap<>();
    private ScrollView sv;

    /** 48 pernyataan minat (8 per tipe Holland), diselang-seling R-I-A-S-E-C. */
    static final String[][] RQ = {
            {"R", "Membongkar dan merakit alat atau mainan"},
            {"I", "Mencari tahu kenapa sesuatu bisa terjadi"},
            {"A", "Menggambar, mendesain, atau membuat video"},
            {"S", "Membantu teman yang kesulitan belajar"},
            {"E", "Memimpin kelompok saat kerja proyek"},
            {"C", "Menyusun jadwal dan catatan yang rapi"},
            {"R", "Berkebun atau merawat tanaman"},
            {"I", "Memecahkan teka-teki logika atau soal matematika yang sulit"},
            {"A", "Menulis cerita, puisi, atau blog"},
            {"S", "Menjadi pendengar saat teman punya masalah"},
            {"E", "Menjual atau mempromosikan ide dan produk"},
            {"C", "Mengelola data atau uang kas kelas"},
            {"R", "Memperbaiki sepeda atau barang rusak di rumah"},
            {"I", "Membaca artikel sains atau teknologi"},
            {"A", "Bermain musik atau bernyanyi"},
            {"S", "Menjelaskan materi pelajaran ke adik atau teman"},
            {"E", "Berbicara di depan umum atau presentasi"},
            {"C", "Merapikan file, folder, atau barang sesuai kategori"},
            {"R", "Berolahraga atau berkegiatan di alam terbuka (hiking, kemah)"},
            {"I", "Melakukan percobaan kecil untuk menguji dugaanku"},
            {"A", "Menata ruangan atau memadukan gaya pakaian"},
            {"S", "Ikut kegiatan sosial atau menjadi relawan"},
            {"E", "Ikut lomba debat atau kompetisi bisnis"},
            {"C", "Mengikuti prosedur langkah demi langkah dengan teliti"},
            {"R", "Memasak atau membuat kerajinan tangan"},
            {"I", "Menonton dokumenter tentang alam, tubuh, atau luar angkasa"},
            {"A", "Berakting atau tampil di panggung"},
            {"S", "Merawat orang yang sedang sakit"},
            {"E", "Mengambil keputusan saat kelompok sedang bingung"},
            {"C", "Mengisi formulir atau tabel dengan cermat"},
            {"R", "Merakit robot atau rangkaian listrik sederhana"},
            {"I", "Membaca dan menafsirkan data atau grafik"},
            {"A", "Memotret lalu mengedit foto"},
            {"S", "Menengahi teman yang sedang berselisih"},
            {"E", "Mengajak orang lain bergabung dalam kegiatan"},
            {"C", "Memeriksa ulang pekerjaan agar tidak ada yang salah"},
            {"R", "Merawat hewan peliharaan"},
            {"I", "Belajar coding untuk memecahkan masalah"},
            {"A", "Membuat konten kreatif untuk media sosial"},
            {"S", "Bekerja dalam kelompok dan saling mendukung"},
            {"E", "Merencanakan usaha kecil atau bazar"},
            {"C", "Membuat daftar tugas lalu mencentangnya satu per satu"},
            {"R", "Praktikum di laboratorium memakai alat-alat"},
            {"I", "Bertanya “bagaimana kalau…” lalu mencari jawabannya sendiri"},
            {"A", "Memunculkan ide-ide baru yang belum pernah ada"},
            {"S", "Berkenalan dengan orang baru dan membuat mereka nyaman"},
            {"E", "Menjadi ketua kelas atau pengurus organisasi"},
            {"C", "Mengatur anggaran uang jajan"}
    };
    static final String[][] SCALE = {{"😣", "Sangat tidak suka"}, {"🙁", "Tidak suka"}, {"😐", "Biasa saja"}, {"🙂", "Suka"}, {"🤩", "Sangat suka"}};
    static final String[][] TYPE_INFO = {
            {"R", "Realistic · Praktisi", "Senang bekerja dengan tangan, alat, dan kegiatan nyata."},
            {"I", "Investigative · Peneliti", "Senang menyelidiki, menganalisis, dan memecahkan masalah."},
            {"A", "Artistic · Kreator", "Senang berekspresi, berimajinasi, dan mencipta karya."},
            {"S", "Social · Penolong", "Senang membantu, mengajar, dan bekerja bersama orang lain."},
            {"E", "Enterprising · Pemimpin", "Senang memimpin, meyakinkan, dan mengambil inisiatif."},
            {"C", "Conventional · Perencana", "Senang keteraturan, data, dan pekerjaan yang rapi."}};
    private int rIdx = 0;
    static final String[][] GOALS = {
            {"focus", "Fokus lebih baik", "Perhatian penuh tanpa pindah-pindah tugas"},
            {"wise", "Pakai ponsel dengan bijak", "Ganti scroll tanpa henti dengan jeda sadar"},
            {"emo", "Kelola emosi", "Napas tenang saat lelah belajar"},
            {"study", "Belajar lebih konsisten", "Sesi belajar pendek yang teratur"},
            {"habit", "Bangun kebiasaan baik", "Rutinitas kecil yang bertahan"}
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.NAVY);
        sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        setContentView(sv);
        render();
    }

    @Override protected void onResume() { super.onResume(); if (step == 7 || step == 8) render(); }

    private LinearLayout page(String tag, String title, String sub) {
        LinearLayout col = Ui.column(this);
        int p = Ui.dp(this, 20);
        col.setPadding(p, Ui.dp(this, 28), p, Ui.dp(this, 40));
        TextView t = Ui.text(this, tag, 12, Ui.BLUE, true);
        t.setBackground(Ui.round(Ui.SOFT, Ui.dp(this, 20)));
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 5), Ui.dp(this, 12), Ui.dp(this, 5));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        t.setLayoutParams(lp);
        col.addView(t);
        int[] art = {R.drawable.il_welcome, R.drawable.il_hello, R.drawable.il_hello, R.drawable.il_hello, R.drawable.il_mindful, R.drawable.il_journal,
                R.drawable.il_privacy, R.drawable.il_block, R.drawable.il_habit, R.drawable.il_insights, R.drawable.il_trophy};
        if (step == 4 || step == 9) {   // latihan napas & tes minat punya tampilan sendiri
            TextView h = Ui.text(this, title, 25, Ui.NAVY, true);
            h.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 4));
            col.addView(h);
            if (sub != null) col.addView(Ui.text(this, sub, 14.5f, Ui.MUTED, false));
        } else {
            LinearLayout hero = Ui.hero(this, title, sub, art[Math.min(step, art.length - 1)], true);
            ((LinearLayout.LayoutParams) hero.getLayoutParams()).topMargin = Ui.dp(this, 12);
            col.addView(hero);
        }
        sv.removeAllViews();
        sv.addView(col);
        sv.scrollTo(0, 0);
        sv.post(() -> Ui.reveal(col));
        return col;
    }

    private void next() { step++; render(); }

    private void render() {
        switch (step) {
            case 0: welcome(); break;
            case 1: age(); break;
            case 2: troubles(); break;
            case 3: uses(); break;
            case 4: mindful(); break;
            case 5: morning(); break;
            case 6: privacy(); break;
            case 7: perms(); break;
            case 8: monster(); break;
            case 9: goals(); break;
            case 10: riasec(); break;
            case 11: result(); break;
            default: finishSetup();
        }
    }

    private void welcome() {
        LinearLayout c = page("Selamat datang", "Kendali ada di tanganmu", "Smart Guardian membantumu mengenali kebiasaan digital, berhenti sejenak saat perlu, dan membangun fokus dengan caramu sendiri.");
        c.addView(Ui.label(this, "Siapa namamu?"));
        EditText name = new EditText(this);
        name.setHint("Nama panggilan");
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        name.setText(Store.name(this).equals("Kamu") ? "" : Store.name(this));
        c.addView(name);
        Button go = Ui.button(this, "Kenalan dulu, yuk", true);
        go.setOnClickListener(v -> { String n = name.getText().toString().trim(); Store.setName(this, n.isEmpty() ? "Kamu" : n); next(); });
        c.addView(go);
    }

    // ---------------- kenalan: membangun kedekatan ----------------
    static final String[] AGES = {"12 tahun ke bawah", "13–15 tahun", "16–18 tahun", "19–22 tahun", "23 tahun ke atas"};
    static final String[][] TROUBLES = {
            {"scroll", "Susah berhenti scroll media sosial", "TikTok, Instagram, X, Reels"},
            {"game", "Keasyikan main game", "lupa waktu dan tugas"},
            {"delay", "Sering menunda tugas", "nanti dulu… lalu kelewat"},
            {"focus", "Susah fokus belajar", "pikiran mudah ke mana-mana"},
            {"sleep", "Begadang karena HP", "tidur larut, pagi mengantuk"},
            {"anx", "Mudah cemas atau overthinking", "terutama setelah lihat media sosial"},
            {"notif", "Terganggu notifikasi chat", "cek HP setiap ada bunyi"},
            {"content", "Terpapar konten negatif", "kekerasan, drama, atau konten dewasa"}
    };
    static final String[][] USES = {
            {"study", "Belajar & tugas"}, {"chat", "Chat & telepon"}, {"social", "Media sosial"}, {"game", "Main game"},
            {"video", "Nonton video / film"}, {"music", "Dengar musik"}, {"news", "Baca berita / info"}, {"create", "Bikin konten / kreatif"}
    };

    private void age() {
        LinearLayout c = page("Kenalan dulu · 1 dari 3", "Hai " + Store.name(this) + ", berapa usiamu?", "Supaya bahasa, tantangan, dan saran yang muncul pas buatmu. Tidak ada jawaban yang salah.");
        for (String a : AGES) {
            LinearLayout o = Ui.option(this, a, null, a.equals(Store.age(this)));
            o.setOnClickListener(v -> { Store.setAge(this, a); age(); });
            c.addView(o);
        }
        Button go = Ui.button(this, "Lanjut", true);
        go.setOnClickListener(v -> { if (Store.age(this).isEmpty()) { android.widget.Toast.makeText(this, "Pilih rentang usiamu", android.widget.Toast.LENGTH_SHORT).show(); return; } next(); });
        c.addView(go);
    }

    private void troubles() {
        LinearLayout c = page("Kenalan dulu · 2 dari 3", "Gangguan apa yang sering kamu hadapi?", "Boleh pilih lebih dari satu. Kamu tidak sendirian, banyak pelajar mengalami hal yang sama.");
        Set<String> t = Store.troubles(this);
        for (String[] x : TROUBLES) {
            LinearLayout o = Ui.option(this, x[1], x[2], t.contains(x[0]));
            o.setOnClickListener(v -> { Set<String> s2 = Store.troubles(this); if (!s2.remove(x[0])) s2.add(x[0]); Store.setTroubles(this, s2); int y = sv.getScrollY(); troubles(); sv.post(() -> sv.scrollTo(0, y)); });
            c.addView(o);
        }
        Button go = Ui.button(this, "Lanjut", true);
        go.setOnClickListener(v -> next());
        c.addView(go);
    }

    private void uses() {
        LinearLayout c = page("Kenalan dulu · 3 dari 3", "Biasanya kamu pakai HP untuk apa?", "Pilih semua yang sering kamu lakukan. Ini membantu Smart Guardian membedakan pemakaian yang bermanfaat dan yang berlebihan.");
        Set<String> u = Store.uses(this);
        for (String[] x : USES) {
            LinearLayout o = Ui.option(this, x[1], null, u.contains(x[0]));
            o.setOnClickListener(v -> { Set<String> s2 = Store.uses(this); if (!s2.remove(x[0])) s2.add(x[0]); Store.setUses(this, s2); int y = sv.getScrollY(); uses(); sv.post(() -> sv.scrollTo(0, y)); });
            c.addView(o);
        }
        LinearLayout k = Ui.blueCard(this);
        k.addView(Ui.text(this, empathy(), 15, Color.WHITE, true));
        c.addView(k);
        Button go = Ui.button(this, "Lanjut", true);
        go.setOnClickListener(v -> next());
        c.addView(go);
    }

    /** Kalimat empatik berdasarkan jawaban. */
    private String empathy() {
        Set<String> t = Store.troubles(this);
        if (t.contains("scroll")) return "Susah berhenti scroll itu wajar, aplikasinya memang dirancang begitu. Kita latih pelan-pelan, bukan dilarang total.";
        if (t.contains("delay")) return "Menunda bukan berarti malas. Biasanya tugas terasa terlalu besar. Kita pecah jadi langkah kecil, ya.";
        if (t.contains("sleep")) return "Tidur cukup itu fondasi fokus. Nanti kita atur jeda malam bersama.";
        if (t.contains("anx")) return "Terima kasih sudah jujur. Ruang meditasi dan jurnal bisa jadi tempat istirahat pikiranmu.";
        if (t.contains("game")) return "Main game boleh, asal kamu yang pegang kendali. Kita sepakati batasnya nanti.";
        return "Terima kasih sudah bercerita. Smart Guardian akan menyesuaikan pengingat dengan kebiasaanmu.";
    }

    // ---------------- mari berkesadaran ----------------
    private void mindful() {
        LinearLayout c = page("Mari berkesadaran", "Berhenti sejenak, rasakan napasmu", "Sebelum lanjut, kita latihan 3 napas sadar. Ini latihan yang sama dengan yang muncul saat kamu butuh jeda.");
        android.widget.FrameLayout box = new android.widget.FrameLayout(this);
        box.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 240)));
        android.view.View circle = new android.view.View(this);
        circle.setBackground(Ui.gradient(this, 200));
        int d = Ui.dp(this, 170);
        box.addView(circle, new android.widget.FrameLayout.LayoutParams(d, d, Gravity.CENTER));
        TextView cue = Ui.text(this, "Siap?", 18, Color.WHITE, true);
        cue.setGravity(Gravity.CENTER);
        box.addView(cue, new android.widget.FrameLayout.LayoutParams(d, d, Gravity.CENTER));
        c.addView(box);
        TextView cnt = Ui.text(this, "", 14, Ui.BLUE, true);
        cnt.setGravity(Gravity.CENTER);
        c.addView(cnt);
        Button go = Ui.button(this, "Mulai 3 napas", true);
        Button skip = Ui.button(this, "Lewati", false);
        final int[] n = {0};
        final Runnable[] cycle = new Runnable[1];
        cycle[0] = () -> {
            if (n[0] >= 3) {
                cue.setText("Bagus 🌿"); cnt.setText("Kamu baru saja hadir sepenuhnya di sini.");
                go.setText("Lanjut"); go.setEnabled(true); go.setAlpha(1f); go.setOnClickListener(v -> next());
                Store.inc(this, "breath");
                return;
            }
            n[0]++;
            cnt.setText("Napas " + n[0] + " dari 3");
            cue.setText("Tarik napas…");
            circle.animate().scaleX(1.25f).scaleY(1.25f).setDuration(4000).withEndAction(() -> {
                cue.setText("Hembuskan…");
                circle.animate().scaleX(0.8f).scaleY(0.8f).setDuration(5000).withEndAction(cycle[0]).start();
            }).start();
        };
        circle.setScaleX(0.8f); circle.setScaleY(0.8f);
        go.setOnClickListener(v -> { go.setEnabled(false); go.setAlpha(0.45f); cycle[0].run(); });
        skip.setOnClickListener(v -> { circle.animate().cancel(); next(); });
        c.addView(go);
        c.addView(skip);
        c.addView(Ui.text(this, "Kesadaran digital berarti memakai HP dengan sengaja: tahu kenapa membukanya, dan tahu kapan berhenti.", 13, Ui.MUTED, false));
    }

    // ---------------- mari tulis jurnal pagi ----------------
    private void morning() {
        LinearLayout c = page("Mari menulis jurnal", "Jurnal pertamamu", "Setiap pagi, Smart Guardian akan menyapamu dengan jurnal singkat ini. Isi sekarang untuk mencoba.");
        LinearLayout k = Ui.card(this);
        MorningJournal.form(this, k, this::next);
        c.addView(k);
        Button skip = Ui.button(this, "Lewati, isi besok pagi", false);
        skip.setOnClickListener(v -> next());
        c.addView(skip);
    }

    private void privacy() {
        LinearLayout c = page("Langkah 1 dari 5 · Privasi", "Kamu yang memegang datamu", "Smart Guardian dirancang dengan prinsip privacy by design.");
        LinearLayout a = Ui.card(this);
        a.addView(Ui.text(this, "Yang kami catat", 16, Ui.NAVY, true));
        for (String s : new String[]{"Aplikasi yang dibuka dan durasinya (untuk batas harian)", "Langsung memasang batas otomatis untuk aplikasi yang melewati ambang pemakaian harian", "Jawaban refleksi dan jurnal, tersimpan di ponsel", "Jumlah jeda dan latihan napas"})
            a.addView(Ui.text(this, "✓  " + s, 14, Ui.OK, false));
        c.addView(a);
        LinearLayout n = Ui.card(this);
        n.addView(Ui.text(this, "Yang tidak pernah kami lakukan", 16, Ui.WARN, true));
        for (String s : new String[]{"Diagnosis medis atau label psikiatris", "Rekam layar diam-diam atau membaca ketikan", "Mengirim data ke server atau iklan", "Membaca isi pesan atau riwayat penelusuranmu"})
            n.addView(Ui.text(this, "✕  " + s, 14, Ui.NAVY, false));
        c.addView(n);
        LinearLayout opt = Ui.option(this, "Saya sudah membaca dan setuju", "Data tetap di ponsel ini. Aku bisa menghapusnya kapan saja.", consent);
        opt.setOnClickListener(v -> { consent = !consent; privacy(); });
        c.addView(opt);
        Button go = Ui.button(this, "Saya paham & setuju", true);
        go.setEnabled(consent);
        go.setAlpha(consent ? 1f : 0.45f);
        go.setOnClickListener(v -> next());
        c.addView(go);
    }

    private void perms() {
        LinearLayout c = page("Langkah 2 dari 5 · Izin", "Izin yang dibutuhkan", "Tanpa izin ini, Smart Guardian tidak bisa memberi jeda saat kamu terlalu lama di aplikasi.");
        Perms.addList(this, c);
        Button go = Ui.button(this, Perms.all(this) ? "Lanjut" : "Lewati dulu, atur nanti", Perms.all(this));
        go.setOnClickListener(v -> next());
        c.addView(go);
    }

    private void monster() {
        LinearLayout c = page("Kenali monstermu", "Ke mana waktumu pergi?", "Smart Guardian membaca riwayat pemakaian yang tersimpan di HP ini (biasanya ± 7 hari), lalu langsung memasang batas untuk aplikasi yang melewati ambang.");
        Monster.build(this, c, this::next);
    }

    private void goals() {
        LinearLayout c = page("Langkah 3 dari 5 · Tujuan", "Apa yang ingin kamu tingkatkan?", "Pilih yang terasa penting sekarang. Pertanyaan refleksi dan misi akan menyesuaikan.");
        Set<String> g = Store.goals(this);
        for (String[] x : GOALS) {
            LinearLayout o = Ui.option(this, x[1], x[2], g.contains(x[0]));
            o.setOnClickListener(v -> { Set<String> s = Store.goals(this); if (!s.remove(x[0])) s.add(x[0]); Store.setGoals(this, s); goals(); });
            c.addView(o);
        }
        Button go = Ui.button(this, "Lanjut", true);
        go.setOnClickListener(v -> { if (Store.goals(this).isEmpty()) { android.widget.Toast.makeText(this, "Pilih minimal satu tujuan", android.widget.Toast.LENGTH_SHORT).show(); return; } next(); });
        c.addView(go);
    }

    private void riasec() {
        int n = RQ.length;
        rIdx = Math.max(0, Math.min(rIdx, n - 1));
        LinearLayout c = page("Langkah 4 dari 5 · Tes minat RIASEC", "Apa yang bikin kamu penasaran?", rIdx == 0
                ? n + " pernyataan singkat berbasis teori minat Holland. Sekitar 5 menit. Jawab sesuai yang paling kamu rasakan, bukan yang dianggap benar."
                : "Jawab spontan saja. Tidak ada jawaban salah.");
        LinearLayout top = Ui.row(this);
        top.setLayoutParams(Ui.fullW(this, 8));
        TextView prog = Ui.text(this, "Pernyataan " + (rIdx + 1) + " dari " + n, 13, Ui.BLUE, true);
        prog.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(prog);
        top.addView(Ui.text(this, Math.round(answers.size() * 100f / n) + "%", 13, Ui.MUTED, true));
        c.addView(top);
        c.addView(Ui.bar(this, answers.size() / (float) n, Ui.BLUE));
        String[] milestones = {"Awal yang bagus!", "Seperempat jalan, lanjut!", "Setengah jalan, kamu hebat!", "Sedikit lagi!"};
        if (answers.size() > 0 && answers.size() % (n / 4) == 0 && answers.size() < n) {
            TextView m = Ui.text(this, "✨ " + milestones[Math.min(3, answers.size() * 4 / n)], 13.5f, Ui.OK, true);
            m.setPadding(0, Ui.dp(this, 6), 0, 0);
            c.addView(m);
        }

        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 20), Ui.dp(this, 24), Ui.dp(this, 20), Ui.dp(this, 20));
        card.addView(Ui.text(this, "Seberapa kamu suka…", 13.5f, Ui.MUTED, false));
        TextView q = Ui.text(this, RQ[rIdx][1], 21, Ui.NAVY, true);
        q.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 12));
        card.addView(q);
        for (int v = 4; v >= 0; v--) {
            final int val = v;
            boolean on = answers.containsKey(rIdx) && answers.get(rIdx) == v;
            LinearLayout o = Ui.option(this, SCALE[v][0] + "   " + SCALE[v][1], null, on);
            o.setOnClickListener(x -> {
                answers.put(rIdx, val);
                if (rIdx < n - 1) rIdx++;
                riasec();
                sv.scrollTo(0, 0);
            });
            card.addView(o);
        }
        c.addView(card);
        card.setTranslationX(Ui.dp(this, 40)); card.setAlpha(0f);
        card.animate().translationX(0).alpha(1f).setDuration(220).start();

        LinearLayout nav = Ui.row(this);
        nav.setLayoutParams(Ui.fullW(this, 8));
        Button prev = Ui.button(this, "‹ Sebelumnya", false);
        prev.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        prev.setEnabled(rIdx > 0); prev.setAlpha(rIdx > 0 ? 1f : 0.4f);
        prev.setOnClickListener(x -> { rIdx--; riasec(); });
        nav.addView(prev);
        if (answers.containsKey(rIdx) && rIdx < n - 1) {
            Button nx = Ui.button(this, "Berikutnya ›", false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = Ui.dp(this, 8);
            nx.setLayoutParams(lp);
            nx.setOnClickListener(x -> { rIdx++; riasec(); });
            nav.addView(nx);
        }
        c.addView(nav);

        boolean done = answers.size() == n;
        if (done || rIdx == n - 1) {
            Button go = Ui.button(this, done ? "Lihat hasil minatku" : "Masih ada " + (n - answers.size()) + " pernyataan yang belum dijawab", true);
            go.setEnabled(done);
            go.setAlpha(done ? 1f : 0.45f);
            go.setOnClickListener(v -> {
                Map<String, Integer> t = new LinkedHashMap<>();
                Map<String, Integer> cnt = new LinkedHashMap<>();
                for (String k : new String[]{"R", "I", "A", "S", "E", "C"}) { t.put(k, 0); cnt.put(k, 0); }
                for (Map.Entry<Integer, Integer> e : answers.entrySet()) {
                    String k = RQ[e.getKey()][0];
                    t.put(k, t.get(k) + e.getValue()); cnt.put(k, cnt.get(k) + 1);
                }
                Map<String, Integer> sc = new LinkedHashMap<>();
                for (String k : t.keySet()) sc.put(k, Math.round(20 + t.get(k) / (4f * Math.max(1, cnt.get(k))) * 80));
                Store.setRiasec(this, sc);
                Store.p(this).edit().remove("riasecQ").apply();
                Store.log(this, "Tes RIASEC selesai (" + n + " pernyataan)");
                next();
            });
            c.addView(go);
        }
    }

    private void result() {
        Map<String, Integer> sc = Store.riasec(this);
        String[] a = Archetype.of(sc);
        LinearLayout c = page("Langkah 5 dari 5 · Hasil", a[0], a[1]);
        LinearLayout card = Ui.card(this);
        Ui.Radar r = new Ui.Radar(this, sc);
        r.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 240)));
        card.addView(r);
        java.util.List<String> rk = Archetype.ranked(sc);
        card.addView(Ui.text(this, "Kode Holland-mu: " + rk.get(0) + rk.get(1) + rk.get(2), 18, Ui.BLUE, true));
        card.addView(Ui.text(this, "Tiga minat terkuatmu, dari " + RQ.length + " pernyataan.", 12.5f, Ui.MUTED, false));
        c.addView(card);
        LinearLayout det = Ui.card(this);
        det.addView(Ui.text(this, "Rincian minatmu", 16, Ui.NAVY, true));
        for (String k : rk) {
            String[] info = TYPE_INFO[0];
            for (String[] ti : TYPE_INFO) if (ti[0].equals(k)) info = ti;
            int v = sc.get(k);
            LinearLayout row = Ui.row(this);
            row.setPadding(0, Ui.dp(this, 10), 0, 0);
            TextView nm = Ui.text(this, info[1], 14, Ui.NAVY, true);
            nm.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(nm);
            row.addView(Ui.text(this, v + "", 14, Ui.BLUE, true));
            det.addView(row);
            det.addView(Ui.bar(this, v / 100f, k.equals(rk.get(0)) ? Ui.BLUE : Color.parseColor("#93C5FD")));
            det.addView(Ui.text(this, info[2], 12.5f, Ui.MUTED, false));
        }
        c.addView(det);
        LinearLayout badge = Ui.blueCard(this);

        badge.addView(Ui.text(this, "MILESTONE TERBUKA", 11, Color.parseColor("#BAE6FD"), true));
        badge.addView(Ui.text(this, "Curiosity Pioneer Crest  +50 XP", 18, Color.WHITE, true));
        badge.addView(Ui.text(this, "Misi rasa ingin tahu di luar layar akan disesuaikan dengan minatmu.", 13, Color.parseColor("#DBEAFE"), false));
        c.addView(badge);
        Button go = Ui.button(this, "Terakhir: sepakati aturan pemakaian", true);
        go.setOnClickListener(v -> next());
        c.addView(go);
    }

    private void finishSetup() {
        if (!Store.onboarded(this)) Store.addXp(this, 50);
        Store.setOnboarded(this, true);
        Roles.login(this, Roles.USER);
        startActivity(new Intent(this, RulesActivity.class).putExtra("onboarding", true));
        finish();
    }
}
