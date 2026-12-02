package id.unesa.smartguardian;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Random;

/** Ruang Meditasi (Active Calm): pilihan latihan napas dengan panduan visual, lalu check-in. */
public class MeditationActivity extends Activity {

    // id, judul, keterangan, detik, pola (tarik, tahan, hembus, tahan) dalam detik
    static final Object[][] MODES = {
            {"napas", "Napas 4–6", "Tarik 4 detik, hembuskan 6 detik. Cocok untuk reset cepat.", 60, new int[]{4, 0, 6, 0}},
            {"kotak", "Box breathing", "Tarik, tahan, hembus, tahan masing-masing 4 detik.", 96, new int[]{4, 4, 4, 4}},
            {"scan", "Body scan", "Sadari tubuh dari kepala sampai kaki sambil bernapas pelan.", 150, new int[]{4, 0, 6, 0}},
            {"demo", "Reset kilat", "Versi 30 detik untuk demonstrasi.", 30, new int[]{4, 0, 6, 0}}
    };
    static final String[] SCAN = {"Rasakan dahi dan rahangmu, biarkan mengendur.", "Turunkan bahu, lepaskan ketegangan.", "Rasakan napas di dada dan perut.",
            "Sadari tangan dan jari-jarimu.", "Rasakan kaki menyentuh lantai.", "Kembali ke napas. Kamu aman di sini."};

    private final Handler h = new Handler(Looper.getMainLooper());
    private TextView circle, cue, timer;
    private int left, total, idx;
    private int[] pat;
    private String mode;
    private boolean fromGuard;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.NAVY);
        fromGuard = getIntent().getBooleanExtra("fromGuard", false);
        String m = getIntent().getStringExtra("mode");
        if (m != null) start(m); else room();
    }

    private void room() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 28), p, Ui.dp(this, 40));
        c.addView(Ui.text(this, "Ruang Meditasi", 26, Ui.NAVY, true));
        c.addView(Ui.text(this, fromGuard ? "Kamu memilih berhenti sejenak. Itu bentuk kendali diri." : "Ambil napas, kembali fokus. Pilih latihan yang kamu butuhkan.", 14.5f, Ui.MUTED, false));
        for (Object[] md : MODES) {
            LinearLayout o = Ui.option(this, (String) md[1] + " · " + ((int) md[3] >= 60 ? ((int) md[3] / 60) + " mnt" : md[3] + " dtk"), (String) md[2], false);
            o.setOnClickListener(v -> start((String) md[0]));
            c.addView(o);
        }
        LinearLayout card = Ui.blueCard(this);
        card.addView(Ui.text(this, "KARTU POLA PIKIR", 11, Color.parseColor("#BAE6FD"), true));
        card.addView(Ui.text(this, GrowthMindset.MINDSET_CARDS[new Random().nextInt(GrowthMindset.MINDSET_CARDS.length)], 16, Color.WHITE, true));
        c.addView(card);
        sv.addView(c);
        setContentView(sv);
    }

    private void start(String id) {
        for (Object[] md : MODES) if (md[0].equals(id)) { mode = id; total = (int) md[3]; pat = (int[]) md[4]; }
        if (mode == null) { mode = "napas"; total = 60; pat = new int[]{4, 0, 6, 0}; }
        left = total; idx = 0;
        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setBackgroundColor(Ui.BG);
        col.setPadding(Ui.dp(this, 24), Ui.dp(this, 40), Ui.dp(this, 24), Ui.dp(this, 24));
        col.addView(Ui.text(this, "Ruang Meditasi", 24, Ui.NAVY, true));
        cue = Ui.text(this, "", 15, Ui.MUTED, false);
        cue.setGravity(Gravity.CENTER);
        cue.setMinLines(2);
        col.addView(cue);
        FrameLayout box = new FrameLayout(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(Ui.dp(this, 300), Ui.dp(this, 320));
        blp.topMargin = Ui.dp(this, 10);
        box.setLayoutParams(blp);
        circle = Ui.text(this, "", 22, Color.WHITE, true);
        circle.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Color.parseColor("#3B82F6"), Ui.BLUE_D});
        g.setShape(GradientDrawable.OVAL);
        circle.setBackground(g);
        box.addView(circle, new FrameLayout.LayoutParams(Ui.dp(this, 200), Ui.dp(this, 200), Gravity.CENTER));
        col.addView(box);
        timer = Ui.text(this, "", 16, Ui.BLUE, true);
        col.addView(timer);
        Button stop = Ui.button(this, "Selesai lebih awal", false);
        stop.setOnClickListener(v -> checkin(false));
        col.addView(stop);
        setContentView(col);
        tick(0);
    }

    private void tick(int elapsed) {
        if (left <= 0) { checkin(true); return; }
        int cyc = pat[0] + pat[1] + pat[2] + pat[3];
        int t = elapsed % cyc;
        String phase; float target;
        if (t < pat[0]) { phase = "Tarik napas"; target = 1.25f; if (t == 0) anim(target, pat[0]); }
        else if (t < pat[0] + pat[1]) { phase = "Tahan"; target = 1.25f; }
        else if (t < pat[0] + pat[1] + pat[2]) { phase = "Hembuskan"; target = 0.82f; if (t == pat[0] + pat[1]) anim(target, pat[2]); }
        else { phase = "Tahan"; target = 0.82f; }
        circle.setText(phase);
        timer.setText(left / 60 + ":" + String.format(java.util.Locale.US, "%02d", left % 60));
        if (mode.equals("scan")) cue.setText(SCAN[Math.min(SCAN.length - 1, elapsed / 25)]);
        else cue.setText("Ikuti lingkaran. Kalau pikiran melayang, kembalikan perhatian ke napas.");
        left--;
        h.postDelayed(() -> tick(elapsed + 1), 1000);
    }

    private void anim(float s, int sec) { circle.animate().scaleX(s).scaleY(s).setDuration(sec * 1000L).start(); }

    private void checkin(boolean done) {
        h.removeCallbacksAndMessages(null);
        int spent = total - Math.max(left, 0);
        if (spent >= 20) {
            Store.inc(this, "breath");
            Store.inc(this, "calmSec", spent);
            Store.log(this, "Ruang meditasi: " + mode + " " + spent + " dtk" + (fromGuard ? " (dari jeda)" : ""));
        }
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 28), p, Ui.dp(this, 40));
        c.addView(Ui.text(this, done ? "Sesi selesai" : "Sesi dihentikan", 26, Ui.NAVY, true));
        c.addView(Ui.text(this, "Bagaimana perasaanmu sekarang?", 15, Ui.MUTED, false));
        String[] moods = {"Tenang", "Lebih fokus", "Masih gelisah", "Lelah", "Biasa saja"};
        for (String md : moods) {
            LinearLayout o = Ui.option(this, md, null, false);
            o.setOnClickListener(v -> {
                Store.log(this, "Check-in setelah meditasi: " + md);
                Intent i = new Intent(this, JournalActivity.class).putExtra("mood", md);
                startActivity(i);
                finish();
            });
            c.addView(o);
        }
        Button skip = Ui.button(this, "Kembali ke beranda", false);
        skip.setOnClickListener(v -> { startActivity(new Intent(this, MainActivity.class)); finish(); });
        c.addView(skip);
        LinearLayout card = Ui.blueCard(this);
        card.addView(Ui.text(this, "Usahamu berhenti sejenak adalah bukti kendali diri.", 16, Color.WHITE, true));
        card.addView(Ui.text(this, "Pilih perasaanmu untuk lanjut menulis refleksi singkat di jurnal.", 13, Color.parseColor("#DBEAFE"), false));
        c.addView(card);
        sv.addView(c);
        setContentView(sv);
    }

    @Override
    protected void onDestroy() { super.onDestroy(); h.removeCallbacksAndMessages(null); }

    @Override
    public void onBackPressed() { h.removeCallbacksAndMessages(null); super.onBackPressed(); }

    static void open(android.content.Context c, boolean fromGuard) {
        c.startActivity(new Intent(c, MeditationActivity.class).putExtra("fromGuard", fromGuard).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    @SuppressWarnings("unused") private void unused(View v) { }
}
