package id.unesa.smartguardian;

import android.animation.ObjectAnimator;
import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Mode Jelajah "Kota Bertumbuh": pemain berjalan di Rumah, Sekolah, atau Masyarakat, menemui tokoh,
 * memecahkan studi kasus (problem-based learning) dengan mengumpulkan petunjuk (guided discovery),
 * dan melatih kendali pikiran (dikotomi kendali Stoa + growth mindset). Tanpa pilihan ganda.
 * Setiap tantangan yang berhasil membebaskan satu teman dari kabut Lingkaran Setan; teman yang
 * terselamatkan memberi "bantuan teman" (petunjuk) di tantangan berikutnya: saling menyelamatkan.
 */
public class JelajahActivity extends Activity {

    static final String[][] PLACES = {
            // kode, nama, deskripsi
            {"R", "Rumah", "Keluarga, tetangga, dan sahabat dekat"},
            {"S", "Sekolah", "Guru, teman sekelas, dan warga sekolah"},
            {"M", "Masyarakat", "Pasar, jalan, dan warga kampung"}
    };
    static final Map<String, String> NAME = new HashMap<>();
    static final Map<String, Integer> SPRITE = new HashMap<>();
    static {
        Object[][] n = {
                {"kakek", "Kakek Harun", R.drawable.j_kakek}, {"anakmuda", "Kak Bima", R.drawable.j_anakmuda}, {"warga", "Kak Sari", R.drawable.j_warga},
                {"teman1", "Raka", R.drawable.j_teman1}, {"teman2", "Nadia", R.drawable.j_teman2}, {"perawat", "Tante Rina (perawat)", R.drawable.j_perawat},
                {"petani", "Paman Joko (petani)", R.drawable.j_petani}, {"buguru", "Bu Aisyah", R.drawable.j_buguru}, {"pakguru", "Pak Budi", R.drawable.j_pakguru},
                {"pembimbing", "Bu Laras (guru BK)", R.drawable.j_pembimbing}, {"pustakawan", "Kak Dewi (pustakawan)", R.drawable.j_pustakawan},
                {"satpam", "Pak Satpam Hadi", R.drawable.j_satpam}, {"koki", "Bu Koki Ningsih", R.drawable.j_koki}, {"pedagang", "Pak Udin (pedagang)", R.drawable.j_pedagang},
                {"penjual", "Mbak Tari (penjual jajanan)", R.drawable.j_penjual}, {"pemilik", "Koh Hendra (pemilik toko)", R.drawable.j_pemilik},
                {"polisi", "Bu Polisi Wulan", R.drawable.j_polisi}, {"dokter", "dr. Arif", R.drawable.j_dokter}, {"nelayan", "Pak Darto (nelayan)", R.drawable.j_nelayan},
                {"mentor", "Mentor AI", R.drawable.j_mentor}, {"portal", "Penjaga Gerbang", R.drawable.j_portal},
                {"golem", "Monster Pikiran Tetap", R.drawable.g_golem}, {"vortex", "Lingkaran Setan", R.drawable.g_vortex}
        };
        for (Object[] o : n) { NAME.put((String) o[0], (String) o[1]); SPRITE.put((String) o[0], (Integer) o[2]); }
    }

    private static final int INK = Color.parseColor("#1E1B4B"), PURPLE = Color.parseColor("#5B21B6"), LAV = Color.parseColor("#EDE9FE");
    private FrameLayout root;
    private Scene scene;
    private FrameLayout overlay;
    private final Random rnd = new Random();
    private boolean girl;

    // sesi tempat
    private char place;
    private final List<JelajahBank.Q> tasks = new ArrayList<>();
    private final Map<String, List<JelajahBank.Q>> byNpc = new LinkedHashMap<>();
    private final Map<String, List<String[]>> cluesAt = new HashMap<>();   // npc → [caseId, petunjuk]
    private final Set<Integer> active = new HashSet<>(), done = new HashSet<>();
    private final Map<Integer, List<String>> found = new HashMap<>();
    private int okCount, rescued;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN);
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#C7D2FE"));
        setContentView(root);
        girl = Store.p(this).getBoolean("gGirl", false);
        GameSound.init(this);
        GameSound.music(this, R.raw.game_bgm_town);
        map();
        int rescue = getIntent().getIntExtra("rescue", 0);
        if (rescue > 0) {
            dialog("mentor", "Misi Penyelamatan!", "Hari ini Lingkaran Setan sudah " + rescue + " kali menarikmu kembali ke layar. Itu bukan berarti kamu lemah: kebiasaan memang kuat.\n\n"
                    + "Sekarang giliranmu melawan. Pilih satu tempat dan selamatkan teman-temanmu. Setiap kasus yang kamu pecahkan melatih otot kendali dirimu.", "Siap!", this::closeOverlay);
        }
    }

    @Override protected void onPause() { super.onPause(); GameSound.pauseBgm(); }
    @Override protected void onResume() { super.onResume(); GameSound.resumeBgm(this); }
    @Override protected void onDestroy() { GameSound.stopBgm(); super.onDestroy(); }

    @Override public void onBackPressed() {
        if (overlay != null) return;
        if (scene != null) { confirmLeave(); return; }
        super.onBackPressed();
    }

    private int hints() { return Store.p(this).getInt("jHint", 1); }
    private void addHint(int d) { Store.p(this).edit().putInt("jHint", Math.max(0, hints() + d)).apply(); }
    private Set<String> seen() { return new HashSet<>(Store.p(this).getStringSet("jSeen", new HashSet<>())); }

    // ------------------------------------------------------------------ peta

    private void map() {
        root.removeAllViews();
        scene = null; overlay = null;
        ImageView bg = new ImageView(this);
        bg.setImageResource(R.drawable.j_bg_masyarakat);
        bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(bg, new FrameLayout.LayoutParams(-1, -1));
        View dim = new View(this); dim.setBackgroundColor(Color.argb(150, 30, 27, 75));
        root.addView(dim, new FrameLayout.LayoutParams(-1, -1));
        ScrollView sv = new ScrollView(this);
        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 18);
        c.setPadding(p, Ui.dp(this, 14), p, Ui.dp(this, 20));
        sv.addView(c);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout top = Ui.row(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView m = new ImageView(this); m.setImageResource(R.drawable.j_mentor);
        top.addView(m, new LinearLayout.LayoutParams(Ui.dp(this, 64), Ui.dp(this, 84)));
        LinearLayout tc = Ui.column(this);
        tc.setPadding(Ui.dp(this, 12), 0, 0, 0);
        tc.addView(Ui.text(this, "Jelajah Kota Bertumbuh", 24, Color.WHITE, true));
        tc.addView(Ui.text(this, "Kabut Lingkaran Setan menyelimuti kota. Teman-temanmu terjebak dalam pikiran yang menyesatkan. Temui warga, kumpulkan petunjuk, pecahkan kasusnya, dan selamatkan satu sama lain.", 13, Color.parseColor("#E0E7FF"), false));
        top.addView(tc, new LinearLayout.LayoutParams(0, -2, 1f));
        c.addView(top);

        int total = Store.p(this).getStringSet("jSeen", new HashSet<>()).size();
        TextView st = Ui.text(this, "Kasus dijelajahi " + total + "/" + JelajahBank.ALL.length + "  ·  Teman terselamatkan " + Store.p(this).getInt("jRescued", 0) + "  ·  Bantuan teman " + hints(), 13, Color.parseColor("#FDE68A"), true);
        st.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        c.addView(st);

        LinearLayout row = Ui.row(this);
        for (String[] pl : PLACES) {
            LinearLayout k = Ui.column(this);
            k.setBackground(card(Color.WHITE, Color.parseColor("#A5B4FC")));
            k.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 10));
            ImageView im = new ImageView(this);
            im.setImageResource(pl[0].equals("R") ? R.drawable.j_bg_rumah : pl[0].equals("S") ? R.drawable.j_bg_sekolah : R.drawable.j_bg_masyarakat);
            im.setScaleType(ImageView.ScaleType.CENTER_CROP);
            im.setClipToOutline(true);
            im.setBackground(Ui.round(Color.WHITE, Ui.dp(this, 14)));
            k.addView(im, new LinearLayout.LayoutParams(-1, Ui.dp(this, 96)));
            k.addView(Ui.text(this, pl[1], 17, INK, true));
            int n = JelajahBank.of(pl[0].charAt(0)).size(), s = 0;
            Set<String> sn = seen();
            for (JelajahBank.Q q : JelajahBank.of(pl[0].charAt(0))) if (sn.contains("" + q.id)) s++;
            k.addView(Ui.text(this, pl[2], 12, Ui.MUTED, false));
            k.addView(Ui.text(this, s + "/" + n + " kasus", 12.5f, PURPLE, true));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.setMargins(Ui.dp(this, 5), 0, Ui.dp(this, 5), 0);
            k.setLayoutParams(lp);
            k.setOnClickListener(v -> enter(pl[0].charAt(0)));
            Ui.pressable(k);
            row.addView(k);
        }
        c.addView(row);
        TextView how = Ui.text(this, "Cara main: jalan dengan ◀ ▶, dekati tokoh bertanda ❗ lalu ketuk Bicara. Tokoh bertanda 💬 menyimpan petunjuk untuk kasus yang sedang kamu selidiki.", 12.5f, Color.parseColor("#E0E7FF"), false);
        how.setPadding(0, Ui.dp(this, 10), 0, 0);
        c.addView(how);
        Button snd = Ui.button(this, GameSound.on(this) ? "🔊 Suara: nyala" : "🔇 Suara: mati", false);
        snd.setOnClickListener(v -> { GameSound.setOn(this, !GameSound.on(this)); map(); });
        c.addView(snd, Ui.fullW(this, 10));
        Button back = Ui.button(this, "Kembali", false);
        back.setOnClickListener(v -> finish());
        c.addView(back);
    }

    private GradientDrawable card(int fill, int line) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill); d.setCornerRadius(Ui.dp(this, 20)); d.setStroke(Ui.dp(this, 2), line);
        return d;
    }

    // ------------------------------------------------------------------ masuk tempat

    private void enter(char pl) {
        place = pl;
        tasks.clear(); byNpc.clear(); cluesAt.clear(); active.clear(); done.clear(); found.clear();
        okCount = 0; rescued = 0;
        List<JelajahBank.Q> pool = JelajahBank.of(pl);
        Set<String> sn = seen();
        Collections.shuffle(pool, rnd);
        // utamakan yang belum pernah dimainkan; komposisi: 1 kasus, 2 sortir, 2 rangkai, 2 tulis ulang
        int[] want = {2, 2, 2, 1};
        String types = "KRTP";
        for (int pass = 0; pass < 2; pass++)
            for (JelajahBank.Q q : pool) {
                int ti = types.indexOf(q.type);
                if (want[ti] <= 0 || tasks.contains(q)) continue;
                if (pass == 0 && sn.contains("" + q.id)) continue;
                tasks.add(q); want[ti]--;
            }
        // tokoh yang dibutuhkan
        for (JelajahBank.Q q : tasks) {
            byNpc.computeIfAbsent(q.npc, k -> new ArrayList<>()).add(q);
            for (String cl : q.clues) {
                String[] p = cl.split("\\|", 2);
                cluesAt.computeIfAbsent(p[0], k -> new ArrayList<>()).add(new String[]{"" + q.id, p[1]});
                byNpc.computeIfAbsent(p[0], k -> new ArrayList<>());
            }
        }
        List<String> npcs = new ArrayList<>(byNpc.keySet());
        Collections.shuffle(npcs, rnd);
        root.removeAllViews();
        overlay = null;
        scene = new Scene(this, pl, npcs);
        root.addView(scene, new FrameLayout.LayoutParams(-1, -1));
        String[] info = PLACES[pl == 'R' ? 0 : pl == 'S' ? 1 : 2];
        dialog("mentor", "Selamat datang di " + info[1] + "!",
                "Ada " + tasks.size() + " tantangan di sini. Temui tokoh bertanda ❗. Ingat dua kunci kita:\n\n"
                        + "1. Pisahkan yang bisa kamu kendalikan dari yang tidak.\n2. Kemampuan tumbuh lewat usaha, strategi, dan bantuan.\n\n"
                        + "Setiap tantangan yang selesai membebaskan satu temanmu dari kabut. Teman yang selamat akan balas membantumu.",
                "Ayo mulai", this::closeOverlay);
    }

    private void confirmLeave() {
        LinearLayout k = panel();
        k.addView(Ui.text(this, "Keluar dari " + PLACES[place == 'R' ? 0 : place == 'S' ? 1 : 2][1] + "?", 18, INK, true));
        k.addView(Ui.text(this, "Tantangan yang sudah selesai tetap tercatat.", 13.5f, Ui.MUTED, false));
        Button y = Ui.button(this, "Keluar ke peta", true);
        y.setOnClickListener(v -> map());
        k.addView(y);
        Button n = Ui.button(this, "Lanjut menjelajah", false);
        n.setOnClickListener(v -> closeOverlay());
        k.addView(n);
        show(k);
    }

    // ------------------------------------------------------------------ status tokoh (untuk gelembung)

    /** 0 tidak ada, 1 tantangan (!), 2 petunjuk (…), 3 selesai (★). */
    int npcState(String npc) {
        if (npc.equals("portal")) return allDone() ? 1 : 0;
        for (String[] c : cluesAt.getOrDefault(npc, Collections.emptyList()))
            if (active.contains(Integer.parseInt(c[0])) && !found.getOrDefault(Integer.parseInt(c[0]), Collections.emptyList()).contains(c[1])) return 2;
        for (JelajahBank.Q q : byNpc.getOrDefault(npc, Collections.emptyList())) if (!done.contains(q.id)) return 1;
        return byNpc.getOrDefault(npc, Collections.emptyList()).isEmpty() ? 0 : 3;
    }

    private boolean allDone() { for (JelajahBank.Q q : tasks) if (!done.contains(q.id)) return false; return true; }

    void talk(String npc) {
        if (overlay != null) return;
        GameSound.play(this, "talk");
        if (npc.equals("portal")) { portal(); return; }
        // 1) petunjuk untuk kasus yang sedang diselidiki
        for (String[] c : cluesAt.getOrDefault(npc, Collections.emptyList())) {
            int id = Integer.parseInt(c[0]);
            List<String> f = found.computeIfAbsent(id, k -> new ArrayList<>());
            if (active.contains(id) && !f.contains(c[1])) {
                f.add(c[1]);
                JelajahBank.Q q = JelajahBank.ALL[id];
                int need = q.clues.length;
                dialog(npc, "💬 Petunjuk " + f.size() + "/" + need, c[1] + (f.size() >= need
                                ? "\n\nSemua petunjuk terkumpul! Kembali ke " + NAME.get(q.npc) + " untuk memecahkan kasusnya."
                                : "\n\nMasih ada petunjuk lain. Cari tokoh bertanda 💬."),
                        "Catat petunjuk", this::closeOverlay);
                return;
            }
        }
        // 2) tantangan
        for (JelajahBank.Q q : byNpc.getOrDefault(npc, Collections.emptyList())) {
            if (done.contains(q.id)) continue;
            if (q.type == 'P') { caseTalk(q); return; }
            dialog(npc, q.title, q.type == 'T' ? "Aku sedang terjebak pikiran ini:\n\n" + q.prompt + "\n\nBisakah kamu bantu aku memikirkannya dengan cara lain?" : q.prompt,
                    "Bantu", () -> challenge(q));
            return;
        }
        // 3) obrolan biasa
        String[] chat = {"Terima kasih sudah membantu! Aku merasa lebih ringan.", "Ingat: yang bisa kamu kendalikan adalah usahamu dan sikapmu.",
                "Kemampuan itu seperti otot, makin dilatih makin kuat.", "Saat bingung, berhenti sejenak dan tarik napas dulu."};
        dialog(npc, NAME.getOrDefault(npc, ""), chat[rnd.nextInt(chat.length)], "Sampai jumpa", this::closeOverlay);
    }

    // ------------------------------------------------------------------ dialog & panel

    private LinearLayout panel() {
        LinearLayout k = Ui.column(this);
        k.setBackground(card(Color.argb(248, 255, 255, 255), Color.parseColor("#8B5CF6")));
        int p = Ui.dp(this, 18);
        k.setPadding(p, p, p, p);
        return k;
    }

    private void show(View content) {
        closeOverlay();
        if (scene != null) scene.paused = true;
        overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(120, 20, 16, 50));
        overlay.setClickable(true);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        FrameLayout wrap = new FrameLayout(this);
        int w = Math.min(getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 24), Ui.dp(this, 720));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, -2, Gravity.CENTER);
        lp.setMargins(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        wrap.addView(content, lp);
        sv.addView(wrap, new FrameLayout.LayoutParams(-1, -2));
        overlay.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        root.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        content.setTranslationY(Ui.dp(this, 30)); content.setAlpha(0);
        content.animate().translationY(0).alpha(1).setDuration(220).start();
    }

    private void closeOverlay() {
        if (overlay != null) { root.removeView(overlay); overlay = null; }
        if (scene != null) { scene.paused = false; scene.invalidate(); }
    }

    private LinearLayout withPortrait(String npc, String title) {
        LinearLayout k = panel();
        LinearLayout h = Ui.row(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        Integer res = SPRITE.get(npc);
        if (res != null) {
            ImageView im = new ImageView(this); im.setImageResource(res);
            h.addView(im, new LinearLayout.LayoutParams(Ui.dp(this, 58), Ui.dp(this, 86)));
        }
        LinearLayout hc = Ui.column(this);
        hc.setPadding(Ui.dp(this, 12), 0, 0, 0);
        hc.addView(Ui.text(this, NAME.getOrDefault(npc, "").toUpperCase(), 11.5f, PURPLE, true));
        hc.addView(Ui.text(this, title, 18, INK, true));
        h.addView(hc, new LinearLayout.LayoutParams(0, -2, 1f));
        k.addView(h);
        return k;
    }

    private void dialog(String npc, String title, String body, String btn, Runnable go) {
        LinearLayout k = withPortrait(npc, title);
        TextView t = Ui.text(this, body, 15, INK, false);
        t.setLineSpacing(0, 1.15f);
        t.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 4));
        k.addView(t);
        Button b = Ui.button(this, btn, true);
        b.setOnClickListener(v -> go.run());
        k.addView(b);
        show(k);
    }

    // ------------------------------------------------------------------ tantangan

    private void challenge(JelajahBank.Q q) {
        switch (q.type) {
            case 'K': sort(q, 0, 0, new ArrayList<>()); break;
            case 'R': arrange(q, q.items, q.decoys, "Susun langkahnya secara berurutan:", ok -> finishTask(q, ok, null)); break;
            case 'T': rewrite(q, 0); break;
        }
    }

    /** Sortir kendali satu per satu. */
    private void sort(JelajahBank.Q q, int i, int right, List<String> wrong) {
        if (i >= q.items.length) {
            boolean ok = right >= Math.ceil(q.items.length * 0.8);
            StringBuilder sb = new StringBuilder("Benar " + right + " dari " + q.items.length + ".");
            if (!wrong.isEmpty()) { sb.append("\n\nPerhatikan lagi:"); for (String w : wrong) sb.append("\n• ").append(w); }
            finishTask(q, ok, sb.toString());
            return;
        }
        String it = q.items[i];
        boolean in = it.endsWith("+");
        String label = it.substring(0, it.length() - 1);
        LinearLayout k = withPortrait(q.npc, q.title);
        k.addView(Ui.text(this, q.prompt + "   (" + (i + 1) + "/" + q.items.length + ")", 13, Ui.MUTED, false));
        TextView card = Ui.text(this, label, 21, Color.WHITE, true);
        card.setGravity(Gravity.CENTER);
        card.setBackground(card(PURPLE, Color.parseColor("#C4B5FD")));
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 22), Ui.dp(this, 16), Ui.dp(this, 22));
        LinearLayout.LayoutParams cl = Ui.fullW(this, 10);
        k.addView(card, cl);
        LinearLayout bins = Ui.row(this);
        bins.setPadding(0, Ui.dp(this, 12), 0, 0);
        TextView a = bin("✋ Bisa kukendalikan", Color.parseColor("#16A34A"));
        TextView b = bin("🌧 Di luar kendaliku", Color.parseColor("#64748B"));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, -2, 1f);
        bl.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
        bins.addView(a, bl);
        bins.addView(b, new LinearLayout.LayoutParams(bl));
        k.addView(bins);
        View.OnClickListener pick = v -> {
            boolean chooseIn = v == a;
            boolean correct = chooseIn == in;
            GameSound.play(this, correct ? "correct" : "wrong");
            card.animate().translationX(chooseIn ? -Ui.dp(this, 120) : Ui.dp(this, 120)).alpha(0).setDuration(200).withEndAction(() -> {
                if (!correct) wrong.add(label + " → " + (in ? "bisa kukendalikan" : "di luar kendaliku"));
                sort(q, i + 1, right + (correct ? 1 : 0), wrong);
            }).start();
        };
        a.setOnClickListener(pick);
        b.setOnClickListener(pick);
        show(k);
    }

    private TextView bin(String s, int col) {
        TextView t = Ui.text(this, s, 14.5f, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(card(col, Color.WHITE));
        t.setPadding(Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16));
        Ui.pressable(t);
        return t;
    }

    interface Done { void done(boolean ok); }

    /** Merangkai kepingan (gaya Wordwall), dengan tombol bantuan teman. */
    private void arrange(JelajahBank.Q q, String[] answer, String[] decoys, String task, Done cb) {
        LinearLayout k = withPortrait(q.npc, q.title);
        if (q.type == 'P') {
            List<String> f = found.getOrDefault(q.id, Collections.emptyList());
            TextView cl = Ui.text(this, "Petunjukmu:\n• " + String.join("\n• ", f), 13, Color.parseColor("#4C1D95"), false);
            cl.setBackground(card(LAV, LAV));
            cl.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
            k.addView(cl, Ui.fullW(this, 8));
        } else {
            k.addView(Ui.text(this, q.prompt, 14, INK, false));
        }
        TextView tk = Ui.text(this, task, 13, Ui.MUTED, true);
        tk.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 6));
        k.addView(tk);
        GameActivity.Flow ans = new GameActivity.Flow(this);
        ans.setMinimumHeight(Ui.dp(this, 50));
        GradientDrawable ab = new GradientDrawable();
        ab.setColor(Color.parseColor("#F5F3FF")); ab.setCornerRadius(Ui.dp(this, 14));
        ab.setStroke(Ui.dp(this, 1), Color.parseColor("#A78BFA"), Ui.dp(this, 6), Ui.dp(this, 4));
        ans.setBackground(ab);
        ans.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        k.addView(ans, new LinearLayout.LayoutParams(-1, -2));
        GameActivity.Flow pool = new GameActivity.Flow(this);
        pool.setPadding(0, Ui.dp(this, 10), 0, 0);
        k.addView(pool, new LinearLayout.LayoutParams(-1, -2));
        TextView fb = Ui.text(this, "", 13, Ui.WARN, true);
        k.addView(fb);
        List<String> tiles = new ArrayList<>();
        Collections.addAll(tiles, answer);
        Collections.addAll(tiles, decoys);
        Collections.shuffle(tiles, rnd);
        final int[] next = {0}, wrong = {0};
        final boolean[] over = {false};
        final Map<String, TextView> views = new HashMap<>();
        Runnable[] place1 = new Runnable[1];
        java.util.function.Consumer<TextView> accept = tv -> {
            pool.removeView(tv);
            TextView d = tile(tv.getText().toString(), true);
            ans.addView(d);
            d.setScaleX(0.6f); d.setScaleY(0.6f); d.animate().scaleX(1).scaleY(1).setDuration(150).start();
            GameSound.play(this, "correct");
            next[0]++;
            fb.setText("");
            if (next[0] == answer.length && !over[0]) { over[0] = true; cb.done(wrong[0] < 3); }
        };
        for (String s : tiles) {
            TextView t = tile(s, false);
            views.put(s + "#" + views.size(), t);
            t.setOnClickListener(v -> {
                if (over[0]) return;
                if (s.equals(answer[next[0]])) accept.accept(t);
                else {
                    wrong[0]++;
                    GameSound.play(this, "wrong");
                    ObjectAnimator.ofFloat(t, "translationX", 0, 12, -12, 8, -8, 0).setDuration(300).start();
                    fb.setText(wrong[0] >= 3 ? "Tidak apa-apa. Pakai bantuan teman atau coba urutan lain." : "Belum tepat. Pikirkan: apa yang dilakukan lebih dulu?");
                }
            });
            pool.addView(t);
        }
        Button help = Ui.button(this, "🤝 Bantuan teman (" + hints() + ")", false);
        help.setOnClickListener(v -> {
            if (over[0] || hints() <= 0) { fb.setText("Bantuan teman habis. Selamatkan teman lagi untuk mendapat bantuan."); return; }
            addHint(-1);
            help.setText("🤝 Bantuan teman (" + hints() + ")");
            for (int i = 0; i < pool.getChildCount(); i++) {
                TextView t = (TextView) pool.getChildAt(i);
                if (t.getText().toString().equals(answer[next[0]])) { accept.accept(t); break; }
            }
        });
        k.addView(help);
        show(k);
    }

    private TextView tile(String s, boolean placed) {
        TextView t = Ui.text(this, s, 14.5f, placed ? Color.WHITE : INK, true);
        t.setBackground(card(placed ? Color.parseColor("#16A34A") : Color.WHITE, placed ? Color.parseColor("#86EFAC") : Color.parseColor("#A78BFA")));
        t.setPadding(Ui.dp(this, 14), Ui.dp(this, 9), Ui.dp(this, 14), Ui.dp(this, 9));
        if (!placed) Ui.pressable(t);
        return t;
    }

    /** Tulis ulang pikiran (jawaban bebas, rubrik). */
    private void rewrite(JelajahBank.Q q, int attempt) {
        LinearLayout k = withPortrait(q.npc, q.title);
        TextView th = Ui.text(this, "💭 " + q.prompt, 17, Color.parseColor("#4C1D95"), true);
        th.setBackground(card(LAV, LAV));
        th.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        k.addView(th, Ui.fullW(this, 8));
        k.addView(Ui.text(this, attempt == 0
                ? "Tulis ulang pikiran itu dengan kata-katamu sendiri: tetap jujur, tapi fokus pada yang bisa dilakukan."
                : "Hampir! Coba pakai kata seperti “belum”, “bisa”, “mencoba”, “langkah”, atau “bertanya”, minimal 4 kata.", 13, Ui.MUTED, false));
        EditText e = new EditText(this);
        e.setHint("Contoh awal: Aku belum…");
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setMinLines(2);
        e.setBackground(card(Color.WHITE, Color.parseColor("#C4B5FD")));
        e.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        k.addView(e, Ui.fullW(this, 8));
        Button help = Ui.button(this, "🤝 Bantuan teman (" + hints() + ")", false);
        help.setOnClickListener(v -> {
            if (hints() <= 0) return;
            addHint(-1);
            String[] w = q.model.split(" ");
            e.setText(w[0] + " " + (w.length > 1 ? w[1] : "") + " ");
            e.setSelection(e.getText().length());
            help.setText("🤝 Bantuan teman (" + hints() + ")");
        });
        k.addView(help);
        Button go = Ui.button(this, "Kirim ke " + NAME.getOrDefault(q.npc, ""), true);
        go.setOnClickListener(v -> {
            String a = e.getText().toString().trim();
            int s = JelajahBank.score(a);
            if (s >= 2) finishTask(q, true, "Kalimatmu:\n“" + a + "”\n\nContoh lain:\n“" + q.model + "”");
            else if (attempt == 0) rewrite(q, 1);
            else finishTask(q, false, "Contoh kalimat yang lebih menguatkan:\n“" + q.model + "”");
        });
        k.addView(go);
        show(k);
    }

    // ------------------------------------------------------------------ kasus PBL

    private void caseTalk(JelajahBank.Q q) {
        List<String> f = found.getOrDefault(q.id, Collections.emptyList());
        if (!active.contains(q.id)) {
            active.add(q.id);
            StringBuilder who = new StringBuilder();
            for (String cl : q.clues) who.append("\n• ").append(NAME.getOrDefault(cl.split("\\|")[0], ""));
            dialog(q.npc, q.title, q.prompt + "\n\nAku belum tahu penyebabnya. Selidiki dulu! Tanyakan kepada:" + who
                    + "\n\nMereka akan bertanda 💬.", "Mulai menyelidiki", this::closeOverlay);
            if (scene != null) scene.invalidate();
            return;
        }
        if (f.size() < q.clues.length) {
            dialog(q.npc, q.title, "Petunjuk terkumpul " + f.size() + "/" + q.clues.length + ". Cari lagi tokoh bertanda 💬, lalu kembali ke sini.", "Oke", this::closeOverlay);
            return;
        }
        arrange(q, q.items, q.decoys, "Dari petunjuk itu, rangkai rencana penyelesaiannya:", ok -> reflect(q, ok));
    }

    private void reflect(JelajahBank.Q q, boolean planOk) {
        LinearLayout k = withPortrait(q.npc, "Refleksi kasus");
        k.addView(Ui.text(this, "Dalam kasus ini, apa yang BISA kamu kendalikan, dan apa yang akan kamu lakukan?", 15, INK, true));
        EditText e = new EditText(this);
        e.setHint("Yang bisa kukendalikan adalah…");
        e.setMinLines(2);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setBackground(card(Color.WHITE, Color.parseColor("#C4B5FD")));
        e.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        k.addView(e, Ui.fullW(this, 8));
        Button go = Ui.button(this, "Selesaikan kasus", true);
        go.setOnClickListener(v -> {
            int s = JelajahBank.score(e.getText().toString());
            finishTask(q, planOk && s >= 2, "Rencanamu: " + String.join(" → ", q.items) + "\n\nRefleksi contoh:\n“" + q.model + "”");
        });
        k.addView(go);
        show(k);
    }

    // ------------------------------------------------------------------ hasil & penyelamatan

    private void finishTask(JelajahBank.Q q, boolean ok, String detail) {
        done.add(q.id);
        active.remove(q.id);
        Set<String> sn = seen(); sn.add("" + q.id);
        android.content.SharedPreferences.Editor ed = Store.p(this).edit().putStringSet("jSeen", sn);
        Store.mindsetAnswer(this, ok);
        Store.inc(this, ok ? "jOk" : "jTry");
        Store.inc(this, "j" + q.type);
        if (ok) {
            okCount++; rescued++;
            ed.putInt("jRescued", Store.p(this).getInt("jRescued", 0) + 1);
            if (Store.p(this).getInt("jRescued", 0) % 2 == 1) ed.putInt("jHint", hints() + 1);
            Store.addXp(this, 10);
        }
        ed.apply();
        GameSound.play(this, ok ? "rescue" : "wrong");
        LinearLayout k = withPortrait(q.npc, ok ? "Berhasil! Satu teman terselamatkan 💜" : "Belum berhasil, dan itu bagian dari belajar");
        if (ok) {
            ImageView fr = new ImageView(this);
            int[] friends = {R.drawable.j_teman1, R.drawable.j_teman2, R.drawable.j_anakmuda, R.drawable.j_warga};
            fr.setImageResource(friends[rnd.nextInt(friends.length)]);
            LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(Ui.dp(this, 60), Ui.dp(this, 86));
            fl.gravity = Gravity.CENTER_HORIZONTAL;
            k.addView(fr, fl);
            ObjectAnimator.ofFloat(fr, "translationY", Ui.dp(this, 20), 0).setDuration(400).start();
            k.addView(center(Ui.text(this, "Temanmu keluar dari kabut dan berjanji membantumu nanti.", 13, PURPLE, true)));
        }
        if (detail != null) {
            TextView d = Ui.text(this, detail, 13.5f, INK, false);
            d.setPadding(0, Ui.dp(this, 8), 0, 0);
            k.addView(d);
        }
        TextView les = Ui.text(this, "💡 " + q.lesson, 13.5f, Color.parseColor("#4C1D95"), true);
        les.setBackground(card(LAV, LAV));
        les.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        k.addView(les, Ui.fullW(this, 10));
        Button b = Ui.button(this, allDone() ? "Semua beres! Temui Penjaga Gerbang" : "Lanjut menjelajah", true);
        b.setOnClickListener(v -> closeOverlay());
        k.addView(b);
        show(k);
    }

    private TextView center(TextView t) { t.setGravity(Gravity.CENTER); return t; }

    /** Monster di jalan kota: kalahkan dengan merangkai kalimat bertumbuh / rantai pemutus. */
    void monster(int kind) {
        if (overlay != null) return;
        GameSound.play(this, "monster");
        GameData.Puzzle[] pool = kind == 1 ? GameData.VORTEX : GameData.GOLEM;
        GameData.Puzzle pz = pool[rnd.nextInt(pool.length)];
        String role = kind == 1 ? "vortex" : "golem";
        JelajahBank.Q q = new JelajahBank.Q('R', place, role, pz.title, pz.prompt, pz.answer, pz.decoys, new String[0], "", pz.lesson);
        arrange(q, pz.answer, pz.decoys, kind == 1 ? "Putuskan lingkarannya! Susun langkah pemutusnya:" : "Kalahkan dengan kalimat bertumbuh! Rangkai kata-katanya:", ok -> {
            Store.mindsetAnswer(this, ok);
            Store.inc(this, ok ? "gMonster" : "gMistake");
            GameSound.play(this, ok ? "rescue" : "hit");
            LinearLayout k = withPortrait(role, ok ? (kind == 1 ? "Lingkaran terputus!" : "Monster runtuh!") : "Monster masih bertahan");
            k.addView(Ui.text(this, ok ? String.join(" ", pz.answer) : "Jawaban yang menumbangkannya:\n" + String.join(kind == 1 ? " \u2192 " : " ", pz.answer), 15, INK, true));
            TextView les = Ui.text(this, "💡 " + pz.lesson, 13.5f, Color.parseColor("#4C1D95"), true);
            les.setBackground(card(LAV, LAV));
            les.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
            k.addView(les, Ui.fullW(this, 10));
            Button b = Ui.button(this, ok ? "Lanjut menjelajah" : "Coba lagi nanti", true);
            b.setOnClickListener(v -> { closeOverlay(); if (scene != null) scene.monsterDone(kind, ok); });
            k.addView(b);
            show(k);
        });
    }

    private void portal() {
        if (!allDone()) {
            int left = 0; for (JelajahBank.Q q : tasks) if (!done.contains(q.id)) left++;
            dialog("portal", "Gerbang masih berkabut", "Masih ada " + left + " tantangan. Bantu semua warga dulu, baru gerbang terbuka.", "Oke", this::closeOverlay);
            return;
        }
        LinearLayout k = withPortrait("portal", "Ujian Terakhir Penjaga Gerbang");
        k.addView(Ui.text(this, "Sebutkan satu hal di luar kendalimu yang hari ini kamu lepaskan, dan satu tindakan yang kamu pilih untuk tumbuh.", 15, INK, true));
        EditText e = new EditText(this);
        e.setHint("Aku melepaskan… dan aku memilih…");
        e.setMinLines(2);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setBackground(card(Color.WHITE, Color.parseColor("#C4B5FD")));
        e.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        k.addView(e, Ui.fullW(this, 8));
        Button go = Ui.button(this, "Buka gerbang", true);
        go.setOnClickListener(v -> {
            String a = e.getText().toString().trim();
            if (JelajahBank.score(a) < 1 || a.split("\\s+").length < 5) { e.setError("Tulis minimal satu kalimat lengkap"); return; }
            Store.inc(this, "jPlace");
            GameSound.play(this, "win");
            Store.addXp(this, 30);
            Store.log(this, "Jelajah " + PLACES[place == 'R' ? 0 : place == 'S' ? 1 : 2][1] + " selesai: " + okCount + "/" + tasks.size() + " berhasil");
            LinearLayout r = panel();
            ImageView g = new ImageView(this); g.setImageResource(R.drawable.j_gate);
            LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(Ui.dp(this, 120), Ui.dp(this, 110));
            gl.gravity = Gravity.CENTER_HORIZONTAL;
            r.addView(g, gl);
            r.addView(center(Ui.text(this, "GERBANG TERBUKA!", 22, PURPLE, true)));
            r.addView(center(Ui.text(this, okCount + " dari " + tasks.size() + " tantangan berhasil · " + rescued + " teman terselamatkan", 15, INK, true)));
            r.addView(center(Ui.text(this, "“Kita tidak bisa memilih keadaan, tapi kita selalu bisa memilih respons.” Itu inti stoikisme. Ditambah keyakinan bahwa kemampuan bisa tumbuh, kamu punya dua senjata melawan Lingkaran Setan.", 13.5f, Ui.MUTED, false)));
            Button m = Ui.button(this, "Kembali ke peta kota", true);
            m.setOnClickListener(x -> map());
            r.addView(m);
            Button again = Ui.button(this, "Jelajah lagi (kasus baru)", false);
            again.setOnClickListener(x -> enter(place));
            r.addView(again);
            show(r);
        });
        k.addView(go);
        show(k);
    }

    // ================================================================== ADEGAN JALAN

    static class Scene extends View {
        final JelajahActivity a;
        boolean paused;
        private final Bitmap bg, bgFlip, star, bang, dots, bstar, gate, portalB;
        private final Bitmap[] frames = new Bitmap[3];
        private final List<Object[]> npcs = new ArrayList<>();    // {role, x (dalam lebar latar), Bitmap}
        private final List<Object[]> props = new ArrayList<>();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG), tx = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF d = new RectF(), talkR = new RectF();
        private float px = 0.5f, vx, worldW, time;     // px dalam satuan "layar" (0..worldW)
        private float py, vy, invuln;                  // tinggi lompatan (satuan tinggi layar)
        private boolean left, right, facingLeft, jumpQ;
        private final List<float[]> stars = new ArrayList<>();   // x, tinggi, hidup
        private final float[][] mons;                             // {jenis, x, asal, hidup, fase}
        private int starCount;
        private final Bitmap golemB, vortexB, starG;
        private long last;
        private String near;
        private final int[] zone = new int[10];

        Scene(JelajahActivity a, char place, List<String> roles) {
            super(a);
            this.a = a;
            BitmapFactory.Options o = new BitmapFactory.Options(); o.inScaled = false;
            int bgId = place == 'R' ? R.drawable.j_bg_rumah : place == 'S' ? R.drawable.j_bg_sekolah : R.drawable.j_bg_masyarakat;
            bg = BitmapFactory.decodeResource(getResources(), bgId, o);
            Matrix m = new Matrix(); m.preScale(-1, 1);
            bgFlip = Bitmap.createBitmap(bg, 0, 0, bg.getWidth(), bg.getHeight(), m, false);
            star = BitmapFactory.decodeResource(getResources(), R.drawable.j_star, o);
            golemB = BitmapFactory.decodeResource(getResources(), R.drawable.g_golem, o);
            vortexB = BitmapFactory.decodeResource(getResources(), R.drawable.g_vortex, o);
            starG = BitmapFactory.decodeResource(getResources(), R.drawable.g_star, o);
            bang = BitmapFactory.decodeResource(getResources(), R.drawable.j_bang, o);
            dots = BitmapFactory.decodeResource(getResources(), R.drawable.j_dots, o);
            bstar = BitmapFactory.decodeResource(getResources(), R.drawable.j_bstar, o);
            gate = BitmapFactory.decodeResource(getResources(), R.drawable.j_gate, o);
            portalB = BitmapFactory.decodeResource(getResources(), R.drawable.j_portal, o);
            boolean girl = a.girl;
            int[] ids = girl ? new int[]{R.drawable.g_girl0, R.drawable.g_girl1, R.drawable.g_girl2} : new int[]{R.drawable.g_boy0, R.drawable.g_boy1, R.drawable.g_boy2};
            for (int i = 0; i < 3; i++) frames[i] = BitmapFactory.decodeResource(getResources(), ids[i], o);
            // tokoh tersebar sepanjang jalan; dunia = (jumlah tokoh + 2) × 0.55 lebar layar
            float gap = 0.62f;
            float x = 1.0f;
            for (String r : roles) {
                Integer res = SPRITE.get(r);
                npcs.add(new Object[]{r, x, BitmapFactory.decodeResource(getResources(), res == null ? R.drawable.j_warga : res, o)});
                x += gap;
            }
            worldW = x + 0.5f;
            npcs.add(new Object[]{"portal", worldW - 0.25f, portalB});
            int[] pr = place == 'R' ? new int[]{R.drawable.j_tree, R.drawable.j_bench, R.drawable.j_lamp, R.drawable.j_fence}
                    : place == 'S' ? new int[]{R.drawable.j_tree, R.drawable.j_board, R.drawable.j_lamp, R.drawable.j_bench}
                    : new int[]{R.drawable.j_fountain, R.drawable.j_lamp, R.drawable.j_bench, R.drawable.j_signpost};
            float px0 = 0.75f;
            int k = 0;
            while (px0 < worldW) { props.add(new Object[]{px0, BitmapFactory.decodeResource(getResources(), pr[k % pr.length], o)}); px0 += 0.9f + (k % 3) * 0.2f; k++; }
            // bintang melayang (perlu melompat) & monster di sela tokoh
            java.util.Random r = new java.util.Random();
            for (float sx = 0.85f; sx < worldW - 0.3f; sx += 0.22f + r.nextFloat() * 0.12f)
                stars.add(new float[]{sx, 0.12f + r.nextFloat() * 0.16f, 1});
            float gx = 1.0f + gap * Math.max(1, roles.size() / 3) + gap / 2, vxp = 1.0f + gap * Math.max(2, (roles.size() * 2) / 3) + gap / 2;
            mons = new float[][]{{0, gx, gx, 1, 1}, {1, vxp, vxp, 1, 0}};
            tx.setTypeface(Typeface.DEFAULT_BOLD);
        }

        @Override protected void onDraw(Canvas c) {
            long now = System.nanoTime();
            float dt = last == 0 ? 0 : Math.min(0.033f, (now - last) / 1e9f);
            last = now;
            int W = getWidth(), H = getHeight();
            if (!paused) {
                time += dt;
                float target = (right ? 0.33f : 0) - (left ? 0.33f : 0);     // layar per detik
                vx += (target - vx) * Math.min(1, dt * 10);
                px = Math.max(0.15f, Math.min(worldW, px + vx * dt));
                if (left && !right) facingLeft = true; else if (right && !left) facingLeft = false;
                if (jumpQ && py <= 0.001f) { vy = 1.25f; GameSound.play(a, "jump"); }
                jumpQ = false;
                vy -= 3.2f * dt; py += vy * dt;
                if (py < 0) { py = 0; vy = 0; }
                if (invuln > 0) invuln -= dt;
                for (float[] st : stars) if (st[2] > 0 && Math.abs(st[0] - px) < 0.035f && Math.abs(st[1] - (py + 0.18f)) < 0.11f) {
                    st[2] = 0; starCount++; GameSound.play(a, "star");
                }
                for (float[] m : mons) {
                    if (m[3] <= 0) continue;
                    m[4] += dt;
                    if (m[0] == 0) m[1] = m[2] + (float) Math.sin(m[4] * 0.8f) * 0.14f;
                    else m[1] = m[2] + (float) Math.sin(m[4] * 0.6f) * 0.08f;
                    float mh = m[0] == 0 ? 0.26f : 0.22f + (float) Math.sin(m[4] * 2) * 0.03f;   // tinggi badan / ketinggian melayang
                    boolean hitX = Math.abs(m[1] - px) < 0.06f;
                    boolean hitY = m[0] == 0 ? py < mh * 0.8f : Math.abs((py + 0.18f) - mh) < 0.14f;
                    if (hitX && hitY && invuln <= 0) { paused = true; left = right = false; java.util.Arrays.fill(zone, 0); a.monster((int) m[0]); break; }
                }
            }
            float cam = Math.max(0, Math.min(px * W - W * 0.4f, worldW * W + W * 0.1f - W));
            // latar: bergantian normal / cermin agar menyambung
            float bw = bg.getWidth() * (float) H / bg.getHeight();
            float off = -(cam * 0.6f);
            int start = (int) Math.floor(-off / bw);
            for (int i = start; i * bw + off < W; i++) {
                d.set(i * bw + off, 0, (i + 1) * bw + off, H);
                c.drawBitmap((i & 1) == 0 ? bg : bgFlip, null, d, bp);
            }
            float ground = H * 0.93f;
            // properti
            for (Object[] pr : props) {
                Bitmap b = (Bitmap) pr[1];
                float x = (Float) pr[0] * W - cam;
                drawBottom(c, b, x, ground + H * 0.02f, H * (b.getHeight() > b.getWidth() ? 0.34f : 0.16f), false);
            }
            // tokoh
            near = null;
            float bestD = 0.16f;
            for (Object[] n : npcs) {
                String role = (String) n[0];
                float nx = (Float) n[1];
                float x = nx * W - cam;
                if (x < -W * 0.3f || x > W * 1.3f) continue;
                Bitmap b = (Bitmap) n[2];
                if (role.equals("portal")) drawBottom(c, gate, x + W * 0.09f, ground, H * 0.42f, false);
                drawBottom(c, b, x, ground, H * (role.equals("portal") ? 0.44f : 0.40f), nx > px);
                int st = a.npcState(role);
                Bitmap bub = st == 1 ? bang : st == 2 ? dots : st == 3 ? bstar : null;
                if (bub != null) {
                    float bob = (float) Math.sin(time * 4 + nx) * H * 0.012f;
                    drawCenter(c, bub, x, ground - H * 0.47f + bob, H * 0.11f);
                }
                float dist = Math.abs(nx - px);
                if (dist < bestD) { bestD = dist; near = role; }
                tx.setColor(Color.WHITE); tx.setTextSize(H * 0.03f); tx.setTextAlign(Paint.Align.CENTER);
                tx.setShadowLayer(4, 0, 1, Color.BLACK);
                c.drawText(NAME.getOrDefault(role, ""), x, ground + H * 0.045f, tx);
                tx.clearShadowLayer();
            }
            // bintang & monster
            for (float[] st : stars) if (st[2] > 0) drawCenter(c, starG, st[0] * W - cam, ground - st[1] * H + (float) Math.sin(time * 3 + st[0] * 9) * H * 0.01f, H * 0.065f);
            for (float[] m : mons) {
                if (m[3] <= 0) continue;
                float mx = m[1] * W - cam;
                if (m[0] == 0) drawBottom(c, golemB, mx, ground, H * 0.30f, Math.sin(m[4] * 0.8f + Math.PI / 2) < 0);
                else {
                    float vyy = ground - (0.22f + (float) Math.sin(m[4] * 2) * 0.03f) * H;
                    c.save(); c.rotate((time * 120) % 360, mx, vyy);
                    drawCenter(c, vortexB, mx, vyy, H * 0.24f);
                    c.restore();
                }
                tx.setColor(Color.WHITE); tx.setTextSize(H * 0.028f); tx.setTextAlign(Paint.Align.CENTER); tx.setShadowLayer(4, 0, 1, Color.BLACK);
                c.drawText(m[0] == 0 ? "Monster Pikiran Tetap" : "Lingkaran Setan", mx, ground + H * 0.045f, tx);
                tx.clearShadowLayer();
            }
            // Star Spirit pendamping
            float sx = px * W - cam + (facingLeft ? W * 0.07f : -W * 0.07f);
            float sy = ground - H * 0.42f + (float) Math.sin(time * 3) * H * 0.02f;
            drawCenter(c, star, sx, sy, H * 0.15f);
            // pemain
            int f = Math.abs(vx) > 0.03f ? 1 + ((int) (time * 8)) % 2 : 0;
            boolean blink = invuln > 0 && ((int) (time * 10)) % 2 == 0;
            if (!blink) drawBottom(c, frames[py > 0.01f ? 2 : f], px * W - cam, ground - py * H, H * 0.36f, facingLeft);

            drawHud(c, W, H);
            if (!paused) postInvalidateOnAnimation();
        }

        private void drawBottom(Canvas c, Bitmap b, float cx, float bottom, float h, boolean flip) {
            float w = b.getWidth() * h / b.getHeight();
            d.set(cx - w / 2, bottom - h, cx + w / 2, bottom);
            if (flip) { c.save(); c.scale(-1, 1, d.centerX(), d.centerY()); c.drawBitmap(b, null, d, bp); c.restore(); }
            else c.drawBitmap(b, null, d, bp);
        }

        private void drawCenter(Canvas c, Bitmap b, float cx, float cy, float h) {
            float w = b.getWidth() * h / b.getHeight();
            d.set(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2);
            c.drawBitmap(b, null, d, bp);
        }

        private float bL, bR, bY, rad, bJ;

        void monsterDone(int kind, boolean ok) {
            for (float[] m : mons) if ((int) m[0] == kind && m[3] > 0) {
                if (ok) m[3] = 0;
                else { px = Math.max(0.15f, px + (m[1] > px ? -0.12f : 0.12f)); invuln = 1.5f; }
            }
            paused = false; last = 0; invalidate();
        }

        private void drawHud(Canvas c, int W, int H) {
            rad = H * 0.08f; bY = H - rad * 1.35f; bL = rad * 1.5f; bR = rad * 4f;
            btn(c, bL, bY, left, "◀"); btn(c, bR, bY, right, "▶");
            bJ = W - rad * 1.5f;
            btn(c, bJ, bY, false, "▲");
            // tombol bicara (di atas tombol lompat)
            if (near != null) {
                String s = "Bicara dengan " + NAME.getOrDefault(near, "");
                tx.setTextSize(H * 0.04f);
                float w = tx.measureText(s) + H * 0.08f;
                float ty = bY - rad * 2.3f;
                talkR.set(W - w - H * 0.04f, ty - H * 0.06f, W - H * 0.04f, ty + H * 0.06f);
                p.setColor(Color.parseColor("#7C3AED"));
                c.drawRoundRect(talkR, H * 0.06f, H * 0.06f, p);
                tx.setColor(Color.WHITE); tx.setTextAlign(Paint.Align.CENTER);
                c.drawText(s, talkR.centerX(), talkR.centerY() + H * 0.014f, tx);
            } else talkR.setEmpty();
            // keluar
            p.setColor(Color.argb(170, 30, 27, 75));
            c.drawRoundRect(H * 0.03f, H * 0.03f, H * 0.03f + H * 0.42f, H * 0.12f, H * 0.045f, H * 0.045f, p);
            tx.setColor(Color.WHITE); tx.setTextSize(H * 0.036f); tx.setTextAlign(Paint.Align.LEFT);
            int done = a.done.size(), all = a.tasks.size();
            c.drawText("✕  " + done + "/" + all + " tantangan", H * 0.06f, H * 0.088f, tx);
            p.setColor(Color.argb(170, 30, 27, 75));
            c.drawRoundRect(W - H * 0.30f, H * 0.03f, W - H * 0.03f, H * 0.12f, H * 0.045f, H * 0.045f, p);
            drawCenter(c, starG, W - H * 0.24f, H * 0.075f, H * 0.065f);
            tx.setColor(Color.WHITE);
            c.drawText("" + starCount, W - H * 0.19f, H * 0.088f, tx);
        }

        private void btn(Canvas c, float x, float y, boolean on, String s) {
            p.setColor(on ? Color.argb(220, 124, 58, 237) : Color.argb(150, 30, 27, 75));
            c.drawCircle(x, y, rad, p);
            tx.setColor(Color.WHITE); tx.setTextSize(rad * 0.8f); tx.setTextAlign(Paint.Align.CENTER);
            c.drawText(s, x, y + rad * 0.28f, tx);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            int act = e.getActionMasked(), idx = e.getActionIndex();
            if (act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_POINTER_DOWN) {
                float x = e.getX(idx), y = e.getY(idx);
                if (!talkR.isEmpty() && talkR.contains(x, y) && near != null) { left = right = false; java.util.Arrays.fill(zone, 0); a.talk(near); return true; }
                if (x < getHeight() * 0.5f && y < getHeight() * 0.15f) { a.confirmLeave(); return true; }
                if (y > getHeight() * 0.6f && x > getWidth() * 0.6f && Math.hypot(x - bJ, y - bY) < rad * 1.6f) { jumpQ = true; return true; }
                int id = e.getPointerId(idx);
                if (id < zone.length) zone[id] = z(x, y);
            } else if (act == MotionEvent.ACTION_MOVE) {
                for (int i = 0; i < e.getPointerCount(); i++) { int id = e.getPointerId(i); if (id < zone.length && zone[id] != 0) zone[id] = z(e.getX(i), e.getY(i)); }
            } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_POINTER_UP || act == MotionEvent.ACTION_CANCEL) {
                int id = e.getPointerId(idx);
                if (id < zone.length) zone[id] = 0;
                if (act != MotionEvent.ACTION_POINTER_UP) java.util.Arrays.fill(zone, 0);
            }
            left = right = false;
            for (int zz : zone) { if (zz == 1) left = true; if (zz == 2) right = true; }
            if (!paused) invalidate();
            return true;
        }


        private int z(float x, float y) {
            if (y < getHeight() * 0.6f) return 0;
            if (x < (bL + bR) / 2 + rad * 0.2f && x < getWidth() * 0.4f) return 1;
            if (x < bR + rad * 1.6f) return 2;
            return 0;
        }
    }

    public static void open(Context c) { c.startActivity(new android.content.Intent(c, JelajahActivity.class)); }
}
