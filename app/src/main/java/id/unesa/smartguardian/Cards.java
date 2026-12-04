package id.unesa.smartguardian;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Kartu di tengah layar yang dipakai penjaga dan pelindung (pengingat, blokir, doomscroll). */
public final class Cards {
    private Cards() {}

    public static LinearLayout base(Context c, String icon, String title, String sub) {
        LinearLayout card = Ui.column(c);
        card.setBackground(Ui.round(Color.WHITE, Ui.dp(c, 26)));
        card.setElevation(Ui.dp(c, 12));
        int p = Ui.dp(c, 22);
        card.setPadding(p, p, p, p);
        card.setGravity(Gravity.CENTER_HORIZONTAL);

        Object[] mv = Motivation.forEvent(icon);
        card.addView(Ui.cinema(c, (int) mv[0], (String) mv[1], Motivation.fill(c, (String) mv[2]), (String) mv[3], 200));

        TextView brand = Ui.text(c, "SMART GUARDIAN", 11, Ui.BLUE, true);
        brand.setGravity(Gravity.CENTER);
        brand.setLetterSpacing(0.15f);
        brand.setPadding(0, Ui.dp(c, 10), 0, 0);
        card.addView(brand);
        TextView t = Ui.text(c, title, 22, Ui.NAVY, true);
        t.setGravity(Gravity.CENTER);
        card.addView(t);
        TextView st = Ui.text(c, sub, 14, Ui.MUTED, false);
        st.setGravity(Gravity.CENTER);
        st.setPadding(0, Ui.dp(c, 6), 0, Ui.dp(c, 4));
        card.addView(st);
        return card;
    }

    /** Ilustrasi kartu sesuai jenis kejadian; emoji lain tampil dalam lingkaran gradasi. */
    public static View art(Context c, String icon) {
        int res = 0;
        switch (icon) {
            case "🌱": res = R.drawable.il_habit; break;
            case "🧭": case "⏸": case "🔒": res = R.drawable.il_block; break;
            case "🛡": case "⛔": case "🚫": res = R.drawable.il_privacy; break;
            case "🌀": res = R.drawable.il_doom; break;
            case "☀️": res = R.drawable.il_journal; break;
            case "🚶": case "🤸": case "🌤": case "🧭 ": res = R.drawable.il_walk; break;
            case "📖": case "✏️": res = R.drawable.il_journal; break;
            case "🏠": case "💬": res = R.drawable.il_hello; break;
            case "⏱": res = R.drawable.il_trophy; break;
        }
        if (res != 0) return Ui.img(c, res, 128);
        TextView ic = Ui.text(c, icon, 30, Color.WHITE, false);
        ic.setGravity(Gravity.CENTER);
        ic.setBackground(Ui.gradient(c, 40));
        int s = Ui.dp(c, 68);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(s, s);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        ic.setLayoutParams(lp);
        return ic;
    }

    /** Pertanyaan growth mindset (4 pilihan diacak). Tombol aksi baru aktif setelah dijawab. */
    public static void question(Context c, LinearLayout card, List<Button> acts) {
        card.addView(PlanUi.reminder(c));
        // Pelanggaran berulang → ajak lawan Lingkaran Setan lewat game (intervensi yang menyenangkan, bukan hukuman)
        int vio = Behavior.violationsToday(c);
        if (vio >= Behavior.GAME_INVITE_AT) {
            LinearLayout inv = Ui.column(c);
            inv.setBackground(Ui.round(Color.parseColor("#1E1B4B"), Ui.dp(c, 16)));
            int pp = Ui.dp(c, 12);
            inv.setPadding(pp, pp, pp, pp);
            inv.setLayoutParams(Ui.fullW(c, 10));
            inv.addView(Ui.text(c, "🌀 LINGKARAN SETAN MENARIKMU " + vio + " KALI HARI INI", 11, Color.parseColor("#FDE68A"), true));
            inv.addView(Ui.text(c, "Lawan balik! Selamatkan teman-temanmu di Jelajah Kota.", 14, Color.WHITE, true));
            card.addView(inv);
            Button g = Ui.button(c, "🎮 Mulai Misi Penyelamatan", true);
            g.setOnClickListener(v -> {
                Store.inc(c, "gInviteGo");
                GuardService.dismissOverlay();
                ProtectorService.dismissOverlay();
                c.startActivity(new android.content.Intent(c, JelajahActivity.class).putExtra("rescue", vio)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP));
            });
            acts.add(0, g);
            if (!Store.p(c).getBoolean("inv" + Store.today() + "_" + vio, false)) {
                Store.p(c).edit().putBoolean("inv" + Store.today() + "_" + vio, true).apply();
                Store.inc(c, "gInvite");
            }
        }
        String[] q = GrowthMindset.randomQuestion();
        LinearLayout box = Ui.column(c);
        box.setBackground(Ui.round(Ui.SOFT, Ui.dp(c, 18)));
        int p = Ui.dp(c, 14);
        box.setPadding(p, p, p, p);
        box.setLayoutParams(Ui.fullW(c, 12));
        box.addView(Ui.text(c, "PERTANYAAN GROWTH MINDSET", 11, Ui.BLUE, true));
        box.addView(Ui.text(c, q[0], 15.5f, Ui.NAVY, true));
        TextView fb = Ui.text(c, "Jawab dulu untuk melanjutkan.", 13, Ui.MUTED, false);
        fb.setPadding(0, Ui.dp(c, 8), 0, 0);

        List<Integer> order = new ArrayList<>();
        for (int i = 1; i < q.length; i++) order.add(i);
        Collections.shuffle(order);
        List<LinearLayout> opts = new ArrayList<>();
        for (int idx : order) {
            LinearLayout o = Ui.option(c, q[idx], null, false);
            final int fi = idx;
            o.setOnClickListener(v -> {
                boolean growth = GrowthMindset.isGrowth(fi);
                Store.mindsetAnswer(c, growth);
                for (LinearLayout x : opts) x.setClickable(false);
                o.setBackground(Ui.stroke(c, growth ? Color.parseColor("#ECFDF3") : Color.parseColor("#FFF7ED"), growth ? Ui.OK : Ui.AMBER));
                String alt = q[fi == 1 ? 2 : 1];
                fb.setText(growth
                        ? "✓ " + GrowthMindset.GROWTH_FEEDBACK[(int) (Math.random() * GrowthMindset.GROWTH_FEEDBACK.length)] + " Jawaban bertumbuh lain: \"" + alt + "\"."
                        : "Pola pikir yang lebih bertumbuh: \"" + q[1] + "\" atau \"" + q[2] + "\". "
                          + (fi == q.length - 1 ? GrowthMindset.AVOID_FEEDBACK : GrowthMindset.FIXED_FEEDBACK));
                fb.setTextColor(growth ? Ui.OK : Ui.AMBER);
                Object[] am = Motivation.afterAnswer(growth);
                android.widget.FrameLayout cine = Ui.cinema(c, (int) am[0], (String) am[1], (String) am[2], (String) am[3], 170);
                cine.setAlpha(0f);
                box.addView(cine, box.indexOfChild(fb));
                cine.animate().alpha(1f).setDuration(600).start();
                for (Button b : acts) { b.setEnabled(true); b.setAlpha(1f); }
                Store.addXp(c, growth ? 10 : 4);
            });
            opts.add(o);
            box.addView(o);
        }
        box.addView(fb);
        card.addView(box);
        for (Button b : acts) { b.setEnabled(false); b.setAlpha(0.45f); }
    }

    /** Latar gelap penuh dengan kartu di tengah. Tombol kembali menjalankan onBack (boleh null = diabaikan). */
    public static FrameLayout wrap(Context c, View card, Runnable onBack) {
        FrameLayout root = new FrameLayout(c) {
            @Override public boolean dispatchKeyEvent(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) {
                    if (onBack != null && e.getAction() == KeyEvent.ACTION_UP) onBack.run();
                    return true;
                }
                return super.dispatchKeyEvent(e);
            }
        };
        root.setBackgroundColor(Color.parseColor("#D90B1F4D"));
        root.setClickable(true);
        ScrollView sv = new ScrollView(c);
        sv.setFillViewport(true);
        FrameLayout center = new FrameLayout(c);
        int m = Ui.dp(c, 20);
        center.setPadding(m, m, m, m);
        int w = Math.min(c.getResources().getDisplayMetrics().widthPixels - 2 * m, Ui.dp(c, 420));
        center.addView(card, new FrameLayout.LayoutParams(w, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        sv.addView(center, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        root.addView(sv, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        card.setScaleX(0.9f); card.setScaleY(0.9f); card.setAlpha(0f);
        card.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(220).start();
        return root;
    }

    public static WindowManager.LayoutParams params(int type) {
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                type, WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.CENTER;
        lp.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        return lp;
    }
}
