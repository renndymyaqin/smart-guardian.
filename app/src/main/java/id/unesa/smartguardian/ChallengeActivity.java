package id.unesa.smartguardian;

import android.Manifest;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

/**
 * Tantangan di luar digital dengan pengatur waktu (mis. jalan kaki 10 menit).
 * Selama tantangan berjalan, aplikasi berbatas dan media sosial dikunci oleh penjaga.
 * Untuk jalan kaki, langkah dihitung dengan sensor langkah bila tersedia.
 */
public class ChallengeActivity extends Activity implements SensorEventListener {

    /** {id, ikon, judul, keterangan, menit, xp} */
    static final Object[][] LIST = {
            {"walk", "🚶", "Jalan kaki 10 menit", "Keliling rumah, kompleks, atau halaman sekolah tanpa membuka HP. Langkahmu dihitung otomatis.", 10, 50},
            {"stretch", "🤸", "Peregangan & minum air", "Regangkan leher, bahu, punggung, lalu minum segelas air. Mata ikut istirahat dari layar.", 5, 25},
            {"read", "📖", "Baca buku cetak", "Baca buku atau catatan pelajaran di kertas. Tulis satu hal baru yang kamu pelajari.", 15, 50},
            {"help", "🏠", "Bantu di rumah", "Rapikan kamar, cuci piring, atau bantu orang tua. Kebaikan kecil juga latihan fokus.", 10, 40},
            {"talk", "💬", "Ngobrol langsung", "Ngobrol tatap muka dengan keluarga atau teman. Tanyakan kabar dan cerita harinya.", 10, 40},
            {"draw", "✏️", "Menggambar / menulis tangan", "Gambar benda di sekitarmu atau tulis jurnal di buku tulis.", 15, 45},
            {"sky", "🌤", "Lima hal di sekitarmu", "Duduk di luar, amati 5 hal yang kamu lihat, 4 yang kamu dengar, 3 yang bisa disentuh.", 5, 25},
            {"quest", "🧭", "Curiosity quest", null, 20, 60},
            {"demo", "⏱", "Uji coba 1 menit (mode demo)", "Versi singkat untuk presentasi.", 1, 10}
    };

    private final Handler h = new Handler(Looper.getMainLooper());
    private ScrollView sv;
    private TextView timer, stepsTv;
    private LinearLayout barBox;
    private SensorManager sm;
    private float stepBase = -1;
    private int steps = 0;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.NAVY);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (complete(this)) { done(Store.p(this).getString("chLast", "")); return; }
        if (Store.chRunning(this)) running(); else list();
    }

    @Override
    protected void onPause() {
        super.onPause();
        h.removeCallbacksAndMessages(null);
        if (sm != null) sm.unregisterListener(this);
    }

    static Object[] find(String id) {
        for (Object[] o : LIST) if (o[0].equals(id)) return o;
        return LIST[0];
    }

    private String desc(Object[] o) {
        return o[3] != null ? (String) o[3] : Archetype.offlineQuest(Store.riasec(this));
    }

    // ---------------- daftar tantangan ----------------
    private void list() {
        LinearLayout c = page();
        c.addView(Ui.text(this, "Tantangan Offline", 26, Ui.NAVY, true));
        c.addView(Ui.text(this, "Pilih satu kegiatan di luar layar. Selama waktu berjalan, media sosial dan aplikasi berbatas dikunci supaya kamu benar-benar lepas dari HP.", 14, Ui.MUTED, false));
        int doneToday = Store.stat(this, "offline");
        if (doneToday > 0) c.addView(Ui.text(this, "✓ " + doneToday + " tantangan selesai hari ini", 14, Ui.OK, true));
        for (Object[] o : LIST) {
            if (o[0].equals("demo") && !Store.demo(this)) continue;
            LinearLayout k = Ui.card(this);
            LinearLayout r = Ui.row(this);
            TextView t = Ui.text(this, o[1] + "  " + o[2], 16, Ui.NAVY, true);
            t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            r.addView(t);
            r.addView(Ui.text(this, o[4] + " mnt", 13, Ui.BLUE, true));
            k.addView(r);
            k.addView(Ui.text(this, desc(o), 13.5f, Ui.MUTED, false));
            k.addView(Ui.text(this, "+" + o[5] + " XP", 12.5f, Ui.BLUE, true));
            Button go = Ui.button(this, "Mulai " + o[4] + " menit", o[0].equals("walk"));
            go.setOnClickListener(v -> start((String) o[0]));
            k.addView(go);
            c.addView(k);
        }
        Button back = Ui.button(this, "Kembali", false);
        back.setOnClickListener(v -> finish());
        c.addView(back);
        sv.removeAllViews();
        sv.addView(c);
    }

    private void start(String id) {
        Object[] o = find(id);
        if (id.equals("walk") && Build.VERSION.SDK_INT >= 29
                && checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION}, 11);
        }
        Store.startChallenge(this, id, ((int) o[4]) * 60_000L);
        Store.p(this).edit().putFloat("chStepBase", -1f).putInt("chSteps", 0).apply();
        Store.log(this, "Tantangan offline dimulai: " + o[2]);
        stepBase = -1; steps = 0;
        running();
    }

    @Override
    public void onRequestPermissionsResult(int rc, String[] p, int[] g) {
        super.onRequestPermissionsResult(rc, p, g);
        if (Store.chRunning(this)) running();
    }

    // ---------------- tantangan berjalan ----------------
    private void running() {
        Object[] o = find(Store.chId(this));
        LinearLayout c = page();
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView ic = Ui.text(this, (String) o[1], 44, Color.WHITE, false);
        ic.setGravity(Gravity.CENTER);
        ic.setBackground(Ui.gradient(this, 60));
        int s = Ui.dp(this, 110);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(s, s);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        lp.topMargin = Ui.dp(this, 20);
        ic.setLayoutParams(lp);
        c.addView(ic);
        TextView t = Ui.text(this, (String) o[2], 22, Ui.NAVY, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(this, 14), 0, 0);
        c.addView(t);
        TextView d = Ui.text(this, desc(o), 14, Ui.MUTED, false);
        d.setGravity(Gravity.CENTER);
        c.addView(d);

        timer = Ui.text(this, "", 56, Ui.BLUE, true);
        timer.setGravity(Gravity.CENTER);
        timer.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 4));
        c.addView(timer);
        barBox = Ui.column(this);
        barBox.setLayoutParams(Ui.fullW(this, 4));
        c.addView(barBox);

        stepsTv = Ui.text(this, "", 16, Ui.NAVY, true);
        stepsTv.setGravity(Gravity.CENTER);
        stepsTv.setPadding(0, Ui.dp(this, 12), 0, 0);
        c.addView(stepsTv);
        if (o[0].equals("walk")) startSteps();

        LinearLayout tip = Ui.card(this);
        tip.addView(Ui.text(this, "Selama tantangan", 14, Ui.BLUE, true));
        tip.addView(Ui.text(this, "Media sosial dan aplikasi berbatas dikunci sampai waktu habis. Taruh HP di saku, nanti HP bergetar saat selesai.", 13.5f, Ui.MUTED, false));
        c.addView(tip);

        Button stop = Ui.button(this, "Batalkan tantangan (tekan lama)", false);
        stop.setOnClickListener(v -> Toast.makeText(this, "Tekan lama untuk membatalkan", Toast.LENGTH_SHORT).show());
        stop.setOnLongClickListener(v -> {
            Store.log(this, "Tantangan offline dibatalkan: " + o[2]);
            Store.stopChallenge(this);
            h.removeCallbacksAndMessages(null);
            if (sm != null) sm.unregisterListener(this);
            list();
            return true;
        });
        c.addView(stop);
        sv.removeAllViews();
        sv.addView(c);
        tick();
    }

    private void tick() {
        if (complete(this)) { done(Store.chId(this).isEmpty() ? Store.p(this).getString("chLast", "") : Store.chId(this)); return; }
        long left = Math.max(0, Store.chEnd(this) - System.currentTimeMillis());
        long total = Math.max(1, Store.chEnd(this) - Store.chStart(this));
        timer.setText(String.format(Locale.US, "%02d:%02d", left / 60000, (left / 1000) % 60));
        barBox.removeAllViews();
        barBox.addView(Ui.bar(this, 1f - left / (float) total, Ui.BLUE));
        h.postDelayed(this::tick, 1000);
    }

    private void startSteps() {
        if (Build.VERSION.SDK_INT >= 29 && checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
            stepsTv.setText("Izinkan \"Aktivitas fisik\" untuk menghitung langkah");
            return;
        }
        sm = (SensorManager) getSystemService(SENSOR_SERVICE);
        Sensor st = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        if (st == null) { stepsTv.setText("HP ini tidak punya sensor langkah, tetap jalan ya!"); return; }
        stepBase = Store.p(this).getFloat("chStepBase", -1f);
        steps = Store.p(this).getInt("chSteps", 0);
        stepsTv.setText("👣 " + steps + " langkah");
        sm.registerListener(this, st, SensorManager.SENSOR_DELAY_UI);
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        float v = e.values[0];
        if (stepBase < 0) { stepBase = v - steps; Store.p(this).edit().putFloat("chStepBase", stepBase).apply(); }
        steps = (int) (v - stepBase);
        Store.p(this).edit().putInt("chSteps", steps).apply();
        if (stepsTv != null) stepsTv.setText("👣 " + steps + " langkah");
    }

    @Override public void onAccuracyChanged(Sensor s, int a) { }

    // ---------------- selesai ----------------
    /** Mencatat tantangan yang waktunya sudah habis (sekali saja). Dipanggil juga oleh penjaga. */
    static boolean complete(Context c) {
        String id = Store.chId(c);
        if (id.isEmpty() || System.currentTimeMillis() < Store.chEnd(c)) return false;
        Object[] o = find(id);
        Store.stopChallenge(c);
        Store.p(c).edit().putString("chLast", id).putBoolean("off" + Store.today(), true).apply();
        Store.inc(c, "offline");
        Store.addXp(c, (int) o[5]);
        int st = Store.p(c).getInt("chSteps", 0);
        Store.log(c, "Tantangan offline selesai: " + o[2] + (id.equals("walk") && st > 0 ? " (" + st + " langkah)" : "") + " +" + o[5] + " XP");
        notifyDone(c, (String) o[2]);
        return true;
    }

    private static void notifyDone(Context c, String title) {
        try {
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel("sg_done", "Tantangan selesai", NotificationManager.IMPORTANCE_HIGH));
            PendingIntent pi = PendingIntent.getActivity(c, 2, new Intent(c, ChallengeActivity.class), PendingIntent.FLAG_IMMUTABLE);
            nm.notify(3, new Notification.Builder(c, "sg_done").setSmallIcon(R.drawable.ic_launcher)
                    .setContentTitle("Tantangan selesai! 🎉").setContentText(title + " berhasil. Media sosial dibuka kembali.")
                    .setContentIntent(pi).setAutoCancel(true).build());
        } catch (Exception ignored) { }
    }

    private void done(String id) {
        if (sm != null) sm.unregisterListener(this);
        h.removeCallbacksAndMessages(null);
        Object[] o = find(id);
        LinearLayout c = page();
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView big = Ui.text(this, "🎉", 64, Ui.NAVY, false);
        big.setGravity(Gravity.CENTER);
        big.setPadding(0, Ui.dp(this, 30), 0, 0);
        c.addView(big);
        TextView t = Ui.text(this, "Tantangan selesai!", 26, Ui.NAVY, true);
        t.setGravity(Gravity.CENTER);
        c.addView(t);
        int st = Store.p(this).getInt("chSteps", 0);
        TextView d = Ui.text(this, o[2] + " berhasil kamu lakukan" + (id.equals("walk") && st > 0 ? " dengan " + st + " langkah" : "") + ". +" + o[5] + " XP", 15, Ui.MUTED, false);
        d.setGravity(Gravity.CENTER);
        c.addView(d);
        LinearLayout q = Ui.blueCard(this);
        q.addView(Ui.text(this, "Kendali diri itu seperti otot: makin sering dilatih, makin kuat.", 15, Color.WHITE, true));
        c.addView(q);
        Button j = Ui.button(this, "Tulis refleksi di jurnal", true);
        j.setOnClickListener(v -> { startActivity(new Intent(this, JournalActivity.class)); finish(); });
        c.addView(j);
        Button more = Ui.button(this, "Tantangan lain", false);
        more.setOnClickListener(v -> list());
        c.addView(more);
        Button home = Ui.button(this, "Ke beranda", false);
        home.setOnClickListener(v -> { startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)); finish(); });
        c.addView(home);
        sv.removeAllViews();
        sv.addView(c);
    }

    private LinearLayout page() {
        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 24), p, Ui.dp(this, 40));
        c.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        return c;
    }

    static void open(Context c) {
        c.startActivity(new Intent(c, ChallengeActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }
}
