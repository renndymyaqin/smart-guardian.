package id.unesa.smartguardian;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Menyalakan kembali penjaga setelah HP dinyalakan ulang. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) return;
        if (Store.enabled(c) && Perms.all(c)) {
            try { c.startForegroundService(new Intent(c, GuardService.class)); }
            catch (Exception e) { Store.log(c, "Gagal menyalakan penjaga saat boot"); }
        }
    }
}
