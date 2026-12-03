package id.unesa.smartguardian;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Detak jantung dari smartband yang dijual di pasaran.
 *
 * Dua jalur, keduanya memakai standar terbuka sehingga tidak terikat satu merek:
 *  1. Bluetooth LE Heart Rate Service (0x180D) — waktu nyata. Didukung smartband/jam yang punya
 *     fitur "berbagi/siarkan detak jantung" (mis. Xiaomi Smart Band, Amazfit, sebagian Huawei/Honor,
 *     Garmin, Polar, Coros, sabuk dada).
 *  2. Health Connect (Android 14+) — membaca catatan detak jantung yang disinkronkan aplikasi
 *     bawaan band (Samsung Health, Mi Fitness, Zepp, Fitbit, dll.).
 *
 * Sesuai artikel: yang disimpan hanya ringkasan per menit, di perangkat, maks. 14 hari. Detak jantung
 * hanya sinyal pendukung; kenaikan tanpa pola pemakaian yang menyimpang tidak memicu intervensi, dan
 * periode yang terindikasi aktivitas fisik diabaikan. Sistem tidak mendiagnosis.
 */
public final class HeartRate {
    private HeartRate() {}

    public static final UUID HRS = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb");
    public static final UUID HRM = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb");
    public static final UUID CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
    public static final String HC_PERM = "android.permission.health.READ_HEART_RATE";

    /** Aturan eksplisit (tahap awal, tanpa model kotak hitam). */
    public static final float RISE_RATIO = 1.20f;   // ≥ 20% di atas detak istirahat
    public static final int RISE_MIN = 12;          // dan minimal +12 bpm
    public static final int ACTIVE_RISE = 45;       // ≥ +45 bpm dianggap aktivitas fisik → diabaikan
    public static final int SUSTAIN_MIN = 2;        // bertahan 2 menit berturut-turut
    public static final float BOOST = 0.7f;         // ambang intervensi menjadi 70% saat sinyal mendukung
    public static final int KEEP_DAYS = 14;

    public interface Listener { void onHeart(int bpm, String status); }

    private static final Handler H = new Handler(Looper.getMainLooper());
    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();
    private static Context app;
    private static BluetoothGatt gatt;
    private static boolean connecting, started;
    private static String status = "Belum terhubung";
    private static int lastBpm;
    private static long lastAt;
    private static String source = "";
    // agregasi menit berjalan
    private static long curMinute = -1;
    private static int sum, cnt;
    // langkah (deteksi aktivitas fisik)
    private static SensorManager sm;
    private static float lastSteps = -1;
    private static long lastStepMove;

    // ------------------------------------------------------------------ pengaturan

    public static String device(Context c) { return Store.p(c).getString("hrDev", ""); }
    public static String deviceName(Context c) { return Store.p(c).getString("hrDevName", ""); }
    public static boolean hcOn(Context c) { return Store.p(c).getBoolean("hrHc", false); }
    public static void setHc(Context c, boolean on) { Store.p(c).edit().putBoolean("hrHc", on).apply(); }
    public static boolean enabled(Context c) { return !device(c).isEmpty() || hcOn(c); }

    public static int bpm() { return fresh() ? lastBpm : 0; }
    /** Bluetooth: data waktu nyata (≤ 90 detik). Health Connect: disinkronkan berkala (≤ 6 menit). */
    public static boolean fresh() { return System.currentTimeMillis() - lastAt < ("Bluetooth".equals(source) ? 90_000L : 360_000L); }
    public static String status() { return status; }
    public static String source() { return source; }

    public static void listen(Listener l) { if (!LISTENERS.contains(l)) LISTENERS.add(l); l.onHeart(bpm(), status); }
    public static void unlisten(Listener l) { LISTENERS.remove(l); }

    private static void emit() {
        final int b = bpm(); final String s = status;
        H.post(() -> { for (Listener l : LISTENERS) l.onHeart(b, s); });
    }

    // ------------------------------------------------------------------ izin

    public static String[] blePerms() {
        if (Build.VERSION.SDK_INT >= 31) return new String[]{Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT};
        return new String[]{Manifest.permission.ACCESS_FINE_LOCATION};
    }

    public static boolean blePermOk(Context c) {
        for (String p : blePerms()) if (c.checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) return false;
        return true;
    }

    public static boolean hcAvailable() { return Build.VERSION.SDK_INT >= 34; }

    public static boolean hcPermOk(Context c) {
        return hcAvailable() && c.checkSelfPermission(HC_PERM) == PackageManager.PERMISSION_GRANTED;
    }

    private static BluetoothAdapter adapter(Context c) {
        BluetoothManager bm = (BluetoothManager) c.getSystemService(Context.BLUETOOTH_SERVICE);
        return bm == null ? null : bm.getAdapter();
    }

    public static boolean bluetoothOn(Context c) {
        BluetoothAdapter a = adapter(c);
        return a != null && a.isEnabled();
    }

    // ------------------------------------------------------------------ siklus hidup

    /** Dipanggil oleh GuardService dan layar smartband. Aman dipanggil berkali-kali. */
    public static synchronized void start(Context c) {
        app = c.getApplicationContext();
        if (!started) {
            started = true;
            stepsOn();
            H.post(poll);
        }
        connect();
    }

    public static synchronized void stop() {
        H.removeCallbacks(poll);
        H.removeCallbacks(reconnect);
        started = false;
        closeGatt();
        if (sm != null) { try { sm.unregisterListener(stepL); } catch (Exception ignored) {} sm = null; }
        status = "Belum terhubung";
        emit();
    }

    public static void forget(Context c) {
        Store.p(c).edit().remove("hrDev").remove("hrDevName").apply();
        closeGatt();
        status = hcOn(c) ? "Lewat Health Connect" : "Belum terhubung";
        emit();
    }

    public static void choose(Context c, String address, String name) {
        Store.p(c).edit().putString("hrDev", address).putString("hrDevName", name == null || name.isEmpty() ? "Smartband" : name).apply();
        closeGatt();
        start(c);
    }

    private static final Runnable poll = new Runnable() {
        @Override public void run() {
            if (app == null) return;
            try { if (hcOn(app) && hcAvailable()) HealthConnectReader.read(app); } catch (Throwable ignored) {}
            closeMinuteIfDone(System.currentTimeMillis());
            if (!fresh() && gatt == null && !connecting && !device(app).isEmpty()) connect();
            emit();
            H.postDelayed(this, 60_000L);
        }
    };

    private static final Runnable reconnect = HeartRate::connect;

    // ------------------------------------------------------------------ Bluetooth LE

    @SuppressLint("MissingPermission")
    private static synchronized void connect() {
        if (app == null) return;
        String addr = device(app);
        if (addr.isEmpty() || gatt != null || connecting) return;
        if (!blePermOk(app)) { status = "Izin Bluetooth belum diberikan"; emit(); return; }
        BluetoothAdapter a = adapter(app);
        if (a == null || !a.isEnabled()) { status = "Bluetooth mati"; emit(); H.postDelayed(reconnect, 30_000L); return; }
        try {
            BluetoothDevice d = a.getRemoteDevice(addr);
            connecting = true;
            status = "Menghubungkan ke " + deviceName(app) + "…";
            emit();
            gatt = Build.VERSION.SDK_INT >= 23 ? d.connectGatt(app, false, cb, BluetoothDevice.TRANSPORT_LE) : d.connectGatt(app, false, cb);
        } catch (Exception e) {
            connecting = false;
            status = "Gagal terhubung";
            emit();
        }
    }

    @SuppressLint("MissingPermission")
    private static synchronized void closeGatt() {
        connecting = false;
        if (gatt != null) { try { gatt.disconnect(); gatt.close(); } catch (Exception ignored) {} gatt = null; }
    }

    private static final BluetoothGattCallback cb = new BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        @Override public void onConnectionStateChange(BluetoothGatt g, int st, int newState) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                status = "Terhubung, menyiapkan sensor…";
                emit();
                try { g.discoverServices(); } catch (Exception ignored) {}
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                synchronized (HeartRate.class) {
                    try { g.close(); } catch (Exception ignored) {}
                    if (gatt == g) gatt = null;
                    connecting = false;
                }
                status = "Terputus — mencoba lagi";
                emit();
                if (started) H.postDelayed(reconnect, 20_000L);
            }
        }

        @SuppressLint("MissingPermission")
        @Override public void onServicesDiscovered(BluetoothGatt g, int st) {
            connecting = false;
            BluetoothGattService s = g.getService(HRS);
            BluetoothGattCharacteristic ch = s == null ? null : s.getCharacteristic(HRM);
            if (ch == null) {
                status = "Band ini belum membagikan detak jantung. Aktifkan fitur berbagi detak jantung di aplikasinya.";
                emit();
                return;
            }
            try {
                g.setCharacteristicNotification(ch, true);
                BluetoothGattDescriptor d = ch.getDescriptor(CCCD);
                if (d != null) {
                    if (Build.VERSION.SDK_INT >= 33) g.writeDescriptor(d, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
                    else { d.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE); g.writeDescriptor(d); }
                }
                status = "Terhubung · " + deviceName(app);
            } catch (Exception e) {
                status = "Gagal membaca sensor";
            }
            emit();
        }

        @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic ch, byte[] value) {
            if (HRM.equals(ch.getUuid())) parse(value);
        }

        @SuppressWarnings("deprecation")
        @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic ch) {
            if (Build.VERSION.SDK_INT >= 33) return; // ditangani overload baru
            if (HRM.equals(ch.getUuid())) parse(ch.getValue());
        }
    };

    /** Format standar Heart Rate Measurement (Bluetooth SIG). */
    static int parseBpm(byte[] v) {
        if (v == null || v.length < 2) return 0;
        boolean u16 = (v[0] & 0x01) != 0;
        if (u16) return v.length >= 3 ? ((v[1] & 0xFF) | ((v[2] & 0xFF) << 8)) : 0;
        return v[1] & 0xFF;
    }

    private static void parse(byte[] v) {
        int b = parseBpm(v);
        if (b < 30 || b > 230) return; // kontak sensor buruk
        sample(b, System.currentTimeMillis(), "Bluetooth");
    }

    // ------------------------------------------------------------------ pemindaian

    public interface ScanSink { void found(String address, String name, boolean hasHrs, int rssi); void done(); }

    private static ScanCallback scanCb;

    @SuppressLint("MissingPermission")
    public static boolean scan(Context c, boolean onlyHrs, ScanSink sink) {
        BluetoothAdapter a = adapter(c);
        if (a == null || !a.isEnabled() || !blePermOk(c)) return false;
        BluetoothLeScanner sc = a.getBluetoothLeScanner();
        if (sc == null) return false;
        stopScan(c);
        scanCb = new ScanCallback() {
            @Override public void onScanResult(int type, ScanResult r) {
                BluetoothDevice d = r.getDevice();
                String name = r.getScanRecord() != null ? r.getScanRecord().getDeviceName() : null;
                if (name == null) { try { name = d.getName(); } catch (Exception ignored) {} }
                boolean hrs = r.getScanRecord() != null && r.getScanRecord().getServiceUuids() != null
                        && r.getScanRecord().getServiceUuids().contains(new ParcelUuid(HRS));
                if (!onlyHrs && (name == null || name.isEmpty()) && !hrs) return;
                sink.found(d.getAddress(), name == null ? "(tanpa nama)" : name, hrs, r.getRssi());
            }
        };
        List<ScanFilter> f = new ArrayList<>();
        if (onlyHrs) f.add(new ScanFilter.Builder().setServiceUuid(new ParcelUuid(HRS)).build());
        ScanSettings s = new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build();
        try { sc.startScan(f, s, scanCb); } catch (Exception e) { return false; }
        H.postDelayed(() -> { stopScan(c); sink.done(); }, 15_000L);
        return true;
    }

    @SuppressLint("MissingPermission")
    public static void stopScan(Context c) {
        if (scanCb == null) return;
        try {
            BluetoothAdapter a = adapter(c);
            if (a != null && a.getBluetoothLeScanner() != null) a.getBluetoothLeScanner().stopScan(scanCb);
        } catch (Exception ignored) {}
        scanCb = null;
    }

    // ------------------------------------------------------------------ ringkasan per menit

    /** Sampel dari sumber mana pun (Bluetooth / Health Connect). */
    static synchronized void sample(int b, long at, String src) {
        long minute = at / 60_000L;
        if (curMinute != -1 && minute < curMinute) { latest(b, at, src); return; }
        if (curMinute != -1 && minute != curMinute) closeMinute();
        curMinute = minute;
        sum += b; cnt++;
        if (at >= lastAt) { lastBpm = b; lastAt = at; source = src; }
        if (src.equals("Bluetooth") || !status.startsWith("Terhubung")) status = "Terhubung · " + (src.equals("Bluetooth") ? deviceName(app) : "Health Connect");
        emit();
    }

    /** Memperbarui angka terbaru tanpa menambah ringkasan menit (dipakai Health Connect). */
    static synchronized void latest(int b, long at, String src) {
        if (at >= lastAt) { lastBpm = b; lastAt = at; source = src; }
        if (!status.startsWith("Terhubung")) status = "Terhubung · " + (src.equals("Bluetooth") ? deviceName(app) : "Health Connect");
        emit();
    }

    private static synchronized void closeMinuteIfDone(long now) {
        if (curMinute != -1 && now / 60_000L != curMinute) closeMinute();
    }

    private static void closeMinute() {
        if (cnt > 0 && app != null) addMinute(app, curMinute * 60_000L, Math.round(sum / (float) cnt), activeAt(curMinute * 60_000L));
        sum = 0; cnt = 0; curMinute = -1;
    }

    /** Menyimpan rata-rata satu menit. Menit yang terindikasi aktivitas fisik ditandai negatif. */
    static void addMinute(Context c, long at, int avg, boolean active) {
        try {
            Calendar k = Calendar.getInstance();
            k.setTimeInMillis(at);
            String day = String.format(java.util.Locale.US, "%04d%02d%02d", k.get(Calendar.YEAR), k.get(Calendar.MONTH) + 1, k.get(Calendar.DAY_OF_MONTH));
            int m = k.get(Calendar.HOUR_OF_DAY) * 60 + k.get(Calendar.MINUTE);
            String key = "hr_" + day;
            JSONObject o = new JSONObject(Store.p(c).getString(key, "{}"));
            o.put(String.valueOf(m), active ? -avg : avg);
            Store.p(c).edit().putString(key, o.toString()).apply();
            if (!day.equals(Store.p(c).getString("hrPruned", ""))) prune(c, day);
        } catch (Exception ignored) {}
    }

    private static void prune(Context c, String today) {
        android.content.SharedPreferences.Editor e = Store.p(c).edit();
        String cutoff = dayKey(-KEEP_DAYS);
        for (String k : Store.p(c).getAll().keySet()) {
            if (k.startsWith("hr_") && k.length() == 11 && k.substring(3).compareTo(cutoff) < 0) e.remove(k);
        }
        e.putString("hrPruned", today).apply();
    }

    static String dayKey(int offset) {
        Calendar k = Calendar.getInstance();
        k.add(Calendar.DAY_OF_YEAR, offset);
        return String.format(java.util.Locale.US, "%04d%02d%02d", k.get(Calendar.YEAR), k.get(Calendar.MONTH) + 1, k.get(Calendar.DAY_OF_MONTH));
    }

    /** Rata-rata per menit untuk satu hari (menit aktivitas fisik tidak ikut). */
    public static List<int[]> minutes(Context c, String day) {
        List<int[]> out = new ArrayList<>();
        try {
            JSONObject o = new JSONObject(Store.p(c).getString("hr_" + day, "{}"));
            Iterator<String> it = o.keys();
            while (it.hasNext()) { String k = it.next(); out.add(new int[]{Integer.parseInt(k), o.getInt(k)}); }
        } catch (Exception ignored) {}
        Collections.sort(out, (a, b) -> a[0] - b[0]);
        return out;
    }

    /**
     * Detak istirahat pribadi: persentil ke-20 menit yang tidak aktif selama 14 hari terakhir.
     * Butuh minimal 10 menit data; sebelum itu sistem tidak memakai sinyal detak jantung sama sekali.
     */
    public static int resting(Context c) {
        List<Integer> v = new ArrayList<>();
        for (int i = 0; i < KEEP_DAYS; i++) for (int[] m : minutes(c, dayKey(-i))) if (m[1] > 0) v.add(m[1]);
        if (v.size() < 10) return 0;
        Collections.sort(v);
        return v.get((int) Math.floor((v.size() - 1) * 0.2));
    }

    public static int threshold(int rest) { return rest <= 0 ? 0 : Math.max(Math.round(rest * RISE_RATIO), rest + RISE_MIN); }

    /**
     * Sinyal pendukung: detak ≥ ambang selama 2 menit terakhir, data segar, dan tidak sedang bergerak.
     * Hanya dipakai bersama pola pemakaian yang sudah menyimpang (lihat GuardService).
     */
    public static boolean elevated(Context c) {
        if (!fresh()) return false;
        int rest = resting(c);
        if (rest <= 0) return false;
        int thr = threshold(rest);
        if (lastBpm >= rest + ACTIVE_RISE) return false;          // kemungkinan aktivitas fisik
        if (activeAt(System.currentTimeMillis())) return false;   // langkah kaki terdeteksi
        if (lastBpm < thr) return false;
        // menit sebelumnya juga harus tinggi
        Calendar k = Calendar.getInstance();
        int nowMin = k.get(Calendar.HOUR_OF_DAY) * 60 + k.get(Calendar.MINUTE);
        int ok = 1; // menit berjalan
        for (int[] m : minutes(c, Store.today())) {
            if (m[0] >= nowMin - SUSTAIN_MIN && m[0] < nowMin && m[1] >= thr) ok++;
        }
        return ok >= SUSTAIN_MIN;
    }

    // ------------------------------------------------------------------ aktivitas fisik

    private static final SensorEventListener stepL = new SensorEventListener() {
        @Override public void onSensorChanged(SensorEvent e) {
            float s = e.values[0];
            if (lastSteps >= 0 && s - lastSteps >= 1) lastStepMove = System.currentTimeMillis();
            lastSteps = s;
        }
        @Override public void onAccuracyChanged(Sensor s, int a) {}
    };

    private static void stepsOn() {
        if (app == null) return;
        if (Build.VERSION.SDK_INT >= 29 && app.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) return;
        sm = (SensorManager) app.getSystemService(Context.SENSOR_SERVICE);
        Sensor st = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        if (st != null) sm.registerListener(stepL, st, SensorManager.SENSOR_DELAY_NORMAL);
    }

    /** Bergerak dalam 2 menit di sekitar waktu itu → periode diabaikan. */
    static boolean activeAt(long at) { return lastStepMove > 0 && Math.abs(at - lastStepMove) < 120_000L; }

    // ------------------------------------------------------------------ statistik

    /** Rata-rata hari ini & jumlah menit tercatat (untuk dasbor). */
    public static int[] todaySummary(Context c) {
        List<int[]> m = minutes(c, Store.today());
        int s = 0, n = 0, hi = 0;
        for (int[] x : m) if (x[1] > 0) { s += x[1]; n++; hi = Math.max(hi, x[1]); }
        return new int[]{n == 0 ? 0 : Math.round(s / (float) n), n, hi};
    }
}
