package id.unesa.smartguardian;

import android.app.Activity;
import android.graphics.Color;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Jurnal pagi: perasaan, rasa syukur, niat hari ini, dan langkah kecil pertama.
 * Dipakai di onboarding dan di pop-up pagi setiap hari.
 */
public final class MorningJournal {
    private MorningJournal() {}

    static final String[][] MOODS = {{"😄", "Semangat"}, {"🙂", "Biasa"}, {"😴", "Ngantuk"}, {"😟", "Cemas"}, {"😞", "Sedih"}};

    static final String[] AFFIRM = {
            "Hari ini aku belajar sedikit demi sedikit, dan itu cukup.",
            "Aku tidak harus sempurna, aku hanya perlu mulai.",
            "Perhatianku berharga. Aku yang memilih ke mana ia pergi.",
            "Satu langkah kecil hari ini lebih baik daripada rencana besar yang ditunda.",
            "Aku bisa merasa lelah dan tetap memilih hal yang baik untukku."
    };

    public static void form(Activity a, LinearLayout c, Runnable onDone) {
        String date = new SimpleDateFormat("EEEE, d MMMM", new Locale("id", "ID")).format(new Date());
        c.addView(Ui.text(a, "☀️  Jurnal pagi · " + date, 13, Ui.BLUE, true));
        c.addView(Ui.text(a, "Selamat pagi, " + Store.name(a) + "!", 22, Ui.NAVY, true));
        TextView af = Ui.text(a, "“" + AFFIRM[(int) (Math.random() * AFFIRM.length)] + "”", 14, Ui.MUTED, false);
        af.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 8));
        c.addView(af);

        c.addView(q(a, "Bagaimana perasaanmu pagi ini?"));
        final String[] mood = {""};
        LinearLayout mr = Ui.row(a);
        for (String[] m : MOODS) {
            LinearLayout chip = Ui.column(a);
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(Ui.stroke(a, Color.WHITE, Color.parseColor("#DCE5F5")));
            int pd = Ui.dp(a, 6);
            chip.setPadding(pd, pd, pd, pd);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(Ui.dp(a, 2), Ui.dp(a, 4), Ui.dp(a, 2), 0);
            chip.setLayoutParams(lp);
            TextView e = Ui.text(a, m[0], 22, Ui.NAVY, false); e.setGravity(Gravity.CENTER); chip.addView(e);
            TextView l = Ui.text(a, m[1], 10.5f, Ui.MUTED, true); l.setGravity(Gravity.CENTER); chip.addView(l);
            chip.setOnClickListener(v -> {
                mood[0] = m[0] + " " + m[1];
                for (int i = 0; i < mr.getChildCount(); i++) mr.getChildAt(i).setBackground(Ui.stroke(a, mr.getChildAt(i) == chip ? Color.parseColor("#EFF5FF") : Color.WHITE, mr.getChildAt(i) == chip ? Ui.BLUE : Color.parseColor("#DCE5F5")));
            });
            mr.addView(chip);
        }
        c.addView(mr);

        c.addView(q(a, "Satu hal yang kamu syukuri hari ini"));
        EditText grat = edit(a, "Aku bersyukur karena…");
        c.addView(grat);
        c.addView(q(a, "Kamu mau apa hari ini?"));
        EditText goal = edit(a, "Hari ini aku mau…");
        String g0 = Planner.intention(a).optString("goal");
        if (!g0.isEmpty()) goal.setText(g0);
        c.addView(goal);
        c.addView(q(a, "Langkah kecil pertama yang bisa kamu lakukan"));
        EditText step = edit(a, "Mis. buka buku dan kerjakan 1 soal");
        c.addView(step);

        TextView res = Ui.text(a, "", 13.5f, Ui.OK, true);
        Button save = Ui.button(a, "Simpan jurnal pagi", true);
        save.setOnClickListener(v -> {
            String gr = grat.getText().toString().trim(), go = goal.getText().toString().trim(), st = step.getText().toString().trim();
            if (go.isEmpty()) { Toast.makeText(a, "Isi dulu: kamu mau apa hari ini?", Toast.LENGTH_SHORT).show(); return; }
            String text = "Jurnal pagi. Aku bersyukur " + (gr.isEmpty() ? "-" : gr) + ". Hari ini aku mau " + go + "." + (st.isEmpty() ? "" : " Langkah pertama: " + st + ".");
            GrowthMindset.Result r = GrowthMindset.analyze(go + ". " + st + ". " + gr);
            Store.addJournal(a, mood[0].isEmpty() ? "🙂 Biasa" : mood[0], text, r);
            Store.inc(a, "journal");
            Store.inc(a, "plan");
            Planner.setIntention(a, go, gr.isEmpty() ? "" : "aku bersyukur " + gr, mood[0]);
            if (!st.isEmpty()) Planner.addTask(a, st, true, true);
            else if (Planner.list(a, true).isEmpty()) Planner.addTask(a, go, true, true);
            Store.setMorningDone(a);
            Store.addXp(a, 20);
            Store.log(a, "Jurnal pagi ditulis");
            TemanCerita.Reading em = TemanCerita.read(gr + ". " + go + ". " + st, mood[0]);
            if (em.cond.heavy()) {
                res.setText("✓ Tersimpan. " + TemanCerita.morningLine(em, Store.name(a)));
                res.setTextColor(Ui.NAVY);
            } else {
                res.setText("✓ Tersimpan. " + TemanCerita.morningLine(em, Store.name(a)) + " Pola pikir: " + r.label + ".");
            }
            save.setEnabled(false);
            if (em.cond.heavy() || mood[0].contains("Sedih") || mood[0].contains("Cemas")) {
                Button talk = Ui.button(a, "Ceritakan ke Teman Cerita", true);
                String seed = (gr + " " + go + " " + st).trim();
                talk.setOnClickListener(v2 -> a.startActivity(new android.content.Intent(a, JournalActivity.class)
                        .putExtra("mood", mood[0].replaceAll("^\\S+\\s", ""))
                        .putExtra("seed", em.cond.heavy() ? seed : "")));
                c.addView(talk);
                Button later = Ui.button(a, "Lanjut ke hariku", false);
                later.setOnClickListener(v2 -> onDone.run());
                c.addView(later);
            } else {
                save.postDelayed(onDone, 1400);
            }
        });
        c.addView(save);
        c.addView(res);
    }

    private static TextView q(Activity a, String s) {
        TextView t = Ui.text(a, s, 15, Ui.NAVY, true);
        t.setPadding(0, Ui.dp(a, 12), 0, 0);
        return t;
    }

    private static EditText edit(Activity a, String hint) {
        EditText e = new EditText(a);
        e.setHint(hint);
        e.setTextSize(15);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        e.setLayoutParams(Ui.fullW(a, 4));
        return e;
    }
}
