package id.unesa.smartguardian;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** Laporan perubahan perilaku: baseline vs fase intervensi, per minggu, plus ekspor CSV untuk analisis. */
public class BehaviorActivity extends Activity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.NAVY);
        Behavior.snapshot(this);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 24), p, Ui.dp(this, 40));
        c.setLayoutParams(new FrameLayout.LayoutParams(-1, -2));
        sv.addView(c);
        setContentView(sv);

        c.addView(Ui.hero(this, "Ukur Perubahan Perilaku", "Membandingkan kebiasaanmu sebelum dan sesudah Smart Guardian, dari data pemakaian HP yang tercatat otomatis. Tanpa isi chat, tanpa isi konten.", R.drawable.il_insights, true));

        int base = Behavior.baseline(this), bd = Behavior.baselineDays(this);
        List<int[]> wk = Behavior.weekly(this);
        int last = -1;
        for (int[] w : wk) if (w[1] >= 0) last = w[1];

        LinearLayout hero = Ui.blueCard(this);
        hero.addView(Ui.text(this, "KODE PARTISIPAN " + Behavior.pid(this), 11.5f, Color.parseColor("#BAE6FD"), true));
        if (base >= 0 && last >= 0) {
            int ch = base == 0 ? 0 : Math.round((last - base) * 100f / base);
            hero.addView(Ui.text(this, (ch <= 0 ? "▼ " : "▲ ") + Math.abs(ch) + "%", 40, Color.WHITE, true));
            hero.addView(Ui.text(this, "Rata-rata minggu terakhir " + last + " menit/hari di aplikasi berbatas, dibanding baseline " + base + " menit/hari (median " + bd + " hari sebelum mulai).", 13.5f, Color.parseColor("#DBEAFE"), false));
        } else {
            hero.addView(Ui.text(this, base >= 0 ? "Baseline: " + base + " menit/hari" : "Baseline belum ada", 24, Color.WHITE, true));
            hero.addView(Ui.text(this, "Data fase intervensi terkumpul setiap hari. Laporan muncul setelah ada catatan harian.", 13.5f, Color.parseColor("#DBEAFE"), false));
        }
        c.addView(hero);

        // grafik 14 hari
        int n = Math.min(14, Behavior.daysSince(Behavior.startDay(this)) + 1);
        if (n >= 2) {
            long[] v = new long[n]; String[] lab = new String[n];
            for (int i = 0; i < n; i++) {
                int off = i - (n - 1);
                int m = Behavior.minutesOn(this, off);
                v[i] = Math.max(0, m);
                String d = Behavior.day(off);
                lab[i] = d.substring(6);
            }
            c.addView(Ui.label(this, "MENIT HARIAN · GARIS = BATAS TOTAL"));
            LinearLayout k = Ui.card(this);
            k.addView(new GuardianActivity.Bars(this, v, lab, Behavior.totalLimit(this)), new LinearLayout.LayoutParams(-1, Ui.dp(this, 170)));
            c.addView(k);
        }

        c.addView(Ui.label(this, "PER MINGGU"));
        LinearLayout t = Ui.card(this);
        t.addView(row("Fase", "Menit/hari", "Hari patuh", "Pelanggaran/hari", "% bertumbuh", true));
        t.addView(row("Baseline", base >= 0 ? "" + base : "-", "-", "-", "-", false));
        for (int[] w : wk)
            t.addView(row("Minggu " + w[0], w[1] >= 0 ? "" + w[1] : "-", w[3] > 0 ? w[2] + "/" + w[3] : "-", String.format(java.util.Locale.US, "%.1f", w[4] / 10f), w[5] >= 0 ? w[5] + "%" : "-", false));
        c.addView(t);

        LinearLayout m = Ui.card(this);
        m.addView(Ui.text(this, "Apa yang diukur", 15, Ui.NAVY, true));
        String[] it = {
                "Menit harian di aplikasi berbatas (data perangkat, objektif)",
                "Hari patuh: menit harian tidak melewati total batas",
                "Pelanggaran: jeda paksa, kunci batas, doomscroll, konten dewasa/judi, buka darurat",
                "Proporsi jawaban pola pikir bertumbuh dari kartu, jurnal, dan game",
                "Keterlibatan: jurnal, napas tenang, tugas selesai, tantangan game"
        };
        for (String s : it) m.addView(Ui.dot(this, Ui.BLUE, s, 13.5f, Ui.NAVY, false));
        m.addView(Ui.text(this, "Pelengkap di luar aplikasi (pra dan pasca): skala adiksi smartphone versi Indonesia (SAS-SV), skala kontrol diri (BSCS versi Indonesia), dan skala pola pikir yang sudah divalidasi. Cocokkan dengan kode partisipan di atas.", 12.5f, Ui.MUTED, false));
        c.addView(m);

        Button ex = Ui.button(this, "Ekspor data harian (CSV) untuk analisis", true);
        ex.setOnClickListener(v -> startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, "Data Smart Guardian " + Behavior.pid(this))
                .putExtra(Intent.EXTRA_TEXT, Behavior.csv(this)), "Kirim data")));
        c.addView(ex);
        TextView note = Ui.text(this, "Data yang diekspor hanya angka harian dengan kode partisipan: tanpa nama, isi pesan, situs, atau tulisan jurnal.", 12, Ui.MUTED, false);
        note.setPadding(0, Ui.dp(this, 6), 0, 0);
        c.addView(note);
        Button back = Ui.button(this, "Kembali", false);
        back.setOnClickListener(v -> finish());
        c.addView(back);
    }

    private LinearLayout row(String a, String b, String c2, String d, String e, boolean head) {
        LinearLayout r = Ui.row(this);
        r.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        String[] v = {a, b, c2, d, e};
        float[] wt = {1.3f, 1f, 1f, 1.2f, 1f};
        for (int i = 0; i < v.length; i++) {
            TextView t = Ui.text(this, v[i], head ? 11.5f : 13.5f, head ? Ui.MUTED : Ui.NAVY, head || i == 0);
            t.setGravity(i == 0 ? Gravity.START : Gravity.CENTER);
            r.addView(t, new LinearLayout.LayoutParams(0, -2, wt[i]));
        }
        return r;
    }
}
