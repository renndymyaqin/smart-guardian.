package id.unesa.smartguardian;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Menyalakan lagi penjaga setelah ponsel restart, bila sebelumnya aktif. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()) && Store.enabled(c)) {
            try {
                c.startForegroundService(new Intent(c, GuardService.class));
            } catch (Exception ignored) {
                // Beberapa vendor membatasi start dari boot; pengguna bisa membuka aplikasi untuk mengaktifkan lagi.
            }
        }
    }
}
