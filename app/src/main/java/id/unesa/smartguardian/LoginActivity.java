package id.unesa.smartguardian;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Masuk sebagai Pengguna, Orang tua, atau Guru. */
public class LoginActivity extends Activity {

    private ScrollView sv;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.NAVY);
        sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        setContentView(sv);
        choose();
    }

    private LinearLayout page() {
        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 24), p, Ui.dp(this, 40));
        sv.removeAllViews();
        sv.addView(c);
        sv.scrollTo(0, 0);
        return c;
    }

    // ---------------- pilih peran ----------------
    private void choose() {
        LinearLayout c = page();
        c.addView(Ui.cinema(this, R.drawable.cine_fajar, "SMART GUARDIAN", "Pendamping, bukan pengawas.",
                "Pilih cara kamu masuk. Setiap peran melihat hal yang berbeda.", 210));
        c.addView(Ui.label(this, "Masuk sebagai"));
        c.addView(role(Roles.USER, R.drawable.il_welcome, "Pengguna", "Murid/anak pemilik HP. Semua fitur dan seluruh data pribadimu."));
        c.addView(role(Roles.PARENT, R.drawable.il_hello, "Orang tua", "Tren mingguan teragregasi, atur batas harian, kirim pesan semangat."));
        c.addView(role(Roles.TEACHER, R.drawable.il_tasks, "Guru", "Tren fokus & pola pikir, atur jam belajar, beri tantangan kelas."));
        TextView pv = Ui.text(this, "🔒 Sesuai prinsip privasi Smart Guardian: orang tua dan guru hanya melihat ringkasan, tidak bisa membaca isi jurnal, riwayat situs, atau pesan.", 12.5f, Ui.MUTED, false);
        pv.setPadding(Ui.dp(this, 4), Ui.dp(this, 14), Ui.dp(this, 4), 0);
        c.addView(pv);
        Ui.reveal(c);
    }

    private LinearLayout role(String r, int ill, String title, String desc) {
        LinearLayout k = Ui.row(this);
        k.setBackground(Ui.stateBg(this, Color.WHITE, Color.parseColor("#E3EBF8"), 22));
        k.setElevation(Ui.dp(this, 1.5f));
        int p = Ui.dp(this, 14);
        k.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 12);
        k.setLayoutParams(lp);
        ImageView iv = new ImageView(this);
        iv.setImageResource(ill);
        k.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 104), Ui.dp(this, 72)));
        LinearLayout col = Ui.column(this);
        col.setPadding(Ui.dp(this, 12), 0, 0, 0);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        boolean reg = Roles.registered(this, r);
        String who = Roles.name(this, r);
        col.addView(Ui.text(this, title, 18, Ui.NAVY, true));
        col.addView(Ui.text(this, desc, 12.5f, Ui.MUTED, false));
        TextView st = Ui.text(this, reg ? "Akun: " + who : "Belum ada akun · ketuk untuk membuat", 12, reg ? Ui.OK : Ui.BLUE, true);
        st.setPadding(0, Ui.dp(this, 4), 0, 0);
        col.addView(st);
        k.addView(col);
        k.addView(Ui.text(this, "›", 26, Ui.BLUE, true));
        k.setOnClickListener(v -> open(r));
        Ui.pressable(k);
        return k;
    }

    private void open(String r) {
        if (Roles.USER.equals(r)) {
            if (!Store.onboarded(this)) { startActivity(new Intent(this, OnboardingActivity.class)); finish(); return; }
            if (Roles.pin(this, r).isEmpty()) { enter(r); return; }
            pinForm(r);
            return;
        }
        if (!Store.onboarded(this)) {
            Toast.makeText(this, "Pengguna (anak/murid) perlu mendaftar dulu di HP ini.", Toast.LENGTH_LONG).show();
            return;
        }
        if (Roles.registered(this, r)) pinForm(r); else register(r);
    }

    // ---------------- buat akun ----------------
    private void register(String r) {
        LinearLayout c = page();
        boolean par = Roles.PARENT.equals(r);
        c.addView(Ui.hero(this, "Akun " + Roles.label(r), par
                ? "Untuk mendampingi " + Store.name(this) + ". PIN ini juga dipakai untuk mengubah aturan pemakaian."
                : "Untuk mendampingi " + Store.name(this) + " di sekolah. Kamu bisa mengatur jam belajar dan tantangan kelas.", par ? R.drawable.il_hello : R.drawable.il_tasks, true));
        EditText nm = edit(par ? "Nama (mis. Ibu Sari)" : "Nama (mis. Pak Budi, guru TIK)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        if (!Roles.name(this, r).isEmpty()) nm.setText(Roles.name(this, r));
        c.addView(nm);
        EditText p1 = edit("PIN 4–6 angka", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        EditText p2 = edit("Ulangi PIN", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        if (!Roles.pin(this, r).isEmpty()) {
            c.addView(Ui.text(this, "PIN pendamping sudah dibuat sebelumnya. Masukkan PIN itu untuk menghubungkan akun.", 12.5f, Ui.MUTED, false));
            c.addView(p1);
        } else { c.addView(p1); c.addView(p2); }
        TextView consent = Ui.text(this, "Dengan membuat akun, saya setuju hanya memakai data ini untuk mendampingi, tidak untuk menghukum, memberi sanksi, atau melabeli anak.", 12.5f, Ui.NAVY, false);
        consent.setPadding(0, Ui.dp(this, 12), 0, 0);
        c.addView(consent);
        Button go = Ui.button(this, "Buat akun & masuk", true);
        go.setOnClickListener(v -> {
            String n = nm.getText().toString().trim(), a = p1.getText().toString().trim();
            if (n.isEmpty()) { nm.setError("Isi nama"); return; }
            if (!Roles.pin(this, r).isEmpty()) {
                if (!a.equals(Roles.pin(this, r))) { p1.setText(""); p1.setError("PIN salah"); return; }
            } else {
                if (a.length() < 4 || a.length() > 6) { p1.setError("4–6 angka"); return; }
                if (!a.equals(p2.getText().toString().trim())) { p2.setText(""); p2.setError("PIN tidak sama"); return; }
                Roles.setPin(this, r, a);
            }
            Roles.setName(this, r, n);
            if (Roles.PARENT.equals(r) && Store.agreedBy(this).isEmpty()) Store.setAgreed(this, n);
            enter(r);
        });
        c.addView(go);
        Button back = Ui.button(this, "Kembali", false);
        back.setOnClickListener(v -> choose());
        c.addView(back);
        Ui.reveal(c);
    }

    // ---------------- masuk dengan PIN ----------------
    private void pinForm(String r) {
        LinearLayout c = page();
        int ill = Roles.PARENT.equals(r) ? R.drawable.il_hello : Roles.TEACHER.equals(r) ? R.drawable.il_tasks : R.drawable.il_welcome;
        c.addView(Ui.hero(this, "Halo, " + Roles.name(this, r), "Masuk sebagai " + Roles.label(r).toLowerCase() + ". Masukkan PIN.", ill, true));
        EditText p1 = edit("PIN", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        p1.setGravity(Gravity.CENTER);
        p1.setTextSize(24);
        c.addView(p1);
        final int[] tries = {0};
        Button go = Ui.button(this, "Masuk", true);
        go.setOnClickListener(v -> {
            if (p1.getText().toString().trim().equals(Roles.pin(this, r))) enter(r);
            else {
                tries[0]++;
                p1.setText("");
                p1.setError(tries[0] >= 5 ? "Terlalu banyak percobaan. Tunggu sebentar." : "PIN salah");
                if (tries[0] >= 5) { go.setEnabled(false); go.postDelayed(() -> { go.setEnabled(true); tries[0] = 0; }, 30_000); }
            }
        });
        c.addView(go);
        Button back = Ui.button(this, "Pilih peran lain", false);
        back.setOnClickListener(v -> choose());
        c.addView(back);
        p1.requestFocus();
        Ui.reveal(c);
    }

    private void enter(String r) {
        Roles.login(this, r);
        if (Roles.USER.equals(r)) startActivity(new Intent(this, MainActivity.class));
        else startActivity(new Intent(this, GuardianActivity.class));
        if (Roles.USER.equals(r) && Store.shouldAskMorning(this)) startActivity(new Intent(this, MorningActivity.class));
        finish();
    }

    private EditText edit(String hint, int type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setInputType(type);
        e.setTextSize(16);
        e.setLayoutParams(Ui.fullW(this, 8));
        return e;
    }
}
