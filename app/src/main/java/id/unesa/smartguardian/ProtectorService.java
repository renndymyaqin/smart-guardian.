package id.unesa.smartguardian;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pelindung Smart Guardian (layanan aksesibilitas).
 *
 * Saat aturan pemakaian berjalan, layanan ini mencegah penjaga dimatikan diam-diam:
 *  - halaman Info aplikasi Smart Guardian (tombol Paksa berhenti / Copot pemasangan),
 *  - dialog uninstall,
 *  - pencabutan izin Akses penggunaan / Tampil di atas aplikasi lain,
 *  - mematikan Pelindung ini sendiri di menu Aksesibilitas,
 *  - menonaktifkan admin perangkat.
 * Layar itu ditutup dan kartu PIN muncul di tengah. Dengan PIN pendamping, akses dibuka 3 menit.
 *
 * Layanan ini juga menyalakan ulang penjaga bila sempat dimatikan sistem.
 * Hanya teks di layar Pengaturan/pemasang aplikasi yang dibaca, tidak disimpan dan tidak dikirim ke mana pun.
 */
public class ProtectorService extends AccessibilityService {

    private static final String[] ALWAYS = {
            "paksa berhenti", "paksa henti", "hentikan paksa", "force stop",
            "copot pemasangan", "copot", "hapus instalan", "uninstall", "hapus aplikasi",
            "gunakan smart guardian", "use smart guardian", "pelindung smart guardian"
    };
    private static final String[] ADMIN = {
            "nonaktifkan aplikasi admin", "nonaktifkan admin", "deactivate", "admin perangkat", "device admin"
    };
    private static final String[] PERMISSION = {
            "akses penggunaan", "usage access", "akses data penggunaan", "izinkan akses penggunaan",
            "tampilkan di atas", "tampil di atas", "display over other apps", "appear on top", "muncul di atas"
    };

    private WindowManager wm;
    private View card;
    private long lastKeepAlive = 0;

    public static boolean active(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (s == null) return false;
        String me = new ComponentName(c, ProtectorService.class).flattenToString().toLowerCase(Locale.ROOT);
        String shortMe = (c.getPackageName() + "/." + ProtectorService.class.getSimpleName()).toLowerCase(Locale.ROOT);
        String all = s.toLowerCase(Locale.ROOT);
        return all.contains(me) || all.contains(shortMe);
    }

    private static ProtectorService self;

    static void dismissOverlay() {
        final ProtectorService s = self;
        if (s != null) new android.os.Handler(android.os.Looper.getMainLooper()).post(s::hide);
    }

    @Override
    protected void onServiceConnected() {
        self = this;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        Store.log(this, "Pelindung aktif");
    }

    @Override public void onInterrupt() { }

    @Override
    public void onDestroy() { hide(); self = null; super.onDestroy(); }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        keepGuardAlive();
        if (e == null || e.getPackageName() == null || card != null) return;
        String pkg = e.getPackageName().toString().toLowerCase(Locale.ROOT);
        if (pkg.equals(getPackageName())) return;
        if (!isSystemScreen(pkg)) {
            // Filter 18+ tetap jalan walau penjaga waktu belum diaktifkan
            if (ContentMonitor.isFiltered(pkg)) content(e, pkg);
            return;
        }
        if (!protecting() && !(Store.dnsLocked(this) && Store.filterOn(this))) return;

        String text = screenText();
        // Filter DNS keluarga yang sudah dipasang dijaga PIN (mencegah filter situs dewasa dicopot)
        if (Store.dnsLocked(this) && Store.filterOn(this) && !Store.uninstallAllowed(this)
                && (text.contains("dns pribadi") || text.contains("private dns")) && (text.contains("adguard") || text.contains("cleanbrowsing") || text.contains("family"))) {
            Store.log(this, "Percobaan mengubah DNS keluarga dicegah");
            performGlobalAction(GLOBAL_ACTION_BACK);
            show();
            return;
        }
        if (!protecting()) return;
        if (!text.contains("smart guardian")) return;
        boolean hit = containsAny(text, ALWAYS) || (AdminReceiver.active(this) && containsAny(text, ADMIN)) || (Perms.all(this) && containsAny(text, PERMISSION));
        if (!hit) return;

        Store.inc(this, "protect");
        Store.log(this, "Percobaan mematikan/menghapus Smart Guardian dicegah (" + pkg + ")");
        performGlobalAction(GLOBAL_ACTION_BACK);
        performGlobalAction(GLOBAL_ACTION_HOME);
        show();
    }

    // ------------------------------------------------------------------ filter konten & doomscrolling

    private long lastAnalyze = 0, lastDoom = 0, graceUntil = 0;
    private String lastSig = "";

    private String winClass = "", winPkg = "";

    private void content(AccessibilityEvent e, String pkg) {
        long now = System.currentTimeMillis();
        int type = e.getEventType();
        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && e.getClassName() != null) { winClass = e.getClassName().toString(); winPkg = pkg; }
        if (now < graceUntil) return;
        boolean scrolled = type == AccessibilityEvent.TYPE_VIEW_SCROLLED;
        boolean state = type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED;
        if (!scrolled && !state && now - lastAnalyze < 1500) return;
        if (now - lastAnalyze < 500) return;
        lastAnalyze = now;

        // Mode ketat: X/Twitter, Telegram, dan aplikasi sejenis diblokir penuh
        if ((Store.strictOn(this) || Store.autoStrict(this, pkg)) && ContentMonitor.isStrictApp(pkg) && now > strictOkUntil) {
            Store.inc(this, "strict");
            Store.log(this, "Mode ketat: " + Usage.label(this, pkg) + " diblokir");
            performGlobalAction(GLOBAL_ACTION_HOME);
            showStrict(pkg);
            return;
        }

        // Browser: periksa alamat situs (situs dewasa, atau X/Telegram/Reddit versi web saat mode ketat)
        if (ContentMonitor.isBrowser(pkg)) {
            String url = readUrl();
            int uv = ContentMonitor.urlVerdict(url, Store.strictOn(this), Store.filterOn(this) && Store.mediaLock(this));
            if (uv == ContentMonitor.WEB_MEDIA && now > strictOkUntil) {
                ContentMonitor.Verdict wv = new ContentMonitor.Verdict();
                wv.kind = ContentMonitor.ADULT;
                wv.reason = ContentMonitor.host(url) + " di browser dikunci. Video di versi web tidak bisa disaring, jadi pakai aplikasinya saja";
                Store.inc(this, "media");
                Store.log(this, "Versi web media dikunci: " + ContentMonitor.host(url));
                performGlobalAction(GLOBAL_ACTION_BACK);
                showContentBlock(wv, pkg);
                return;
            }
            if (uv == ContentMonitor.STRICT_SITE && now > strictOkUntil) {
                Store.inc(this, "strict");
                Store.log(this, "Mode ketat: " + ContentMonitor.host(url) + " di browser diblokir");
                performGlobalAction(GLOBAL_ACTION_BACK);
                showStrict(pkg, ContentMonitor.host(url) + " (lewat browser)");
                return;
            }
            if (uv == ContentMonitor.ADULT && Store.filterOn(this)) {
                ContentMonitor.Verdict bv = new ContentMonitor.Verdict();
                bv.kind = ContentMonitor.ADULT;
                bv.reason = "Situs atau pencarian dewasa (" + ContentMonitor.host(url) + ")";
                Store.inc(this, "adult");
                Store.log(this, "Situs dewasa diblokir: " + ContentMonitor.host(url));
                performGlobalAction(GLOBAL_ACTION_BACK);
                showContentBlock(bv, pkg);
                return;
            }
        }

        String text = screenText();

        // X/Telegram/Reddit: video & foto layar penuh dikunci (konten dewasa sering tanpa teks sama sekali)
        if (Store.filterOn(this) && Store.mediaLock(this) && ContentMonitor.isStrictApp(pkg) && now > strictOkUntil
                && ContentMonitor.isMediaViewer(pkg.equals(winPkg) ? winClass : null, text)) {
            ContentMonitor.Verdict mv = new ContentMonitor.Verdict();
            mv.kind = ContentMonitor.ADULT;
            mv.reason = "Video/foto layar penuh di " + Usage.label(this, pkg) + " dikunci, karena konten dewasa sering muncul tanpa tulisan";
            Store.inc(this, "media");
            Store.log(this, "Media layar penuh dikunci di " + Usage.label(this, pkg));
            performGlobalAction(GLOBAL_ACTION_BACK);
            showContentBlock(mv, pkg);
            return;
        }
        // Pengaturan "tampilkan media sensitif" di X dikunci agar peringatan konten sensitif tidak bisa dimatikan
        if (Store.filterOn(this) && pkg.contains("twitter") && ContentMonitor.sensitiveSettings(text) && now > strictOkUntil) {
            ContentMonitor.Verdict sv = new ContentMonitor.Verdict();
            sv.kind = ContentMonitor.ADULT;
            sv.reason = "Pengaturan konten sensitif di X dikunci oleh Smart Guardian";
            Store.log(this, "Percobaan membuka pengaturan konten sensitif X dicegah");
            performGlobalAction(GLOBAL_ACTION_BACK);
            showContentBlock(sv, pkg);
            return;
        }

        ContentMonitor.Verdict v = ContentMonitor.classify(text);

        // 1) Konten 18+ dan judi online: langsung diblokir
        if (Store.filterOn(this) && (v.kind == ContentMonitor.ADULT || v.kind == ContentMonitor.GAMBLING)) {
            Store.inc(this, v.kind == ContentMonitor.ADULT ? "adult" : "gamble");
            if (v.kind == ContentMonitor.ADULT && ContentMonitor.isStrictApp(pkg) && Store.adultHit(this, pkg) >= 2) {
                v.reason += ". Karena sudah 2 kali, " + Usage.label(this, pkg) + " diblokir sampai besok";
                Store.log(this, Usage.label(this, pkg) + " diblokir otomatis sampai besok (2x konten dewasa)");
            }
            Store.log(this, v.reason + " diblokir di " + Usage.label(this, pkg)); // isi teks tidak disimpan
            performGlobalAction(GLOBAL_ACTION_BACK);
            showContentBlock(v, pkg);
            return;
        }
        ContentMonitor.seen(pkg, v.kind, now);

        // 2) Doomscrolling: hitung geseran di aplikasi feed
        if (!ContentMonitor.isFeed(pkg)) return;
        String sig = signature(text);
        boolean newItem = scrolled || (!sig.isEmpty() && !sig.equals(lastSig));
        lastSig = sig;
        if (!newItem || !ContentMonitor.swipe(pkg, v.kind, now)) return;
        Store.inc(this, v.kind == ContentMonitor.POSITIVE ? "cPos" : v.kind == ContentMonitor.NEGATIVE ? "cNeg" : "cNeu");
        if (!Store.doomOn(this)) return;
        int demo = Store.step(this);
        int[] w = ContentMonitor.window(now, ContentMonitor.windowMs(demo));
        if (w[0] >= ContentMonitor.minSwipes(demo) && w[1] * 2 < w[0] && now - lastDoom > ContentMonitor.cooldownMs(demo)) {
            lastDoom = now;
            Store.inc(this, "doom");
            Store.log(this, "Doomscrolling terdeteksi di " + Usage.label(this, pkg) + ": " + w[0] + " geseran (positif " + w[1] + ", negatif " + w[2] + ")");
            ContentMonitor.resetWindow();
            showDoom(w, pkg, demo);
        }
    }

    /** Ringkasan teks layar tanpa angka (jumlah like/komentar), untuk mengenali konten baru. */
    private static String signature(String text) {
        String t = text.replaceAll("\\d[\\d.,:]*\\s*(rb|jt|k|m|b|K|M|B)?", "").replaceAll(" +", " ").trim();
        return t.length() > 160 ? t.substring(0, 160) : t;
    }

    private long strictOkUntil = 0;

    private void showStrict(String pkg) { showStrict(pkg, Usage.label(this, pkg)); }

    private void showStrict(String pkg, String name) {
        LinearLayout c = Cards.base(this, "🚫", "Mode ketat aktif",
                name + " diblokir penuh karena banyak konten dewasa yang tidak berteks sehingga tidak bisa disaring satu per satu.");
        List<Button> acts = new ArrayList<>();
        Button out = Ui.button(this, "Oke, kembali", true);
        out.setOnClickListener(x -> { hide(); graceUntil = System.currentTimeMillis() + 1500; });
        acts.add(out);
        Button med = Ui.button(this, "Masuk ruang meditasi", false);
        med.setOnClickListener(x -> { hide(); MeditationActivity.open(this, true); });
        acts.add(med);
        Cards.question(this, c, acts);
        for (Button b : acts) c.addView(b);
        String pin = Store.pin(this);
        if (!pin.isEmpty()) {
            LinearLayout r = Ui.row(this);
            r.setLayoutParams(Ui.fullW(this, 12));
            EditText et = new EditText(this);
            et.setHint("PIN pendamping");
            et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
            et.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            Button ok = Ui.button(this, "Buka 15 mnt", false);
            ok.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            ok.setOnClickListener(x -> {
                if (pin.equals(et.getText().toString().trim())) {
                    strictOkUntil = System.currentTimeMillis() + 15 * 60_000L;
                    Store.log(this, "Mode ketat dibuka 15 mnt dengan PIN");
                    hide();
                } else { et.setText(""); et.setError("PIN salah"); }
            });
            r.addView(et);
            r.addView(ok);
            c.addView(r);
        }
        attach(c, null);
    }

    private void showContentBlock(ContentMonitor.Verdict v, String pkg) {
        LinearLayout c = Cards.base(this, "⛔", v.kind == ContentMonitor.ADULT ? "Konten 18+ diblokir" : "Konten judi online diblokir",
                v.reason + " terdeteksi di " + Usage.label(this, pkg) + ". Halaman ini ditutup untuk melindungimu. Konten seperti ini sengaja dibuat bikin ketagihan dan merusak fokus.");
        List<Button> acts = new ArrayList<>();
        Button out = Ui.button(this, "Keluar dari aplikasi", true);
        out.setOnClickListener(x -> { hide(); graceUntil = System.currentTimeMillis() + 1500; performGlobalAction(GLOBAL_ACTION_HOME); });
        acts.add(out);
        Button med = Ui.button(this, "Masuk ruang meditasi", false);
        med.setOnClickListener(x -> { hide(); graceUntil = System.currentTimeMillis() + 1500; MeditationActivity.open(this, true); });
        acts.add(med);
        Button back = Ui.button(this, "Kembali ke halaman sebelumnya", false);
        back.setOnClickListener(x -> { hide(); graceUntil = System.currentTimeMillis() + 1500; performGlobalAction(GLOBAL_ACTION_BACK); });
        acts.add(back);
        Cards.question(this, c, acts);
        for (Button b : acts) c.addView(b);
        attach(c, null);
    }

    private void showDoom(int[] w, String pkg, int demo) {
        long mins = ContentMonitor.windowMs(demo) / 60_000L;
        LinearLayout c = Cards.base(this, "🌀", "Terdeteksi doomscrolling",
                "Kamu menggeser " + w[0] + " konten di " + Usage.label(this, pkg) + " dalam " + mins + " menit terakhir, dan sebagian besar bukan konten positif.");
        LinearLayout stat = Ui.column(this);
        stat.setLayoutParams(Ui.fullW(this, 6));
        stat.addView(Ui.text(this, "Positif " + w[1] + "  ·  Negatif " + w[2] + "  ·  Netral " + w[3], 13.5f, Ui.NAVY, true));
        stat.addView(Ui.bar(this, w[1] / (float) Math.max(1, w[0]), Ui.OK));
        c.addView(stat);
        c.addView(Ui.text(this, "Konten edukatif, ibadah, olahraga, atau keterampilan tetap boleh ditonton. Yang dihentikan adalah scroll tanpa arah.", 12.5f, Ui.MUTED, false));
        List<Button> acts = new ArrayList<>();
        Button ch = Ui.button(this, "Tantangan offline: jalan kaki 10 menit", true);
        ch.setOnClickListener(x -> { hide(); ChallengeActivity.open(this); });
        acts.add(ch);
        Button med = Ui.button(this, "Masuk ruang meditasi", false);
        med.setOnClickListener(x -> { hide(); MeditationActivity.open(this, true); });
        acts.add(med);
        Button pos = Ui.button(this, "Cari konten positif saja", false);
        pos.setOnClickListener(x -> { hide(); graceUntil = System.currentTimeMillis() + 3000; });
        acts.add(pos);
        Cards.question(this, c, acts);
        for (Button b : acts) c.addView(b);
        attach(c, null);
    }

    private void attach(View cardView, Runnable onBack) {
        try {
            View root = Cards.wrap(this, cardView, onBack);
            wm.addView(root, Cards.params(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY));
            card = root;
        } catch (Exception ex) {
            Store.log(this, "Kartu gagal tampil");
        }
    }

    /** Perlindungan berlaku selama penjaga aktif dan belum diizinkan lewat PIN. */
    private boolean protecting() {
        return Store.enabled(this) && !Store.uninstallAllowed(this);
    }

    private static boolean isSystemScreen(String pkg) {
        return pkg.contains("settings") || pkg.contains("packageinstaller") || pkg.contains("permissioncontroller")
                || pkg.contains("securitycenter") || pkg.contains("safecenter") || pkg.contains("devicecare")
                || pkg.contains("phonemanager") || pkg.contains("appmanager");
    }

    private static boolean containsAny(String s, String[] keys) {
        for (String k : keys) if (s.contains(k)) return true;
        return false;
    }

    /** Teks bilah alamat browser (URL atau kata yang sedang dicari). */
    private String readUrl() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return "";
        for (String id : ContentMonitor.URL_BAR_IDS) {
            try {
                java.util.List<AccessibilityNodeInfo> l = root.findAccessibilityNodeInfosByViewId(id);
                if (l != null) for (AccessibilityNodeInfo n : l) if (n != null && n.getText() != null && n.getText().length() > 0) return n.getText().toString();
            } catch (Exception ignored) { }
        }
        return "";
    }

    private String screenText() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return "";
        StringBuilder sb = new StringBuilder();
        ArrayDeque<AccessibilityNodeInfo> q = new ArrayDeque<>();
        q.add(root);
        int n = 0;
        while (!q.isEmpty() && n < 1500) {
            AccessibilityNodeInfo x = q.poll();
            n++;
            if (x == null) continue;
            if (x.getText() != null) sb.append(x.getText()).append(' ');
            if (x.getContentDescription() != null) sb.append(x.getContentDescription()).append(' ');
            for (int i = 0; i < x.getChildCount(); i++) q.add(x.getChild(i));
        }
        return sb.toString().toLowerCase(Locale.ROOT);
    }

    private void keepGuardAlive() {
        long now = System.currentTimeMillis();
        if (now - lastKeepAlive < 15_000L) return;
        lastKeepAlive = now;
        if (Store.enabled(this) && Perms.all(this)) {
            try { startForegroundService(new Intent(this, GuardService.class)); } catch (Exception ignored) { }
        }
    }

    // ------------------------------------------------------------------ kartu PIN di tengah layar

    private void show() {
        LinearLayout c = Ui.column(this);
        c.setBackground(Ui.round(Color.WHITE, Ui.dp(this, 26)));
        int p = Ui.dp(this, 22);
        c.setPadding(p, p, p, p);
        c.setGravity(Gravity.CENTER_HORIZONTAL);

        c.addView(Cards.art(this, "🛡"));
        TextView brand = Ui.text(this, "SMART GUARDIAN", 11, Ui.BLUE, true);
        brand.setGravity(Gravity.CENTER);
        brand.setPadding(0, Ui.dp(this, 10), 0, 0);
        c.addView(brand);
        TextView t = Ui.text(this, "Perlindungan aktif", 22, Ui.NAVY, true);
        t.setGravity(Gravity.CENTER);
        c.addView(t);
        TextView sub = Ui.text(this, "Menghapus, menghentikan paksa, atau mencabut izin Smart Guardian dikunci selama aturan pemakaian berjalan"
                + (Store.agreedBy(this).isEmpty() ? "." : " (disepakati oleh " + Store.agreedBy(this) + ").")
                + " Ingat lagi alasan kamu membuat kesepakatan ini.", 14, Ui.MUTED, false);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        c.addView(sub);

        Button back = Ui.button(this, "Batal, kembali", true);
        back.setOnClickListener(v -> hide());
        c.addView(back);
        Button med = Ui.button(this, "Masuk ruang meditasi", false);
        med.setOnClickListener(v -> { hide(); MeditationActivity.open(this, true); });
        c.addView(med);

        String pin = Store.pin(this);
        if (pin.isEmpty()) {
            TextView note = Ui.text(this, "Belum ada PIN pendamping. Buat PIN di menu Aturan pemakaian; mematikan perlindungan dilakukan dari sana.", 13, Ui.MUTED, false);
            note.setGravity(Gravity.CENTER);
            note.setPadding(0, Ui.dp(this, 12), 0, 0);
            c.addView(note);
        } else {
            LinearLayout r = Ui.row(this);
            r.setLayoutParams(Ui.fullW(this, 12));
            EditText et = new EditText(this);
            et.setHint("PIN pendamping");
            et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
            et.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            Button ok = Ui.button(this, "Izinkan 3 mnt", false);
            ok.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            ok.setOnClickListener(x -> {
                if (pin.equals(et.getText().toString().trim())) {
                    Store.allowUninstall(this, 3 * 60_000L);
                    Store.log(this, "PIN benar: pengaturan Smart Guardian dibuka 3 menit");
                    hide();
                } else { et.setText(""); et.setError("PIN salah"); }
            });
            r.addView(et);
            r.addView(ok);
            c.addView(r);
        }

        FrameLayout root = new FrameLayout(this) {
            @Override public boolean dispatchKeyEvent(KeyEvent ev) {
                if (ev.getKeyCode() == KeyEvent.KEYCODE_BACK) { if (ev.getAction() == KeyEvent.ACTION_UP) hide(); return true; }
                return super.dispatchKeyEvent(ev);
            }
        };
        root.setBackgroundColor(Color.parseColor("#D90B1F4D"));
        root.setClickable(true);
        int m = Ui.dp(this, 20);
        int w = Math.min(getResources().getDisplayMetrics().widthPixels - 2 * m, Ui.dp(this, 420));
        root.addView(c, new FrameLayout.LayoutParams(w, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.CENTER;
        lp.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        try {
            wm.addView(root, lp);
            card = root;
        } catch (Exception ex) {
            Store.log(this, "Kartu pelindung gagal tampil");
        }
    }

    private void hide() {
        if (card != null) { try { wm.removeView(card); } catch (Exception ignored) { } }
        card = null;
    }
}
