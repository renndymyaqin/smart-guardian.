package id.unesa.smartguardian;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Random;

/** Jurnal reflektif dengan pendeteksi pola pikir bertumbuh. */
public class JournalActivity extends Activity {

    static final String[] PROMPTS = {
            "Apa yang terasa sulit hari ini, dan apa yang akan kamu coba berikutnya?",
            "Tadi apa yang membuatmu terus membuka HP? Apa yang bisa kamu lakukan lain kali?",
            "Ceritakan satu kesalahan hari ini dan pelajaran darinya.",
            "Kemampuan apa yang ingin kamu latih minggu ini? Bagaimana caranya?"
    };
    static final String[] MOODS = {"Senang", "Tenang", "Netral", "Lelah", "Khawatir", "Frustrasi"};

    private String mood;
    private ScrollView sv;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.NAVY);
        mood = getIntent().getStringExtra("mood");
        sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        setContentView(sv);
        write("");
    }

    private void write(String draft) {
        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 28), p, Ui.dp(this, 40));
        c.addView(Ui.hero(this, "Jurnal Reflektif", "Tulis dengan jujur. Smart Guardian akan membaca pola pikir dalam kalimatmu dan memberi saran kalimat pengganti. Tersimpan hanya di ponsel ini.", R.drawable.il_journal, true));
        c.addView(Ui.label(this, "Perasaan"));
        LinearLayout mr = Ui.row(this);
        mr.setGravity(Gravity.START);
        LinearLayout mr2 = Ui.row(this);
        for (int i = 0; i < MOODS.length; i++) {
            String m = MOODS[i];
            TextView chip = Ui.text(this, m, 13, m.equals(mood) ? Color.WHITE : Ui.BLUE, true);
            chip.setBackground(Ui.round(m.equals(mood) ? Ui.BLUE : Ui.SOFT, Ui.dp(this, 16)));
            chip.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, Ui.dp(this, 4), Ui.dp(this, 6), 0);
            chip.setLayoutParams(lp);
            final EditText[] holder = new EditText[1];
            chip.setOnClickListener(v -> { mood = m; write(currentText()); });
            (i < 3 ? mr : mr2).addView(chip);
        }
        c.addView(mr);
        c.addView(mr2);
        c.addView(Ui.label(this, "Pertanyaan pemantik"));
        c.addView(Ui.text(this, PROMPTS[new Random().nextInt(PROMPTS.length)], 15.5f, Ui.NAVY, true));
        EditText e = new EditText(this);
        e.setTag("jt");
        e.setMinLines(5);
        e.setGravity(Gravity.TOP);
        e.setHint("Contoh: Aku belum bisa fokus mengerjakan matematika, besok aku mau coba belajar 20 menit tanpa HP.");
        e.setBackground(Ui.stroke(this, Color.WHITE, Color.parseColor("#DCE5F5")));
        e.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        e.setText(draft);
        e.setLayoutParams(Ui.fullW(this, 8));
        c.addView(e);
        Button go = Ui.button(this, "Analisis pola pikir & simpan", true);
        go.setOnClickListener(v -> {
            String t = e.getText().toString().trim();
            if (t.length() < 8) { e.setError("Tulis minimal satu kalimat"); return; }
            result(t);
        });
        c.addView(go);
        sv.removeAllViews();
        sv.addView(c);
    }

    private String currentText() {
        EditText e = sv.findViewWithTag("jt");
        return e == null ? "" : e.getText().toString();
    }

    private void result(String text) {
        GrowthMindset.Result r = GrowthMindset.analyze(text);
        Store.addJournal(this, mood == null ? "Netral" : mood, text, r);
        Store.inc(this, "journal");
        if (r.label.equals("Bertumbuh")) Store.mindsetAnswer(this, true);
        else if (r.label.equals("Cenderung tetap")) Store.mindsetAnswer(this, false);
        Store.log(this, "Jurnal disimpan · pola pikir: " + r.label + " (" + r.score + ")");

        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 28), p, Ui.dp(this, 40));
        c.addView(Ui.text(this, "Hasil deteksi pola pikir", 24, Ui.NAVY, true));
        LinearLayout head = Ui.blueCard(this);
        head.addView(Ui.text(this, "POLA PIKIR TERDETEKSI", 11, Color.parseColor("#BAE6FD"), true));
        head.addView(Ui.text(this, r.label, 28, Color.WHITE, true));
        head.addView(Ui.text(this, r.feedback, 14, Color.parseColor("#DBEAFE"), false));
        c.addView(head);
        boolean grow = r.label.equals("Bertumbuh");
        c.addView(Ui.cinema(this, grow ? R.drawable.cine_tunas : R.drawable.cine_pendaki, grow ? "TERUS TUMBUH" : "SATU LANGKAH LAGI",
                grow ? "Kata-katamu hari ini adalah benih untuk dirimu besok." : "Pikiran \u201Caku tidak bisa\u201D hanyalah tanda kamu sedang di tengah pendakian.",
                grow ? "Simpan kebiasaan menulis ini." : "Coba baca saran kalimat pengganti di bawah.", 180));
        LinearLayout sc = Ui.card(this);
        sc.addView(Ui.text(this, "Skala: tetap ← → bertumbuh", 13, Ui.MUTED, false));
        sc.addView(Ui.bar(this, (r.score + 100) / 200f, r.score >= 40 ? Ui.OK : r.score > -40 ? Ui.AMBER : Ui.WARN));
        c.addView(sc);
        if (!r.growth.isEmpty()) {
            LinearLayout g = Ui.card(this);
            g.addView(Ui.text(this, "Kata bertumbuh yang kamu pakai", 15, Ui.OK, true));
            g.addView(Ui.text(this, "“" + String.join("”, “", r.growth) + "”", 14, Ui.NAVY, false));
            c.addView(g);
        }
        if (!r.fixed.isEmpty()) {
            LinearLayout f = Ui.card(this);
            f.addView(Ui.text(this, "Kalimat yang menutup peluang", 15, Ui.WARN, true));
            f.addView(Ui.text(this, "“" + String.join("”, “", r.fixed) + "”", 14, Ui.NAVY, false));
            f.addView(Ui.text(this, "Coba ganti dengan:", 13, Ui.MUTED, true));
            for (String s : r.reframes) f.addView(Ui.text(this, "→ " + s, 14, Ui.BLUE, true));
            c.addView(f);
        }
        LinearLayout q = Ui.card(this);
        q.addView(Ui.text(this, "Tulisanmu", 13, Ui.MUTED, true));
        q.addView(Ui.text(this, text, 14, Ui.NAVY, false));
        c.addView(q);
        Button home = Ui.button(this, "Selesai", true);
        home.setOnClickListener(v -> { startActivity(new Intent(this, MainActivity.class)); finish(); });
        c.addView(home);
        Button again = Ui.button(this, "Tulis ulang dengan kalimat bertumbuh", false);
        again.setOnClickListener(v -> write(text));
        c.addView(again);
        sv.removeAllViews();
        sv.addView(c);
        sv.scrollTo(0, 0);
    }
}
