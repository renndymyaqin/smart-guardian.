package id.unesa.smartguardian;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Layar menghubungkan smartband pasaran + ringkasan detak jantung milik pengguna sendiri. */
public class SmartbandActivity extends Activity implements HeartRate.Listener {
    private static final int RC_BLE = 41, RC_HC = 42, RC_ACT = 43, RC_BT_ON = 44;
    private static final int ROSE = Color.parseColor("#F43F5E");

    private ScrollView sv;
    private TextView bpmTv, heartTv, statusTv, restTv;
    private LinearLayout results;
    private Button scanBtn;
    private boolean showAll;
    private final Set<String> seen = new HashSet<>();
    private final Handler h = new Handler(Looper.getMainLooper());
    private int beatMs = 0;

    public static void open(Context c) { c.startActivity(new Intent(c, SmartbandActivity.class)); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.NAVY);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        setContentView(sv);
    }

    @Override protected void onResume() {
        super.onResume();
        if (HeartRate.enabled(this)) HeartRate.start(this);
        render();
        HeartRate.listen(this);
        h.post(beat);
    }

    @Override protected void onPause() {
        super.onPause();
        HeartRate.unlisten(this);
        HeartRate.stopScan(this);
        h.removeCallbacksAndMessages(null);
        // koneksi tetap dijaga oleh GuardService bila penjaga aktif
        if (!Store.enabled(this)) HeartRate.stop();
    }

    @Override public void onHeart(int bpm, String status) {
        if (bpmTv == null) return;
        bpmTv.setText(bpm > 0 ? String.valueOf(bpm) : "--");
        statusTv.setText(status);
        beatMs = bpm > 0 ? 60_000 / bpm : 0;
        int rest = HeartRate.resting(this);
        restTv.setText(rest > 0
                ? "Detak istirahatmu ±" + rest + " bpm · ambang sinyal " + HeartRate.threshold(rest) + " bpm" + (HeartRate.elevated(this) ? "  ·  sedang di atas ambang" : "")
                : "Detak istirahat pribadimu dihitung setelah ±10 menit data terkumpul.");
    }

    private final Runnable beat = new Runnable() {
        @Override public void run() {
            if (heartTv != null && beatMs > 0) {
                heartTv.animate().scaleX(1.25f).scaleY(1.25f).setDuration(110)
                        .withEndAction(() -> heartTv.animate().scaleX(1f).scaleY(1f).setDuration(220).start()).start();
            }
            h.postDelayed(this, beatMs > 0 ? beatMs : 1000);
        }
    };

    // ------------------------------------------------------------------ tampilan

    private LinearLayout page() {
        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 24), p, Ui.dp(this, 40));
        c.setLayoutParams(new FrameLayout.LayoutParams(-1, -2));
        return c;
    }

    private void render() {
        LinearLayout c = page();
        c.addView(Ui.hero(this, "Smartband & Detak Jantung",
                "Pakai smartband yang sudah kamu punya. Detak jantung hanya sinyal pendukung, bukan penentu.", R.drawable.il_band, true));

        // ---- kartu detak waktu nyata
        LinearLayout live = Ui.blueCard(this);
        LinearLayout r = Ui.row(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        heartTv = Ui.text(this, "♥", 44, ROSE, true);
        r.addView(heartTv);
        LinearLayout col = Ui.column(this);
        col.setPadding(Ui.dp(this, 16), 0, 0, 0);
        LinearLayout num = Ui.row(this);
        num.setGravity(Gravity.BOTTOM);
        bpmTv = Ui.text(this, "--", 44, Color.WHITE, true);
        num.addView(bpmTv);
        TextView unit = Ui.text(this, "  bpm", 16, Color.parseColor("#BFDBFE"), true);
        unit.setPadding(0, 0, 0, Ui.dp(this, 8));
        num.addView(unit);
        col.addView(num);
        statusTv = Ui.text(this, HeartRate.status(), 13, Color.parseColor("#DBEAFE"), false);
        col.addView(statusTv);
        r.addView(col);
        live.addView(r);
        restTv = Ui.text(this, "", 12.5f, Color.parseColor("#BFDBFE"), false);
        restTv.setPadding(0, Ui.dp(this, 10), 0, 0);
        live.addView(restTv);
        int[] sum = HeartRate.todaySummary(this);
        if (sum[1] > 0) {
            live.addView(new Spark(this, HeartRate.minutes(this, Store.today()), HeartRate.resting(this)), new LinearLayout.LayoutParams(-1, Ui.dp(this, 90)));
            live.addView(Ui.text(this, "Hari ini: rata-rata " + sum[0] + " bpm · tertinggi " + sum[2] + " bpm · " + sum[1] + " menit tercatat", 12.5f, Color.WHITE, false));
        }
        c.addView(live);

        // ---- jalur 1: Bluetooth
        c.addView(Ui.label(this, "1 · BLUETOOTH (WAKTU NYATA)"));
        LinearLayout bt = Ui.card(this);
        if (!HeartRate.device(this).isEmpty()) {
            bt.addView(Ui.dot(this, Ui.OK, "Tersimpan: " + HeartRate.deviceName(this), 15, Ui.NAVY, true));
            Button lepas = Ui.button(this, "Lepas smartband ini", false);
            lepas.setOnClickListener(v -> { HeartRate.forget(this); render(); });
            bt.addView(lepas);
        } else {
            bt.addView(Ui.text(this, "Nyalakan dulu fitur berbagi/siarkan detak jantung di aplikasi bawaan band (panduan di bawah), lalu pindai.", 13.5f, Ui.MUTED, false));
        }
        scanBtn = Ui.button(this, "Pindai smartband", true);
        scanBtn.setOnClickListener(v -> scan());
        bt.addView(scanBtn);
        Switch all = new Switch(this);
        all.setText("Tampilkan semua perangkat Bluetooth di sekitar");
        all.setTextColor(Ui.MUTED);
        all.setChecked(showAll);
        all.setOnCheckedChangeListener((x, on) -> showAll = on);
        bt.addView(all);
        results = Ui.column(this);
        bt.addView(results);
        c.addView(bt);

        // ---- jalur 2: Health Connect
        c.addView(Ui.label(this, "2 · HEALTH CONNECT (ANDROID 14+)"));
        LinearLayout hc = Ui.card(this);
        if (!HeartRate.hcAvailable()) {
            hc.addView(Ui.text(this, "HP ini memakai Android " + Build.VERSION.RELEASE + ". Jalur Health Connect bawaan sistem tersedia mulai Android 14, jadi pakai jalur Bluetooth.", 13.5f, Ui.MUTED, false));
        } else {
            hc.addView(Ui.text(this, "Untuk band yang tidak bisa menyiarkan detak (mis. via Samsung Health, Mi Fitness, Zepp, Fitbit). Datanya mengikuti jadwal sinkron aplikasi band, jadi tidak seketika.", 13.5f, Ui.MUTED, false));
            Switch s = new Switch(this);
            s.setText("Baca detak jantung dari Health Connect");
            s.setTextColor(Ui.NAVY);
            s.setChecked(HeartRate.hcOn(this) && HeartRate.hcPermOk(this));
            s.setOnCheckedChangeListener((x, on) -> {
                if (on && !HeartRate.hcPermOk(this)) { requestPermissions(new String[]{HeartRate.HC_PERM}, RC_HC); return; }
                HeartRate.setHc(this, on);
                if (on) HeartRate.start(this);
            });
            hc.addView(s);
        }
        c.addView(hc);

        // ---- deteksi gerak
        if (Build.VERSION.SDK_INT >= 29 && checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            LinearLayout act = Ui.card(this);
            act.addView(Ui.text(this, "Izinkan deteksi langkah", 15, Ui.NAVY, true));
            act.addView(Ui.text(this, "Supaya detak yang naik karena jalan atau olahraga tidak dihitung.", 13.5f, Ui.MUTED, false));
            Button ok = Ui.button(this, "Izinkan", false);
            ok.setOnClickListener(v -> requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION}, RC_ACT));
            act.addView(ok);
            c.addView(act);
        }

        // ---- panduan merek
        c.addView(Ui.label(this, "CARA MENYALAKAN BERBAGI DETAK JANTUNG"));
        LinearLayout g = Ui.card(this);
        String[][] brands = {
                {"Xiaomi Smart Band / Redmi", "Di aplikasi Mi Fitness atau Zepp Life, buka pengaturan band lalu nyalakan opsi berbagi detak jantung (heart rate sharing). Band perlu dalam mode dapat ditemukan."},
                {"Amazfit (Band, Bip, GTS)", "Di aplikasi Zepp, buka profil → perangkat → nyalakan berbagi detak jantung."},
                {"Huawei / Honor Band", "Di sebagian model, siaran detak jantung hanya aktif saat mode latihan berjalan di band. Jika tidak ada, pakai jalur Health Connect."},
                {"Samsung Galaxy Fit / Watch", "Pakai jalur Health Connect: di Samsung Health, izinkan berbagi data detak jantung ke Health Connect."},
                {"Garmin, Polar, Coros, sabuk dada", "Nyalakan fitur siarkan detak jantung (broadcast heart rate) di perangkat, lalu pindai."},
                {"Fitbit / Google Pixel Watch", "Pakai jalur Health Connect dari aplikasi Fitbit."}
        };
        for (String[] b2 : brands) {
            g.addView(Ui.text(this, b2[0], 14.5f, Ui.NAVY, true));
            TextView d = Ui.text(this, b2[1], 13, Ui.MUTED, false);
            d.setPadding(0, 0, 0, Ui.dp(this, 10));
            g.addView(d);
        }
        g.addView(Ui.text(this, "Nama menu bisa sedikit berbeda menurut versi aplikasi dan model band.", 12, Ui.MUTED, false));
        c.addView(g);

        // ---- transparansi aturan
        c.addView(Ui.label(this, "BAGAIMANA DETAK JANTUNG DIPAKAI"));
        LinearLayout rule = Ui.card(this);
        String[] rules = {
                "Pemicu utama tetap pola pemakaian HP. Detak naik tanpa pemakaian yang menyimpang tidak memicu apa pun.",
                "Sinyal dianggap mendukung bila detak ≥ " + Math.round((HeartRate.RISE_RATIO - 1) * 100) + "% di atas detak istirahatmu (minimal +" + HeartRate.RISE_MIN + " bpm) selama " + HeartRate.SUSTAIN_MIN + " menit.",
                "Saat itu terjadi ketika kamu sedang lama di aplikasi berbatas, pengingat dan jeda napas muncul sedikit lebih awal (pada " + Math.round(HeartRate.BOOST * 100) + "% waktu biasanya).",
                "Periode jalan kaki atau olahraga diabaikan (langkah terdeteksi, atau detak ≥ +" + HeartRate.ACTIVE_RISE + " bpm).",
                "Aplikasi tidak mendiagnosis dan tidak menebak perasaanmu dari detak jantung."
        };
        for (String s : rules) rule.addView(Ui.dot(this, Ui.BLUE, s, 13.5f, Ui.NAVY, false));
        c.addView(rule);

        // ---- privasi
        LinearLayout pv = Ui.card(this);
        pv.addView(Ui.text(this, "Privasi", 15, Ui.NAVY, true));
        pv.addView(Ui.text(this, "Yang disimpan hanya rata-rata per menit, di HP ini, dan otomatis terhapus setelah " + HeartRate.KEEP_DAYS + " hari. Orang tua dan guru hanya melihat berapa kali sinyal pendukung muncul, bukan angka detak jantungmu.", 13.5f, Ui.MUTED, false));
        Button del = Ui.button(this, "Hapus semua data detak jantung", false);
        del.setOnClickListener(v -> {
            android.content.SharedPreferences.Editor e = Store.p(this).edit();
            for (String k : Store.p(this).getAll().keySet()) if (k.startsWith("hr_")) e.remove(k);
            e.apply();
            render();
        });
        pv.addView(del);
        c.addView(pv);

        Button back = Ui.button(this, "Kembali", false);
        back.setOnClickListener(v -> finish());
        c.addView(back);

        sv.removeAllViews();
        sv.addView(c);
        Ui.polish(c);
        Ui.reveal(c);
        onHeart(HeartRate.bpm(), HeartRate.status());
    }

    // ------------------------------------------------------------------ pindai

    private void scan() {
        if (!HeartRate.blePermOk(this)) { requestPermissions(HeartRate.blePerms(), RC_BLE); return; }
        if (!HeartRate.bluetoothOn(this)) {
            try { startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), RC_BT_ON); } catch (Exception e) { statusTv.setText("Nyalakan Bluetooth dulu."); }
            return;
        }
        results.removeAllViews();
        seen.clear();
        scanBtn.setEnabled(false);
        scanBtn.setText("Mencari… (15 detik)");
        boolean ok = HeartRate.scan(this, !showAll, new HeartRate.ScanSink() {
            @Override public void found(String address, String name, boolean hasHrs, int rssi) {
                runOnUiThread(() -> addResult(address, name, hasHrs, rssi));
            }
            @Override public void done() {
                runOnUiThread(() -> {
                    scanBtn.setEnabled(true);
                    scanBtn.setText("Pindai lagi");
                    if (seen.isEmpty()) results.addView(Ui.text(SmartbandActivity.this,
                            showAll ? "Tidak ada perangkat ditemukan. Pastikan band dekat dan Bluetooth menyala."
                                    : "Belum ada band yang menyiarkan detak jantung. Nyalakan fitur berbagi detak jantung, atau aktifkan \"Tampilkan semua perangkat\".",
                            13, Ui.AMBER, false));
                });
            }
        });
        if (!ok) { scanBtn.setEnabled(true); scanBtn.setText("Pindai smartband"); statusTv.setText("Pemindaian tidak bisa dimulai."); }
    }

    private void addResult(String address, String name, boolean hasHrs, int rssi) {
        if (!seen.add(address)) return;
        LinearLayout row = Ui.option(this, name, (hasHrs ? "♥ Menyiarkan detak jantung" : "Detak jantung belum terdeteksi") + " · sinyal " + (rssi > -65 ? "kuat" : rssi > -80 ? "sedang" : "lemah"), hasHrs);
        row.setOnClickListener(v -> {
            HeartRate.stopScan(this);
            HeartRate.choose(this, address, name);
            Store.log(this, "Smartband dipilih: " + name);
            render();
        });
        results.addView(row);
    }

    @Override public void onRequestPermissionsResult(int rc, String[] p, int[] g) {
        super.onRequestPermissionsResult(rc, p, g);
        boolean ok = g.length > 0;
        for (int x : g) ok &= x == android.content.pm.PackageManager.PERMISSION_GRANTED;
        if (rc == RC_BLE && ok) { render(); scan(); return; }
        if (rc == RC_HC) { HeartRate.setHc(this, ok); if (ok) HeartRate.start(this); }
        if (rc == RC_ACT && ok) { HeartRate.stop(); HeartRate.start(this); }
        render();
    }

    @Override protected void onActivityResult(int rc, int res, Intent d) {
        super.onActivityResult(rc, res, d);
        if (rc == RC_BT_ON && res == RESULT_OK) scan();
    }

    // ------------------------------------------------------------------ grafik mini

    static class Spark extends View {
        private final List<int[]> pts; private final int rest;
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG), dash = new Paint(Paint.ANTI_ALIAS_FLAG);
        Spark(Context c, List<int[]> pts, int rest) {
            super(c); this.pts = pts; this.rest = rest;
            line.setStyle(Paint.Style.STROKE); line.setStrokeWidth(Ui.dp(c, 2)); line.setColor(Color.WHITE);
            line.setStrokeJoin(Paint.Join.ROUND);
            dash.setStyle(Paint.Style.STROKE); dash.setStrokeWidth(Ui.dp(c, 1)); dash.setColor(Color.parseColor("#FDA4AF"));
            dash.setPathEffect(new DashPathEffect(new float[]{12, 10}, 0));
        }
        @Override protected void onDraw(Canvas cv) {
            int lo = 300, hi = 0;
            for (int[] p : pts) { int v = Math.abs(p[1]); lo = Math.min(lo, v); hi = Math.max(hi, v); }
            int thr = HeartRate.threshold(rest);
            if (thr > 0) { lo = Math.min(lo, rest); hi = Math.max(hi, thr); }
            if (hi <= lo) hi = lo + 10;
            float w = getWidth(), ht = getHeight(), pad = Ui.dp(getContext(), 8);
            int first = pts.isEmpty() ? 0 : pts.get(0)[0], last = pts.isEmpty() ? 1 : Math.max(first + 1, pts.get(pts.size() - 1)[0]);
            Path path = new Path(); boolean started = false; int prevM = -10;
            for (int[] p : pts) {
                float x = (p[0] - first) / (float) (last - first) * w;
                float y = ht - pad - (Math.abs(p[1]) - lo) / (float) (hi - lo) * (ht - 2 * pad);
                if (!started || p[0] - prevM > 5) path.moveTo(x, y); else path.lineTo(x, y);
                started = true; prevM = p[0];
            }
            cv.drawPath(path, line);
            if (thr > 0) {
                float y = ht - pad - (thr - lo) / (float) (hi - lo) * (ht - 2 * pad);
                cv.drawLine(0, y, w, y, dash);
            }
        }
    }
}
