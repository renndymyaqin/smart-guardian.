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

    static final String[][] RQ = {
            {"R", "Membongkar dan merakit alat atau mainan"}, {"I", "Mencari tahu kenapa sesuatu bisa terjadi"},
            {"A", "Menggambar, desain, atau membuat video"}, {"S", "Membantu teman yang kesulitan belajar"},
            {"E", "Memimpin kelompok saat kerja proyek"}, {"C", "Menyusun jadwal dan catatan yang rapi"},
            {"R", "Berkebun, olahraga, atau kegiatan di luar ruangan"}, {"I", "Memecahkan teka-teki logika"},
            {"A", "Menulis cerita atau membuat musik"}, {"S", "Menjadi pendengar untuk masalah teman"},
            {"E", "Menjual atau mempromosikan ide"}, {"C", "Mengelola data atau keuangan kelas"}
    };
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

    @Override protected void onResume() { super.onResume(); if (step == 7) render(); }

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
        if (step == 4) {   // latihan napas punya lingkaran sendiri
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
            case 8: goals(); break;
            case 9: riasec(); break;
            case 10: result(); break;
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
        for (String s : new String[]{"Aplikasi yang dibuka dan durasinya (untuk batas harian)", "Jawaban refleksi dan jurnal, tersimpan di ponsel", "Jumlah jeda dan latihan napas"})
            a.addView(Ui.text(this, "✓  " + s, 14, Ui.OK, false));
        c.addView(a);
        LinearLayout n = Ui.card(this);
        n.addView(Ui.text(this, "Yang tidak pernah kami lakukan", 16, Ui.WARN, true));
        for (String s : new String[]{"Diagnosis medis atau label psikiatris", "Rekam layar diam-diam atau membaca ketikan", "Mengirim data ke server atau iklan", "Mengunci aplikasi tanpa kesepakatan"})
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
        LinearLayout c = page("Langkah 4 dari 5 · Curiosity", "Temukan apa yang bikin kamu penasaran", "12 pilihan cepat berbasis teori minat Holland (RIASEC). Tidak ada jawaban salah.");
        TextView prog = Ui.text(this, answers.size() + " dari 12 dijawab", 13, Ui.BLUE, true);
        c.addView(prog);
        c.addView(Ui.bar(this, answers.size() / 12f, Ui.BLUE));
        String[] labels = {"Kurang", "Lumayan", "Seru!"};
        for (int i = 0; i < RQ.length; i++) {
            final int qi = i;
            LinearLayout card = Ui.card(this);
            card.addView(Ui.text(this, (i + 1) + ". " + RQ[i][1], 14.5f, Ui.NAVY, true));
            LinearLayout r = Ui.row(this);
            for (int v = 0; v < 3; v++) {
                final int val = v * 2;
                Button b = Ui.button(this, labels[v], answers.containsKey(qi) && answers.get(qi) == val);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                lp.setMargins(Ui.dp(this, 3), Ui.dp(this, 8), Ui.dp(this, 3), 0);
                b.setLayoutParams(lp);
                b.setTextSize(13);
                b.setOnClickListener(x -> { int y = sv.getScrollY(); answers.put(qi, val); riasec(); sv.post(() -> sv.scrollTo(0, y)); });
                r.addView(b);
            }
            card.addView(r);
            c.addView(card);
        }
        Button go = Ui.button(this, "Lihat hasil", true);
        boolean done = answers.size() == 12;
        go.setEnabled(done);
        go.setAlpha(done ? 1f : 0.45f);
        go.setOnClickListener(v -> {
            Map<String, Integer> t = new LinkedHashMap<>();
            for (String k : new String[]{"R", "I", "A", "S", "E", "C"}) t.put(k, 0);
            for (Map.Entry<Integer, Integer> e : answers.entrySet()) t.put(RQ[e.getKey()][0], t.get(RQ[e.getKey()][0]) + e.getValue());
            Map<String, Integer> sc = new LinkedHashMap<>();
            for (Map.Entry<String, Integer> e : t.entrySet()) sc.put(e.getKey(), Math.round(35 + e.getValue() / 8f * 60));
            Store.setRiasec(this, sc);
            next();
        });
        c.addView(go);
    }

    private void result() {
        Map<String, Integer> sc = Store.riasec(this);
        String[] a = Archetype.of(sc);
        LinearLayout c = page("Langkah 5 dari 5 · Hasil", a[0], a[1]);
        LinearLayout card = Ui.card(this);
        Ui.Radar r = new Ui.Radar(this, sc);
        r.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 240)));
        card.addView(r);
        c.addView(card);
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
        startActivity(new Intent(this, RulesActivity.class).putExtra("onboarding", true));
        finish();
    }
}
