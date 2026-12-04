package id.unesa.smartguardian;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.content.Intent;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

/**
 * Reset akun: menghapus semua data Smart Guardian di HP ini lalu memulai dari awal (splash → onboarding).
 * Dijaga PIN pendamping (atau PIN akun pengguna) supaya reset tidak dipakai untuk menghapus batas diam-diam.
 */
public final class AccountReset {
    private AccountReset() {}

    /** @param verified true bila pemanggil sudah memverifikasi PIN (mis. dasbor orang tua). */
    public static void start(Activity a, boolean verified) {
        String guardPin = Store.pin(a);
        String userPin = Roles.pin(a, Roles.USER);
        String need = verified ? "" : !guardPin.isEmpty() ? guardPin : userPin;
        if (need.isEmpty()) { confirm(a); return; }
        EditText e = new EditText(a);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        e.setHint("PIN");
        new AlertDialog.Builder(a)
                .setTitle(!guardPin.isEmpty() ? "PIN pendamping dibutuhkan" : "Masukkan PIN akunmu")
                .setMessage("Reset akan menghapus semua aturan dan batas. Karena itu, reset harus disetujui pemegang PIN.")
                .setView(e)
                .setPositiveButton("Lanjut", (d, w) -> {
                    if (e.getText().toString().trim().equals(need)) confirm(a);
                    else Toast.makeText(a, "PIN salah", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Batal", null).show();
    }

    private static void confirm(Activity a) {
        LinearLayout box = Ui.column(a);
        int p = Ui.dp(a, 20);
        box.setPadding(p, Ui.dp(a, 4), p, 0);
        box.addView(Ui.text(a, "Yang akan dihapus dari HP ini:\n• profil, hasil RIASEC, dan level\n• batas aplikasi, aturan, dan filter\n• jurnal, rencana, habit, dan riwayat\n• akun orang tua/guru dan semua PIN\n• data detak jantung\n\nKetik RESET untuk melanjutkan.", 14, Ui.NAVY, false));
        EditText e = new EditText(a);
        e.setHint("RESET");
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        box.addView(e);
        new AlertDialog.Builder(a)
                .setTitle("Reset akun & mulai dari awal?")
                .setView(box)
                .setPositiveButton("Reset", (d, w) -> {
                    if (!e.getText().toString().trim().equalsIgnoreCase("RESET")) { Toast.makeText(a, "Ketik RESET untuk mengonfirmasi", Toast.LENGTH_SHORT).show(); return; }
                    wipe(a);
                })
                .setNegativeButton("Batal", null).show();
    }

    static void wipe(Activity a) {
        Context c = a.getApplicationContext();
        try { c.stopService(new Intent(c, GuardService.class)); } catch (Exception ignored) {}
        try { HeartRate.stop(); } catch (Exception ignored) {}
        try {
            DevicePolicyManager dpm = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
            if (dpm != null && AdminReceiver.active(c)) dpm.removeActiveAdmin(AdminReceiver.name(c));
        } catch (Exception ignored) {}
        Store.p(c).edit().clear().commit();
        Toast.makeText(c, "Akun direset. Selamat memulai dari awal!", Toast.LENGTH_LONG).show();
        Intent i = new Intent(c, SplashActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        a.startActivity(i);
        a.finishAffinity();
    }
}
