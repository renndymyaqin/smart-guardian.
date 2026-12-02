package id.unesa.smartguardian;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Set;

/**
 * Mesin intervensi bertingkat Smart Guardian.
 * Pemicu utama: pemakaian aplikasi pilihan tanpa jeda (pola penggunaan).
 * Tingkat 1 nudge, tingkat 2 tawaran alternatif, tingkat 3 jeda yang sudah disepakati.
 */
public class GuardService extends Service {

    private static final String CH_RUN = "sg_run", CH_NUDGE = "sg_nudge";
    private static final long TICK = 2000L, RESET_GAP = 120_000L;

    private final Handler h = new Handler(Looper.getMainLooper());
    private UsageStatsManager usm;
    private WindowManager wm;
    private String fg = null;
    private long lastQuery = 0, lastTick = 0, contMs = 0, lastDistract = 0, lockUntil = 0;
    private int level = 0;
    private View card, block;
    private TextView blockTimer;

    @Override
    public void onCreate() {
        super.onCreate();
        usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CH_RUN, "Penjaga aktif", NotificationManager.IMPORTANCE_MIN));
        NotificationChannel nudge = new NotificationChannel(CH_NUDGE, "Nudge Smart Guardian", NotificationManager.IMPORTANCE_HIGH);
        nudge.enableVibration(true);
        nm.createNotificationChannel(nudge);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notification n = new Notification.Builder(this, CH_RUN)
                .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
                .setContentTitle("Smart Guardian aktif")
                .setContentText("Memantau aplikasi yang kamu pilih. Data tetap di ponsel.")
                .setContentIntent(openApp())
                .setOngoing(true)
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, n);
        }
        lastQuery = System.currentTimeMillis() - 60_000L;
        lastTick = System.currentTimeMillis();
        h.removeCallbacks(loop);
        h.post(loop);
        return START_STICKY;
    }

    private final Runnable loop = new Runnable() {
        @Override
        public void run() {
            try { step(); } catch (Exception ignored) { }
            h.postDelayed(this, TICK);
        }
    };

    private void step() {
        long now = System.currentTimeMillis();
        long dt = Math.min(now - lastTick, 10_000L);
        lastTick = now;
        updateForeground(now);

        PowerManager pmgr = (PowerManager) getSystemService(Context.POWER_SERVICE);
        boolean screenOn = pmgr.isInteractive();
        Set<String> blocked = Store.blocked(this);
        boolean distracting = screenOn && fg != null && blocked.contains(fg);

        // Tingkat 3 sedang berlaku
        if (lockUntil > now) {
            if (distracting) showBlock(now); else hideBlock();
            return;
        } else if (level == 3) {
            hideBlock();
            level = 0;
            contMs = 0;
            Store.log(this, "Jeda selesai. Hitungan pemakaian di-reset.");
        }

        if (distracting) {
            contMs += dt;
            lastDistract = now;
        } else if (now - lastDistract > RESET_GAP && contMs > 0) {
            if (level > 0) Store.log(this, "Pengguna berhenti sendiri. Tingkat kembali ke 0.");
            contMs = 0;
            level = 0;
            hideCard();
        }

        long[] th = Store.thresholdsMs(this);
        if (!distracting) return;
        if (contMs >= th[2] && level < 3) {
            level = 3;
            lockUntil = now + Store.pauseMin(this) * 60_000L;
            hideCard();
            Store.inc(this, "lock");
            Store.log(this, "Tingkat 3: " + label(fg) + " dipakai " + contMs / 60000 + " mnt. Jeda " + Store.pauseMin(this) + " mnt sesuai kesepakatan.");
            showBlock(now);
        } else if (contMs >= th[1] && level < 2) {
            level = 2;
            Store.log(this, "Tingkat 2: nudge dilewati, tawarkan alternatif.");
            showCard();
        } else if (contMs >= th[0] && level < 1) {
            level = 1;
            Store.inc(this, "nudge");
            Store.log(this, "Tingkat 1: nudge setelah " + contMs / 60000 + " mnt di " + label(fg) + ".");
            nudge();
        }
    }

    private void updateForeground(long now) {
        UsageEvents ev = usm.queryEvents(lastQuery, now);
        UsageEvents.Event e = new UsageEvents.Event();
        while (ev.hasNextEvent()) {
            ev.getNextEvent(e);
            if (e.getEventType() == UsageEvents.Event.MOVE_TO_FOREGROUND) fg = e.getPackageName();
        }
        lastQuery = now - 1000L;
    }

    private String label(String pkg) {
        try {
            return String.valueOf(getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg, 0)));
        } catch (Exception e) {
            return pkg;
        }
    }

    // ---------- Tingkat 1 ----------
    private void nudge() {
        Notification n = new Notification.Builder(this, CH_NUDGE)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Mau ambil napas sebentar?")
                .setContentText("Kamu sudah " + contMs / 60000 + " menit tanpa jeda. Keputusan tetap di tanganmu.")
                .setContentIntent(PendingIntent.getActivity(this, 2, new Intent(this, BreathActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE))
                .setAutoCancel(true)
                .build();
        getSystemService(NotificationManager.class).notify(2, n);
        vibrate(new long[]{0, 120, 120, 120});
    }

    private void vibrate(long[] pattern) {
        Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (v != null && v.hasVibrator()) v.vibrate(VibrationEffect.createWaveform(pattern, -1));
    }

    // ---------- Tingkat 2 ----------
    private void showCard() {
        if (card != null || !Settings.canDrawOverlays(this)) return;
        LinearLayout l = Ui.column(this);
        l.setBackground(Ui.round(Color.WHITE, Ui.dp(this, 24)));
        int p = Ui.dp(this, 18);
        l.setPadding(p, p, p, p);
        l.setElevation(Ui.dp(this, 12));
        l.addView(Ui.text(this, "Mau ganti ritme sebentar?", 19, Ui.NAVY, true));
        l.addView(Ui.text(this, "Kamu sudah " + contMs / 60000 + " menit di " + label(fg) + ". Pilih yang paling cocok.", 14, Ui.MUTED, false));
        Button calm = Ui.button(this, "Jeda napas 1 menit", true);
        calm.setOnClickListener(v -> {
            accepted("jeda napas");
            startActivity(new Intent(this, BreathActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        });
        Button focus = Ui.button(this, "Kembali ke tugas (ke layar utama)", false);
        focus.setOnClickListener(v -> { accepted("kembali ke tugas"); goHome(); });
        Button later = Ui.button(this, "Nanti saja", false);
        later.setOnClickListener(v -> { Store.log(this, "Tingkat 2: pengguna memilih nanti. Otonomi dihargai."); hideCard(); });
        l.addView(calm);
        l.addView(focus);
        l.addView(later);

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.BOTTOM;
        lp.x = 0;
        lp.y = Ui.dp(this, 24);
        lp.horizontalMargin = 0.04f;
        card = l;
        wm.addView(card, lp);
        vibrate(new long[]{0, 200});
    }

    private void accepted(String what) {
        Store.inc(this, "pause");
        Store.log(this, "Tingkat 2: pengguna memilih " + what + ".");
        contMs = 0;
        level = 0;
        hideCard();
    }

    private void hideCard() {
        if (card != null) { try { wm.removeView(card); } catch (Exception ignored) { } card = null; }
    }

    // ---------- Tingkat 3 ----------
    private void showBlock(long now) {
        if (!Settings.canDrawOverlays(this)) { goHome(); return; }
        long left = Math.max(0, (lockUntil - now) / 1000);
        String t = String.format(java.util.Locale.US, "%d:%02d", left / 60, left % 60);
        if (block != null) { blockTimer.setText(t); return; }

        LinearLayout l = Ui.column(this);
        l.setGravity(Gravity.CENTER);
        l.setBackground(Ui.gradient(this));
        int p = Ui.dp(this, 28);
        l.setPadding(p, p, p, p);
        TextView tag = Ui.text(this, "JEDA YANG SUDAH KAMU SEPAKATI", 12, Color.parseColor("#BAE6FD"), true);
        tag.setGravity(Gravity.CENTER);
        l.addView(tag);
        TextView title = Ui.text(this, "Saatnya rehat sejenak", 26, Color.WHITE, true);
        title.setGravity(Gravity.CENTER);
        l.addView(title);
        blockTimer = Ui.text(this, t, 56, Color.WHITE, true);
        blockTimer.setGravity(Gravity.CENTER);
        l.addView(blockTimer);
        TextView sub = Ui.text(this, label(fg) + " dijeda sampai waktu habis. Telepon, pesan, dan aplikasi lain tetap bisa dipakai.", 14, Color.parseColor("#DBEAFE"), false);
        sub.setGravity(Gravity.CENTER);
        l.addView(sub);
        Button breath = Ui.button(this, "Latihan napas", true);
        breath.setBackground(Ui.round(Color.WHITE, Ui.dp(this, 16)));
        breath.setTextColor(Ui.BLUE);
        breath.setOnClickListener(v -> { hideBlock(); startActivity(new Intent(this, BreathActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); });
        Button home = Ui.button(this, "Ke layar utama", false);
        home.setOnClickListener(v -> { hideBlock(); goHome(); });
        Button sos = Ui.button(this, "Buka darurat (tahan lama)", false);
        sos.setAlpha(0.8f);
        sos.setOnClickListener(v -> sos.setText("Tahan tombol ini untuk membuka"));
        sos.setOnLongClickListener(v -> {
            lockUntil = 0;
            level = 0;
            contMs = 0;
            Store.log(this, "Jeda dibuka darurat oleh pengguna.");
            hideBlock();
            return true;
        });
        l.addView(breath);
        l.addView(home);
        l.addView(sos);

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.OPAQUE);
        block = l;
        wm.addView(block, lp);
    }

    private void hideBlock() {
        if (block != null) { try { wm.removeView(block); } catch (Exception ignored) { } block = null; blockTimer = null; }
    }

    private void goHome() {
        startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private PendingIntent openApp() {
        return PendingIntent.getActivity(this, 1, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
    }

    @Override
    public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        hideCard();
        hideBlock();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
