package id.unesa.smartguardian;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;
import java.util.Random;

/**
 * Ruang Meditasi (Active Calm).
 * Ruang: pilih musik latar dan latihan. Sesi: ilustrasi orang bermeditasi di tengah aura cahaya
 * yang mengembang–mengempis, musik latar, lonceng tiap fase napas, getar halus, dan panduan kalimat.
 */
public class MeditationActivity extends Activity implements HeartRate.Listener {

    // id, judul, keterangan, detik, pola (tarik, tahan, hembus, tahan), label pola, warna
    static final Object[][] MODES = {
            {"napas", "Napas 4–6", "Tarik 4 detik, hembuskan 6 detik. Menurunkan detak jantung dengan cepat.", 60, new int[]{4, 0, 6, 0}, "4·6", "#2563EB"},
            {"kotak", "Box breathing", "Tarik, tahan, hembus, tahan masing-masing 4 detik. Dipakai atlet dan pilot.", 96, new int[]{4, 4, 4, 4}, "4·4", "#0EA5E9"},
            {"scan", "Body scan", "Sadari tubuh dari kepala sampai kaki sambil bernapas pelan.", 150, new int[]{4, 0, 6, 0}, "≈", "#10B981"},
            {"tidur", "Napas 4–7–8", "Tarik 4, tahan 7, hembus 8. Cocok sebelum tidur.", 114, new int[]{4, 7, 8, 0}, "4·7·8", "#7C3AED"},
            {"demo", "Reset kilat", "30 detik saat butuh tenang segera.", 30, new int[]{4, 0, 6, 0}, "30s", "#F59E0B"}
    };
    static final String[] SCAN = {"Rasakan dahi dan rahangmu, biarkan mengendur.", "Turunkan bahu, lepaskan ketegangan.", "Rasakan napas di dada dan perut.",
            "Sadari tangan dan jari-jarimu.", "Rasakan kaki menyentuh lantai.", "Kembali ke napas. Kamu aman di sini."};
    static final String[] GUIDE = {"Ikuti cahaya. Mengembang saat menarik napas, mengecil saat menghembus.", "Kalau pikiran melayang, itu wajar. Kembalikan perhatian ke napas.",
            "Rasakan udara sejuk masuk lewat hidung.", "Biarkan bahu turun dan wajah melembut.", "Tidak ada yang perlu dikejar saat ini.", "Setiap napas adalah latihan kendali diri."};

    private final Handler h = new Handler(Looper.getMainLooper());
    private Sound sound;
    private BreathView stage;
    private TextView phaseTv, countTv, cueTv, timeTv, trackTv, soundBtn, hrTv;
    private int hrFirst, hrLast;
    private View bar;
    private GradientDrawable bg;
    private int left, total, breaths;
    private int[] pat;
    private String mode, modeTitle = "";
    private boolean fromGuard, running;
    private ValueAnimator levelAnim, colorAnim;
    private int curTop = Color.parseColor("#0B1F4D"), curBot = Color.parseColor("#1E3A8A");

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.NAVY);
        sound = new Sound(this);
        fromGuard = getIntent().getBooleanExtra("fromGuard", false);
        String m = getIntent().getStringExtra("mode");
        if (m != null) start(m); else room();
    }

    // ================= RUANG =================
    private void room() {
        running = false;
        getWindow().setStatusBarColor(Ui.NAVY);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 24), p, Ui.dp(this, 40));
        c.addView(Ui.hero(this, "Ruang Meditasi", fromGuard ? "Kamu memilih berhenti sejenak. Itu bentuk kendali diri." : "Pasang musik, ikuti cahaya napas, dan kembali fokus.", R.drawable.il_mindful, true));

        int ses = Store.stat(this, "breath"), sec = Store.stat(this, "calmSec");
        LinearLayout st = Ui.row(this);
        st.setLayoutParams(Ui.fullW(this, 10));
        st.addView(statBox(ses + "", "sesi hari ini", 0));
        st.addView(statBox(Math.max(0, sec / 60) + " mnt", "waktu tenang", 8));
        st.addView(statBox(Store.mGrowth(this) + "", "jawaban bertumbuh", 8));
        c.addView(st);
        c.addView(Ui.cinema(this, R.drawable.cine_hutan, "SEBELUM MULAI", "Tenang bukan tempat yang dicari. Ia napas yang kamu pilih.", "Pilih musik, lalu ikuti cahaya napasnya.", 190));

        // musik latar
        c.addView(Ui.label(this, "Musik latar"));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout tr = Ui.row(this);
        tr.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        for (String[] t : Sound.TRACKS) {
            boolean on = t[0].equals(Store.track(this));
            LinearLayout chip = Ui.column(this);
            chip.setBackground(on ? Ui.gradient(this, 18) : Ui.stroke(this, Color.WHITE, Color.parseColor("#DCE5F5")));
            int pd = Ui.dp(this, 12);
            chip.setPadding(pd, pd, pd, pd);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 150), LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 10);
            chip.setLayoutParams(lp);
            chip.addView(Ui.text(this, (t[0].equals("none") ? "🔇 " : "♪ ") + t[1], 14, on ? Color.WHITE : Ui.NAVY, true));
            chip.addView(Ui.text(this, t[2], 11.5f, on ? Color.parseColor("#DBEAFE") : Ui.MUTED, false));
            chip.setOnClickListener(v -> {
                Store.setTrack(this, t[0]);
                if (sound.isPlaying() || !t[0].equals("none")) sound.play(t[0]);
                int x = hs.getScrollX(), y = sv.getScrollY();
                room();
            });
            tr.addView(chip);
        }
        hs.addView(tr);
        c.addView(hs);
        Button prev = Ui.button(this, sound.isPlaying() ? "⏸  Hentikan pratinjau" : "▶  Dengarkan " + Sound.title(Store.track(this)), false);
        prev.setOnClickListener(v -> { if (sound.isPlaying()) sound.stop(); else sound.play(Store.track(this)); h.postDelayed(this::room, 120); });
        if (!Store.track(this).equals("none")) c.addView(prev);
        LinearLayout sw = Ui.row(this);
        sw.setLayoutParams(Ui.fullW(this, 6));
        TextView sl = Ui.text(this, "Lonceng & getar penanda napas", 13.5f, Ui.NAVY, true);
        sl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        sw.addView(sl);
        android.widget.Switch s1 = new android.widget.Switch(this);
        s1.setChecked(Store.soundOn(this));
        s1.setOnCheckedChangeListener((x, v) -> Store.setSoundOn(this, v));
        sw.addView(s1);
        c.addView(sw);

        // latihan
        c.addView(Ui.label(this, "Pilih latihan"));
        for (Object[] md : MODES) {
            LinearLayout k = Ui.card(this);
            LinearLayout r = Ui.row(this);
            TextView badge = Ui.text(this, (String) md[5], 13, Color.WHITE, true);
            badge.setGravity(Gravity.CENTER);
            GradientDrawable bgd = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Color.parseColor((String) md[6]), Ui.BLUE_D});
            bgd.setShape(GradientDrawable.OVAL);
            badge.setBackground(bgd);
            int bs = Ui.dp(this, 54);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(bs, bs);
            blp.rightMargin = Ui.dp(this, 14);
            badge.setLayoutParams(blp);
            r.addView(badge);
            LinearLayout col = Ui.column(this);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            col.addView(Ui.text(this, (String) md[1], 16, Ui.NAVY, true));
            col.addView(Ui.text(this, (String) md[2], 12.5f, Ui.MUTED, false));
            r.addView(col);
            int sx = (int) md[3];
            TextView dur = Ui.text(this, sx >= 60 ? (sx / 60) + (sx % 60 > 0 ? ":" + String.format(Locale.US, "%02d", sx % 60) : "") + " mnt" : sx + " dtk", 12, Ui.BLUE, true);
            dur.setBackground(Ui.round(Ui.SOFT, Ui.dp(this, 12)));
            dur.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
            r.addView(dur);
            k.addView(r);
            k.setOnClickListener(v -> start((String) md[0]));
            c.addView(k);
        }
        LinearLayout card = Ui.blueCard(this);
        card.addView(Ui.text(this, "KARTU POLA PIKIR", 11, Color.parseColor("#BAE6FD"), true));
        card.addView(Ui.text(this, GrowthMindset.MINDSET_CARDS[new Random().nextInt(GrowthMindset.MINDSET_CARDS.length)], 16, Color.WHITE, true));
        c.addView(card);
        sv.addView(c);
        setContentView(sv);
        Ui.reveal(c);
    }

    private LinearLayout statBox(String big, String small, int leftMargin) {
        LinearLayout b = Ui.column(this);
        b.setBackground(Ui.stroke(this, Color.WHITE, Color.parseColor("#E3EBF8")));
        int p = Ui.dp(this, 12);
        b.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = Ui.dp(this, leftMargin);
        b.setLayoutParams(lp);
        b.addView(Ui.text(this, big, 20, Ui.BLUE, true));
        b.addView(Ui.text(this, small, 11.5f, Ui.MUTED, false));
        return b;
    }

    // ================= SESI =================
    private void start(String id) {
        for (Object[] md : MODES) if (md[0].equals(id)) { mode = id; modeTitle = (String) md[1]; total = (int) md[3]; pat = (int[]) md[4]; }
        if (mode == null) { mode = "napas"; modeTitle = "Napas 4–6"; total = 60; pat = new int[]{4, 0, 6, 0}; }
        left = total; breaths = 0; running = true;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(curTop);

        FrameLayout root = new FrameLayout(this);
        bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{curTop, curBot});
        root.setBackground(bg);
        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 20));
        root.addView(col, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // bilah atas
        LinearLayout top = Ui.row(this);
        top.setLayoutParams(Ui.fullW(this, 0));
        TextView close = Ui.text(this, "✕", 20, Color.WHITE, true);
        close.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 16), Ui.dp(this, 6));
        close.setOnClickListener(v -> finishSession(false));
        top.addView(close);
        LinearLayout tc = Ui.column(this);
        tc.setGravity(Gravity.CENTER);
        tc.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView k1 = Ui.text(this, "RUANG MEDITASI", 11, Color.parseColor("#93C5FD"), true);
        k1.setLetterSpacing(0.15f);
        tc.addView(k1);
        tc.addView(Ui.text(this, modeTitle, 16, Color.WHITE, true));
        top.addView(tc);
        soundBtn = Ui.text(this, "", 20, Color.WHITE, false);
        soundBtn.setPadding(Ui.dp(this, 16), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
        soundBtn.setOnClickListener(v -> toggleMusic());
        top.addView(soundBtn);
        col.addView(top);

        // panggung: aura + orang bermeditasi
        FrameLayout box = new FrameLayout(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        box.setLayoutParams(blp);
        stage = new BreathView(this);
        box.addView(stage, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        ImageView fig = new ImageView(this);
        fig.setImageResource(R.drawable.il_meditator);
        fig.setAdjustViewBounds(true);
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(Ui.dp(this, 280), Ui.dp(this, 192), Gravity.CENTER);
        box.addView(fig, flp);
        fig.animate().translationY(-Ui.dp(this, 4)).setDuration(4000).start();
        col.addView(box);

        phaseTv = Ui.text(this, "Bersiap…", 30, Color.WHITE, true);
        phaseTv.setGravity(Gravity.CENTER);
        col.addView(phaseTv);
        countTv = Ui.text(this, "", 18, Color.parseColor("#7DD3FC"), true);
        countTv.setGravity(Gravity.CENTER);
        col.addView(countTv);
        hrTv = Ui.text(this, "", 14, Color.parseColor("#FDA4AF"), true);
        hrTv.setGravity(Gravity.CENTER);
        hrTv.setVisibility(View.GONE);
        col.addView(hrTv);
        hrFirst = 0; hrLast = 0;
        if (HeartRate.enabled(this)) { HeartRate.start(this); HeartRate.listen(this); }
        cueTv = Ui.text(this, GUIDE[0], 14, Color.parseColor("#DBEAFE"), false);
        cueTv.setGravity(Gravity.CENTER);
        cueTv.setMinLines(2);
        cueTv.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 10));
        col.addView(cueTv);

        // bawah: musik, waktu, kemajuan, selesai
        LinearLayout chip = Ui.row(this);
        chip.setBackground(Ui.round(Color.argb(40, 255, 255, 255), Ui.dp(this, 20)));
        chip.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
        trackTv = Ui.text(this, "", 13, Color.WHITE, true);
        chip.addView(trackTv);
        TextView nx = Ui.text(this, "   ganti ›", 13, Color.parseColor("#7DD3FC"), true);
        chip.addView(nx);
        chip.setOnClickListener(v -> nextTrack());
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.gravity = Gravity.CENTER_HORIZONTAL;
        chip.setLayoutParams(clp);
        col.addView(chip);

        FrameLayout pb = new FrameLayout(this);
        pb.setBackground(Ui.round(Color.argb(45, 255, 255, 255), Ui.dp(this, 3)));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 6));
        plp.topMargin = Ui.dp(this, 14);
        pb.setLayoutParams(plp);
        bar = new View(this);
        bar.setBackground(Ui.round(Color.parseColor("#7DD3FC"), Ui.dp(this, 3)));
        pb.addView(bar, new FrameLayout.LayoutParams(0, FrameLayout.LayoutParams.MATCH_PARENT));
        col.addView(pb);
        timeTv = Ui.text(this, "", 13, Color.parseColor("#BFDBFE"), true);
        timeTv.setGravity(Gravity.CENTER);
        timeTv.setPadding(0, Ui.dp(this, 6), 0, 0);
        col.addView(timeTv);

        Button end = new Button(this);
        end.setText("Selesai");
        end.setAllCaps(false);
        end.setTextColor(Color.WHITE);
        end.setTextSize(15);
        GradientDrawable ob = new GradientDrawable();
        ob.setCornerRadius(Ui.dp(this, 22));
        ob.setStroke(Ui.dp(this, 1.5f), Color.argb(150, 255, 255, 255));
        end.setBackground(ob);
        end.setStateListAnimator(null);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(Ui.dp(this, 180), Ui.dp(this, 46));
        elp.topMargin = Ui.dp(this, 12);
        elp.gravity = Gravity.CENTER_HORIZONTAL;
        end.setLayoutParams(elp);
        end.setOnClickListener(v -> finishSession(false));
        col.addView(end);

        setContentView(root);
        if (!Store.track(this).equals("none")) sound.play(Store.track(this)); else sound.stop();
        refreshMusicUi();
        h.postDelayed(() -> tick(0), 1200);
    }

    private void toggleMusic() {
        if (sound.isPlaying()) sound.stop();
        else { if (Store.track(this).equals("none")) Store.setTrack(this, "pad"); sound.play(Store.track(this)); }
        h.postDelayed(this::refreshMusicUi, 100);
    }

    private void nextTrack() {
        int i = 0;
        for (int k = 0; k < Sound.TRACKS.length; k++) if (Sound.TRACKS[k][0].equals(Store.track(this))) i = k;
        String id = Sound.TRACKS[(i + 1) % Sound.TRACKS.length][0];
        Store.setTrack(this, id);
        if (id.equals("none")) sound.stop(); else sound.play(id);
        h.postDelayed(this::refreshMusicUi, 100);
    }

    private void refreshMusicUi() {
        if (trackTv == null) return;
        boolean on = !Store.track(this).equals("none") && (sound.isPlaying() || sound.current().equals(Store.track(this)));
        trackTv.setText((on ? "♪ " : "🔇 ") + Sound.title(Store.track(this)));
        soundBtn.setText(on ? "🔊" : "🔇");
    }

    private void tick(int elapsed) {
        if (!running) return;
        if (left <= 0) { finishSession(true); return; }
        int cyc = pat[0] + pat[1] + pat[2] + pat[3];
        int t = elapsed % cyc;
        String phase; int remain;
        if (t < pat[0]) {
            phase = "Tarik napas"; remain = pat[0] - t;
            if (t == 0) { breath(1f, pat[0]); shiftColors(true, pat[0]); cue(true); breaths++; }
        } else if (t < pat[0] + pat[1]) {
            phase = "Tahan"; remain = pat[0] + pat[1] - t;
        } else if (t < pat[0] + pat[1] + pat[2]) {
            phase = "Hembuskan"; remain = pat[0] + pat[1] + pat[2] - t;
            if (t == pat[0] + pat[1]) { breath(0.05f, pat[2]); shiftColors(false, pat[2]); cue(false); }
        } else { phase = "Tahan"; remain = cyc - t; }
        if (!phase.contentEquals(phaseTv.getText())) {
            phaseTv.setAlpha(0f);
            phaseTv.setText(phase);
            phaseTv.animate().alpha(1f).setDuration(400).start();
        }
        countTv.setText(String.valueOf(remain));
        timeTv.setText(String.format(Locale.US, "%d:%02d tersisa · napas ke-%d", left / 60, left % 60, Math.max(1, breaths)));
        float prog = (total - left) / (float) total;
        stage.setProgress(prog);
        View parent = (View) bar.getParent();
        bar.getLayoutParams().width = (int) (parent.getWidth() * prog);
        bar.requestLayout();
        if (elapsed % 10 == 0) {
            String g = mode.equals("scan") ? SCAN[Math.min(SCAN.length - 1, elapsed / 25)] : GUIDE[(elapsed / 10) % GUIDE.length];
            if (!g.contentEquals(cueTv.getText())) { cueTv.setAlpha(0f); cueTv.setText(g); cueTv.animate().alpha(1f).setDuration(700).start(); }
        }
        left--;
        h.postDelayed(() -> tick(elapsed + 1), 1000);
    }

    private void breath(float to, int sec) {
        if (levelAnim != null) levelAnim.cancel();
        levelAnim = ValueAnimator.ofFloat(stage.getLevel(), to);
        levelAnim.setDuration(sec * 1000L);
        levelAnim.setInterpolator(new AccelerateDecelerateInterpolator());
        levelAnim.addUpdateListener(a -> stage.setLevel((float) a.getAnimatedValue()));
        levelAnim.start();
    }

    private void shiftColors(boolean inhale, int sec) {
        final int fromT = curTop, fromB = curBot;
        final int toT = inhale ? Color.parseColor("#0C4A6E") : Color.parseColor("#0B1F4D");
        final int toB = inhale ? Color.parseColor("#0E7490") : Color.parseColor("#312E81");
        if (colorAnim != null) colorAnim.cancel();
        ArgbEvaluator ev = new ArgbEvaluator();
        colorAnim = ValueAnimator.ofFloat(0f, 1f);
        colorAnim.setDuration(sec * 1000L);
        colorAnim.addUpdateListener(a -> {
            float k = (float) a.getAnimatedValue();
            curTop = (int) ev.evaluate(k, fromT, toT);
            curBot = (int) ev.evaluate(k, fromB, toB);
            bg.setColors(new int[]{curTop, curBot});
            getWindow().setStatusBarColor(curTop);
        });
        colorAnim.start();
    }

    private void cue(boolean inhale) {
        if (!Store.soundOn(this)) return;
        if (inhale) sound.inhale(); else sound.exhale();
        try {
            Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v != null && v.hasVibrator()) v.vibrate(VibrationEffect.createOneShot(inhale ? 35 : 20, 60));
        } catch (Exception ignored) { }
    }

    private void finishSession(boolean done) {
        if (!running) return;
        running = false;
        h.removeCallbacksAndMessages(null);
        if (levelAnim != null) levelAnim.cancel();
        if (colorAnim != null) colorAnim.cancel();
        if (done && Store.soundOn(this)) sound.end();
        sound.stop();
        HeartRate.unlisten(this);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        checkin(done);
    }

    // ================= CHECK-IN =================
    private void checkin(boolean done) {
        int spent = total - Math.max(left, 0);
        if (spent >= 20) {
            Store.inc(this, "breath");
            Store.inc(this, "calmSec", spent);
            Store.addXp(this, done ? 20 : 8);
            Store.log(this, "Ruang meditasi: " + modeTitle + " " + spent + " dtk, " + breaths + " napas" + (fromGuard ? " (dari jeda)" : ""));
        }
        getWindow().setStatusBarColor(Ui.NAVY);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 24), p, Ui.dp(this, 40));
        c.addView(Ui.hero(this, done ? "Sesi selesai 🌿" : "Sesi dihentikan", done ? "Kamu baru saja melatih kendali diri. Rasakan bedanya." : "Tidak apa-apa. Berhenti sejenak pun sudah langkah baik.", R.drawable.il_mindful, true));
        LinearLayout st = Ui.row(this);
        st.setLayoutParams(Ui.fullW(this, 10));
        st.addView(statBox(spent >= 60 ? spent / 60 + " mnt " + spent % 60 + " dtk" : spent + " dtk", "durasi", 0));
        st.addView(statBox(breaths + "", "napas sadar", 8));
        st.addView(statBox("+" + (spent >= 20 ? (done ? 20 : 8) : 0), "XP", 8));
        c.addView(st);
        if (hrFirst > 0 && hrLast > 0) {
            TextView hr = Ui.text(this, "♥  Detak jantung dari smartband: " + hrFirst + " → " + hrLast + " bpm"
                    + (hrLast < hrFirst ? "  (turun " + (hrFirst - hrLast) + ")" : ""), 14, Color.parseColor("#BE123C"), true);
            hr.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
            hr.setBackground(Ui.round(Color.parseColor("#FFF1F2"), Ui.dp(this, 14)));
            LinearLayout.LayoutParams hlp = Ui.fullW(this, 12);
            c.addView(hr, hlp);
            if (spent >= 20) Store.log(this, "Detak saat meditasi: " + hrFirst + " → " + hrLast + " bpm");
        }
        c.addView(Ui.label(this, "Bagaimana perasaanmu sekarang?"));
        String[][] moods = {{"😌", "Tenang"}, {"🎯", "Lebih fokus"}, {"😕", "Masih gelisah"}, {"😴", "Lelah"}, {"🙂", "Biasa saja"}};
        LinearLayout grid = Ui.row(this);
        for (String[] md : moods) {
            LinearLayout ch = Ui.column(this);
            ch.setGravity(Gravity.CENTER);
            ch.setBackground(Ui.stroke(this, Color.WHITE, Color.parseColor("#DCE5F5")));
            int pd = Ui.dp(this, 8);
            ch.setPadding(pd, Ui.dp(this, 12), pd, Ui.dp(this, 12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(Ui.dp(this, 3), Ui.dp(this, 4), Ui.dp(this, 3), 0);
            ch.setLayoutParams(lp);
            TextView e = Ui.text(this, md[0], 26, Ui.NAVY, false); e.setGravity(Gravity.CENTER); ch.addView(e);
            TextView l = Ui.text(this, md[1], 10.5f, Ui.MUTED, true); l.setGravity(Gravity.CENTER); ch.addView(l);
            ch.setOnClickListener(v -> {
                Store.log(this, "Check-in setelah meditasi: " + md[1]);
                startActivity(new Intent(this, JournalActivity.class).putExtra("mood", md[1]));
                finish();
            });
            grid.addView(ch);
        }
        c.addView(grid);
        c.addView(Ui.text(this, "Pilih perasaanmu untuk lanjut menulis refleksi singkat di jurnal.", 12.5f, Ui.MUTED, false));
        Button again = Ui.button(this, "Latihan lagi", true);
        again.setOnClickListener(v -> room());
        c.addView(again);
        Button home = Ui.button(this, "Kembali ke beranda", false);
        home.setOnClickListener(v -> { startActivity(new Intent(this, MainActivity.class)); finish(); });
        c.addView(home);
        sv.addView(c);
        setContentView(sv);
        Ui.reveal(c);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (!running && sound != null) sound.stop();   // pratinjau musik berhenti saat keluar
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        h.removeCallbacksAndMessages(null);
        if (sound != null) sound.release();
    }

    @Override
    public void onBackPressed() {
        if (running) { finishSession(false); return; }
        super.onBackPressed();
    }

    static void open(android.content.Context c, boolean fromGuard) {
        c.startActivity(new Intent(c, MeditationActivity.class).putExtra("fromGuard", fromGuard).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    @Override public void onHeart(int bpm, String status) {
        if (hrTv == null || !running) return;
        if (bpm <= 0) { hrTv.setVisibility(View.GONE); return; }
        if (hrFirst == 0) hrFirst = bpm;
        hrLast = bpm;
        hrTv.setVisibility(View.VISIBLE);
        hrTv.setText("♥ " + bpm + " bpm");
    }
}
