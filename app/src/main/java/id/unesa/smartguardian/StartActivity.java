package id.unesa.smartguardian;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.Calendar;
import java.util.Locale;

/**
 * "Mulai Sekarang": dari niat/tugas yang dipencet, aplikasi merekomendasikan gerakan pembuka 2 menit,
 * rencana kalau-maka, gaya belajar sesuai RIASEC, lalu menemani dengan pengatur waktu fokus.
 * Rekomendasi disusun di perangkat berdasarkan isi niat, energi pagi, jam, dan tipe minat.
 */
public class StartActivity extends Activity {

    // ------------------------------------------------------------------ mesin rekomendasi

    /** {domain, label, kata kunci (dipisah |), 3 gerakan pembuka, alat/lingkungan, kalau-maka} */
    static final String[][] DOMAINS = {
            {"bahasa", "Belajar bahasa", "bahasa|inggris|english|arab|jepang|korea|mandarin|jerman|kosakata|vocab|grammar|toefl|ielts|speaking",
                    "Tulis 5 kosakata baru, lalu ucapkan keras-keras", "Putar 1 lagu atau video berbahasa itu, catat 3 kata yang kamu tangkap", "Tulis 3 kalimat tentang harimu dalam bahasa itu",
                    "Siapkan buku catatan kosakata di samping HP", "membuka media sosial, aku hafalkan 3 kosakata dulu"},
            {"matematika", "Matematika & hitungan", "matematika|mtk|math|fisika|kimia|hitung|rumus|soal|statistik|akuntansi",
                    "Kerjakan 1 soal paling mudah dulu", "Tulis ulang 1 rumus beserta satu contohnya", "Tandai 1 soal yang membingungkan untuk ditanyakan",
                    "Siapkan kertas coretan dan pensil di meja", "pulang sekolah, aku kerjakan 1 soal sebelum memegang HP"},
            {"menulis", "Menulis tugas", "tugas|laporan|esai|essay|makalah|skripsi|artikel|proposal|menulis|nulis|resume|ringkasan|ppt|presentasi",
                    "Buka dokumennya, tulis judul dan 3 poin kasar", "Tulis 1 paragraf jelek dulu, rapikan nanti", "Kumpulkan 1 sumber atau referensi",
                    "Tutup semua tab kecuali dokumen tugas", "membuka laptop, aku buka dokumen tugas lebih dulu"},
            {"membaca", "Membaca", "baca|membaca|buku|novel|bab|materi|modul",
                    "Baca 1 halaman saja", "Tulis 1 kalimat inti dari yang kamu baca", "Taruh buku terbuka di tempat yang terlihat",
                    "Taruh buku di atas HP supaya buku yang tersentuh duluan", "ingin scroll sebelum tidur, aku baca 2 halaman dulu"},
            {"koding", "Ngoding", "koding|coding|code|program|python|java|web|aplikasi|bug|github",
                    "Buka editor dan jalankan proyeknya", "Perbaiki 1 error atau tulis 1 fungsi kecil", "Tulis 3 langkah TODO berikutnya",
                    "Matikan notifikasi selain editor", "menyalakan laptop, aku jalankan proyek dulu sebelum membuka browser"},
            {"olahraga", "Olahraga", "olahraga|lari|jogging|gym|senam|push|squat|sepeda|jalan kaki|renang|futsal|badminton|sehat",
                    "Pakai sepatu dan berdiri di luar pintu", "Jalan di tempat atau 10 kali squat selama 2 menit", "Peregangan 2 menit sambil napas panjang",
                    "Siapkan baju olahraga di dekat kasur", "bangun tidur, aku langsung pakai sepatu olahraga"},
            {"ibadah", "Ibadah", "ngaji|mengaji|quran|al-quran|salat|sholat|shalat|doa|dzikir|zikir|tilawah|ibadah",
                    "Ambil wudu dulu", "Baca 1 halaman atau beberapa ayat", "Duduk tenang 2 menit setelah salat",
                    "Taruh mushaf di tempat yang mudah dijangkau", "selesai salat, aku baca satu halaman sebelum membuka HP"},
            {"seni", "Berkarya", "gambar|menggambar|desain|design|musik|gitar|piano|lagu|video|edit|konten|foto|lukis",
                    "Buka alatnya dan buat 1 sketsa atau nada", "Cari 1 referensi lalu tiru selama 2 menit", "Kerjakan bagian paling mudah dulu",
                    "Siapkan alat berkarya di meja sebelum tidur", "merasa bosan, aku buat satu sketsa kecil"},
            {"beres", "Beres-beres", "rapikan|beres|bersih|cuci|kamar|meja|lemari|setrika|sapu",
                    "Rapikan 1 area kecil saja, misalnya meja", "Buang 5 barang yang tidak terpakai", "Putar 1 lagu dan rapikan sampai lagunya habis",
                    "Siapkan kantong sampah di dekat area kerja", "pulang ke rumah, aku rapikan meja 2 menit"},
            {"tidur", "Tidur cukup", "tidur|istirahat|begadang|bangun pagi",
                    "Taruh HP di luar kamar atau jauh dari kasur", "Redupkan lampu dan siapkan baju besok", "Tulis 3 hal yang kamu syukuri hari ini",
                    "Pasang alarm di jam weker, bukan HP", "jam 21.30, aku taruh HP di luar kamar"},
            {"belajar", "Belajar", "belajar|ujian|ulangan|pr|uts|uas|pelajaran|kuis|quiz|sekolah|kuliah|hafalan|hafal",
                    "Siapkan meja: buku terbuka, HP dijauhkan", "Baca ulang catatan terakhir selama 2 menit", "Buat 3 pertanyaan dari materinya",
                    "Taruh HP di ruangan lain selama belajar", "pulang sekolah, aku buka buku pelajaran selama 2 menit"}
    };
    static final String[] GENERIC = {"umum", "Langkah pertama", "",
            "Tulis langkah pertamanya dalam 1 kalimat", "Siapkan alat yang dibutuhkan", "Kerjakan 2 menit saja, boleh berhenti setelahnya",
            "Jauhkan HP selama mengerjakan", "ingin membuka HP, aku kerjakan 2 menit dulu"};

    static String[] domain(String goal) {
        String t = " " + goal.toLowerCase(Locale.ROOT) + " ";
        String[] best = GENERIC; int bestHits = 0;
        for (String[] d : DOMAINS) {
            int hits = 0;
            for (String k : d[2].split("\\|")) if (t.contains(k)) hits += k.length() > 4 ? 2 : 1;
            if (hits > bestHits) { bestHits = hits; best = d; }
        }
        return best;
    }

    /** Durasi awal yang disarankan dari energi pagi dan jam. */
    static int suggestMinutes(Context c) {
        String en = Planner.intention(c).optString("energy");
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (en.contains("Rendah") || h >= 21) return 2;
        if (en.contains("Tinggi") && h < 20) return 25;
        return 5;
    }

    // ------------------------------------------------------------------ layar

    public static void open(Context c, String goal) {
        GuardService.dismissOverlay();
        ProtectorService.dismissOverlay();
        Intent i = new Intent(c, StartActivity.class).putExtra("goal", goal);
        if (!(c instanceof Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(i);
    }

    private String goal;
    private ScrollView sv;
    private CountDownTimer timer;
    private int minutes;
    private String chosenMove;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.NAVY);
        goal = getIntent().getStringExtra("goal");
        if (goal == null || goal.isEmpty()) goal = Planner.intention(this).optString("goal", "Langkah pertama");
        minutes = suggestMinutes(this);
        sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        setContentView(sv);
        plan();
    }

    @Override protected void onDestroy() { if (timer != null) timer.cancel(); super.onDestroy(); }

    private LinearLayout page() {
        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 24), p, Ui.dp(this, 40));
        c.setLayoutParams(new FrameLayout.LayoutParams(-1, -2));
        return c;
    }

    private void plan() {
        String[] d = domain(goal);
        LinearLayout c = page();
        LinearLayout head = Ui.blueCard(this);
        head.addView(Ui.text(this, "MULAI SEKARANG · " + d[1].toUpperCase(new Locale("id")), 11, Color.parseColor("#BAE6FD"), true));
        head.addView(Ui.text(this, goal, 22, Color.WHITE, true));
        head.addView(Ui.text(this, "Tidak perlu menunggu semangat. Mulai dari gerakan sekecil mungkin, semangat biasanya datang setelah mulai.", 13.5f, Color.parseColor("#DBEAFE"), false));
        c.addView(head);

        c.addView(Ui.label(this, "PILIH GERAKAN PEMBUKA"));
        for (int i = 3; i <= 5; i++) {
            final String mv = d[i];
            LinearLayout row = Ui.option(this, mv, i == 3 ? "Paling ringan · 2 menit" : "± 2 menit", i == 3);
            row.setOnClickListener(v -> { chosenMove = mv; focus(); });
            c.addView(row);
        }

        c.addView(Ui.label(this, "RENCANA KALAU-MAKA"));
        LinearLayout k = Ui.card(this);
        String ifThen = "Kalau " + d[7] + ".";
        k.addView(Ui.text(this, ifThen, 15.5f, Ui.NAVY, true));
        k.addView(Ui.text(this, "Rencana “kalau-maka” menempelkan kebiasaan baru ke situasi yang sudah pasti terjadi, sehingga kamu tidak perlu mengandalkan niat saja.", 13, Ui.MUTED, false));
        Button hb = Ui.button(this, "Jadikan habit harian", false);
        hb.setOnClickListener(v -> {
            String[] parts = d[7].split(", ", 2);
            boolean ok = Planner.addHabit(this, parts.length > 1 ? capital(parts[1]) : d[3], parts.length > 1 ? "saat " + parts[0] : "setiap hari");
            hb.setText(ok ? "✓ Masuk ke daftar habit" : "Habit sudah penuh (maks. " + Planner.MAX_HABITS + ")");
            hb.setEnabled(false);
        });
        k.addView(hb);
        c.addView(k);

        LinearLayout env = Ui.card(this);
        env.addView(Ui.text(this, "Atur lingkunganmu", 15, Ui.NAVY, true));
        env.addView(Ui.dot(this, Ui.BLUE, d[6], 13.5f, Ui.NAVY, false));
        env.addView(Ui.dot(this, Ui.BLUE, "Aplikasi yang kamu batasi tetap terkunci selama fokus", 13.5f, Ui.NAVY, false));
        c.addView(env);

        try {
            String[] st = Planner.style(this);
            if (st != null) {
                LinearLayout r = Ui.card(this);
                r.addView(Ui.text(this, "Sesuai gayamu: " + st[0], 15, Ui.NAVY, true));
                r.addView(Ui.text(this, st[1], 13.5f, Ui.MUTED, false));
                c.addView(r);
            }
        } catch (Exception ignored) {}

        Button go = Ui.button(this, "Mulai " + minutes + " menit sekarang", true);
        go.setOnClickListener(v -> { chosenMove = d[3]; focus(); });
        c.addView(go);
        Button back = Ui.button(this, "Nanti saja", false);
        back.setOnClickListener(v -> finish());
        c.addView(back);

        sv.removeAllViews();
        sv.addView(c);
        Ui.polish(c);
        Ui.reveal(c);
    }

    private static String capital(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    // ------------------------------------------------------------------ fokus

    private void focus() {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        LinearLayout c = page();
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(Ui.text(this, "FOKUS · " + goal, 12, Ui.BLUE, true));
        TextView mv = Ui.text(this, chosenMove, 20, Ui.NAVY, true);
        mv.setGravity(Gravity.CENTER);
        mv.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 16));
        c.addView(mv);

        LinearLayout chips = Ui.row(this);
        chips.setGravity(Gravity.CENTER);
        for (int m : new int[]{2, 5, 15, 25}) {
            TextView ch = Ui.text(this, m + " mnt", 13, m == minutes ? Color.WHITE : Ui.BLUE, true);
            ch.setBackground(Ui.round(m == minutes ? Ui.BLUE : Ui.SOFT, Ui.dp(this, 16)));
            ch.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(Ui.dp(this, 3), 0, Ui.dp(this, 3), 0);
            ch.setLayoutParams(lp);
            ch.setOnClickListener(v -> { minutes = m; if (timer != null) timer.cancel(); focus(); });
            chips.addView(ch);
        }
        c.addView(chips);

        Ring ring = new Ring(this);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(Ui.dp(this, 240), Ui.dp(this, 240));
        rl.gravity = Gravity.CENTER_HORIZONTAL;
        rl.topMargin = Ui.dp(this, 20);
        c.addView(ring, rl);
        TextView hint = Ui.text(this, "Cukup mulai. Kalau sudah lewat waktunya dan masih ingin lanjut, lanjutkan saja.", 13, Ui.MUTED, false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, Ui.dp(this, 16), 0, 0);
        c.addView(hint);
        Button stop = Ui.button(this, "Berhenti", false);
        stop.setOnClickListener(v -> { if (timer != null) timer.cancel(); plan(); });
        c.addView(stop);
        sv.removeAllViews();
        sv.addView(c);

        final long total = minutes * 60_000L;
        if (timer != null) timer.cancel();
        Store.inc(this, "startMove");
        Store.log(this, "Mulai fokus " + minutes + " menit: " + chosenMove);
        timer = new CountDownTimer(total, 250) {
            @Override public void onTick(long left) { ring.set(1f - left / (float) total, left); }
            @Override public void onFinish() { ring.set(1f, 0); done(); }
        }.start();
    }

    private void done() {
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        Store.addXp(this, 15);
        LinearLayout c = page();
        c.addView(Ui.cinema(this, R.drawable.cine_tunas, "KAMU SUDAH MULAI", "Bagian tersulit sudah kamu lewati: memulai.", minutes + " menit fokus untuk “" + goal + "”.", 200));
        JSONObject task = null;
        for (JSONObject t : Planner.list(this, true)) if (t.optString("t").equalsIgnoreCase(goal)) { task = t; break; }
        if (task != null) {
            final long id = task.optLong("id");
            Button fin = Ui.button(this, "Tandai tugas ini selesai", true);
            fin.setOnClickListener(v -> { Planner.toggleTask(this, id); fin.setText("✓ Selesai"); fin.setEnabled(false); });
            c.addView(fin);
        }
        Button more = Ui.button(this, "Lanjut " + Math.max(5, minutes) + " menit lagi", task == null);
        more.setOnClickListener(v -> { minutes = Math.max(5, minutes); focus(); });
        c.addView(more);
        Button end = Ui.button(this, "Cukup untuk sekarang", false);
        end.setOnClickListener(v -> finish());
        c.addView(end);
        sv.removeAllViews();
        sv.addView(c);
        Ui.reveal(c);
    }

    /** Cincin hitung mundur. */
    static class Ring extends View {
        private float frac; private long left;
        private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG), fg = new Paint(Paint.ANTI_ALIAS_FLAG), tx = new Paint(Paint.ANTI_ALIAS_FLAG);
        Ring(Context c) {
            super(c);
            float w = Ui.dp(c, 14);
            bg.setStyle(Paint.Style.STROKE); bg.setStrokeWidth(w); bg.setColor(Color.parseColor("#DBEAFE"));
            fg.setStyle(Paint.Style.STROKE); fg.setStrokeWidth(w); fg.setColor(Ui.BLUE); fg.setStrokeCap(Paint.Cap.ROUND);
            tx.setColor(Ui.NAVY); tx.setTextAlign(Paint.Align.CENTER); tx.setTextSize(Ui.dp(c, 44)); tx.setFakeBoldText(true);
        }
        void set(float f, long l) { frac = f; left = l; invalidate(); }
        @Override protected void onDraw(Canvas cv) {
            float s = Math.min(getWidth(), getHeight()), pad = bg.getStrokeWidth();
            RectF r = new RectF(pad, pad, s - pad, s - pad);
            cv.drawArc(r, 0, 360, false, bg);
            cv.drawArc(r, -90, 360 * frac, false, fg);
            long sec = (left + 999) / 1000;
            cv.drawText(String.format(Locale.US, "%d:%02d", sec / 60, sec % 60), s / 2, s / 2 + tx.getTextSize() / 3, tx);
        }
    }
}
