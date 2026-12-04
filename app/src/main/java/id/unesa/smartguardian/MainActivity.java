package id.unesa.smartguardian;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Aplikasi utama: Beranda, Meditasi, Insights, Quests, Profil. */
public class MainActivity extends Activity {

    private String tab = "home";
    private ScrollView content;
    private LinearLayout nav;
    private android.widget.FrameLayout frame, drawer;
    private LinearLayout panel;
    private TextView barTitle;
    private View menuBtn, focusCard, planCard;
    private final java.util.Map<String, View> navItems = new java.util.HashMap<>();
    private boolean tourShown = false;
    private static final String[][] TABS = {{"home", "⌂", "Beranda"}, {"plan", "✓", "Rencana"}, {"calm", "◎", "Meditasi"}, {"ins", "▥", "Insights"}, {"quest", "★", "Quests"}, {"me", "☺", "Profil"}};

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.NAVY);
        if (!Store.onboarded(this)) { startActivity(new Intent(this, OnboardingActivity.class)); finish(); return; }
        frame = new android.widget.FrameLayout(this);
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.BG);
        frame.addView(root);

        // bilah atas: menu samping, judul, logo
        LinearLayout bar = Ui.row(this);
        bar.setBackgroundColor(Color.WHITE);
        bar.setElevation(Ui.dp(this, 3));
        bar.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 14), Ui.dp(this, 6));
        android.widget.ImageView mb = new android.widget.ImageView(this);
        mb.setImageResource(R.drawable.nav_menu);
        int pd = Ui.dp(this, 10);
        mb.setPadding(pd, pd, pd, pd);
        mb.setBackground(Ui.stateBg(this, Color.WHITE, Color.WHITE, 22));
        mb.setContentDescription("Buka menu");
        mb.setOnClickListener(v -> openDrawer());
        Ui.pressable(mb);
        bar.addView(mb, new LinearLayout.LayoutParams(Ui.dp(this, 46), Ui.dp(this, 46)));
        menuBtn = mb;
        barTitle = Ui.text(this, "Beranda", 18, Ui.NAVY, true);
        barTitle.setPadding(Ui.dp(this, 8), 0, 0, 0);
        barTitle.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(barTitle);
        android.widget.ImageView lg = new android.widget.ImageView(this);
        lg.setImageResource(R.drawable.ic_logo);
        lg.setOnClickListener(v -> { tab = "me"; render(); });
        Ui.pressable(lg);
        bar.addView(lg, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        root.addView(bar);

        content = new ScrollView(this);
        content.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(content);
        nav = Ui.row(this);
        nav.setBackgroundColor(Color.WHITE);
        nav.setElevation(Ui.dp(this, 8));
        nav.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 10));
        root.addView(nav);
        // geser dari tepi kiri untuk membuka menu samping
        View edge = new View(this);
        edge.setOnTouchListener(new View.OnTouchListener() {
            float x0;
            @Override public boolean onTouch(View v, android.view.MotionEvent e) {
                if (e.getAction() == android.view.MotionEvent.ACTION_DOWN) x0 = e.getRawX();
                if (e.getAction() == android.view.MotionEvent.ACTION_MOVE && e.getRawX() - x0 > Ui.dp(MainActivity.this, 40)) { openDrawer(); return false; }
                return true;
            }
        });
        android.widget.FrameLayout.LayoutParams elp = new android.widget.FrameLayout.LayoutParams(Ui.dp(this, 10), android.widget.FrameLayout.LayoutParams.MATCH_PARENT);
        elp.topMargin = Ui.dp(this, 64);
        elp.bottomMargin = Ui.dp(this, 80);
        frame.addView(edge, elp);
        buildDrawer();
        setContentView(frame);
        if (b != null) tab = b.getString("tab", "home");
        if (getIntent() != null && getIntent().hasExtra("tab")) tab = getIntent().getStringExtra("tab");
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (i != null && i.hasExtra("tab")) tab = i.getStringExtra("tab");
    }

    @Override protected void onSaveInstanceState(Bundle o) { super.onSaveInstanceState(o); o.putString("tab", tab); }

    @Override
    protected void onResume() {
        super.onResume();
        if (content == null) return;
        String rl = Roles.current(this);
        if (Roles.PARENT.equals(rl) || Roles.TEACHER.equals(rl)) { startActivity(new Intent(this, GuardianActivity.class)); finish(); return; }
        if (!Monster.done(this) && Usage.granted(this)) { startActivity(new Intent(this, MonsterActivity.class)); return; }
        if (Store.enabled(this) && Perms.all(this)) startForegroundService(new Intent(this, GuardService.class));
        try { Behavior.snapshot(this); } catch (Exception ignored) {}
        // Pertama kali dibuka hari ini dan niat belum diisi → langsung ke tab Rencana
        if (!Planner.hasIntention(this) && !Store.shouldAskMorning(this) && !Store.p(this).getBoolean("asked" + Store.today(), false)
                && Calendar.getInstance().get(Calendar.HOUR_OF_DAY) >= 4) {
            Store.p(this).edit().putBoolean("asked" + Store.today(), true).apply();
            tab = "plan";
        }
        render();
    }

    private void render() {
        nav.removeAllViews();
        for (String[] t : TABS) {
            LinearLayout b = Ui.column(this);
            b.setGravity(Gravity.CENTER);
            b.setLayoutParams(new LinearLayout.LayoutParams(0, Ui.dp(this, 56), 1f));
            boolean on = t[0].equals(tab);
            android.widget.FrameLayout pill = new android.widget.FrameLayout(this);
            if (on) pill.setBackground(Ui.round(Ui.SOFT, Ui.dp(this, 15)));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 30));
            plp.gravity = Gravity.CENTER_HORIZONTAL;
            pill.setLayoutParams(plp);
            android.widget.ImageView ic = new android.widget.ImageView(this);
            ic.setImageResource(navIcon(t[0]));
            ic.setImageTintList(android.content.res.ColorStateList.valueOf(on ? Ui.BLUE : Color.parseColor("#7A86A3")));
            pill.addView(ic, new android.widget.FrameLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22), Gravity.CENTER));
            b.addView(pill);
            TextView lb = Ui.text(this, t[2], 10.5f, on ? Ui.BLUE : Color.parseColor("#7A86A3"), on);
            lb.setGravity(Gravity.CENTER);
            lb.setPadding(0, Ui.dp(this, 2), 0, 0);
            b.addView(lb);
            b.setOnClickListener(v -> { tab = t[0]; render(); content.scrollTo(0, 0); });
            b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(Color.argb(50, 37, 99, 235)), null, new android.graphics.drawable.ColorDrawable(Color.WHITE)));
            Ui.pressable(b);
            if (on) { pill.setScaleX(0.6f); pill.setAlpha(0.4f); pill.animate().scaleX(1f).alpha(1f).setDuration(220).start(); }
            navItems.put(t[0], b);
            nav.addView(b);
            if (on) barTitle.setText(t[0].equals("home") ? "Smart Guardian" : t[0].equals("quest") ? "Growth & Quests" : t[2]);
        }
        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 18);
        c.setPadding(p, Ui.dp(this, 20), p, Ui.dp(this, 28));
        switch (tab) {
            case "plan": PlanUi.build(this, c, () -> { int y = content.getScrollY(); render(); content.post(() -> content.scrollTo(0, y)); }); break;
            case "calm": calm(c); break;
            case "ins": insights(c); break;
            case "quest": quests(c); break;
            case "me": profile(c); break;
            default: home(c);
        }
        content.removeAllViews();
        content.addView(c);
        if (!tab.equals(lastTab)) Ui.reveal(c); else Ui.polish(c);
        lastTab = tab;
        if (tab.equals("home") && !tourShown && !Store.p(this).getBoolean("tourDone", false)) { tourShown = true; content.postDelayed(this::startTour, 900); }
    }
    private String lastTab = "";

    private void title(LinearLayout c, String t, String sub) {
        int il = tab.equals("calm") ? R.drawable.il_mindful : tab.equals("ins") ? R.drawable.il_insights : tab.equals("quest") ? R.drawable.il_trophy
                : tab.equals("me") ? R.drawable.il_hello : R.drawable.il_welcome;
        c.addView(Ui.hero(this, t, sub, il));
    }

    // ---------------- MENU SAMPING ----------------
    private void buildDrawer() {
        drawer = new android.widget.FrameLayout(this);
        drawer.setVisibility(View.GONE);
        View scrim = new View(this);
        scrim.setBackgroundColor(Color.parseColor("#990B1F4D"));
        scrim.setOnClickListener(v -> closeDrawer());
        drawer.addView(scrim, new android.widget.FrameLayout.LayoutParams(-1, -1));
        panel = Ui.column(this);
        GradientDrawable pb = new GradientDrawable();
        pb.setColor(Color.WHITE);
        float r = Ui.dp(this, 26);
        pb.setCornerRadii(new float[]{0, 0, r, r, r, r, 0, 0});
        panel.setBackground(pb);
        panel.setElevation(Ui.dp(this, 16));
        panel.setClickable(true);
        drawer.addView(panel, new android.widget.FrameLayout.LayoutParams(Math.min(Ui.dp(this, 310), (int) (getResources().getDisplayMetrics().widthPixels * 0.84f)), -1));
        frame.addView(drawer, new android.widget.FrameLayout.LayoutParams(-1, -1));
    }

    private void fillDrawer() {
        panel.removeAllViews();
        LinearLayout head = Ui.column(this);
        GradientDrawable hg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Ui.NAVY, Ui.BLUE, Ui.SKY});
        float r = Ui.dp(this, 26);
        hg.setCornerRadii(new float[]{0, 0, r, r, 0, 0, 0, 0});
        head.setBackground(hg);
        head.setPadding(Ui.dp(this, 22), Ui.dp(this, 34), Ui.dp(this, 22), Ui.dp(this, 22));
        TextView av = Ui.text(this, Store.name(this).substring(0, 1).toUpperCase(), 24, Ui.BLUE, true);
        av.setGravity(Gravity.CENTER);
        GradientDrawable ab = new GradientDrawable(); ab.setShape(GradientDrawable.OVAL); ab.setColor(Color.WHITE);
        av.setBackground(ab);
        head.addView(av, new LinearLayout.LayoutParams(Ui.dp(this, 58), Ui.dp(this, 58)));
        TextView nm = Ui.text(this, Store.name(this), 20, Color.WHITE, true);
        nm.setPadding(0, Ui.dp(this, 10), 0, 0);
        head.addView(nm);
        head.addView(Ui.text(this, "Level " + Store.level(this) + " · " + Store.rank(Store.level(this)) + " · " + Store.xp(this) + " XP", 12.5f, Color.parseColor("#DBEAFE"), false));
        boolean on = Store.enabled(this) && Perms.all(this);
        TextView st = Ui.text(this, on ? "●  Penjaga aktif" : "○  Penjaga belum aktif", 12, on ? Color.parseColor("#86EFAC") : Color.parseColor("#FCA5A5"), true);
        st.setPadding(0, Ui.dp(this, 8), 0, 0);
        head.addView(st);
        panel.addView(head);

        ScrollView sv = new ScrollView(this);
        LinearLayout list = Ui.column(this);
        list.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 20));
        sv.addView(list);
        panel.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        list.addView(section("MENU UTAMA"));
        for (String[] t : TABS) list.addView(item(navIcon(t[0]), t[2], t[0].equals(tab), () -> { tab = t[0]; render(); content.scrollTo(0, 0); }));
        list.addView(section("FITUR"));
        list.addView(item(R.drawable.nav_plan, "Jurnal pagi", false, () -> startActivity(new Intent(this, MorningActivity.class))));
        list.addView(item(R.drawable.nav_calm, "Jurnal reflektif", false, () -> startActivity(new Intent(this, JournalActivity.class))));
        list.addView(item(R.drawable.nav_quest, "Tantangan offline", false, () -> startActivity(new Intent(this, ChallengeActivity.class))));
        list.addView(item(R.drawable.nav_insights, "Aturan pemakaian & filter", false, () -> startActivity(new Intent(this, RulesActivity.class))));
        list.addView(item(R.drawable.nav_calm, "Smartband & detak jantung", false, () -> SmartbandActivity.open(this)));
        list.addView(item(R.drawable.nav_quest, "Game: Petualangan Bertumbuh", false, () -> GameActivity.open(this)));
        list.addView(item(R.drawable.nav_quest, "Game: Jelajah Kota (studi kasus)", false, () -> JelajahActivity.open(this)));
        list.addView(item(R.drawable.nav_insights, "Ukur perubahan perilaku", false, () -> startActivity(new Intent(this, BehaviorActivity.class))));
        list.addView(section("AKUN"));
        list.addView(item(R.drawable.nav_profile, "Masuk sebagai orang tua / guru", false, () -> { Roles.logout(this); startActivity(new Intent(this, LoginActivity.class)); finish(); }));
        list.addView(item(R.drawable.nav_profile, Roles.pin(this, Roles.USER).isEmpty() ? "Kunci akunku dengan PIN" : "Hapus PIN akunku", false, this::userPin));
        list.addView(item(R.drawable.nav_profile, "Reset akun & mulai dari awal", false, () -> AccountReset.start(this, false)));
        list.addView(section("BANTUAN"));
        list.addView(item(R.drawable.nav_home, "Lihat tutorial lagi", false, () -> { tab = "home"; render(); content.scrollTo(0, 0); content.postDelayed(this::startTour, 500); }));
        list.addView(item(R.drawable.nav_profile, "Izin & privasi", false, () -> { tab = "me"; render(); }));
        TextView ver = Ui.text(this, "Smart Guardian · data tersimpan hanya di ponsel ini", 11.5f, Ui.MUTED, false);
        ver.setPadding(Ui.dp(this, 12), Ui.dp(this, 16), 0, 0);
        list.addView(ver);
    }

    private void userPin() {
        if (!Roles.pin(this, Roles.USER).isEmpty()) { Roles.setPin(this, Roles.USER, ""); Toast.makeText(this, "PIN akun dihapus", Toast.LENGTH_SHORT).show(); return; }
        EditText e = new EditText(this);
        e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        e.setHint("PIN 4–6 angka");
        new android.app.AlertDialog.Builder(this).setTitle("PIN akun pribadi").setMessage("Dipakai saat masuk sebagai pengguna, supaya jurnal dan datamu tetap pribadi.")
                .setView(e).setPositiveButton("Simpan", (d, w) -> {
                    String p = e.getText().toString().trim();
                    if (p.length() >= 4 && p.length() <= 6) { Roles.setPin(this, Roles.USER, p); Toast.makeText(this, "PIN akun tersimpan", Toast.LENGTH_SHORT).show(); }
                    else Toast.makeText(this, "PIN harus 4–6 angka", Toast.LENGTH_SHORT).show();
                }).setNegativeButton("Batal", null).show();
    }

    private TextView section(String s) {
        TextView t = Ui.text(this, s, 11, Ui.MUTED, true);
        t.setLetterSpacing(0.12f);
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 14), 0, Ui.dp(this, 6));
        return t;
    }

    private LinearLayout item(int icon, String label, boolean active, Runnable go) {
        LinearLayout r = Ui.row(this);
        r.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        r.setBackground(Ui.stateBg(this, active ? Ui.SOFT : Color.WHITE, active ? Ui.SOFT : Color.WHITE, 16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 4);
        r.setLayoutParams(lp);
        android.widget.ImageView ic = new android.widget.ImageView(this);
        ic.setImageResource(icon);
        ic.setImageTintList(Ui.pressColors(active ? Ui.BLUE : Color.parseColor("#55607A"), Ui.BLUE));
        ic.setDuplicateParentStateEnabled(true);
        r.addView(ic, new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));
        TextView t = Ui.text(this, label, 15, active ? Ui.BLUE : Ui.NAVY, true);
        t.setTextColor(Ui.pressColors(active ? Ui.BLUE : Ui.NAVY, Ui.BLUE));
        t.setDuplicateParentStateEnabled(true);
        t.setPadding(Ui.dp(this, 16), 0, 0, 0);
        r.addView(t);
        r.setOnClickListener(v -> { closeDrawer(); v.postDelayed(go, 200); });
        Ui.pressable(r);
        return r;
    }

    private void openDrawer() {
        if (drawer.getVisibility() == View.VISIBLE) return;
        fillDrawer();
        drawer.setVisibility(View.VISIBLE);
        View scrim = drawer.getChildAt(0);
        scrim.setAlpha(0f);
        scrim.animate().alpha(1f).setDuration(220).start();
        panel.post(() -> { panel.setTranslationX(-panel.getWidth()); panel.animate().translationX(0).setDuration(260).setInterpolator(new android.view.animation.DecelerateInterpolator()).start(); });
    }

    private void closeDrawer() {
        if (drawer.getVisibility() != View.VISIBLE) return;
        drawer.getChildAt(0).animate().alpha(0f).setDuration(200).start();
        panel.animate().translationX(-panel.getWidth()).setDuration(220).withEndAction(() -> drawer.setVisibility(View.GONE)).start();
    }

    @Override
    public void onBackPressed() {
        if (drawer != null && drawer.getVisibility() == View.VISIBLE) { closeDrawer(); return; }
        super.onBackPressed();
    }

    // ---------------- TUTORIAL TERPANDU ----------------
    private void startTour() {
        if (isFinishing() || focusCard == null) return;
        List<CoachMark.Step> st = new ArrayList<>();
        st.add(new CoachMark.Step(menuBtn, "Menu samping", "Ketuk di sini (atau geser dari tepi kiri layar) untuk membuka semua fitur: jurnal pagi, tantangan offline, aturan pemakaian, dan tutorial ini."));
        st.add(new CoachMark.Step(focusCard, "Fokusmu hari ini", "Skor keseimbangan dihitung dari pemakaian aplikasi berbatas, jeda yang kamu terima, napas, dan jurnal."));
        if (planCard != null) st.add(new CoachMark.Step(planCard, "Rencana hari ini", "Niat pagi dan tugas terpenting. Tugas ini akan diingatkan setiap kali aplikasi diblokir."));
        String[][] nv = {{"plan", "Tab Rencana", "Susun tugas dengan matriks penting–mendesak dan bentuk habit kecil selama 66 hari."},
                {"calm", "Tab Meditasi", "Ruang napas dengan musik latar dan lonceng. Ketuk saat butuh tenang."},
                {"ins", "Tab Insights", "Lihat waktu layar, kualitas konten (positif/negatif), dan doomscrolling hari ini."},
                {"quest", "Tab Quests", "Misi harian dan XP untuk setiap usaha kecilmu."},
                {"me", "Tab Profil", "Izin, arketipe minat, riwayat jurnal, dan pengaturan penjaga."}};
        for (String[] x : nv) if (navItems.get(x[0]) != null) st.add(new CoachMark.Step(navItems.get(x[0]), x[1], x[2]));
        CoachMark cm = new CoachMark(this, st, content, () -> { Store.p(this).edit().putBoolean("tourDone", true).apply(); content.smoothScrollTo(0, 0); });
        frame.addView(cm, new android.widget.FrameLayout.LayoutParams(-1, -1));
        cm.setAlpha(0f);
        cm.animate().alpha(1f).setDuration(250).start();
        cm.post(cm::start);
    }

    private static int navIcon(String id) {
        switch (id) {
            case "plan": return R.drawable.nav_plan;
            case "calm": return R.drawable.nav_calm;
            case "ins": return R.drawable.nav_insights;
            case "quest": return R.drawable.nav_quest;
            case "me": return R.drawable.nav_profile;
            default: return R.drawable.nav_home;
        }
    }

    // ---------------- BERANDA ----------------
    private void home(LinearLayout c) {
        int hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greet = hr < 11 ? "Selamat pagi" : hr < 15 ? "Selamat siang" : hr < 18 ? "Selamat sore" : "Selamat malam";
        boolean on = Store.enabled(this) && Perms.all(this);
        TextView st = Ui.text(this, on ? "●  Penjaga aktif" + (" · pengingat tiap " + Store.step(this) + " mnt") : "○  Penjaga belum aktif", 12.5f, on ? Ui.OK : Ui.WARN, true);
        c.addView(st);
        Object[] dm = Motivation.today();
        c.addView(Ui.cinema(this, (int) dm[0], (greet + ", " + Store.name(this)).toUpperCase(), Motivation.fill(this, (String) dm[1]), Motivation.fill(this, (String) dm[2]), 230));

        Map<String, Long> used = Usage.today(this);
        Map<String, Integer> lim = Store.limits(this);
        long ctrl = 0; long limSum = 0;
        for (Map.Entry<String, Integer> e : lim.entrySet()) { ctrl += used.getOrDefault(e.getKey(), 0L); limSum += e.getValue() * 60000L; }
        int bal = balance(ctrl, limSum);

        LinearLayout card = Ui.card(this);
        focusCard = card;
        card.addView(Ui.text(this, "Fokusmu hari ini", 16, Ui.NAVY, true));
        LinearLayout r = Ui.row(this);
        Ui.Ring ring = new Ui.Ring(this, bal, "seimbang");
        ring.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 120), Ui.dp(this, 120)));
        r.addView(ring);
        LinearLayout tx = Ui.column(this);
        tx.setPadding(Ui.dp(this, 12), 0, 0, 0);
        tx.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        tx.addView(Ui.text(this, bal >= 70 ? "Progres bagus!" : bal >= 40 ? "Pelan-pelan saja" : "Saatnya rehat", 16, bal >= 70 ? Ui.OK : bal >= 40 ? Ui.AMBER : Ui.WARN, true));
        tx.addView(Ui.text(this, limSum > 0 ? "Aplikasi berbatas: " + Ui.mins(ctrl) + " dari " + Ui.mins(limSum) + " yang disepakati." : "Belum ada batas harian. Atur di Aturan Pemakaian.", 13.5f, Ui.MUTED, false));
        r.addView(tx);
        card.addView(r);
        LinearLayout stats = Ui.row(this);
        stat(stats, Ui.mins(Store.stat(this, "calmSec") * 1000L), "Menit tenang");
        stat(stats, String.valueOf(Store.stat(this, "pause")), "Jeda diterima");
        stat(stats, String.valueOf(Store.stat(this, "journal")), "Jurnal");
        card.addView(stats);
        c.addView(card);

        // Smartband
        LinearLayout hb0 = Ui.card(this);
        LinearLayout hrow = Ui.row(this);
        hrow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        hrow.addView(Ui.text(this, "♥", 30, Color.parseColor("#F43F5E"), true));
        LinearLayout hcol = Ui.column(this);
        hcol.setPadding(Ui.dp(this, 14), 0, 0, 0);
        hcol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        if (HeartRate.enabled(this)) {
            int bpmNow = HeartRate.bpm();
            int[] hs = HeartRate.todaySummary(this);
            hcol.addView(Ui.text(this, bpmNow > 0 ? bpmNow + " bpm" : "Smartband terpasang", 17, Ui.NAVY, true));
            hcol.addView(Ui.text(this, hs[1] > 0 ? "Rata-rata hari ini " + hs[0] + " bpm · " + HeartRate.status() : HeartRate.status(), 12.5f, Ui.MUTED, false));
        } else {
            hcol.addView(Ui.text(this, "Punya smartband?", 16, Ui.NAVY, true));
            hcol.addView(Ui.text(this, "Hubungkan Xiaomi, Amazfit, Samsung, Huawei, dll. sebagai sinyal pendukung.", 12.5f, Ui.MUTED, false));
        }
        hrow.addView(hcol);
        hrow.addView(Ui.text(this, "›", 24, Ui.BLUE, true));
        hb0.addView(hrow);
        hb0.setOnClickListener(v -> SmartbandActivity.open(this));
        Ui.pressable(hb0);
        c.addView(hb0);

        // Game petualangan
        LinearLayout gm = Ui.column(this);
        gm.setBackground(Ui.round(Color.parseColor("#1E1B4B"), Ui.dp(this, 22)));
        gm.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        LinearLayout.LayoutParams gml = Ui.fullW(this, 12);
        gm.setLayoutParams(gml);
        LinearLayout grow = Ui.row(this);
        grow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        android.widget.ImageView gi = new android.widget.ImageView(this);
        gi.setImageResource(Store.p(this).getBoolean("gGirl", false) ? R.drawable.g_girl3 : R.drawable.g_boy3);
        grow.addView(gi, new LinearLayout.LayoutParams(Ui.dp(this, 60), Ui.dp(this, 76)));
        LinearLayout gc = Ui.column(this);
        gc.setPadding(Ui.dp(this, 12), 0, 0, 0);
        gc.addView(Ui.text(this, "Petualangan Pikiran Bertumbuh", 16, Color.WHITE, true));
        gc.addView(Ui.text(this, "Kalahkan Monster Pikiran Tetap & Lingkaran Setan dengan merangkai kata.", 12.5f, Color.parseColor("#C7D2FE"), false));
        grow.addView(gc, new LinearLayout.LayoutParams(0, -2, 1f));
        android.widget.ImageView go2 = new android.widget.ImageView(this);
        go2.setImageResource(R.drawable.g_golem);
        grow.addView(go2, new LinearLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 56)));
        gm.addView(grow);
        gm.setOnClickListener(v -> GameActivity.open(this));
        Ui.pressable(gm);
        c.addView(gm);

        LinearLayout clue = Ui.blueCard(this);
        clue.addView(Ui.text(this, "COMPANION CLUE", 11, Color.parseColor("#BAE6FD"), true));
        clue.addView(Ui.text(this, companion(used), 15.5f, Color.WHITE, true));
        c.addView(clue);

        // Pesan dari orang tua / guru
        for (String rl : new String[]{Roles.PARENT, Roles.TEACHER}) {
            String m = Roles.message(this, rl);
            if (m.isEmpty()) continue;
            LinearLayout mk = Ui.blueCard(this);
            mk.addView(Ui.text(this, ("PESAN DARI " + Roles.name(this, rl)).toUpperCase(), 11, Color.parseColor("#BAE6FD"), true));
            TextView mt = Ui.text(this, "\u201C" + m + "\u201D", 17, Color.WHITE, false);
            mt.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD_ITALIC));
            mk.addView(mt);
            c.addView(mk);
        }

        // Rencana hari ini
        LinearLayout pl = Ui.card(this);
        planCard = pl;
        org.json.JSONObject in = Planner.intention(this);
        pl.addView(Ui.text(this, "RENCANA HARI INI", 11, Ui.BLUE, true));
        pl.addView(Ui.text(this, in.optString("goal").isEmpty() ? "Kamu mau apa hari ini? Isi niat dan tugas pentingmu." : "Aku mau " + in.optString("goal"), 15.5f, Ui.NAVY, true));
        int shown = 0;
        for (org.json.JSONObject t : Planner.list(this, true)) {
            if (shown >= 3) break;
            int q = Planner.quadrant(t);
            pl.addView(Ui.dot(this, PlanUi.qColor(q), t.optString("t"), 14.5f, Ui.NAVY, q == 1));
            shown++;
        }
        org.json.JSONArray hb = Planner.habits(this);
        if (hb.length() > 0) {
            int dn = 0;
            for (int i = 0; i < hb.length(); i++) if (Planner.doneOn(this, hb.optJSONObject(i).optLong("id"), Store.today())) dn++;
            pl.addView(Ui.text(this, "Habit: " + dn + "/" + hb.length() + " selesai hari ini", 13, dn == hb.length() ? Ui.OK : Ui.AMBER, true));
        }
        Button po = Ui.button(this, "Buka rencana & habit", true);
        po.setOnClickListener(v -> { tab = "plan"; render(); content.scrollTo(0, 0); });
        pl.addView(po);
        c.addView(pl);

        c.addView(Ui.label(this, "Aksi cepat"));
        Button m = Ui.button(this, "Masuk ruang meditasi", true);
        m.setOnClickListener(v -> startActivity(new Intent(this, MeditationActivity.class)));
        c.addView(m);
        Button ch = Ui.button(this, Store.chRunning(this) ? "Tantangan offline sedang berjalan" : "Tantangan offline (jalan kaki 10 menit, dll.)", false);
        ch.setOnClickListener(v -> startActivity(new Intent(this, ChallengeActivity.class)));
        c.addView(ch);
        Button j = Ui.button(this, "Tulis jurnal reflektif", false);
        j.setOnClickListener(v -> startActivity(new Intent(this, JournalActivity.class)));
        c.addView(j);
        Button rl = Ui.button(this, "Aturan pemakaian & batas harian", false);
        rl.setOnClickListener(v -> startActivity(new Intent(this, RulesActivity.class)));
        c.addView(rl);
    }

    private int balance(long ctrl, long limSum) {
        int b = limSum > 0 ? (int) (100 - 60.0 * ctrl / limSum) : 70;
        b += Store.stat(this, "pause") * 5 + Store.stat(this, "breath") * 5 + Store.stat(this, "journal") * 3 - Store.stat(this, "lock") * 5;
        return Math.max(5, Math.min(100, b));
    }

    private String companion(Map<String, Long> used) {
        Map<String, Integer> lim = Store.limits(this);
        String worst = null; float frac = 0;
        for (Map.Entry<String, Integer> e : lim.entrySet()) {
            float f = used.getOrDefault(e.getKey(), 0L) / (e.getValue() * 60000f);
            if (f > frac) { frac = f; worst = e.getKey(); }
        }
        if (worst != null && frac >= 0.8f) return Usage.label(this, worst) + " sudah " + Math.round(frac * 100) + "% dari batas harian. Mau simpan sisanya untuk nanti malam?";
        int g = Store.mGrowth(this), f = Store.mFixed(this);
        if (g + f > 0) return "Dari " + (g + f) + " refleksimu, " + Math.round(100f * g / (g + f)) + "% menunjukkan pola pikir bertumbuh. Terus pakai kata \"belum\".";
        return GrowthMindset.MINDSET_CARDS[new Random().nextInt(GrowthMindset.MINDSET_CARDS.length)];
    }

    private void stat(LinearLayout row, String v, String l) {
        LinearLayout s = Ui.column(this);
        s.setGravity(Gravity.CENTER);
        s.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        s.setPadding(0, Ui.dp(this, 12), 0, 0);
        TextView a = Ui.text(this, v, 18, Ui.NAVY, true); a.setGravity(Gravity.CENTER); s.addView(a);
        TextView b = Ui.text(this, l, 11.5f, Ui.MUTED, false); b.setGravity(Gravity.CENTER); s.addView(b);
        row.addView(s);
    }

    // ---------------- MEDITASI ----------------
    private void calm(LinearLayout c) {
        title(c, "Ruang Meditasi", "Active Calm: latihan napas terpandu untuk kembali tenang dan fokus.");
        for (Object[] md : MeditationActivity.MODES) {
            int s = (int) md[3];
            LinearLayout o = Ui.option(this, md[1] + " · " + (s >= 60 ? (s / 60) + " mnt" : s + " dtk"), (String) md[2], false);
            o.setOnClickListener(v -> startActivity(new Intent(this, MeditationActivity.class).putExtra("mode", (String) md[0])));
            c.addView(o);
        }
        LinearLayout k = Ui.card(this);
        k.addView(Ui.text(this, "Hari ini", 15, Ui.NAVY, true));
        k.addView(Ui.text(this, Store.stat(this, "breath") + " sesi · " + Ui.mins(Store.stat(this, "calmSec") * 1000L) + " tenang", 14, Ui.MUTED, false));
        c.addView(k);
    }

    // ---------------- INSIGHTS ----------------
    private void insights(LinearLayout c) {
        title(c, "Aktivitas Digitalku", "Data asli dari ponselmu hari ini, diolah di perangkat.");
        if (!Usage.granted(this)) { c.addView(Ui.text(this, "Berikan izin akses penggunaan di Profil → Izin.", 14, Ui.WARN, true)); return; }
        Map<String, Long> used = Usage.today(this);
        long total = 0, study = 0, creative = 0, reflex = 0;
        List<Map.Entry<String, Long>> top = new ArrayList<>();
        for (Map.Entry<String, Long> e : used.entrySet()) {
            if (e.getKey().equals(getPackageName()) || e.getKey().contains("launcher")) continue;
            total += e.getValue();
            String cat = Usage.category(e.getKey());
            if (cat.equals("Belajar")) study += e.getValue(); else if (cat.equals("Kreatif")) creative += e.getValue(); else if (cat.equals("Refleks")) reflex += e.getValue();
            top.add(e);
        }
        top.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        LinearLayout g = Ui.row(this);
        LinearLayout a1 = Ui.card(this); a1.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        a1.addView(Ui.text(this, "WAKTU LAYAR", 11, Ui.MUTED, true)); a1.addView(Ui.text(this, Ui.mins(total), 22, Ui.NAVY, true));
        LinearLayout a2 = Ui.card(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f); lp.leftMargin = Ui.dp(this, 10); lp.topMargin = Ui.dp(this, 12);
        a2.setLayoutParams(lp);
        a2.addView(Ui.text(this, "MEMBUKA HP", 11, Ui.MUTED, true)); a2.addView(Ui.text(this, Usage.pickups(this) + "×", 22, Ui.NAVY, true));
        g.addView(a1); g.addView(a2);
        c.addView(g);

        if (Store.stat(this, "nudge") > 0) {
            LinearLayout n = Ui.card(this);
            n.setBackground(Ui.stroke(this, Color.parseColor("#FFFBEB"), Color.parseColor("#F59E0B")));
            n.addView(Ui.text(this, "GENTLE NUDGE HARI INI", 11, Ui.AMBER, true));
            n.addView(Ui.text(this, Store.stat(this, "nudge") + " pengingat · " + Store.stat(this, "pause") + " jeda diterima · " + Store.stat(this, "lock") + " jeda disepakati", 14, Ui.NAVY, true));
            c.addView(n);
        }

        // Konten yang ditonton (pendeteksi doomscrolling)
        int cp = Store.stat(this, "cPos"), cn = Store.stat(this, "cNeg"), cu = Store.stat(this, "cNeu");
        LinearLayout ct = Ui.card(this);
        ct.addView(Ui.text(this, "Kualitas konten hari ini", 16, Ui.NAVY, true));
        if (!ProtectorService.active(this)) {
            ct.addView(Ui.text(this, "Aktifkan Pelindung (Aksesibilitas) di Aturan pemakaian agar konten positif/negatif dan doomscrolling bisa dideteksi.", 13, Ui.AMBER, true));
        } else {
            int tot = Math.max(1, cp + cn + cu);
            ct.addView(Ui.text(this, "Positif " + cp, 13, Ui.OK, true)); ct.addView(Ui.bar(this, cp / (float) tot, Ui.OK));
            ct.addView(Ui.text(this, "Netral " + cu, 13, Ui.MUTED, true)); ct.addView(Ui.bar(this, cu / (float) tot, Color.parseColor("#94A3B8")));
            ct.addView(Ui.text(this, "Negatif " + cn, 13, Ui.WARN, true)); ct.addView(Ui.bar(this, cn / (float) tot, Ui.WARN));
            ct.addView(Ui.text(this, "Doomscrolling terdeteksi " + Store.stat(this, "doom") + "× · konten 18+ diblokir " + Store.stat(this, "adult") + "× · judi online diblokir " + Store.stat(this, "gamble") + "×", 13, Ui.NAVY, true));
            ct.addView(Ui.text(this, "Waktu menonton konten positif tidak memakan batas harian.", 12.5f, Ui.MUTED, false));
        }
        c.addView(ct);

        LinearLayout bal = Ui.card(this);
        bal.addView(Ui.text(this, "Keseimbangan", 16, Ui.NAVY, true));
        long sum = Math.max(1, study + creative + reflex);
        bal.addView(Ui.text(this, "Belajar " + Ui.mins(study), 13, Ui.BLUE, true)); bal.addView(Ui.bar(this, study / (float) sum, Ui.BLUE));
        bal.addView(Ui.text(this, "Kreatif " + Ui.mins(creative), 13, Ui.SKY, true)); bal.addView(Ui.bar(this, creative / (float) sum, Ui.SKY));
        bal.addView(Ui.text(this, "Refleks (media sosial, video, game) " + Ui.mins(reflex), 13, Ui.AMBER, true)); bal.addView(Ui.bar(this, reflex / (float) sum, Ui.AMBER));
        c.addView(bal);

        Map<String, Integer> lim = Store.limits(this);
        if (!lim.isEmpty()) {
            c.addView(Ui.label(this, "Batas harian yang disepakati"));
            LinearLayout l = Ui.card(this);
            for (Map.Entry<String, Integer> e : lim.entrySet()) {
                long u = used.getOrDefault(e.getKey(), 0L);
                float f = u / (e.getValue() * 60000f);
                l.addView(Ui.text(this, Usage.label(this, e.getKey()) + " · " + Ui.mins(u) + " / " + e.getValue() + " mnt", 14, f >= 1 ? Ui.WARN : Ui.NAVY, true));
                l.addView(Ui.bar(this, f, f >= 1 ? Ui.WARN : f >= 0.8f ? Ui.AMBER : Ui.BLUE));
                View sp = new View(this); sp.setLayoutParams(new LinearLayout.LayoutParams(1, Ui.dp(this, 10))); l.addView(sp);
            }
            c.addView(l);
        }

        c.addView(Ui.label(this, "Aplikasi terbanyak"));
        LinearLayout t = Ui.card(this);
        long mx = top.isEmpty() ? 1 : Math.max(1, top.get(0).getValue());
        for (int i = 0; i < Math.min(6, top.size()); i++) {
            t.addView(Ui.text(this, Usage.label(this, top.get(i).getKey()) + " · " + Ui.mins(top.get(i).getValue()), 14, Ui.NAVY, false));
            t.addView(Ui.bar(this, top.get(i).getValue() / (float) mx, Ui.SKY));
            View sp = new View(this); sp.setLayoutParams(new LinearLayout.LayoutParams(1, Ui.dp(this, 8))); t.addView(sp);
        }
        if (top.isEmpty()) t.addView(Ui.text(this, "Belum ada data hari ini.", 14, Ui.MUTED, false));
        c.addView(t);
    }

    // ---------------- QUESTS ----------------
    private void quests(LinearLayout c) {
        int xp = Store.xp(this), lvl = Store.level(this);
        c.addView(Ui.cinema(this, R.drawable.cine_pendaki, "PERJALANAN BERTUMBUHMU", "Tidak harus cepat. Yang penting tidak berhenti.",
                "Setiap misi kecil di bawah ini adalah satu langkah menuju puncakmu.", 210));
        LinearLayout rank = Ui.blueCard(this);
        rank.addView(Ui.text(this, "GUARDIAN RANK · TOTAL " + xp + " XP", 11, Color.parseColor("#BAE6FD"), true));
        rank.addView(Ui.text(this, "Level " + String.format("%02d", lvl) + " " + Store.rank(lvl), 24, Color.WHITE, true));
        rank.addView(Ui.text(this, "Berikutnya: " + Store.rank(lvl + 1) + " · " + (xp % 250) + " / 250 XP", 13, Color.parseColor("#DBEAFE"), false));
        View pad = new View(this); pad.setLayoutParams(new LinearLayout.LayoutParams(1, Ui.dp(this, 8))); rank.addView(pad);
        rank.addView(Ui.bar(this, (xp % 250) / 250f, Color.WHITE));
        c.addView(rank);
        LinearLayout ms = Ui.card(this);
        ms.addView(Ui.text(this, "Mindset shift", 15, Ui.NAVY, true));
        ms.addView(Ui.text(this, "“" + GrowthMindset.MINDSET_CARDS[0] + "”", 14, Ui.MUTED, false));
        c.addView(ms);

        Map<String, Long> used = Usage.today(this);
        boolean under = !Store.limits(this).isEmpty();
        for (Map.Entry<String, Integer> e : Store.limits(this).entrySet()) if (used.getOrDefault(e.getKey(), 0L) > e.getValue() * 60000L) under = false;
        String cls = Roles.classChallenge(this);
        Object[][] Q0 = {
                {"class", "Tantangan dari " + (Roles.name(this, Roles.TEACHER).isEmpty() ? "guru" : Roles.name(this, Roles.TEACHER)), cls, 40, Store.p(this).getBoolean("cls" + Store.today(), false)},
                {"plan", "Niat pagi", "Isi \"Kamu mau apa hari ini?\" dan tugas pentingmu", 30, Planner.hasIntention(this)},
                {"habit", "Habit harian", "Jalankan semua habit yang sedang kamu bentuk hari ini", 40, Planner.allHabitsToday(this)},
                {"task", "Tugas penting", "Selesaikan minimal satu tugas dari daftar Eisenhower", 30, Store.stat(this, "taskDone") >= 1},
                {"calm", "Sesi tenang", "Selesaikan satu latihan di ruang meditasi", 40, Store.stat(this, "breath") >= 1},
                {"pause", "Mindful pause", "Terima satu ajakan jeda dari Smart Guardian", 40, Store.stat(this, "pause") >= 1},
                {"journal", "Jurnal bertumbuh", "Tulis satu jurnal refleksi hari ini", 30, Store.stat(this, "journal") >= 1},
                {"limit", "Patuh kesepakatan", "Semua aplikasi berbatas masih di bawah batas harian", 60, under && Calendar.getInstance().get(Calendar.HOUR_OF_DAY) >= 18},
                {"offline", "Tantangan offline", "Selesaikan satu tantangan di luar layar dengan timer, misalnya jalan kaki 10 menit. Saran untukmu: " + Archetype.offlineQuest(Store.riasec(this)), 80, Store.p(this).getBoolean("off" + Store.today(), false)}
        };
        java.util.List<Object[]> QL = new java.util.ArrayList<>(java.util.Arrays.asList(Q0));
        if (cls.isEmpty()) QL.remove(0);
        Object[][] Q = QL.toArray(new Object[0][]);
        c.addView(Ui.label(this, "Misi hari ini"));
        for (Object[] q : Q) {
            LinearLayout k = Ui.card(this);
            LinearLayout r = Ui.row(this);
            TextView t = Ui.text(this, (String) q[1], 15.5f, Ui.NAVY, true);
            t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            r.addView(t);
            r.addView(Ui.text(this, "+" + q[3] + " XP", 13, Ui.BLUE, true));
            k.addView(r);
            k.addView(Ui.text(this, (String) q[2], 13.5f, Ui.MUTED, false));
            String id = (String) q[0];
            if (Store.claimed(this, id)) k.addView(Ui.text(this, "✓ Diklaim", 14, Ui.OK, true));
            else if ((boolean) q[4]) {
                Button b = Ui.button(this, "Klaim +" + q[3] + " XP", true);
                b.setOnClickListener(v -> { int before = Store.level(this); Store.claim(this, id, (int) q[3]); if (Store.level(this) > before) Store.log(this, "Naik ke level " + Store.level(this)); render(); });
                k.addView(b);
            } else if (id.equals("class")) {
                Button b = Ui.button(this, "Tandai sudah dikerjakan", false);
                b.setOnClickListener(v -> { Store.p(this).edit().putBoolean("cls" + Store.today(), true).apply(); Store.log(this, "Tantangan kelas dikerjakan"); render(); });
                k.addView(b);
            } else if (id.equals("offline")) {
                Button b = Ui.button(this, Store.chRunning(this) ? "Lihat tantangan yang berjalan" : "Mulai tantangan dengan timer", false);
                b.setOnClickListener(v -> startActivity(new Intent(this, ChallengeActivity.class)));
                k.addView(b);
            } else if (id.equals("limit")) k.addView(Ui.text(this, "Bisa diklaim mulai pukul 18.00 jika masih di bawah batas.", 12.5f, Ui.MUTED, false));
            c.addView(k);
        }
        c.addView(Ui.text(this, "XP diberikan untuk usaha dan strategi, bukan sekadar karena tidak memakai HP.", 12.5f, Ui.MUTED, false));
    }

    // ---------------- PROFIL ----------------
    private void profile(LinearLayout c) {
        LinearLayout head = Ui.column(this);
        head.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView av = Ui.text(this, Store.name(this).substring(0, 1).toUpperCase(), 32, Color.WHITE, true);
        av.setGravity(Gravity.CENTER);
        av.setBackground(Ui.gradient(this, 48));
        av.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 88), Ui.dp(this, 88)));
        head.addView(av);
        TextView nm = Ui.text(this, Store.name(this), 24, Ui.NAVY, true); nm.setGravity(Gravity.CENTER); head.addView(nm);
        TextView rk = Ui.text(this, "Level " + Store.level(this) + " · " + Store.rank(Store.level(this)) + " · " + Store.xp(this) + " XP", 13, Ui.BLUE, true); rk.setGravity(Gravity.CENTER); head.addView(rk);
        c.addView(head);

        Map<String, Integer> sc = Store.riasec(this);
        LinearLayout ar = Ui.card(this);
        ar.addView(Ui.text(this, "Curiosity archetype", 15, Ui.NAVY, true));
        ar.addView(Ui.text(this, Archetype.of(sc)[0], 18, Ui.BLUE, true));
        Ui.Radar rd = new Ui.Radar(this, sc);
        rd.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 220)));
        ar.addView(rd);
        c.addView(ar);

        int g = Store.mGrowth(this), f = Store.mFixed(this);
        LinearLayout mm = Ui.card(this);
        mm.addView(Ui.text(this, "Perkembangan pola pikir", 15, Ui.NAVY, true));
        mm.addView(Ui.text(this, g + f == 0 ? "Belum ada data. Jawab pertanyaan refleksi atau tulis jurnal." : g + " jawaban bertumbuh · " + f + " jawaban cenderung tetap", 13.5f, Ui.MUTED, false));
        if (g + f > 0) mm.addView(Ui.bar(this, g / (float) (g + f), Ui.OK));
        c.addView(mm);

        // Tentang kamu (dari kenalan awal)
        LinearLayout ab = Ui.card(this);
        ab.addView(Ui.text(this, "Tentang kamu", 15, Ui.NAVY, true));
        StringBuilder tr = new StringBuilder();
        for (String[] x : OnboardingActivity.TROUBLES) if (Store.troubles(this).contains(x[0])) tr.append(tr.length() > 0 ? ", " : "").append(x[1].toLowerCase());
        StringBuilder us = new StringBuilder();
        for (String[] x : OnboardingActivity.USES) if (Store.uses(this).contains(x[0])) us.append(us.length() > 0 ? ", " : "").append(x[1].toLowerCase());
        ab.addView(Ui.text(this, "Usia: " + (Store.age(this).isEmpty() ? "-" : Store.age(this)), 13.5f, Ui.MUTED, false));
        ab.addView(Ui.text(this, "Tantangan: " + (tr.length() == 0 ? "-" : tr), 13.5f, Ui.MUTED, false));
        ab.addView(Ui.text(this, "Pakai HP untuk: " + (us.length() == 0 ? "-" : us), 13.5f, Ui.MUTED, false));
        Button mj = Ui.button(this, Store.morningDone(this) ? "✓ Jurnal pagi hari ini sudah ditulis" : "Tulis jurnal pagi", !Store.morningDone(this));
        mj.setOnClickListener(v -> startActivity(new Intent(this, MorningActivity.class)));
        ab.addView(mj);
        c.addView(ab);

        JSONArray j = Store.journal(this);
        LinearLayout jl = Ui.card(this);
        jl.addView(Ui.text(this, "Jurnal reflektif", 15, Ui.NAVY, true));
        if (j.length() == 0) jl.addView(Ui.text(this, "Belum ada catatan.", 13.5f, Ui.MUTED, false));
        for (int i = j.length() - 1; i >= Math.max(0, j.length() - 4); i--) {
            JSONObject o = j.optJSONObject(i);
            jl.addView(Ui.text(this, o.optString("t") + " · " + o.optString("mood") + " · " + o.optString("label"), 12.5f, Ui.BLUE, true));
            jl.addView(Ui.text(this, o.optString("text"), 13.5f, Ui.NAVY, false));
        }
        Button wj = Ui.button(this, "Tulis jurnal", false);
        wj.setOnClickListener(v -> startActivity(new Intent(this, JournalActivity.class)));
        jl.addView(wj);
        c.addView(jl);

        c.addView(Ui.label(this, "Izin"));
        Perms.addList(this, c);

        c.addView(Ui.label(this, "Pengaturan"));
        Button rules = Ui.button(this, "Aturan pemakaian & kesepakatan", true);
        rules.setOnClickListener(v -> startActivity(new Intent(this, RulesActivity.class)));
        c.addView(rules);
        boolean on = Store.enabled(this);
        Button tg = Ui.button(this, on ? "Matikan penjaga" : "Aktifkan penjaga", false);
        tg.setOnClickListener(v -> {
            if (on && !Store.pin(this).isEmpty()) { startActivity(new Intent(this, RulesActivity.class)); return; }
            Store.setEnabled(this, !on);
            if (on) stopService(new Intent(this, GuardService.class)); else if (Perms.all(this)) startForegroundService(new Intent(this, GuardService.class));
            Store.log(this, on ? "Penjaga dimatikan" : "Penjaga diaktifkan");
            render();
        });
        c.addView(tg);
        Button ri = Ui.button(this, "Ulangi tes RIASEC & tujuan", false);
        ri.setOnClickListener(v -> startActivity(new Intent(this, OnboardingActivity.class)));
        c.addView(ri);

        c.addView(Ui.label(this, "Log keputusan"));
        LinearLayout lg = Ui.card(this);
        String lt = Store.logText(this);
        lg.addView(Ui.text(this, lt.isEmpty() ? "Belum ada catatan." : lt, 12.5f, Ui.MUTED, false));
        c.addView(lg);
        c.addView(Ui.text(this, "Smart Guardian MVP · dari artikel Briliant 11(4), 2026. Semua data tersimpan di ponsel ini.", 11.5f, Ui.MUTED, false));
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        render();
    }
}
