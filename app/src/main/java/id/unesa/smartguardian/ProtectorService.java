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

    @Override
    protected void onServiceConnected() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        Store.log(this, "Pelindung aktif");
    }

    @Override public void onInterrupt() { }

    @Override
    public void onDestroy() { hide(); super.onDestroy(); }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        keepGuardAlive();
        if (e == null || e.getPackageName() == null || card != null) return;
        String pkg = e.getPackageName().toString().toLowerCase(Locale.ROOT);
        if (pkg.equals(getPackageName()) || !isSystemScreen(pkg)) return;
        if (!protecting()) return;

        String text = screenText();
        if (!text.contains("smart guardian")) return;
        boolean hit = containsAny(text, ALWAYS) || (AdminReceiver.active(this) && containsAny(text, ADMIN)) || (Perms.all(this) && containsAny(text, PERMISSION));
        if (!hit) return;

        Store.inc(this, "protect");
        Store.log(this, "Percobaan mematikan/menghapus Smart Guardian dicegah (" + pkg + ")");
        performGlobalAction(GLOBAL_ACTION_BACK);
        performGlobalAction(GLOBAL_ACTION_HOME);
        show();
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

    private String screenText() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return "";
        StringBuilder sb = new StringBuilder();
        ArrayDeque<AccessibilityNodeInfo> q = new ArrayDeque<>();
        q.add(root);
        int n = 0;
        while (!q.isEmpty() && n < 400) {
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

        TextView ic = Ui.text(this, "🛡", 30, Color.WHITE, false);
        ic.setGravity(Gravity.CENTER);
        ic.setBackground(Ui.gradient(this, 40));
        int s = Ui.dp(this, 68);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(s, s);
        ilp.gravity = Gravity.CENTER_HORIZONTAL;
        ic.setLayoutParams(ilp);
        c.addView(ic);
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
