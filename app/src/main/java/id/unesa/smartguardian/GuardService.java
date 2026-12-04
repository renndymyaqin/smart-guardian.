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
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Mesin penjaga Smart Guardian.
 *
 * - Memantau aplikasi yang sedang dibuka (UsageEvents).
 * - Aturan pemakaian: tiap aplikasi punya batas harian yang disepakati. Jika habis,
 *   aplikasi diblokir sampai besok dengan kartu di TENGAH layar.
 * - Intervensi bertingkat untuk pemakaian tanpa jeda: Tingkat 1 (pengingat),
 *   Tingkat 2 (pilihan alihan), Tingkat 3 (jeda paksa beberapa menit).
 * - Setiap kartu memuat pertanyaan growth mindset yang harus dijawab dulu,
 *   lalu mengarahkan ke ruang meditasi.
 */
public class GuardService extends Service {

    private static final long TICK = 1000L;
    private static final long REFRESH = 30_000L;

    private static final int K_NONE = 0, K_T1 = 1, K_T2 = 2, K_PAUSE = 3, K_LIMIT = 4, K_PROTECT = 5, K_CHAL = 6, K_MORNING = 7, K_STUDY = 8;
    private long protectOkUntil = 0;

    private final Handler h = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private View overlay;
    private int overlayKind = K_NONE;
    private String overlayPkg = null;
    private TextView countdown;

    private String fg = null;
    private final FgTracker tracker = new FgTracker();
    private long lastQuery = 0, lastTick = 0, lastRefresh = 0, lastNotif = 0, lastLimitedSeen = 0;
    private long contMs = 0;
    private int tierShown = 0;
    private long hrCheckedAt = 0;
    private boolean hrHigh = false, hrBoosted = false;
    private long pauseUntil = 0;
    private String day = Store.today();
    private final Map<String, Long> used = new HashMap<>();
    private final Map<String, Long> emergencyUntil = new HashMap<>();
    private final Map<String, Boolean> lockCounted = new HashMap<>();
    private final Map<String, Long> posPending = new HashMap<>();
    private long lastPosFlush = 0;

    private final Runnable loop = new Runnable() {
        @Override public void run() {
            try { tick(); } catch (Exception e) { Store.log(GuardService.this, "Galat penjaga: " + e.getMessage()); }
            h.postDelayed(this, TICK);
        }
    };

    @Override public IBinder onBind(Intent i) { return null; }

    private static GuardService self;

    /** Menutup kartu sementara agar layar "Mulai sekarang" terlihat; penjaga tetap aktif. */
    static void dismissOverlay() {
        final GuardService s = self;
        if (s != null) s.h.post(s::hide);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        self = this;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        channels();
        Notification n = runningNotif("Penjaga aktif", "Memantau aplikasi sesuai aturan pemakaian yang disepakati.");
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1, n);
        lastQuery = Usage.startOfDay();
        lastTick = System.currentTimeMillis();
        Store.log(this, "Penjaga dinyalakan (" + Store.limits(this).size() + " aplikasi dibatasi)");
        if (HeartRate.enabled(this)) HeartRate.start(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        h.removeCallbacks(loop);
        h.post(loop);
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        hide();
        HeartRate.stop();
        self = null;
        super.onDestroy();
    }

    // ------------------------------------------------------------------ loop

    private void tick() {
        if (!Store.enabled(this)) { hide(); stopSelf(); return; }
        long now = System.currentTimeMillis();
        long dt = Math.min(5000L, Math.max(0L, now - lastTick));
        lastTick = now;

        String d = Store.today();
        if (!d.equals(day)) { try { Behavior.snapshot(this); } catch (Exception ignored) {} posPending.clear(); day = d; used.clear(); emergencyUntil.clear(); lockCounted.clear(); contMs = 0; tierShown = 0; lastRefresh = 0; }

        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        boolean interactive = pm == null || pm.isInteractive();
        if (!interactive) {
            fg = null;
            if (overlayKind != K_PAUSE && overlayKind != K_LIMIT) hide();
            resetIfIdle(now);
            return;
        }

        updateForeground(now);
        if (guardScreen(now)) return;
        if (overlayKind == K_PROTECT) hide();
        ChallengeActivity.complete(this);
        if (overlayKind == K_MORNING) return;           // pop-up jurnal pagi tetap tampil sampai dipilih
        if (morningPrompt(now)) return;
        if (now - lastPosFlush > 15_000L) flushPos(now);

        // Tantangan offline berjalan → media sosial & aplikasi berbatas dikunci
        Map<String, Integer> lim0 = Store.limits(this);
        if (Store.chRunning(this) && fg != null && (ContentMonitor.isFeed(fg) || (lim0.containsKey(fg) && lim0.get(fg) > 0))) {
            if (overlayKind != K_CHAL || !fg.equals(overlayPkg)) showChallengeLock(fg);
            else updateCountdown(now);
            return;
        }
        if (overlayKind == K_CHAL) hide();
        Map<String, Integer> limits = Store.limits(this);
        if (now - lastRefresh > REFRESH) {
            lastRefresh = now;
            used.clear();
            used.putAll(Usage.today(this));
        }
        if (now - lastNotif > 60_000L) { lastNotif = now; refreshNotif(limits); }

        // Masa jeda selesai
        if (pauseUntil > 0 && now >= pauseUntil) {
            pauseUntil = 0; contMs = 0; tierShown = 0;
            if (overlayKind == K_PAUSE) hide();
            Store.log(this, "Jeda selesai");
        }

        boolean limited = fg != null && limits.containsKey(fg) && limits.get(fg) > 0;
        if (!limited) {
            // Pengguna meninggalkan aplikasi yang dibatasi → kartu disembunyikan.
            if (overlay != null) hide();
            resetIfIdle(now);
            return;
        }
        lastLimitedSeen = now;

        Long em = emergencyUntil.get(fg);
        if (em != null && now < em) { if (overlay != null) hide(); return; }

        long limitMs = limits.get(fg) * 60_000L;
        long raw = used.containsKey(fg) ? used.get(fg) : 0L;
        // Konten positif tidak memakan kuota harian
        long u = Math.max(0L, raw - posMs(fg));

        // 1) Aturan pemakaian harian
        if (Roles.studyNow(this)) {
            if (overlayKind != K_STUDY || !fg.equals(overlayPkg)) showStudy(fg);
            return;
        }
        if (overlayKind == K_STUDY) hide();
        if (u >= limitMs) {
            if (overlayKind != K_LIMIT || !fg.equals(overlayPkg)) showLimit(fg, limits.get(fg), u);
            else updateCountdown(now);
            return;
        }
        // 2) Sedang dalam jeda paksa (Tingkat 3)
        if (pauseUntil > now) {
            if (overlayKind != K_PAUSE) showPause(fg);
            else updateCountdown(now);
            return;
        }
        if (overlayKind == K_LIMIT || overlayKind == K_PAUSE) hide();
        if (overlay != null) return; // kartu tingkat 1/2 masih terbuka

        // 3) Pemakaian berjalan
        used.put(fg, raw + dt);
        if (Store.doomOn(this) && ContentMonitor.positiveNow(fg, now)) {
            // Sedang menonton konten positif: tidak dihitung sebagai pemakaian tanpa jeda
            posPending.put(fg, posPending.getOrDefault(fg, 0L) + dt);
            return;
        }
        contMs += dt;
        long[] t = Store.tiersMs(this).clone();
        // Detak jantung = sinyal pendukung: hanya menaikkan keyakinan saat pola pemakaian sudah berjalan lama.
        if (now - hrCheckedAt > 15_000L) { hrCheckedAt = now; hrHigh = HeartRate.enabled(this) && HeartRate.elevated(this); }
        long[] base = t.clone();
        if (hrHigh) for (int i = 0; i < t.length; i++) t[i] = (long) (t[i] * HeartRate.BOOST);
        int next = (contMs >= t[2] && tierShown < 3) ? 3 : (contMs >= t[1] && tierShown < 2) ? 2 : (contMs >= t[0] && tierShown < 1) ? 1 : 0;
        if (next > 0 && contMs < base[next - 1]) {
            hrBoosted = true;
            Store.inc(this, "hr");
            Store.log(this, "Sinyal detak jantung mendukung (" + HeartRate.bpm() + " bpm) → tingkat " + next + " lebih awal");
        }
        if (contMs >= t[2] && tierShown < 3) {
            tierShown = 3;
            pauseUntil = now + Store.pauseMin(this) * 60_000L;
            Store.inc(this, "pause");
            Store.log(this, "Tingkat 3: jeda " + Store.pauseMin(this) + " mnt di " + Usage.label(this, fg));
            showPause(fg);
        } else if (contMs >= t[1] && tierShown < 2) {
            tierShown = 2;
            Store.inc(this, "nudge");
            Store.log(this, "Tingkat 2: pilihan alihan di " + Usage.label(this, fg));
            showTier(fg, 2, limitMs - u);
        } else if (contMs >= t[0] && tierShown < 1) {
            tierShown = 1;
            Store.inc(this, "nudge");
            Store.log(this, "Tingkat 1: pengingat di " + Usage.label(this, fg));
            showTier(fg, 1, limitMs - u);
        }
    }

    /**
     * Mendeteksi layar mematikan perlindungan (admin perangkat) dan layar uninstall.
     * Saat terdeteksi, kartu PIN muncul di tengah layar.
     */
    private boolean guardScreen(long now) {
        if (fg == null || Store.uninstallAllowed(this) || now < protectOkUntil) return false;
        String cls = tracker.currentClass().toLowerCase(java.util.Locale.ROOT);
        String pkg = fg.toLowerCase(java.util.Locale.ROOT);
        boolean adminOn = AdminReceiver.active(this);
        // Jika perlindungan aktif, Android sendiri sudah menolak uninstall; kartu hanya perlu
        // menjaga layar admin. Jika belum aktif, layar uninstall ikut dijaga.
        boolean uninstaller = !adminOn && pkg.contains("packageinstaller") && (cls.contains("uninstall") || cls.contains("delete"));
        boolean adminScreen = adminOn && cls.contains("deviceadmin");
        if (!uninstaller && !adminScreen) return false;
        if (overlayKind != K_PROTECT) showProtect(uninstaller);
        return true;
    }

    private void showProtect(boolean uninstaller) {
        Store.inc(this, "protect");
        Store.log(this, uninstaller ? "Percobaan uninstall dicegah" : "Percobaan mematikan perlindungan dicegah");
        LinearLayout card = baseCard("🛡", "Perlindungan aktif",
                (uninstaller ? "Menghapus aplikasi" : "Mematikan perlindungan Smart Guardian")
                        + " sedang dikunci karena aturan pemakaian masih berjalan"
                        + (Store.agreedBy(this).isEmpty() ? "." : " (disepakati oleh " + Store.agreedBy(this) + ").")
                        + " Minta pendamping memasukkan PIN, atau batalkan.");
        List<Button> acts = new ArrayList<>();
        Button back = Ui.button(this, "Batal, kembali", true);
        back.setOnClickListener(v -> { hide(); goHome(); });
        acts.add(back);
        Button med = Ui.button(this, "Masuk ruang meditasi", false);
        med.setOnClickListener(v -> { hide(); MeditationActivity.open(this, true); });
        acts.add(med);
        addQuestion(card, acts);
        for (Button b : acts) card.addView(b);

        String pin = Store.pin(this);
        if (pin.isEmpty()) {
            TextView note = Ui.text(this, "Belum ada PIN pendamping. Buat PIN di menu Aturan pemakaian, lalu matikan perlindungan dari sana.", 13, Ui.MUTED, false);
            note.setGravity(Gravity.CENTER);
            note.setPadding(0, Ui.dp(this, 12), 0, 0);
            card.addView(note);
        } else {
            LinearLayout r = Ui.row(this);
            r.setLayoutParams(Ui.fullW(this, 12));
            EditText et = new EditText(this);
            et.setHint("PIN pendamping");
            et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
            et.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            Button ok = Ui.button(this, "Izinkan", false);
            ok.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            ok.setOnClickListener(x -> {
                if (pin.equals(et.getText().toString().trim())) {
                    protectOkUntil = System.currentTimeMillis() + 3 * 60_000L;
                    Store.log(this, "PIN benar: akses perlindungan dibuka 3 menit");
                    hide();
                } else { et.setText(""); et.setError("PIN salah"); }
            });
            r.addView(et);
            r.addView(ok);
            card.addView(r);
        }
        show(card, K_PROTECT, fg);
    }

    private void resetIfIdle(long now) {
        long gap = Math.max(30_000L, Store.step(this) * 30_000L);
        if (lastLimitedSeen > 0 && now - lastLimitedSeen > gap && pauseUntil == 0) { contMs = 0; tierShown = 0; }
    }

    private void updateForeground(long now) {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(USAGE_STATS_SERVICE);
        if (usm == null) return;
        UsageEvents ev = usm.queryEvents(lastQuery, now);
        UsageEvents.Event e = new UsageEvents.Event();
        long lastTs = lastQuery;
        while (ev.hasNextEvent()) {
            ev.getNextEvent(e);
            tracker.feed(e);
            lastTs = Math.max(lastTs, e.getTimeStamp());
        }
        // lanjut dari event terakhir (+1 ms) supaya tidak ada event yang terlewat atau terbaca dua kali
        lastQuery = Math.max(lastQuery, Math.min(now, lastTs + 1));
        fg = tracker.current();
    }

    // ------------------------------------------------------------------ kartu tengah

    private void showTier(String pkg, int level, long leftMs) {
        LinearLayout card = baseCard(level == 1 ? "🌱" : "🧭",
                level == 1 ? "Waktunya jeda sejenak" : "Kamu sudah cukup lama di sini",
                "Kamu memakai " + Usage.label(this, pkg) + " " + Ui.mins(contMs) + " tanpa jeda. Sisa batas harian: " + Ui.mins(Math.max(0, leftMs)) + ".");
        addHeartNote(card);
        List<Button> acts = new ArrayList<>();
        Button med = Ui.button(this, "Masuk ruang meditasi", true);
        med.setOnClickListener(v -> { contMs = 0; tierShown = 0; hide(); MeditationActivity.open(this, true); });
        acts.add(med);
        if (level == 2) {
            Button task = Ui.button(this, "Kembali ke tugas", false);
            task.setOnClickListener(v -> { contMs = 0; tierShown = 0; hide(); goHome(); });
            acts.add(task);
            Button jr = Ui.button(this, "Tulis jurnal singkat", false);
            jr.setOnClickListener(v -> { hide(); startActivity(new Intent(this, JournalActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); });
            acts.add(jr);
        }
        Button later = Ui.button(this, level == 1 ? "Lanjut sebentar" : "Nanti saja", false);
        later.setOnClickListener(v -> hide());
        acts.add(later);
        addQuestion(card, acts);
        for (Button b : acts) card.addView(b);
        show(card, level == 1 ? K_T1 : K_T2, pkg);
    }

    private void showPause(String pkg) {
        LinearLayout card = baseCard("⏸", "Jeda " + Store.pauseMin(this) + " menit dulu",
                "Sesuai kesepakatan, setelah pemakaian panjang tanpa henti " + Usage.label(this, pkg) + " dijeda sementara. Gunakan waktu ini untuk bernapas.");
        addHeartNote(card);
        countdown = Ui.text(this, "", 30, Ui.BLUE, true);
        countdown.setGravity(Gravity.CENTER);
        card.addView(countdown);
        updateCountdown(System.currentTimeMillis());
        List<Button> acts = new ArrayList<>();
        Button med = Ui.button(this, "Masuk ruang meditasi", true);
        med.setOnClickListener(v -> { hide(); MeditationActivity.open(this, true); });
        acts.add(med);
        Button home = Ui.button(this, "Ke layar utama", false);
        home.setOnClickListener(v -> { hide(); goHome(); });
        acts.add(home);
        addQuestion(card, acts);
        for (Button b : acts) card.addView(b);
        addEmergency(card, pkg);
        show(card, K_PAUSE, pkg);
    }

    private void showStudy(String pkg) {
        String t = Roles.name(this, Roles.TEACHER);
        LinearLayout card = baseCard("🔒", "Sekarang jam belajar",
                Usage.label(this, pkg) + " dikunci pada jam belajar (" + Roles.studyText(this) + ")" + (t.isEmpty() ? "" : " yang ditetapkan " + t) + ". Fokus dulu, nanti lanjut lagi.");
        List<Button> acts = new ArrayList<>();
        Button med = Ui.button(this, "Masuk ruang meditasi", true);
        med.setOnClickListener(v -> { hide(); MeditationActivity.open(this, true); });
        acts.add(med);
        Button home = Ui.button(this, "Ke layar utama", false);
        home.setOnClickListener(v -> { hide(); goHome(); });
        acts.add(home);
        addQuestion(card, acts);
        for (Button b : acts) card.addView(b);
        addEmergency(card, pkg);
        show(card, K_STUDY, pkg);
        Store.log(this, "Jam belajar: " + Usage.label(this, pkg) + " dikunci");
    }

    private void showLimit(String pkg, int limitMin, long usedMs) {
        if (!Boolean.TRUE.equals(lockCounted.get(pkg))) {
            lockCounted.put(pkg, true);
            Store.inc(this, "lock");
            Store.log(this, "Batas harian " + Usage.label(this, pkg) + " (" + limitMin + " mnt) tercapai → diblokir");
        }
        LinearLayout card = baseCard("🔒", "Batas harian tercapai",
                Usage.label(this, pkg) + " sudah dipakai " + Ui.mins(usedMs) + " hari ini. Batas yang kalian sepakati: " + limitMin + " menit"
                        + (Store.agreedBy(this).isEmpty() ? "." : " (disepakati oleh " + Store.agreedBy(this) + ")."));
        countdown = Ui.text(this, "", 15, Ui.MUTED, true);
        countdown.setGravity(Gravity.CENTER);
        card.addView(countdown);
        updateCountdown(System.currentTimeMillis());
        List<Button> acts = new ArrayList<>();
        Button med = Ui.button(this, "Masuk ruang meditasi", true);
        med.setOnClickListener(v -> { hide(); MeditationActivity.open(this, true); });
        acts.add(med);
        Button home = Ui.button(this, "Ke layar utama", false);
        home.setOnClickListener(v -> { hide(); goHome(); });
        acts.add(home);
        addQuestion(card, acts);
        for (Button b : acts) card.addView(b);
        addEmergency(card, pkg);
        show(card, K_LIMIT, pkg);
    }

    private long lastMorningPop = 0;

    /** Pop-up jurnal pagi di tengah layar: muncul saat HP pertama dipakai pagi hari (diulang tiap 1 jam bila ditunda). */
    private boolean morningPrompt(long now) {
        if (!Store.shouldAskMorning(this) || now - lastMorningPop < 60 * 60_000L) return false;
        if (fg == null || fg.equals(getPackageName())) return false;
        lastMorningPop = now;
        if (!Perms.overlay(this)) {
            try {
                NotificationManager nm = getSystemService(NotificationManager.class);
                nm.createNotificationChannel(new NotificationChannel("sg_plan", "Jurnal pagi", NotificationManager.IMPORTANCE_DEFAULT));
                PendingIntent pi = PendingIntent.getActivity(this, 5, new Intent(this, MorningActivity.class), PendingIntent.FLAG_IMMUTABLE);
                nm.notify(4, new Notification.Builder(this, "sg_plan").setSmallIcon(R.drawable.ic_stat)
                        .setContentTitle("Selamat pagi, " + Store.name(this) + " ☀️")
                        .setContentText("Yuk tulis jurnal pagi: perasaan, syukur, dan niat hari ini.")
                        .setContentIntent(pi).setAutoCancel(true).build());
            } catch (Exception ignored) { }
            return false;
        }
        LinearLayout card = baseCard("☀️", "Selamat pagi, " + Store.name(this) + "!",
                "Sebelum mulai scroll, yuk luangkan 1 menit untuk jurnal pagi: bagaimana perasaanmu, apa yang kamu syukuri, dan kamu mau apa hari ini.");
        TextView q = Ui.text(this, "\u201C" + MorningJournal.AFFIRM[(int) (Math.random() * MorningJournal.AFFIRM.length)] + "\u201D", 14, Ui.BLUE, true);
        q.setGravity(Gravity.CENTER);
        q.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        card.addView(q);
        Button write = Ui.button(this, "Tulis jurnal pagi", true);
        write.setOnClickListener(v -> { hide(); MorningActivity.open(this); });
        card.addView(write);
        Button later = Ui.button(this, "Nanti saja (1 jam lagi)", false);
        later.setOnClickListener(v -> { Store.snoozeMorning(this, 60 * 60_000L); hide(); });
        card.addView(later);
        show(card, K_MORNING, fg);
        return true;
    }

    private long posMs(String pkg) { return Store.posMs(this, pkg) + posPending.getOrDefault(pkg, 0L); }

    private void flushPos(long now) {
        lastPosFlush = now;
        for (Map.Entry<String, Long> e : posPending.entrySet()) if (e.getValue() > 0) Store.addPosMs(this, e.getKey(), e.getValue());
        posPending.clear();
    }

    private void showChallengeLock(String pkg) {
        Object[] o = ChallengeActivity.find(Store.chId(this));
        LinearLayout card = baseCard((String) o[1], "Tantangan offline berjalan",
                "Kamu sedang menjalankan \"" + o[2] + "\". " + Usage.label(this, pkg) + " dikunci sampai waktunya habis. Sedikit lagi!");
        countdown = Ui.text(this, "", 30, Ui.BLUE, true);
        countdown.setGravity(Gravity.CENTER);
        card.addView(countdown);
        Button back = Ui.button(this, "Kembali ke tantangan", true);
        back.setOnClickListener(v -> { hide(); ChallengeActivity.open(this); });
        card.addView(back);
        Button home = Ui.button(this, "Ke layar utama", false);
        home.setOnClickListener(v -> { hide(); goHome(); });
        card.addView(home);
        show(card, K_CHAL, pkg);
        updateCountdown(System.currentTimeMillis());
    }

    private void updateCountdown(long now) {
        if (countdown == null) return;
        if (overlayKind == K_CHAL) {
            long s = Math.max(0, (Store.chEnd(this) - now) / 1000);
            countdown.setText(String.format(java.util.Locale.US, "%02d:%02d", s / 60, s % 60));
        } else if (overlayKind == K_PAUSE || (overlay == null && pauseUntil > now)) {
            long s = Math.max(0, (pauseUntil - now) / 1000);
            countdown.setText(String.format(java.util.Locale.US, "%02d:%02d", s / 60, s % 60));
        } else {
            Calendar c = Calendar.getInstance();
            c.add(Calendar.DAY_OF_YEAR, 1);
            c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0);
            long m = (c.getTimeInMillis() - now) / 60000;
            countdown.setText("Terbuka lagi dalam " + (m / 60) + " jam " + (m % 60) + " menit (besok 00.00)");
        }
    }

    /** Kartu putih di tengah layar dengan ikon, judul dan keterangan. */
    private LinearLayout baseCard(String icon, String title, String sub) { return Cards.base(this, icon, title, sub); }

    /** Pertanyaan growth mindset: tombol aksi baru aktif setelah dijawab. */
    /** Catatan singkat saat sinyal detak jantung ikut mendukung. Tidak menyebut emosi/diagnosis. */
    private void addHeartNote(LinearLayout card) {
        if (!hrBoosted) return;
        hrBoosted = false;
        int b = HeartRate.bpm();
        TextView t = Ui.text(this, "♥ Detak jantungmu" + (b > 0 ? " (" + b + " bpm)" : "") + " sedang di atas detak istirahatmu, jadi pengingat ini muncul sedikit lebih awal. Coba tarik napas pelan.", 13, Color.parseColor("#BE123C"), false);
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        t.setBackground(Ui.round(Color.parseColor("#FFF1F2"), Ui.dp(this, 12)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 8);
        card.addView(t, lp);
    }

    private void addQuestion(LinearLayout card, List<Button> acts) { Cards.question(this, card, acts); }

    /** Buka darurat: PIN pendamping jika ada, jika tidak tekan lama. */
    private void addEmergency(LinearLayout card, String pkg) {
        Integer lim = Store.limits(this).get(pkg);
        int limit = lim == null ? 60 : lim;
        int left = Emergency.leftMin(this, pkg, limit), times = Emergency.leftTimes(this, pkg);
        LinearLayout box = Ui.column(this);
        box.setLayoutParams(Ui.fullW(this, 12));
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        card.addView(box);
        if (left <= 0 || times <= 0) {
            TextView t = Ui.text(this, "Kuota buka darurat hari ini sudah habis", 13.5f, Ui.WARN, true);
            t.setGravity(Gravity.CENTER);
            box.addView(t);
            TextView d = Ui.text(this, "Kamu sudah memakai " + Emergency.usedMin(this, pkg) + " dari " + Emergency.quotaMin(limit) + " menit (" + Emergency.count(this, pkg)
                    + "/" + Emergency.MAX_TIMES + " kali). Aplikasi ini tidak bisa dibuka lagi sampai besok pukul 00.00.", 12.5f, Ui.MUTED, false);
            d.setGravity(Gravity.CENTER);
            box.addView(d);
            return;
        }
        TextView link = Ui.text(this, "Buka darurat · sisa " + left + " mnt, " + times + " kali hari ini", 13, Ui.MUTED, true);
        link.setGravity(Gravity.CENTER);
        link.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        box.addView(link);
        link.setOnClickListener(v -> {
            // jeda mindfulness satu menit sebelum boleh membuka
            link.setClickable(false);
            long end = System.currentTimeMillis() + Emergency.MINDFUL_SEC * 1000L;
            Runnable[] r = new Runnable[1];
            r[0] = () -> {
                if (overlay == null || link.getParent() == null) return;
                long ms = end - System.currentTimeMillis();
                if (ms > 0) {
                    link.setText("Tarik napas dulu… " + (ms / 1000 + 1) + " detik\nKalau masih perlu setelah ini, kamu boleh membuka.");
                    h.postDelayed(r[0], 250);
                } else {
                    link.setText("Masih perlu membuka?");
                    unlockControl(box, pkg, limit);
                }
            };
            r[0].run();
        });
    }

    private void unlockControl(LinearLayout box, String pkg, int limit) {
        String pin = Store.pin(this);
        int give = Math.min(Emergency.SESSION, Emergency.leftMin(this, pkg, limit));
        if (pin.isEmpty()) {
            Button b = Ui.button(this, "Buka " + give + " menit (tekan lama)", false);
            b.setOnClickListener(v -> Toast.makeText(this, "Tekan lama untuk membuka", Toast.LENGTH_SHORT).show());
            b.setOnLongClickListener(v -> { emergency(pkg, limit); return true; });
            box.addView(b);
            return;
        }
        LinearLayout r = Ui.row(this);
        r.setLayoutParams(Ui.fullW(this, 6));
        EditText et = new EditText(this);
        et.setHint("PIN pendamping");
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        et.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button ok = Ui.button(this, "Buka " + give + " mnt", true);
        ok.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        ok.setOnClickListener(x -> {
            if (pin.equals(et.getText().toString().trim())) emergency(pkg, limit);
            else { et.setText(""); et.setError("PIN salah"); }
        });
        r.addView(et);
        r.addView(ok);
        box.addView(r);
        et.requestFocus();
    }

    private void emergency(String pkg, int limit) {
        int m = Emergency.grant(this, pkg, limit);
        if (m <= 0) { hide(); return; }
        emergencyUntil.put(pkg, System.currentTimeMillis() + m * 60_000L);
        Store.inc(this, "emergency");
        Store.log(this, "Buka darurat " + m + " mnt: " + Usage.label(this, pkg) + " (" + Emergency.count(this, pkg) + "/" + Emergency.MAX_TIMES + ", "
                + Emergency.usedMin(this, pkg) + "/" + Emergency.quotaMin(limit) + " mnt)");
        hide();
    }

    private void show(LinearLayout card, int kind, String pkg) {
        TextView keep = countdown; // hide() mengosongkan countdown milik kartu baru
        hide();
        countdown = keep;
        FrameLayout root = new FrameLayout(this) {
            @Override public boolean dispatchKeyEvent(KeyEvent event) {
                if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) return true; // tombol kembali tidak menutup kartu
                return super.dispatchKeyEvent(event);
            }
        };
        root.setBackgroundColor(Color.parseColor("#D90B1F4D"));
        root.setClickable(true);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        FrameLayout center = new FrameLayout(this);
        int m = Ui.dp(this, 20);
        center.setPadding(m, m, m, m);
        int w = Math.min(getResources().getDisplayMetrics().widthPixels - 2 * m, Ui.dp(this, 420));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(w, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        center.addView(card, clp);
        sv.addView(center, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        root.addView(sv, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.CENTER;
        lp.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        try {
            wm.addView(root, lp);
            overlay = root;
            overlayKind = kind;
            overlayPkg = pkg;
            card.setScaleX(0.9f); card.setScaleY(0.9f); card.setAlpha(0f);
            card.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(220).start();
            vibrate();
        } catch (Exception e) {
            Store.log(this, "Kartu gagal tampil (izin tampil di atas aplikasi?)");
        }
    }

    private void hide() {
        if (overlay != null) {
            try { wm.removeView(overlay); } catch (Exception ignored) { }
        }
        overlay = null;
        overlayKind = K_NONE;
        overlayPkg = null;
        countdown = null;
    }

    private void goHome() {
        startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private void vibrate() {
        try {
            Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v != null && v.hasVibrator()) v.vibrate(VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE));
        } catch (Exception ignored) { }
    }

    // ------------------------------------------------------------------ notifikasi latar

    private void channels() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel("sg_run", "Penjaga berjalan", NotificationManager.IMPORTANCE_MIN);
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
    }

    private Notification runningNotif(String title, String text) {
        PendingIntent pi = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, "sg_run")
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
    }

    private void refreshNotif(Map<String, Integer> limits) {
        int blocked = 0;
        Set<String> keys = limits.keySet();
        for (String k : keys) {
            Long u = used.get(k);
            if (limits.get(k) > 0 && u != null && u >= limits.get(k) * 60_000L) blocked++;
        }
        String text = keys.size() + " aplikasi dibatasi · " + blocked + " terkunci hari ini · "
                + Store.stat(this, "nudge") + " pengingat · " + Store.stat(this, "pause") + " jeda";
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.notify(1, runningNotif("Smart Guardian menjaga fokusmu", text));
    }
}
