package id.unesa.smartguardian;

import android.app.usage.UsageEvents;

import java.util.HashSet;
import java.util.Set;

/**
 * Menentukan aplikasi yang BENAR-BENAR tampil di layar dari event sistem.
 * Aplikasi dianggap di depan hanya selama ada aktivitasnya yang masih "resumed".
 * Begitu ditutup, diminimalkan, layar dikunci, atau layar mati, hitungan berhenti,
 * jadi waktu di latar belakang tidak ikut terhitung.
 */
public class FgTracker {
    private String cur = null;
    private String cls = "";
    private final Set<String> keys = new HashSet<>();

    public String current() { return cur; }
    /** Nama aktivitas terakhir yang tampil (mis. layar konfirmasi uninstall). */
    public String currentClass() { return cur == null ? "" : cls; }

    public void feed(UsageEvents.Event e) {
        int t = e.getEventType();
        String pkg = e.getPackageName();
        String key = pkg + "/" + (e.getClassName() == null ? "" : e.getClassName());
        if (t == 1 /* ACTIVITY_RESUMED */) {
            if (!pkg.equals(cur)) { keys.clear(); cur = pkg; }
            keys.add(key);
            cls = e.getClassName() == null ? "" : e.getClassName();
        } else if (t == 2 /* ACTIVITY_PAUSED */ || t == 23 /* ACTIVITY_STOPPED */) {
            if (pkg.equals(cur)) {
                keys.remove(key);
                if (keys.isEmpty()) cur = null;
            }
        } else if (t == 16 /* SCREEN_NON_INTERACTIVE */ || t == 17 /* KEYGUARD_SHOWN */
                || t == 26 /* DEVICE_SHUTDOWN */ || t == 27 /* DEVICE_STARTUP */) {
            keys.clear();
            cur = null;
        }
    }
}
