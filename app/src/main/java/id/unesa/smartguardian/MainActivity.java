package id.unesa.smartguardian;

import android.Manifest;
import android.app.Activity;
import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public class MainActivity extends Activity {

    private LinearLayout root;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.NAVY);
    }

    @Override
    protected void onResume() {
        super.onResume();
        build();
    }

    private void build() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        root = Ui.column(this);
        int p = Ui.dp(this, 18);
        root.setPadding(p, p, p, Ui.dp(this, 40));
        sv.addView(root);
        setContentView(sv);

        // Header
        LinearLayout hero = Ui.column(this);
        hero.setBackground(Ui.gradient(this));
        hero.setPadding(p, p, p, p);
        hero.addView(Ui.text(this, "Smart Guardian", 26, Color.WHITE, true));
        hero.addView(Ui.text(this, "Intervensi bertingkat untuk regulasi diri digital", 14, Color.parseColor("#DBEAFE"), false));
        boolean on = Store.enabled(this) && allGranted();
        TextView st = Ui.text(this, on ? "● Penjaga aktif" : "○ Penjaga belum aktif", 15, Color.WHITE, true);
        st.setPadding(0, Ui.dp(this, 10), 0, 0);
        hero.addView(st);
        root.addView(hero);

        // Izin
        LinearLayout perm = Ui.card(this);
        perm.addView(Ui.text(this, "1. Izin yang dibutuhkan", 17, Ui.NAVY, true));
        perm.addView(Ui.text(this, "Semua data diolah di ponsel ini. Tidak ada rekam layar, keylogger, atau pengiriman ke server.", 13, Ui.MUTED, false));
        addPerm(perm, "Akses penggunaan aplikasi", "Untuk tahu aplikasi apa yang sedang dibuka", hasUsage(), v -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
        addPerm(perm, "Tampil di atas aplikasi lain", "Untuk kartu pilihan dan layar jeda", Settings.canDrawOverlays(this), v -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))));
        if (Build.VERSION.SDK_INT >= 33) {
            boolean n = checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
            addPerm(perm, "Notifikasi", "Untuk nudge tingkat 1", n, v -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7));
        }
        root.addView(perm);

        // Aplikasi
        LinearLayout apps = Ui.card(this);
        apps.addView(Ui.text(this, "2. Aplikasi yang ingin kamu kendalikan", 17, Ui.NAVY, true));
        int n = Store.blocked(this).size();
        apps.addView(Ui.text(this, n == 0 ? "Belum ada aplikasi dipilih." : n + " aplikasi dipilih (misalnya TikTok, Instagram, YouTube, game).", 13, Ui.MUTED, false));
        Button pick = Ui.button(this, "Pilih aplikasi", false);
        pick.setOnClickListener(v -> startActivity(new Intent(this, AppPickerActivity.class)));
        apps.addView(pick);
        root.addView(apps);

        // Kesepakatan
        LinearLayout rule = Ui.card(this);
        rule.addView(Ui.text(this, "3. Kesepakatan intervensi", 17, Ui.NAVY, true));
        boolean demo = Store.demo(this);
        long[] th = Store.thresholdsMs(this);
        rule.addView(Ui.text(this,
                "Tingkat 1 · Kesadaran: nudge lembut setelah " + th[0] / 60000 + " menit pemakaian tanpa jeda\n"
                        + "Tingkat 2 · Alternatif: tawaran jeda napas atau sesi fokus setelah " + th[1] / 60000 + " menit\n"
                        + "Tingkat 3 · Jeda disepakati: aplikasi pilihan dijeda " + Store.pauseMin(this) + " menit setelah " + th[2] / 60000 + " menit",
                13.5f, Ui.NAVY, false));
        Switch sw = new Switch(this);
        sw.setText("Mode demo (ambang 1, 2, 3 menit)");
        sw.setTextColor(Ui.NAVY);
        sw.setChecked(demo);
        sw.setPadding(0, Ui.dp(this, 10), 0, 0);
        sw.setOnCheckedChangeListener((c, v) -> { Store.setDemo(this, v); build(); });
        rule.addView(sw);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int m : new int[]{1, 5, 10, 15}) {
            Button bt = Ui.button(this, m + " mnt", Store.pauseMin(this) == m);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(Ui.dp(this, 3), Ui.dp(this, 8), Ui.dp(this, 3), 0);
            bt.setLayoutParams(lp);
            bt.setOnClickListener(v -> { Store.setPauseMin(this, m); build(); });
            row.addView(bt);
        }
        rule.addView(Ui.text(this, "Lama jeda yang disepakati:", 13, Ui.MUTED, false));
        rule.addView(row);
        root.addView(rule);

        // Start / stop
        Button go = Ui.button(this, on ? "Matikan penjaga" : "Aktifkan penjaga", !on);
        go.setOnClickListener(v -> {
            if (!on) {
                if (!allGranted()) { toastLine("Lengkapi izin di bagian 1 dulu."); return; }
                if (Store.blocked(this).isEmpty()) { toastLine("Pilih minimal satu aplikasi di bagian 2."); return; }
                Store.setEnabled(this, true);
                Intent i = new Intent(this, GuardService.class);
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
                Store.log(this, "Penjaga diaktifkan" + (Store.demo(this) ? " (mode demo)" : ""));
            } else {
                Store.setEnabled(this, false);
                stopService(new Intent(this, GuardService.class));
                Store.log(this, "Penjaga dimatikan oleh pengguna");
            }
            build();
        });
        root.addView(go);

        Button breath = Ui.button(this, "Latihan napas 1 menit (Active Calm)", false);
        breath.setOnClickListener(v -> startActivity(new Intent(this, BreathActivity.class)));
        root.addView(breath);

        // Statistik
        LinearLayout stat = Ui.card(this);
        stat.addView(Ui.text(this, "Hari ini", 17, Ui.NAVY, true));
        stat.addView(Ui.text(this,
                "Nudge: " + Store.stat(this, "nudge") + "   ·   Jeda diterima: " + Store.stat(this, "pause")
                        + "\nJeda disepakati: " + Store.stat(this, "lock") + "   ·   Latihan napas: " + Store.stat(this, "breath"),
                14, Ui.NAVY, false));
        root.addView(stat);

        LinearLayout log = Ui.card(this);
        log.addView(Ui.text(this, "Log keputusan", 17, Ui.NAVY, true));
        String lt = Store.logText(this);
        log.addView(Ui.text(this, lt.isEmpty() ? "Belum ada catatan." : lt, 12.5f, Ui.MUTED, false));
        root.addView(log);

        root.addView(Ui.text(this, "Prototipe MVP dari artikel Smart Guardian (Briliant, 2026). Versi ini memakai pola penggunaan aplikasi; integrasi smartband belum dipasang.", 11.5f, Ui.MUTED, false));
    }

    private void addPerm(LinearLayout parent, String title, String sub, boolean ok, View.OnClickListener l) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, Ui.dp(this, 10), 0, 0);
        row.addView(Ui.text(this, (ok ? "✓ " : "✕ ") + title, 15, ok ? Ui.OK : Ui.WARN, true));
        row.addView(Ui.text(this, sub, 12.5f, Ui.MUTED, false));
        if (!ok) {
            Button b = Ui.button(this, "Berikan izin", true);
            b.setOnClickListener(l);
            row.addView(b);
        }
        parent.addView(row);
    }

    private void toastLine(String s) {
        android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_LONG).show();
    }

    private boolean hasUsage() {
        AppOpsManager ops = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
        int mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), getPackageName());
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    private boolean allGranted() {
        boolean n = Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        return hasUsage() && Settings.canDrawOverlays(this) && n;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        build();
    }
}
