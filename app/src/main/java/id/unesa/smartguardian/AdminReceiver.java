package id.unesa.smartguardian;

import android.app.admin.DeviceAdminReceiver;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

/**
 * Perlindungan uninstall. Selama "admin perangkat" ini aktif, Android menolak
 * menghapus Smart Guardian. Tidak ada kebijakan lain yang dipakai (tidak mengunci,
 * tidak menghapus data, tidak membaca apa pun).
 */
public class AdminReceiver extends DeviceAdminReceiver {

    public static ComponentName name(Context c) { return new ComponentName(c, AdminReceiver.class); }

    public static boolean active(Context c) {
        DevicePolicyManager dpm = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
        return dpm != null && dpm.isAdminActive(name(c));
    }

    public static Intent request(Context c) {
        return new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, name(c))
                .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        "Aktifkan agar Smart Guardian tidak bisa dihapus diam-diam saat aturan pemakaian sedang berjalan. "
                                + "Untuk menghapus aplikasi, matikan dulu perlindungan di menu Aturan pemakaian (perlu PIN pendamping).");
    }

    /** Dipanggil dari menu Aturan (sudah lewat PIN). */
    public static void remove(Context c) {
        DevicePolicyManager dpm = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
        Store.allowUninstall(c, 10 * 60_000L);
        if (dpm != null && active(c)) dpm.removeActiveAdmin(name(c));
    }

    @Override
    public CharSequence onDisableRequested(Context c, Intent i) {
        return "Smart Guardian sedang menjaga aturan pemakaian yang sudah disepakati. "
                + "Mematikan perlindungan sebaiknya lewat menu Aturan pemakaian dengan PIN pendamping.";
    }

    @Override public void onEnabled(Context c, Intent i) { Store.log(c, "Perlindungan uninstall diaktifkan"); }
    @Override public void onDisabled(Context c, Intent i) { Store.log(c, "Perlindungan uninstall dimatikan"); }
}
