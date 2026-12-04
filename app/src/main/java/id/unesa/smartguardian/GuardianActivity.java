package id.unesa.smartguardian;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Dasbor Orang tua & Guru. Hanya tren teragregasi (sesuai artikel): tidak ada isi jurnal,
 * nama situs atau isi pesan. Orang tua mengatur batas; guru mengatur jam belajar & tantangan kelas.
 */
public class GuardianActivity extends Activity {

    private ScrollView sv;
    private String role;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.NAVY);
        role = Roles.current(this);
        if (!Roles.PARENT.equals(role) && !Roles.TEACHER.equals(role)) { startActivity(new Intent(this, LoginActivity.class)); finish(); return; }
        sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        setContentView(sv);
    }

    @Override
    protected void onResume() { super.onResume(); if (sv != null) render(); }

    private void render() {
        boolean par = Roles.PARENT.equals(role);
        String kid = Store.name(this);
        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 18), p, Ui.dp(this, 40));

        LinearLayout top = Ui.row(this);
        top.setLayoutParams(Ui.fullW(this, 0));
        LinearLayout who = Ui.column(this);
        who.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        who.addView(Ui.text(this, (par ? "DASBOR ORANG TUA" : "DASBOR GURU"), 11, Ui.BLUE, true));
        who.addView(Ui.text(this, Roles.name(this, role), 20, Ui.NAVY, true));
        top.addView(who);
        TextView out = Ui.text(this, "Keluar", 14, Ui.BLUE, true);
        out.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10));
        out.setOnClickListener(v -> { Roles.logout(this); startActivity(new Intent(this, LoginActivity.class)); finish(); });
        top.addView(out);
        c.addView(top);

        c.addView(par ? Ui.cinema(this, R.drawable.cine_senja, "MENDAMPINGI " + kid.toUpperCase(), "Mendampingi, bukan mengawasi.", "Ringkasan di bawah untuk membuka obrolan, bukan untuk menghukum.", 200)
                : Ui.cinema(this, R.drawable.cine_pendaki, "MURID: " + kid.toUpperCase(), "Setiap murid sedang di tengah pendakiannya.", "Gunakan ringkasan ini untuk menyemangati, bukan memberi sanksi.", 200));

        // ---------- tren 7 hari ----------
        Set<String> lim = new HashSet<>();
        for (Map.Entry<String, Integer> e : Store.limits(this).entrySet()) if (e.getValue() > 0) lim.add(e.getKey());
        long[] mins = new long[7]; String[] lab = new String[7];
        SimpleDateFormat dn = new SimpleDateFormat("EEE", new Locale("id", "ID"));
        SimpleDateFormat dk = new SimpleDateFormat("yyyyMMdd", Locale.US);
        String[] days = new String[7];
        for (int i = 6; i >= 0; i--) {
            Calendar k = Calendar.getInstance(); k.add(Calendar.DAY_OF_YEAR, -i);
            mins[6 - i] = Usage.dayTotal(this, i, lim.isEmpty() ? null : lim) / 60000;
            lab[6 - i] = i == 0 ? "Hari ini" : dn.format(k.getTime());
            days[6 - i] = dk.format(k.getTime());
        }
        int limitSum = 0; for (int v : Store.limits(this).values()) limitSum += Math.max(0, v);
        LinearLayout ch = Ui.card(this);
        ch.addView(Ui.text(this, "Waktu di aplikasi yang dibatasi · 7 hari", 16, Ui.NAVY, true));
        long avg = 0; for (long m : mins) avg += m; avg /= 7;
        ch.addView(Ui.text(this, "Rata-rata " + Ui.mins(avg * 60000) + "/hari" + (limitSum > 0 ? " · batas yang disepakati " + limitSum + " mnt" : ""), 12.5f, Ui.MUTED, false));
        Bars bars = new Bars(this, mins, lab, limitSum);
        ch.addView(bars, new LinearLayout.LayoutParams(-1, Ui.dp(this, 190)));
        c.addView(ch);

        // ---------- indikator teragregasi ----------
        int nudge = 0, calm = 0, jr = 0, off = 0, blocked = 0, doom = 0, em = 0, task = 0;
        for (String d : days) {
            nudge += Store.statOn(this, d, "nudge") + Store.statOn(this, d, "pause") + Store.statOn(this, d, "lock");
            calm += Store.statOn(this, d, "breath"); jr += Store.statOn(this, d, "journal"); off += Store.statOn(this, d, "offline");
            blocked += Store.statOn(this, d, "adult") + Store.statOn(this, d, "gamble") + Store.statOn(this, d, "strict");
            doom += Store.statOn(this, d, "doom"); em += Store.statOn(this, d, "emergency"); task += Store.statOn(this, d, "taskDone");
        }
        int g = Store.mGrowth(this), f = Store.mFixed(this);
        int ratio = g + f == 0 ? 0 : Math.round(g * 100f / (g + f));
        c.addView(Ui.label(this, "Ringkasan 7 hari"));
        String[][] cells = {{nudge + "", "jeda diterima"}, {calm + "", "sesi menenangkan diri"}, {jr + "", "jurnal ditulis"},
                {off + "", "tantangan offline"}, {task + "", "tugas penting selesai"}, {ratio + "%", "jawaban bertumbuh"},
                {doom + "", "doomscroll terdeteksi"}, {blocked + "", "konten tak pantas dicegah"}, {em + "", "buka darurat dipakai"}};
        for (int r = 0; r < 3; r++) {
            LinearLayout row = Ui.row(this);
            row.setLayoutParams(Ui.fullW(this, 8));
            for (int k = 0; k < 3; k++) {
                String[] x = cells[r * 3 + k];
                LinearLayout bx = Ui.column(this);
                bx.setBackground(Ui.stroke(this, Color.WHITE, Color.parseColor("#E3EBF8")));
                int pd = Ui.dp(this, 12); bx.setPadding(pd, pd, pd, pd);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
                if (k > 0) lp.leftMargin = Ui.dp(this, 8);
                bx.setLayoutParams(lp);
                bx.addView(Ui.text(this, x[0], 22, Ui.BLUE, true));
                bx.addView(Ui.text(this, x[1], 11.5f, Ui.MUTED, false));
                row.addView(bx);
            }
            c.addView(row);
        }
        if (HeartRate.enabled(this)) {
            int hrSig = 0;
            for (String d : days) hrSig += Store.statOn(this, d, "hr");
            TextView ht = Ui.text(this, "♥ Smartband terhubung · sinyal detak jantung ikut mendukung pengingat " + hrSig + " kali dalam 7 hari. Angka detak jantung " + kid + " tidak ditampilkan di sini.", 12.5f, Ui.NAVY, false);
            ht.setPadding(Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4), 0);
            c.addView(ht);
        }
        TextView pv = Ui.text(this, "🔒 Tidak ditampilkan: isi jurnal, nama situs atau konten, isi chat, dan lokasi. " + kid + " tetap bisa melihat seluruh datanya sendiri.", 12, Ui.MUTED, false);
        pv.setPadding(Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4), 0);
        c.addView(pv);

        if (par) parentTools(c, kid); else teacherTools(c, kid);

        // ---------- pesan & laporan ----------
        c.addView(Ui.label(this, "Pesan semangat untuk " + kid));
        LinearLayout mk = Ui.card(this);
        EditText msg = new EditText(this);
        msg.setHint(par ? "mis. Ibu bangga kamu mau jeda tadi malam" : "mis. Bapak lihat fokusmu makin baik minggu ini");
        msg.setText(Roles.message(this, role));
        msg.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        mk.addView(msg);
        Button send = Ui.button(this, "Tampilkan di beranda " + kid, true);
        send.setOnClickListener(v -> { Roles.setMessage(this, role, msg.getText().toString().trim()); Toast.makeText(this, "Pesan tersimpan, muncul di beranda " + kid, Toast.LENGTH_SHORT).show(); });
        mk.addView(send);
        mk.addView(Ui.text(this, "Pujilah usaha dan strateginya, bukan hasil atau bakatnya (prinsip growth mindset).", 12, Ui.MUTED, false));
        c.addView(mk);

        Button share = Ui.button(this, "Bagikan laporan mingguan (WhatsApp, dll.)", false);
        final int fN = nudge, fC = calm, fJ = jr, fO = off, fT = task, fR = ratio, fD = doom, fB = blocked, fE = em; final long fA = avg;
        share.setOnClickListener(v -> {
            String t = "Laporan mingguan Smart Guardian · " + kid + "\n"
                    + "• Rata-rata waktu aplikasi dibatasi: " + Ui.mins(fA * 60000) + "/hari\n"
                    + "• Jeda diterima: " + fN + " · Sesi tenang: " + fC + " · Jurnal: " + fJ + "\n"
                    + "• Tantangan offline: " + fO + " · Tugas penting selesai: " + fT + "\n"
                    + "• Jawaban growth mindset bertumbuh: " + fR + "%\n"
                    + "• Doomscroll terdeteksi: " + fD + " · Konten tak pantas dicegah: " + fB + " · Buka darurat: " + fE + "\n"
                    + "(Ringkasan teragregasi, tanpa isi jurnal atau riwayat situs.)";
            startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t), "Bagikan laporan"));
        });
        c.addView(share);
        Button meas = Ui.button(this, "Ukur perubahan perilaku (baseline vs sekarang)", false);
        meas.setOnClickListener(v -> startActivity(new Intent(this, BehaviorActivity.class)));
        c.addView(meas);
        if (Roles.PARENT.equals(Roles.current(this))) {
            Button rs = Ui.button(this, "Reset semua data & mulai dari awal", false);
            rs.setTextColor(Ui.WARN);
            rs.setOnClickListener(v -> AccountReset.start(this, true));
            c.addView(rs);
        }

        sv.removeAllViews();
        sv.addView(c);
        Ui.reveal(c);
    }

    private void parentTools(LinearLayout c, String kid) {
        c.addView(Ui.label(this, "Kesepakatan pemakaian"));
        LinearLayout k = Ui.card(this);
        Map<String, Integer> lim = Store.limits(this);
        if (lim.isEmpty()) k.addView(Ui.text(this, "Belum ada batas harian. Sepakati bersama " + kid + ".", 13.5f, Ui.MUTED, false));
        for (Map.Entry<String, Integer> e : lim.entrySet()) if (e.getValue() > 0)
            k.addView(Ui.dot(this, Ui.BLUE, Usage.label(this, e.getKey()) + " · " + e.getValue() + " mnt/hari · darurat " + Emergency.quotaMin(e.getValue()) + " mnt", 13.5f, Ui.NAVY, false));
        k.addView(Ui.text(this, "Mode ketat: " + (Store.strictOn(this) ? "aktif" : "mati") + " · Filter 18+: " + (Store.filterOn(this) ? "aktif" : "mati"), 12.5f, Ui.MUTED, false));
        Button r = Ui.button(this, "Ubah batas & aturan bersama " + kid, true);
        r.setOnClickListener(v -> startActivity(new Intent(this, RulesActivity.class).putExtra("asParent", true)));
        k.addView(r);
        c.addView(k);
        c.addView(Ui.label(this, "Bahan obrolan minggu ini"));
        LinearLayout t = Ui.blueCard(this);
        t.addView(Ui.text(this, "Mediasi aktif lebih efektif daripada larangan", 15, Color.WHITE, true));
        for (String s : new String[]{"Tanyakan konten apa yang paling ia sukai minggu ini, lalu dengarkan.",
                "Ceritakan juga kebiasaan HP Ayah/Ibu sendiri. Anak meniru contoh.",
                "Rayakan jeda yang ia ambil, sekecil apa pun."})
            t.addView(Ui.text(this, "•  " + s, 13.5f, Color.parseColor("#DBEAFE"), false));
        c.addView(t);
    }

    private void teacherTools(LinearLayout c, String kid) {
        c.addView(Ui.label(this, "Jam belajar sekolah"));
        LinearLayout k = Ui.card(this);
        android.widget.Switch sw = new android.widget.Switch(this);
        sw.setText("Kunci aplikasi berbatas saat jam belajar");
        sw.setTextColor(Ui.NAVY);
        sw.setChecked(Roles.studyOn(this));
        sw.setOnCheckedChangeListener((x, v) -> { Roles.setStudy(this, v, Roles.studyFrom(this), Roles.studyTo(this)); Store.log(this, "Guru: jam belajar " + (v ? "aktif" : "mati")); render(); });
        k.addView(sw);
        k.addView(Ui.text(this, "Saat ini: " + Roles.studyText(this) + ". Di luar jam ini berlaku batas harian biasa. Buka darurat tetap mengikuti kuota.", 12.5f, Ui.MUTED, false));
        k.addView(chips("Mulai", new int[]{6, 7, 8}, Roles.studyFrom(this), v -> Roles.setStudy(this, Roles.studyOn(this), v, Roles.studyTo(this))));
        k.addView(chips("Selesai", new int[]{12, 13, 14, 15, 16}, Roles.studyTo(this), v -> Roles.setStudy(this, Roles.studyOn(this), Roles.studyFrom(this), v)));
        c.addView(k);

        c.addView(Ui.label(this, "Tantangan kelas"));
        LinearLayout q = Ui.card(this);
        q.addView(Ui.text(this, "Muncul di tab Quests " + kid + " (+40 XP saat diselesaikan).", 12.5f, Ui.MUTED, false));
        EditText e = new EditText(this);
        e.setHint("mis. Baca 1 artikel sains lalu ceritakan di kelas");
        e.setText(Roles.classChallenge(this));
        q.addView(e);
        Button s = Ui.button(this, "Simpan tantangan", true);
        s.setOnClickListener(v -> { Roles.setClassChallenge(this, e.getText().toString().trim()); Toast.makeText(this, "Tantangan kelas disimpan", Toast.LENGTH_SHORT).show(); });
        q.addView(s);
        c.addView(q);

        c.addView(Ui.label(this, "Profil minat (RIASEC)"));
        LinearLayout m = Ui.card(this);
        List<String> rk = Archetype.ranked(Store.riasec(this));
        m.addView(Ui.text(this, "Kode Holland: " + rk.get(0) + rk.get(1) + rk.get(2), 18, Ui.BLUE, true));
        m.addView(Ui.text(this, Archetype.of(Store.riasec(this))[0] + " · gaya belajar yang cocok: " + Planner.PROD.get(rk.get(0))[0].toLowerCase(), 13.5f, Ui.NAVY, false));
        m.addView(Ui.text(this, Planner.PROD.get(rk.get(0))[1], 12.5f, Ui.MUTED, false));
        c.addView(m);
    }

    interface IntCb { void on(int v); }

    private LinearLayout chips(String label, int[] vals, int cur, IntCb cb) {
        LinearLayout r = Ui.row(this);
        r.setLayoutParams(Ui.fullW(this, 6));
        TextView l = Ui.text(this, label, 13, Ui.MUTED, true);
        l.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 64), -2));
        r.addView(l);
        for (int v : vals) {
            Button b = Ui.button(this, String.format(Locale.US, "%02d.00", v), v == cur);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.leftMargin = Ui.dp(this, 4);
            b.setLayoutParams(lp);
            b.setTextSize(12);
            b.setOnClickListener(x -> { cb.on(v); render(); });
            r.addView(b);
        }
        return r;
    }

    @Override
    public void onBackPressed() { moveTaskToBack(true); }

    /** Grafik batang 7 hari dengan garis batas yang disepakati. */
    static class Bars extends View {
        final long[] v; final String[] lab; final int limit;
        final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG), txt = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);
        Bars(Context c, long[] v, String[] lab, int limit) {
            super(c); this.v = v; this.lab = lab; this.limit = limit;
            txt.setTextSize(Ui.dp(c, 10.5f)); txt.setColor(Ui.MUTED); txt.setTextAlign(Paint.Align.CENTER);
            line.setColor(Color.parseColor("#F59E0B")); line.setStrokeWidth(Ui.dp(c, 1.5f));
            line.setPathEffect(new android.graphics.DashPathEffect(new float[]{Ui.dp(c, 6), Ui.dp(c, 4)}, 0));
        }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), top = Ui.dp(getContext(), 22), base = h - Ui.dp(getContext(), 24);
            long mx = Math.max(limit, 1); for (long x : v) mx = Math.max(mx, x);
            float cw = w / v.length;
            for (int i = 0; i < v.length; i++) {
                float bh = (base - top) * v[i] / (float) mx, x0 = i * cw + cw * 0.22f, x1 = (i + 1) * cw - cw * 0.22f;
                bar.setColor(i == v.length - 1 ? Ui.BLUE : (limit > 0 && v[i] > limit ? Color.parseColor("#F87171") : Color.parseColor("#93C5FD")));
                cv.drawRoundRect(new RectF(x0, base - Math.max(bh, Ui.dp(getContext(), 3)), x1, base), Ui.dp(getContext(), 6), Ui.dp(getContext(), 6), bar);
                cv.drawText(lab[i], i * cw + cw / 2, h - Ui.dp(getContext(), 6), txt);
                txt.setColor(Ui.NAVY); cv.drawText(v[i] + "", i * cw + cw / 2, base - bh - Ui.dp(getContext(), 5), txt); txt.setColor(Ui.MUTED);
            }
            if (limit > 0) { float y = base - (base - top) * limit / (float) mx; cv.drawLine(0, y, w, y, line); }
        }
    }
}
