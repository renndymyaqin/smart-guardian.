package id.unesa.smartguardian;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Paint;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.List;

/** Tampilan "Rencana": niat pagi, matriks Eisenhower, dan habit baru berbasis RIASEC. */
public final class PlanUi {
    private PlanUi() {}

    private static final int[] QCOL = {0, Color.parseColor("#DC2626"), Color.parseColor("#2563EB"), Color.parseColor("#D97706"), Color.parseColor("#64748B")};
    private static final int[] QBG = {0, Color.parseColor("#FEF2F2"), Color.parseColor("#EFF5FF"), Color.parseColor("#FFFBEB"), Color.parseColor("#F1F5F9")};

    public static int qColor(int q) { return QCOL[q]; }

    public static void build(Activity a, LinearLayout c, Runnable refresh) {
        c.addView(Ui.hero(a, "Rencana & Habit", "Mulai hari dengan niat, kerjakan yang penting dulu, lalu bentuk satu kebiasaan kecil setiap hari.", R.drawable.il_tasks));
        intention(a, c, refresh);
        eisenhower(a, c, refresh);
        habits(a, c, refresh);
        if (Calendar.getInstance().get(Calendar.HOUR_OF_DAY) >= 17) {
            c.addView(Ui.label(a, "Refleksi malam"));
            LinearLayout k = Ui.card(a);
            int done = Store.stat(a, "taskDone");
            k.addView(Ui.text(a, "Hari ini kamu menyelesaikan " + done + " tugas dan " + Store.stat(a, "habit") + " habit.", 15, Ui.NAVY, true));
            k.addView(Ui.text(a, "Apa yang berhasil? Apa yang mau dicoba beda besok? Tulis di jurnal, pendeteksi growth mindset akan membantu.", 13, Ui.MUTED, false));
            Button j = Ui.button(a, "Tulis refleksi malam", true);
            j.setOnClickListener(v -> a.startActivity(new Intent(a, JournalActivity.class)));
            k.addView(j);
            c.addView(k);
        }
    }

    // ---------------- 1. niat pagi ----------------
    private static void intention(Activity a, LinearLayout c, Runnable refresh) {
        c.addView(Ui.label(a, "1 · Niat hari ini"));
        JSONObject in = Planner.intention(a);
        if (in.optString("goal").length() > 0) {
            LinearLayout k = Ui.blueCard(a);
            k.addView(Ui.text(a, "HARI INI AKU MAU", 11, Color.parseColor("#BAE6FD"), true));
            k.addView(Ui.text(a, in.optString("goal"), 19, Color.WHITE, true));
            if (in.optString("why").length() > 0) k.addView(Ui.text(a, "Karena " + in.optString("why"), 14, Color.parseColor("#DBEAFE"), false));
            if (in.optString("energy").length() > 0) k.addView(Ui.text(a, "Energi pagi: " + in.optString("energy"), 12.5f, Color.parseColor("#BAE6FD"), true));
            Button st = Ui.button(a, "Rekomendasi cara memulai ›", false);
            st.setOnClickListener(v -> StartActivity.open(a, in.optString("goal")));
            k.addView(st);
            TextView ed = Ui.text(a, "Ubah niat", 13, Color.WHITE, true);
            ed.setPadding(0, Ui.dp(a, 8), 0, 0);
            ed.setOnClickListener(v -> { Store.p(a).edit().remove("plan" + Store.today()).apply(); refresh.run(); });
            k.addView(ed);
            c.addView(k);
            return;
        }
        LinearLayout k = Ui.card(a);
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String sapa = h < 11 ? "Selamat pagi" : h < 15 ? "Selamat siang" : h < 18 ? "Selamat sore" : "Selamat malam";
        k.addView(Ui.text(a, sapa + ", " + Store.name(a) + "! Kamu mau apa hari ini?", 17, Ui.NAVY, true));
        k.addView(Ui.text(a, "Satu hal paling penting yang ingin kamu capai. Contoh: menyelesaikan PR matematika bab 3.", 13, Ui.MUTED, false));
        EditText goal = edit(a, "Hari ini aku mau…");
        k.addView(goal);
        k.addView(Ui.text(a, "Kenapa itu penting buatmu?", 14, Ui.NAVY, true));
        EditText why = edit(a, "Karena…");
        k.addView(why);
        k.addView(Ui.text(a, "Energimu pagi ini?", 14, Ui.NAVY, true));
        final String[] en = {""};
        LinearLayout r = Ui.row(a);
        for (String e : new String[]{"Rendah", "Sedang", "Tinggi"}) {
            Button b = Ui.button(a, e, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(Ui.dp(a, 3), Ui.dp(a, 6), Ui.dp(a, 3), 0);
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> {
                en[0] = e;
                for (int i = 0; i < r.getChildCount(); i++) { Button x = (Button) r.getChildAt(i); boolean on = x == b; x.setBackground(Ui.round(on ? Ui.BLUE : Ui.SOFT, Ui.dp(a, 16))); x.setTextColor(on ? Color.WHITE : Ui.BLUE); }
            });
            r.addView(b);
        }
        k.addView(r);
        Button save = Ui.button(a, "Simpan niat hari ini", true);
        save.setOnClickListener(v -> {
            String g = goal.getText().toString().trim();
            if (g.isEmpty()) { Toast.makeText(a, "Tulis dulu apa yang kamu mau hari ini", Toast.LENGTH_SHORT).show(); return; }
            Planner.setIntention(a, g, why.getText().toString().trim(), en[0]);
            Store.inc(a, "plan");
            Store.addXp(a, 15);
            Store.log(a, "Niat hari ini: " + g);
            if (Planner.list(a, true).isEmpty()) Planner.addTask(a, g, true, true);
            refresh.run();
        });
        k.addView(save);
        c.addView(k);
    }

    // ---------------- 2. matriks Eisenhower ----------------
    private static void eisenhower(Activity a, LinearLayout c, Runnable refresh) {
        c.addView(Ui.label(a, "2 · Daftar tugas (matriks Eisenhower)"));
        LinearLayout add = Ui.card(a);
        EditText t = edit(a, "Tugas baru, mis. PR IPA hal. 45");
        add.addView(t);
        final boolean[] f = {true, false}; // penting, mendesak
        LinearLayout r = Ui.row(a);
        Button imp = Ui.button(a, "Penting", true), urg = Ui.button(a, "Mendesak", false);
        for (Button b : new Button[]{imp, urg}) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(Ui.dp(a, 3), Ui.dp(a, 6), Ui.dp(a, 3), 0);
            b.setLayoutParams(lp);
            r.addView(b);
        }
        TextView hint = Ui.text(a, "", 12.5f, Ui.MUTED, true);
        Runnable paint = () -> {
            imp.setBackground(Ui.round(f[0] ? Ui.BLUE : Ui.SOFT, Ui.dp(a, 16))); imp.setTextColor(f[0] ? Color.WHITE : Ui.BLUE);
            urg.setBackground(Ui.round(f[1] ? Ui.WARN : Ui.SOFT, Ui.dp(a, 16))); urg.setTextColor(f[1] ? Color.WHITE : Ui.BLUE);
            int q = f[0] && f[1] ? 1 : f[0] ? 2 : f[1] ? 3 : 4;
            hint.setText("→ masuk kuadran: " + Planner.QUAD[q][0]);
            hint.setTextColor(QCOL[q]);
        };
        imp.setOnClickListener(v -> { f[0] = !f[0]; paint.run(); });
        urg.setOnClickListener(v -> { f[1] = !f[1]; paint.run(); });
        paint.run();
        add.addView(r);
        add.addView(hint);
        Button go = Ui.button(a, "Tambah tugas", true);
        go.setOnClickListener(v -> {
            String s = t.getText().toString().trim();
            if (s.isEmpty()) return;
            Planner.addTask(a, s, f[0], f[1]);
            refresh.run();
        });
        add.addView(go);
        c.addView(add);

        List<JSONObject> all = Planner.list(a, false);
        for (int q = 1; q <= 4; q++) {
            LinearLayout k = Ui.card(a);
            k.setBackground(Ui.stroke(a, QBG[q], QCOL[q]));
            k.addView(Ui.text(a, "Q" + q + " · " + Planner.QUAD[q][0], 15.5f, QCOL[q], true));
            k.addView(Ui.text(a, Planner.QUAD[q][1] + (q == 1 ? " — kerjakan sebelum membuka media sosial" : q == 2 ? " — tentukan jamnya, ini yang membuatmu bertumbuh" : q == 3 ? " — selesaikan cepat atau minta bantuan" : " — kurangi, ini sering jadi pelarian"), 12.5f, Ui.MUTED, false));
            int n = 0;
            for (JSONObject x : all) {
                if (Planner.quadrant(x) != q) continue;
                n++;
                boolean done = x.optBoolean("done");
                TextView row = Ui.text(a, (done ? "☑  " : "☐  ") + x.optString("t"), 15, done ? Ui.MUTED : Ui.NAVY, !done);
                if (done) row.setPaintFlags(row.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                row.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 2));
                long id = x.optLong("id");
                row.setOnClickListener(v -> { Planner.toggleTask(a, id); refresh.run(); });
                row.setOnLongClickListener(v -> {
                    new AlertDialog.Builder(a).setMessage("Hapus tugas \"" + x.optString("t") + "\"?")
                            .setPositiveButton("Hapus", (d, w) -> { Planner.removeTask(a, id); refresh.run(); })
                            .setNegativeButton("Batal", null).show();
                    return true;
                });
                k.addView(row);
            }
            if (n == 0) k.addView(Ui.text(a, "Belum ada tugas", 13, Ui.MUTED, false));
            c.addView(k);
        }
        c.addView(Ui.text(a, "Ketuk tugas untuk mencentang, tekan lama untuk menghapus. Tugas Q1 dan Q2 akan diingatkan setiap kali aplikasi diblokir.", 12.5f, Ui.MUTED, false));
    }

    // ---------------- 3. habit baru ----------------
    private static void habits(Activity a, LinearLayout c, Runnable refresh) {
        c.addView(Ui.label(a, "3 · Habit baru (66 hari)"));
        c.addView(Ui.cinema(a, R.drawable.cine_tunas, "HABIT 66 HARI", "Kebiasaan besar lahir dari langkah yang terlalu kecil untuk gagal.",
                "Tunas tidak tumbuh dalam semalam. Kamu juga tidak perlu.", 190));
        String[] st = Planner.style(a);
        LinearLayout s = Ui.card(a);
        s.addView(Ui.text(a, "GAYA PRODUKTIFMU (RIASEC)", 11, Ui.BLUE, true));
        s.addView(Ui.text(a, Archetype.of(Store.riasec(a))[0] + " · " + st[0], 16, Ui.NAVY, true));
        s.addView(Ui.text(a, "Teknik fokus yang cocok: " + st[1], 13.5f, Ui.MUTED, false));
        c.addView(s);

        JSONArray hs = Planner.habits(a);
        for (int i = 0; i < hs.length(); i++) {
            JSONObject h = hs.optJSONObject(i);
            long id = h.optLong("id");
            boolean today = Planner.doneOn(a, id, Store.today());
            int streak = Planner.streak(a, id), total = Planner.total(a, id, h.optString("start"));
            LinearLayout k = Ui.card(a);
            k.addView(Ui.text(a, "Setelah " + h.optString("cue") + ",", 13, Ui.MUTED, false));
            k.addView(Ui.text(a, "aku akan " + h.optString("name"), 16, Ui.NAVY, true));
            k.addView(Ui.text(a, "🔥 " + streak + " hari berturut-turut · " + total + "/" + Planner.HABIT_DAYS + " hari menuju kebiasaan otomatis", 13, Ui.AMBER, true));
            k.addView(Ui.bar(a, total / (float) Planner.HABIT_DAYS, Ui.OK));
            Button b = Ui.button(a, today ? "✓ Sudah hari ini" : "Tandai sudah dilakukan hari ini", !today);
            b.setOnClickListener(v -> { Planner.toggleHabit(a, id); refresh.run(); });
            k.addView(b);
            k.setOnLongClickListener(v -> {
                new AlertDialog.Builder(a).setMessage("Berhenti melacak habit ini?")
                        .setPositiveButton("Hapus", (d, w) -> { Planner.removeHabit(a, id); refresh.run(); })
                        .setNegativeButton("Batal", null).show();
                return true;
            });
            c.addView(k);
        }

        if (hs.length() >= Planner.MAX_HABITS) {
            c.addView(Ui.text(a, "Maksimal " + Planner.MAX_HABITS + " habit sekaligus supaya fokus. Tekan lama kartu habit untuk menghapus.", 12.5f, Ui.MUTED, false));
            return;
        }
        c.addView(Ui.text(a, hs.length() == 0 ? "Pilih satu kebiasaan kecil untuk dimulai. Saran berikut disesuaikan dengan minat RIASEC-mu:" : "Tambah habit lain (opsional):", 14, Ui.NAVY, true));
        for (String[] sg : Planner.suggestions(a)) {
            LinearLayout o = Ui.option(a, sg[0], "Pemicu: " + sg[1] + " · tipe " + sg[2], false);
            o.setOnClickListener(v -> { Planner.addHabit(a, sg[0], sg[1]); Store.addXp(a, 10); refresh.run(); });
            c.addView(o);
        }
        LinearLayout own = Ui.card(a);
        own.addView(Ui.text(a, "Buat habit sendiri", 15, Ui.NAVY, true));
        own.addView(Ui.text(a, "Rumus: Setelah [kebiasaan lama], aku akan [kebiasaan baru yang kecil].", 12.5f, Ui.MUTED, false));
        EditText cue = edit(a, "Setelah… (mis. salat Subuh)");
        EditText act = edit(a, "aku akan… (mis. membaca 5 halaman)");
        own.addView(cue);
        own.addView(act);
        Button add = Ui.button(a, "Mulai habit ini", false);
        add.setOnClickListener(v -> {
            String cu = cue.getText().toString().trim(), ac = act.getText().toString().trim();
            if (cu.isEmpty() || ac.isEmpty()) { Toast.makeText(a, "Isi pemicu dan kebiasaannya", Toast.LENGTH_SHORT).show(); return; }
            Planner.addHabit(a, ac, cu);
            Store.addXp(a, 10);
            refresh.run();
        });
        own.addView(add);
        c.addView(own);
    }

    private static EditText edit(Activity a, String hint) {
        EditText e = new EditText(a);
        e.setHint(hint);
        e.setTextSize(15);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setLayoutParams(Ui.fullW(a, 6));
        return e;
    }

    /** Kotak pengingat tugas untuk kartu blokir. */
    private static TextView startPill(android.content.Context c) {
        TextView p = Ui.text(c, "Mulai ›", 12, Color.WHITE, true);
        p.setBackground(Ui.round(Ui.BLUE, Ui.dp(c, 12)));
        p.setPadding(Ui.dp(c, 10), Ui.dp(c, 5), Ui.dp(c, 10), Ui.dp(c, 5));
        return p;
    }

    public static View reminder(android.content.Context c) {
        List<JSONObject> open = Planner.list(c, true);
        JSONObject in = Planner.intention(c);
        LinearLayout box = Ui.column(c);
        box.setBackground(Ui.stroke(c, Color.parseColor("#FEF2F2"), Color.parseColor("#FCA5A5")));
        int p = Ui.dp(c, 12);
        box.setPadding(p, p, p, p);
        box.setLayoutParams(Ui.fullW(c, 10));
        box.addView(Ui.text(c, "INGAT TUGASMU · ketuk untuk mulai", 11, Ui.WARN, true));
        if (in.optString("goal").length() > 0) {
            final String g = in.optString("goal");
            LinearLayout gr = Ui.row(c);
            gr.setGravity(Gravity.CENTER_VERTICAL);
            TextView gt = Ui.text(c, "Niatmu hari ini: " + g, 14, Ui.NAVY, true);
            gr.addView(gt, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            gr.addView(startPill(c));
            gr.setPadding(0, Ui.dp(c, 4), 0, Ui.dp(c, 4));
            gr.setOnClickListener(v -> StartActivity.open(c, g));
            Ui.pressable(gr);
            box.addView(gr);
        }
        int n = 0;
        for (JSONObject t : open) {
            int q = Planner.quadrant(t);
            if (q > 2 || n >= 3) break;
            final String tt = t.optString("t");
            LinearLayout tr = Ui.row(c);
            tr.setGravity(Gravity.CENTER_VERTICAL);
            View dot = Ui.dot(c, QCOL[q], tt + "  · " + Planner.QUAD[q][0], 13.5f, Ui.NAVY, q == 1);
            tr.addView(dot, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            tr.addView(startPill(c));
            tr.setPadding(0, Ui.dp(c, 4), 0, Ui.dp(c, 4));
            tr.setOnClickListener(v -> StartActivity.open(c, tt));
            Ui.pressable(tr);
            box.addView(tr);
            n++;
        }
        if (n == 0 && in.optString("goal").isEmpty()) box.addView(Ui.text(c, "Belum ada daftar tugas. Isi niat dan tugas pentingmu di tab Rencana.", 13, Ui.MUTED, false));
        else if (n == 0) box.addView(Ui.text(c, "Tugas penting sudah beres semua. Mantap!", 13, Ui.OK, true));
        return box;
    }
}
