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

    @Override protected void onResume() { super.onResume(); if (step == 2) render(); }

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
        TextView h = Ui.text(this, title, 26, Ui.NAVY, true);
        h.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 4));
        col.addView(h);
        if (sub != null) col.addView(Ui.text(this, sub, 14.5f, Ui.MUTED, false));
        sv.removeAllViews();
        sv.addView(col);
        sv.scrollTo(0, 0);
        return col;
    }

    private void next() { step++; render(); }

    private void render() {
        switch (step) {
            case 0: welcome(); break;
            case 1: privacy(); break;
            case 2: perms(); break;
            case 3: goals(); break;
            case 4: riasec(); break;
            case 5: result(); break;
            default: finishSetup();
        }
    }

    private void welcome() {
        LinearLayout c = page("Selamat datang", "Kendali ada di tanganmu", "Smart Guardian membantumu mengenali kebiasaan digital, berhenti sejenak saat perlu, dan membangun fokus dengan caramu sendiri.");
        LinearLayout hero = Ui.blueCard(this);
        hero.setGravity(Gravity.CENTER);
        TextView logo = Ui.text(this, "SG", 40, Color.WHITE, true);
        logo.setGravity(Gravity.CENTER);
        hero.addView(logo);
        TextView s = Ui.text(this, "Monitoring · Intervensi bertingkat · Pengembangan kebiasaan", 13, Color.parseColor("#DBEAFE"), false);
        s.setGravity(Gravity.CENTER);
        hero.addView(s);
        c.addView(hero);
        c.addView(Ui.label(this, "Siapa namamu?"));
        EditText name = new EditText(this);
        name.setHint("Nama panggilan");
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        name.setText(Store.name(this).equals("Kamu") ? "" : Store.name(this));
        c.addView(name);
        Button go = Ui.button(this, "Mulai pengaturan", true);
        go.setOnClickListener(v -> { String n = name.getText().toString().trim(); Store.setName(this, n.isEmpty() ? "Kamu" : n); next(); });
        c.addView(go);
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
