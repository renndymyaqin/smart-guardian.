package id.unesa.smartguardian;

import android.animation.ObjectAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Game "Petualangan Pikiran Bertumbuh":
 *  - Petualangan: platformer; monster dikalahkan dengan MERANGKAI kalimat bertumbuh / rantai pemutus kebiasaan.
 *  - Misi Minat: tes RIASEC lewat praktik merangkai, lalu menilai seberapa seru misinya.
 * Hasilnya dipakai sebagai evaluasi growth mindset (jawaban benar/salah) dan pelengkap profil minat.
 */
public class GameActivity extends Activity implements GameView.Host {

    private static final int DARK = Color.parseColor("#120F2E"), PANEL = Color.parseColor("#1E1B4B"), GOLD = Color.parseColor("#FDE047");
    private FrameLayout root;
    private GameView game;
    private FrameLayout overlay;
    private boolean girl;
    private int levelIdx;
    private final Random rnd = new Random();
    private CountDownTimer timer;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN);
        root = new FrameLayout(this);
        root.setBackgroundColor(DARK);
        setContentView(root);
        girl = Store.p(this).getBoolean("gGirl", false);
        GameSound.init(this);
        GameSound.music(this, R.raw.game_bgm_adventure);
        menu();
    }

    @Override protected void onPause() { super.onPause(); GameSound.pauseBgm(); if (game != null && overlay == null) pauseMenu(); }
    @Override protected void onResume() { super.onResume(); GameSound.music(this, R.raw.game_bgm_adventure); GameSound.resumeBgm(this); }
    @Override protected void onDestroy() { if (timer != null) timer.cancel(); GameSound.stopBgm(); super.onDestroy(); }

    @Override public void onBackPressed() {
        if (game != null && overlay == null) { pauseMenu(); return; }
        if (game != null) return;
        super.onBackPressed();
    }

    // ------------------------------------------------------------------ menu

    private void menu() {
        root.removeAllViews();
        game = null; overlay = null;
        ImageView bg = new ImageView(this);
        bg.setImageResource(R.drawable.g_bg);
        bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(bg, new FrameLayout.LayoutParams(-1, -1));
        View dim = new View(this); dim.setBackgroundColor(Color.argb(120, 10, 8, 40));
        root.addView(dim, new FrameLayout.LayoutParams(-1, -1));

        ScrollView sv = new ScrollView(this);
        LinearLayout c = Ui.column(this);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 18), p, Ui.dp(this, 24));
        sv.addView(c);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));

        TextView t = Ui.text(this, "Petualangan Pikiran Bertumbuh", 26, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        t.setShadowLayer(8, 0, 2, Color.BLACK);
        c.addView(t);
        TextView s = Ui.text(this, "Kalahkan Monster Pikiran Tetap dan putuskan Lingkaran Setan dengan merangkai kata yang tepat.", 13.5f, Color.parseColor("#DDD6FE"), false);
        s.setGravity(Gravity.CENTER);
        c.addView(s);

        LinearLayout heroes = Ui.row(this);
        heroes.setGravity(Gravity.CENTER);
        heroes.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 6));
        heroes.addView(heroCard(false));
        heroes.addView(heroCard(true));
        c.addView(heroes);

        int unlocked = Store.p(this).getInt("gUnlocked", 0);
        LinearLayout lv = Ui.row(this);
        lv.setGravity(Gravity.CENTER);
        for (int i = 0; i < GameData.LEVELS; i++) {
            final int li = i;
            boolean open = i <= unlocked;
            int best = Store.p(this).getInt("gBest" + i, -1);
            TextView b = Ui.text(this, (open ? "" : "🔒 ") + "Level " + (i + 1) + "\n" + GameData.level(i).name + (best >= 0 ? "\n★ " + best : ""), 13, Color.WHITE, true);
            b.setGravity(Gravity.CENTER);
            b.setBackground(pill(open ? Color.parseColor("#4338CA") : Color.parseColor("#374151"), Color.parseColor("#818CF8")));
            b.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
            b.setLayoutParams(lp);
            if (open) { b.setOnClickListener(v -> play(li)); Ui.pressable(b); }
            lv.addView(b);
        }
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.addView(lv);
        c.addView(hs);

        Button jl = Ui.button(this, "🏙  Jelajah Kota: studi kasus Rumah · Sekolah · Masyarakat", true);
        jl.setOnClickListener(v -> JelajahActivity.open(this));
        c.addView(jl, Ui.fullW(this, 14));
        Button mis = Ui.button(this, "🎯  Misi Minat: tes RIASEC lewat praktik", false);
        mis.setOnClickListener(v -> missions());
        c.addView(mis, Ui.fullW(this, 14));
        Button snd = Ui.button(this, GameSound.on(this) ? "🔊 Suara: nyala" : "🔇 Suara: mati", false);
        snd.setOnClickListener(v -> { GameSound.setOn(this, !GameSound.on(this)); menu(); });
        c.addView(snd);
        Button out = Ui.button(this, "Kembali", false);
        out.setOnClickListener(v -> finish());
        c.addView(out);
        int w = Store.stat(this, "gWin"), m = Store.stat(this, "gMonster");
        if (w + m > 0) {
            TextView st = Ui.text(this, "Hari ini: " + m + " monster dikalahkan · " + w + " level selesai", 12.5f, Color.parseColor("#C7D2FE"), false);
            st.setGravity(Gravity.CENTER);
            c.addView(st);
        }
    }

    private View heroCard(boolean g) {
        LinearLayout k = Ui.column(this);
        k.setGravity(Gravity.CENTER);
        boolean on = girl == g;
        k.setBackground(pill(on ? Color.argb(200, 67, 56, 202) : Color.argb(120, 30, 27, 75), on ? GOLD : Color.parseColor("#6366F1")));
        k.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
        ImageView im = new ImageView(this);
        im.setImageResource(g ? R.drawable.g_girl0 : R.drawable.g_boy0);
        k.addView(im, new LinearLayout.LayoutParams(Ui.dp(this, 70), Ui.dp(this, 100)));
        k.addView(Ui.text(this, g ? "Penjaga Putri" : "Penjaga Putra", 12.5f, Color.WHITE, true));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        k.setLayoutParams(lp);
        k.setOnClickListener(v -> { girl = g; Store.p(this).edit().putBoolean("gGirl", g).apply(); menu(); });
        Ui.pressable(k);
        if (on) {
            ObjectAnimator a = ObjectAnimator.ofFloat(im, "translationY", 0, -Ui.dp(this, 6), 0);
            a.setDuration(900); a.setRepeatCount(ObjectAnimator.INFINITE); a.start();
        }
        return k;
    }

    private GradientDrawable pill(int fill, int line) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill); d.setCornerRadius(Ui.dp(this, 18)); d.setStroke(Ui.dp(this, 2), line);
        return d;
    }

    // ------------------------------------------------------------------ bermain

    private void play(int idx) {
        levelIdx = idx;
        root.removeAllViews();
        overlay = null;
        game = new GameView(this, girl, this);
        root.addView(game, new FrameLayout.LayoutParams(-1, -1));
        game.load(idx);
        game.setPaused(true);
        LinearLayout k = panel();
        k.addView(Ui.text(this, "LEVEL " + (idx + 1), 12, GOLD, true));
        k.addView(Ui.text(this, game.levelName(), 22, Color.WHITE, true));
        k.addView(Ui.text(this, game.levelIntro(), 14, Color.parseColor("#DDD6FE"), false));
        k.addView(Ui.text(this, "◀ ▶ untuk berjalan · ketuk sisi kanan layar untuk melompat · ambil perisai untuk menembus satu monster · bantu tokoh bertanda ❗ untuk dapat perisai dan nyawa", 12, Color.parseColor("#A5B4FC"), false));
        Button go = Ui.button(this, "Mulai!", true);
        go.setOnClickListener(v -> { closeOverlay(); game.setPaused(false); });
        k.addView(go);
        showOverlay(k);
    }

    @Override public void onMonster(int kind, int idx) {
        runOnUiThread(() -> {
            GameData.Puzzle[] pool = kind == 1 ? GameData.VORTEX : GameData.GOLEM;
            GameData.Puzzle pz = pool[rnd.nextInt(pool.length)];
            puzzle(pz, kind, ok -> {
                Store.mindsetAnswer(this, ok);
                if (ok) Store.inc(this, "gMonster"); else Store.inc(this, "gMistake");
                game.resolve(ok);
            });
        });
    }

    private int npcRes = R.drawable.j_mentor;

    /** Tokoh di level petualangan memberi satu kasus dari bank Jelajah (sortir / rangkai / tulis ulang). */
    @Override public void onNpc(String role, int idx) {
        runOnUiThread(() -> {
            List<JelajahBank.Q> pool = new ArrayList<>();
            java.util.Set<String> seen = Store.p(this).getStringSet("jSeen", new java.util.HashSet<>());
            for (JelajahBank.Q q : JelajahBank.ALL) if (q.type != 'P' && !seen.contains("" + q.id)) pool.add(q);
            if (pool.isEmpty()) for (JelajahBank.Q q : JelajahBank.ALL) if (q.type != 'P') pool.add(q);
            JelajahBank.Q q = pool.get(rnd.nextInt(pool.size()));
            Integer res = JelajahActivity.SPRITE.get(role);
            npcRes = res == null ? R.drawable.j_mentor : res;
            String name = JelajahActivity.NAME.getOrDefault(role, "");
            LinearLayout k = panel();
            LinearLayout h = Ui.row(this);
            h.setGravity(Gravity.CENTER_VERTICAL);
            ImageView im = new ImageView(this); im.setImageResource(npcRes);
            h.addView(im, new LinearLayout.LayoutParams(Ui.dp(this, 60), Ui.dp(this, 90)));
            LinearLayout hc = Ui.column(this);
            hc.setPadding(Ui.dp(this, 12), 0, 0, 0);
            hc.addView(Ui.text(this, name.toUpperCase(), 12, GOLD, true));
            hc.addView(Ui.text(this, "Penjaga, aku butuh bantuanmu sebelum kamu lanjut!", 16, Color.WHITE, true));
            hc.addView(Ui.text(this, q.title + ": " + (q.type == 'T' ? "aku terjebak pikiran ini, " + q.prompt : q.prompt), 14, Color.parseColor("#DDD6FE"), false));
            h.addView(hc, new LinearLayout.LayoutParams(0, -2, 1f));
            k.addView(h);
            k.addView(Ui.text(this, "Kalau berhasil, kamu mendapat perisai dan satu nyawa. Kalau belum, tidak ada hukuman.", 12.5f, Color.parseColor("#A5B4FC"), false));
            Button go = Ui.button(this, "Bantu " + name, true);
            go.setOnClickListener(v -> npcChallenge(q));
            k.addView(go);
            showOverlay(k);
        });
    }

    private void npcDone(JelajahBank.Q q, boolean ok) {
        java.util.Set<String> sn = new java.util.HashSet<>(Store.p(this).getStringSet("jSeen", new java.util.HashSet<>()));
        sn.add("" + q.id);
        Store.p(this).edit().putStringSet("jSeen", sn).apply();
        Store.mindsetAnswer(this, ok);
        Store.inc(this, ok ? "jOk" : "jTry");
        game.npcResolve(ok);
    }

    private void npcChallenge(JelajahBank.Q q) {
        if (q.type == 'R') {
            puzzle(new GameData.Puzzle(q.title, q.prompt, q.items, q.decoys, q.lesson), 4, ok -> npcDone(q, ok));
        } else if (q.type == 'K') {
            npcSort(q, 0, 0, new ArrayList<>());
        } else {
            npcRewrite(q, 0);
        }
    }

    private void npcSort(JelajahBank.Q q, int i, int right, List<String> wrong) {
        if (i >= q.items.length) {
            boolean ok = right >= Math.ceil(q.items.length * 0.8);
            LinearLayout r = panel();
            r.addView(Ui.text(this, ok ? "BERHASIL! KAMU DAPAT PERISAI + 1 ♥" : "BELUM TEPAT, TIDAK APA-APA", 13, ok ? GOLD : Color.parseColor("#FCA5A5"), true));
            r.addView(Ui.text(this, "Benar " + right + " dari " + q.items.length + (wrong.isEmpty() ? "" : "\nPerhatikan: " + String.join("; ", wrong)), 15, Color.WHITE, true));
            r.addView(Ui.text(this, q.lesson, 13.5f, Color.parseColor("#DDD6FE"), false));
            Button go = Ui.button(this, "Lanjut bertualang", true);
            go.setOnClickListener(v -> { closeOverlay(); npcDone(q, ok); });
            r.addView(go);
            GameSound.play(this, ok ? "rescue" : "wrong");
            showOverlay(r);
            return;
        }
        String it = q.items[i];
        boolean in = it.endsWith("+");
        String label = it.substring(0, it.length() - 1);
        LinearLayout k = panel();
        k.addView(Ui.text(this, q.prompt + "  (" + (i + 1) + "/" + q.items.length + ")", 13, Color.parseColor("#C7D2FE"), false));
        TextView card = Ui.text(this, label, 21, Color.WHITE, true);
        card.setGravity(Gravity.CENTER);
        card.setBackground(pill(Color.parseColor("#4338CA"), Color.parseColor("#A5B4FC")));
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20));
        k.addView(card, Ui.fullW(this, 10));
        LinearLayout bins = Ui.row(this);
        bins.setPadding(0, Ui.dp(this, 12), 0, 0);
        TextView a = tile("✋ Bisa kukendalikan"); a.setGravity(Gravity.CENTER); a.setBackground(pill(Color.parseColor("#16A34A"), Color.WHITE));
        TextView b = tile("🌧 Di luar kendaliku"); b.setGravity(Gravity.CENTER); b.setBackground(pill(Color.parseColor("#475569"), Color.WHITE));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, -2, 1f);
        bl.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
        bins.addView(a, bl);
        bins.addView(b, new LinearLayout.LayoutParams(bl));
        k.addView(bins);
        View.OnClickListener pick = v -> {
            boolean ok = (v == a) == in;
            GameSound.play(this, ok ? "correct" : "wrong");
            if (!ok) wrong.add(label + " → " + (in ? "bisa kukendalikan" : "di luar kendali"));
            npcSort(q, i + 1, right + (ok ? 1 : 0), wrong);
        };
        a.setOnClickListener(pick);
        b.setOnClickListener(pick);
        showOverlay(k);
    }

    private void npcRewrite(JelajahBank.Q q, int attempt) {
        LinearLayout k = panel();
        k.addView(Ui.text(this, "💭 " + q.prompt, 17, Color.WHITE, true));
        k.addView(Ui.text(this, attempt == 0 ? "Tulis ulang dengan kata-katamu sendiri: jujur, tapi fokus pada yang bisa dilakukan."
                : "Hampir! Pakai kata seperti \u201Cbelum\u201D, \u201Cbisa\u201D, \u201Cmencoba\u201D, atau \u201Clangkah\u201D.", 13, Color.parseColor("#C7D2FE"), false));
        android.widget.EditText e = new android.widget.EditText(this);
        e.setHint("Aku belum…");
        e.setHintTextColor(Color.parseColor("#94A3B8"));
        e.setTextColor(Color.parseColor("#1E1B4B"));
        e.setMinLines(2);
        e.setBackground(pill(Color.WHITE, Color.parseColor("#A5B4FC")));
        e.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        k.addView(e, Ui.fullW(this, 8));
        Button go = Ui.button(this, "Kirim", true);
        go.setOnClickListener(v -> {
            String ans = e.getText().toString().trim();
            int s2 = JelajahBank.score(ans);
            if (s2 < 2 && attempt == 0) { GameSound.play(this, "wrong"); npcRewrite(q, 1); return; }
            boolean ok = s2 >= 2;
            GameSound.play(this, ok ? "rescue" : "wrong");
            LinearLayout r = panel();
            r.addView(Ui.text(this, ok ? "BERHASIL! KAMU DAPAT PERISAI + 1 ♥" : "BELUM TEPAT, TIDAK APA-APA", 13, ok ? GOLD : Color.parseColor("#FCA5A5"), true));
            r.addView(Ui.text(this, "Contoh kalimat:\n\u201C" + q.model + "\u201D", 15, Color.WHITE, true));
            r.addView(Ui.text(this, q.lesson, 13.5f, Color.parseColor("#DDD6FE"), false));
            Button nx = Ui.button(this, "Lanjut bertualang", true);
            nx.setOnClickListener(x -> { closeOverlay(); npcDone(q, ok); });
            r.addView(nx);
            showOverlay(r);
        });
        k.addView(go);
        showOverlay(k);
    }

    @Override public void onLevelDone(int stars, int monsters, int mistakes) {
        runOnUiThread(() -> {
            Store.inc(this, "gWin");
            GameSound.play(this, "win");
            Store.addXp(this, 30 + stars);
            int best = Store.p(this).getInt("gBest" + levelIdx, -1);
            android.content.SharedPreferences.Editor e = Store.p(this).edit();
            if (stars > best) e.putInt("gBest" + levelIdx, stars);
            if (Store.p(this).getInt("gUnlocked", 0) < levelIdx + 1) e.putInt("gUnlocked", Math.min(GameData.LEVELS - 1, levelIdx + 1));
            e.apply();
            Store.log(this, "Game: level " + (levelIdx + 1) + " selesai, " + monsters + " monster dikalahkan");
            LinearLayout k = panel();
            k.addView(Ui.text(this, "LEVEL SELESAI!", 13, GOLD, true));
            k.addView(Ui.text(this, "★ " + stars + "   ·   " + monsters + " monster dikalahkan", 22, Color.WHITE, true));
            k.addView(Ui.text(this, mistakes == 0 ? "Tanpa salah! Pikiran bertumbuhmu kuat sekali."
                    : mistakes + " kali belum tepat, dan kamu tetap sampai di gerbang. Itulah pola pikir bertumbuh: salah, belajar, lanjut.", 14, Color.parseColor("#DDD6FE"), false));
            if (levelIdx + 1 < GameData.LEVELS) {
                Button nx = Ui.button(this, "Lanjut ke level " + (levelIdx + 2), true);
                nx.setOnClickListener(v -> play(levelIdx + 1));
                k.addView(nx);
            } else {
                k.addView(Ui.text(this, "Kamu menaklukkan Puncak Bertumbuh! 🏆", 15, GOLD, true));
            }
            Button m = Ui.button(this, "Menu", false);
            m.setOnClickListener(v -> menu());
            k.addView(m);
            showOverlay(k);
        });
    }

    @Override public void onGameOver() {
        runOnUiThread(() -> {
            game.setPaused(true);
            GameSound.play(this, "gameover");
            LinearLayout k = panel();
            k.addView(Ui.text(this, "BELUM BERHASIL", 13, Color.parseColor("#FCA5A5"), true));
            k.addView(Ui.text(this, "Gagal itu data, bukan akhir.", 22, Color.WHITE, true));
            k.addView(Ui.text(this, "Setiap percobaan membuat otakmu belajar jalannya. Coba lagi dengan strategi baru?", 14, Color.parseColor("#DDD6FE"), false));
            Button r = Ui.button(this, "Coba lagi", true);
            r.setOnClickListener(v -> play(levelIdx));
            k.addView(r);
            Button m = Ui.button(this, "Menu", false);
            m.setOnClickListener(v -> menu());
            k.addView(m);
            showOverlay(k);
        });
    }

    @Override public void onPauseTapped() { pauseMenu(); }

    private void pauseMenu() {
        if (game == null || overlay != null) return;
        game.setPaused(true);
        LinearLayout k = panel();
        k.addView(Ui.text(this, "Jeda", 22, Color.WHITE, true));
        Button go = Ui.button(this, "Lanjutkan", true);
        go.setOnClickListener(v -> { closeOverlay(); game.setPaused(false); });
        k.addView(go);
        Button r = Ui.button(this, "Ulangi level", false);
        r.setOnClickListener(v -> play(levelIdx));
        k.addView(r);
        Button m = Ui.button(this, "Menu", false);
        m.setOnClickListener(v -> menu());
        k.addView(m);
        showOverlay(k);
    }

    // ------------------------------------------------------------------ panel & overlay

    private LinearLayout panel() {
        LinearLayout k = Ui.column(this);
        k.setGravity(Gravity.CENTER_HORIZONTAL);
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.argb(235, 30, 27, 75)); d.setCornerRadius(Ui.dp(this, 24)); d.setStroke(Ui.dp(this, 2), Color.parseColor("#818CF8"));
        k.setBackground(d);
        int p = Ui.dp(this, 20);
        k.setPadding(p, p, p, p);
        return k;
    }

    private void showOverlay(View content) {
        closeOverlay();
        overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(150, 5, 4, 20));
        overlay.setClickable(true);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        FrameLayout wrap = new FrameLayout(this);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Math.min(getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 32), Ui.dp(this, 640)), -2, Gravity.CENTER);
        lp.setMargins(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        wrap.addView(content, lp);
        sv.addView(wrap, new FrameLayout.LayoutParams(-1, -2));
        overlay.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        root.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        content.setScaleX(0.9f); content.setScaleY(0.9f); content.setAlpha(0f);
        content.animate().scaleX(1).scaleY(1).alpha(1).setDuration(220).start();
    }

    private void closeOverlay() {
        if (timer != null) { timer.cancel(); timer = null; }
        if (overlay != null) { root.removeView(overlay); overlay = null; }
    }

    // ------------------------------------------------------------------ teka-teki merangkai (gaya Wordwall)

    interface Done { void done(boolean ok); }

    /** kind 0 golem, 1 vortex (pakai waktu), 2 raja, 3 misi minat. */
    private void puzzle(GameData.Puzzle pz, int kind, Done cb) {
        LinearLayout k = panel();
        LinearLayout head = Ui.row(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        if (kind <= 2 || kind == 4) {
            ImageView m = new ImageView(this);
            m.setImageResource(kind == 4 ? npcRes : kind == 1 ? R.drawable.g_vortex : R.drawable.g_golem);
            head.addView(m, new LinearLayout.LayoutParams(Ui.dp(this, 64), Ui.dp(this, kind == 4 ? 90 : 64)));
            if (kind == 1) { ObjectAnimator r = ObjectAnimator.ofFloat(m, "rotation", 0, 360); r.setDuration(2500); r.setRepeatCount(ObjectAnimator.INFINITE); r.start(); }
        }
        LinearLayout hc = Ui.column(this);
        hc.setPadding(Ui.dp(this, 12), 0, 0, 0);
        hc.addView(Ui.text(this, kind == 2 ? "RAJA PIKIRAN TETAP" : pz.title.toUpperCase(), 12, kind == 1 ? Color.parseColor("#D8B4FE") : GOLD, true));
        TextView pr = Ui.text(this, pz.prompt, kind == 1 ? 14.5f : 17, Color.WHITE, true);
        hc.addView(pr);
        head.addView(hc, new LinearLayout.LayoutParams(0, -2, 1f));
        k.addView(head);
        String task = kind == 1 ? "Putuskan lingkarannya! Susun langkah pemutusnya secara berurutan:"
                : kind == 3 || kind == 4 ? "Ketuk kepingan sesuai urutan yang benar:" : "Kalahkan dengan kalimat bertumbuh! Rangkai kata-katanya:";
        TextView tk = Ui.text(this, task, 13, Color.parseColor("#C7D2FE"), false);
        tk.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 6));
        k.addView(tk);

        Flow ans = new Flow(this);
        ans.setMinimumHeight(Ui.dp(this, 52));
        GradientDrawable ab = new GradientDrawable();
        ab.setColor(Color.argb(90, 0, 0, 0)); ab.setCornerRadius(Ui.dp(this, 14));
        ab.setStroke(Ui.dp(this, 1), Color.parseColor("#6366F1"), Ui.dp(this, 6), Ui.dp(this, 4));
        ans.setBackground(ab);
        ans.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        k.addView(ans, new LinearLayout.LayoutParams(-1, -2));

        Flow pool = new Flow(this);
        pool.setPadding(0, Ui.dp(this, 10), 0, 0);
        k.addView(pool, new LinearLayout.LayoutParams(-1, -2));

        TextView fb = Ui.text(this, "", 13, Color.parseColor("#FCA5A5"), true);
        fb.setPadding(0, Ui.dp(this, 6), 0, 0);
        k.addView(fb);
        TextView tm = Ui.text(this, "", 12.5f, Color.parseColor("#D8B4FE"), true);
        k.addView(tm);

        List<String> tiles = new ArrayList<>();
        Collections.addAll(tiles, pz.answer);
        Collections.addAll(tiles, pz.decoys);
        Collections.shuffle(tiles, rnd);
        final int[] next = {0}, wrong = {0};
        final boolean[] over = {false};
        final int maxWrong = kind == 3 ? 99 : 3;
        Runnable[] finish = new Runnable[1];
        for (String s : tiles) {
            TextView tile = tile(s);
            tile.setOnClickListener(v -> {
                if (over[0]) return;
                if (s.equals(pz.answer[next[0]])) {
                    pool.removeView(tile);
                    TextView done = tile(s);
                    done.setBackground(pill(Color.parseColor("#16A34A"), Color.parseColor("#86EFAC")));
                    ans.addView(done);
                    done.setScaleX(0.6f); done.setScaleY(0.6f); done.animate().scaleX(1).scaleY(1).setDuration(160).start();
                    GameSound.play(this, "correct");
                    next[0]++;
                    fb.setText("");
                    if (next[0] == pz.answer.length) { over[0] = true; finish[0].run(); }
                } else {
                    wrong[0]++;
                    GameSound.play(this, "wrong");
                    ObjectAnimator.ofFloat(tile, "translationX", 0, 14, -14, 10, -10, 0).setDuration(320).start();
                    fb.setText(kind == 3 ? "Belum tepat, coba kepingan lain." : "Belum tepat (" + wrong[0] + "/" + maxWrong + "). Kata “belum” juga berlaku di sini!");
                    if (wrong[0] >= maxWrong) { over[0] = true; finish[0].run(); }
                }
            });
            pool.addView(tile);
        }
        final long started = System.currentTimeMillis();
        finish[0] = () -> {
            if (timer != null) { timer.cancel(); timer = null; }
            boolean ok = next[0] == pz.answer.length;
            if (kind == 3) { cb.done(true); return; }
            LinearLayout r = panel();
            r.addView(Ui.text(this, kind == 4 ? (ok ? "BERHASIL! KAMU DAPAT PERISAI + 1 ♥" : "BELUM TEPAT, TIDAK APA-APA") : ok ? (kind == 1 ? "LINGKARAN TERPUTUS!" : "MONSTER RUNTUH!") : "MONSTER MASIH BERTAHAN", 13, ok ? GOLD : Color.parseColor("#FCA5A5"), true));
            r.addView(Ui.text(this, ok ? String.join(" ", pz.answer).replace(" ,", ",") : "Jawaban yang menumbangkannya:", 17, Color.WHITE, true));
            if (!ok) r.addView(Ui.text(this, kind == 1 ? String.join(" → ", pz.answer) : String.join(" ", pz.answer), 15, Color.parseColor("#86EFAC"), true));
            r.addView(Ui.text(this, pz.lesson, 13.5f, Color.parseColor("#DDD6FE"), false));
            Button go = Ui.button(this, ok || kind == 4 ? "Lanjut bertualang" : "Bangkit lagi (-1 ♥)", true);
            go.setOnClickListener(v -> { closeOverlay(); cb.done(ok); });
            r.addView(go);
            showOverlay(r);
        };
        if (kind == 1) {
            timer = new CountDownTimer(25_000, 500) {
                @Override public void onTick(long l) { tm.setText("⏳ Pusaran makin kuat: " + (l / 1000) + " detik"); }
                @Override public void onFinish() { if (!over[0]) { over[0] = true; wrong[0] = maxWrong; finish[0].run(); } }
            }.start();
        }
        showOverlay(k);
    }

    private TextView tile(String s) {
        TextView t = Ui.text(this, s, 15, Color.WHITE, true);
        t.setBackground(pill(Color.parseColor("#4338CA"), Color.parseColor("#A5B4FC")));
        t.setPadding(Ui.dp(this, 14), Ui.dp(this, 9), Ui.dp(this, 14), Ui.dp(this, 9));
        Ui.pressable(t);
        return t;
    }

    /** Tata letak mengalir (kepingan membungkus ke baris berikutnya). */
    static class Flow extends ViewGroup {
        private final int gap;
        Flow(Context c) { super(c); gap = Ui.dp(c, 6); }
        @Override protected void onMeasure(int wm, int hm) {
            int maxW = MeasureSpec.getSize(wm) - getPaddingLeft() - getPaddingRight();
            int x = 0, y = 0, rowH = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View v = getChildAt(i);
                v.measure(MeasureSpec.makeMeasureSpec(maxW, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                if (x + v.getMeasuredWidth() > maxW && x > 0) { x = 0; y += rowH + gap; rowH = 0; }
                x += v.getMeasuredWidth() + gap;
                rowH = Math.max(rowH, v.getMeasuredHeight());
            }
            int h = y + rowH + getPaddingTop() + getPaddingBottom();
            setMeasuredDimension(MeasureSpec.getSize(wm), Math.max(h, getSuggestedMinimumHeight()));
        }
        @Override protected void onLayout(boolean ch, int l, int t, int r, int b) {
            int maxW = r - l - getPaddingLeft() - getPaddingRight();
            int x = 0, y = 0, rowH = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View v = getChildAt(i);
                int w = v.getMeasuredWidth(), h = v.getMeasuredHeight();
                if (x + w > maxW && x > 0) { x = 0; y += rowH + gap; rowH = 0; }
                v.layout(getPaddingLeft() + x, getPaddingTop() + y, getPaddingLeft() + x + w, getPaddingTop() + y + h);
                x += w + gap;
                rowH = Math.max(rowH, h);
            }
        }
    }

    // ------------------------------------------------------------------ misi minat (RIASEC praktik)

    private void missions() {
        root.removeAllViews();
        game = null; overlay = null;
        ImageView bg = new ImageView(this);
        bg.setImageResource(R.drawable.g_bg);
        bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(bg, new FrameLayout.LayoutParams(-1, -1));
        View dim = new View(this); dim.setBackgroundColor(Color.argb(150, 10, 8, 40));
        root.addView(dim, new FrameLayout.LayoutParams(-1, -1));
        ScrollView sv = new ScrollView(this);
        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 16), p, Ui.dp(this, 24));
        sv.addView(c);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        c.addView(Ui.text(this, "🎯 Misi Minat", 24, Color.WHITE, true));
        c.addView(Ui.text(this, "Pilih misi yang paling menarik buatmu, kerjakan, lalu beri nilai seberapa seru. Selesaikan minimal 3 misi untuk melihat minatmu dari praktik.", 13.5f, Color.parseColor("#DDD6FE"), false));
        Flow grid = new Flow(this);
        grid.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        for (int i = 0; i < GameData.MISSION.length; i++) {
            final int mi = i;
            String[] meta = GameData.MISSION_META[i];
            int rate = Store.p(this).getInt("gMis" + meta[0], 0);
            TextView d = Ui.text(this, meta[2] + "  " + meta[1] + (rate > 0 ? "\n" + stars(rate) : "\nBelum dicoba"), 15, Color.WHITE, true);
            d.setGravity(Gravity.CENTER);
            d.setBackground(pill(rate > 0 ? Color.parseColor("#166534") : Color.parseColor("#4338CA"), rate > 0 ? Color.parseColor("#86EFAC") : Color.parseColor("#A5B4FC")));
            d.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 14));
            d.setMinWidth(Ui.dp(this, 170));
            d.setOnClickListener(v -> mission(mi));
            Ui.pressable(d);
            grid.addView(d);
        }
        c.addView(grid, new LinearLayout.LayoutParams(-1, -2));
        int done = 0;
        for (String[] m : GameData.MISSION_META) if (Store.p(this).getInt("gMis" + m[0], 0) > 0) done++;
        if (done >= 3) {
            LinearLayout r = panel();
            r.setGravity(Gravity.START);
            r.addView(Ui.text(this, "MINATMU DARI PRAKTIK", 12, GOLD, true));
            List<String[]> rated = new ArrayList<>();
            for (String[] m : GameData.MISSION_META) { int rt = Store.p(this).getInt("gMis" + m[0], 0); if (rt > 0) rated.add(new String[]{m[0], m[1], m[3], "" + rt}); }
            Collections.sort(rated, (a, b) -> Integer.parseInt(b[3]) - Integer.parseInt(a[3]));
            for (String[] m : rated) r.addView(Ui.text(this, stars(Integer.parseInt(m[3])) + "  " + m[1] + " · " + m[2], 14, Color.WHITE, false));
            r.addView(Ui.text(this, "Nilai praktik ini menyumbang 20% ke profil RIASEC-mu, melengkapi tes pernyataan.", 12.5f, Color.parseColor("#C7D2FE"), false));
            c.addView(r);
        }
        Button back = Ui.button(this, "Kembali ke menu game", false);
        back.setOnClickListener(v -> menu());
        c.addView(back, Ui.fullW(this, 12));
    }

    private static String stars(int n) { StringBuilder s = new StringBuilder(); for (int i = 0; i < 5; i++) s.append(i < n ? "★" : "☆"); return s.toString(); }

    private void mission(int i) {
        String[] meta = GameData.MISSION_META[i];
        long t0 = System.currentTimeMillis();
        puzzle(GameData.MISSION[i], 3, ok -> rate(i, meta, (System.currentTimeMillis() - t0) / 1000));
    }

    private void rate(int i, String[] meta, long sec) {
        LinearLayout k = panel();
        k.addView(Ui.text(this, "MISI " + meta[1].toUpperCase() + " SELESAI · " + sec + " detik", 12, GOLD, true));
        k.addView(Ui.text(this, "Seberapa seru misi ini buatmu?", 19, Color.WHITE, true));
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER);
        for (int s = 1; s <= 5; s++) {
            final int val = s;
            TextView st = Ui.text(this, "★", 34, GOLD, true);
            st.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
            st.setOnClickListener(v -> {
                Store.p(this).edit().putInt("gMis" + meta[0], val).apply();
                blendRiasec();
                Store.log(this, "Misi minat " + meta[1] + " dinilai " + val + "/5");
                closeOverlay();
                LinearLayout r = panel();
                r.addView(Ui.text(this, meta[2] + " " + meta[1], 20, Color.WHITE, true));
                r.addView(Ui.text(this, "Misi ini mewakili tipe " + meta[3] + ".", 14, Color.parseColor("#DDD6FE"), false));
                Button go = Ui.button(this, "Pilih misi lain", true);
                go.setOnClickListener(x -> missions());
                r.addView(go);
                showOverlay(r);
            });
            row.addView(st);
        }
        k.addView(row);
        showOverlay(k);
    }

    /** Profil RIASEC = 80% tes pernyataan + 20% penilaian praktik (bila ada). */
    private void blendRiasec() {
        Map<String, Integer> base = Store.p(this).contains("riasecQ") ? fromJson(Store.p(this).getString("riasecQ", "{}")) : Store.riasec(this);
        if (!Store.p(this).contains("riasecQ")) Store.p(this).edit().putString("riasecQ", new org.json.JSONObject(base).toString()).apply();
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String k : new String[]{"R", "I", "A", "S", "E", "C"}) {
            int b = base.containsKey(k) ? base.get(k) : 50;
            int rt = Store.p(this).getInt("gMis" + k, 0);
            out.put(k, rt == 0 ? b : Math.round(b * 0.8f + (20 + rt * 16) * 0.2f));
        }
        Store.setRiasec(this, out);
    }

    private static Map<String, Integer> fromJson(String s) {
        Map<String, Integer> m = new LinkedHashMap<>();
        try { org.json.JSONObject o = new org.json.JSONObject(s); java.util.Iterator<String> it = o.keys(); while (it.hasNext()) { String k = it.next(); m.put(k, o.getInt(k)); } } catch (Exception ignored) {}
        return m;
    }

    public static void open(Context c) { c.startActivity(new Intent(c, GameActivity.class)); }
}
