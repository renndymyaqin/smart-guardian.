package id.unesa.smartguardian;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;

/** Pemeriksaan dan permintaan izin. */
public final class Perms {
    private Perms() {}

    public static boolean overlay(Context c) { return Settings.canDrawOverlays(c); }
    public static boolean notif(Context c) {
        return Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }
    public static boolean all(Context c) { return Usage.granted(c) && overlay(c) && notif(c); }

    /** Menambahkan daftar izin beserta tombolnya ke wadah. */
    public static void addList(Activity a, LinearLayout parent) {
        row(a, parent, "Akses penggunaan aplikasi", "Untuk mengetahui aplikasi yang sedang dibuka dan menghitung batas harian.", Usage.granted(a),
                () -> a.startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
        row(a, parent, "Tampil di atas aplikasi lain", "Untuk kartu pengingat di tengah layar dan layar jeda.", overlay(a),
                () -> a.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + a.getPackageName()))));
        if (Build.VERSION.SDK_INT >= 33) {
            row(a, parent, "Notifikasi", "Untuk status penjaga dan pengingat cadangan.", notif(a),
                    () -> a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7));
        }
        addProtection(a, parent);
    }

    /** Perlindungan uninstall (admin perangkat) — dianjurkan, tidak wajib. */
    public static void addProtection(Activity a, LinearLayout parent) {
        row(a, parent, "Perlindungan uninstall", "Mencegah Smart Guardian dihapus atau dimatikan diam-diam. Menghapusnya harus lewat PIN pendamping.",
                AdminReceiver.active(a), () -> a.startActivity(AdminReceiver.request(a)));
        row(a, parent, "Pelindung (Aksesibilitas)", "Mencegah Paksa berhenti, uninstall, dan pencabutan izin tanpa PIN, serta menyalakan ulang penjaga bila dimatikan sistem. Di menu Aksesibilitas pilih \"Pelindung Smart Guardian\" → Aktifkan.",
                ProtectorService.active(a), () -> a.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
    }

    private static void row(Activity a, LinearLayout parent, String title, String sub, boolean ok, Runnable act) {
        LinearLayout r = Ui.card(a);
        r.addView(Ui.text(a, (ok ? "✓  " : "•  ") + title, 15, ok ? Ui.OK : Ui.NAVY, true));
        r.addView(Ui.text(a, sub, 13, Ui.MUTED, false));
        if (!ok) {
            Button b = Ui.button(a, "Berikan izin", true);
            b.setOnClickListener(v -> act.run());
            r.addView(b);
        }
        parent.addView(r);
    }
}
