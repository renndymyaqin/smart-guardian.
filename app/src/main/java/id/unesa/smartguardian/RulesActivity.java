package id.unesa.smartguardian;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Aturan pemakaian yang disepakati: batas harian per aplikasi, mode intervensi, lama jeda,
 * PIN orang tua/guru, dan siapa yang menyepakati.
 */
public class RulesActivity extends Activity {

    private static final int[] LIMIT_OPTS = {0, 15, 30, 45, 60, 90, 120, 180};
    private boolean fromOnboarding;
    private ScrollView sv;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.NAVY);
        fromOnboarding = getIntent().getBooleanExtra("onboarding", false);
        sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        setContentView(sv);
        boolean asParent = Roles.PARENT.equals(Roles.current(this)) && getIntent().getBooleanExtra("asParent", false);
        if (!Store.pin(this).isEmpty() && !fromOnboarding && !asParent) askPin(); else render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sv.getChildCount() > 0) render(); // segarkan status perlindungan setelah kembali dari Pengaturan
    }

    private void askPin() {
        EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        e.setHint("PIN 4 angka");
        new AlertDialog.Builder(this)
                .setTitle("PIN orang tua / guru")
                .setMessage("Aturan ini sudah disepakati. Masukkan PIN untuk mengubahnya.")
                .setView(e)
                .setCancelable(false)
                .setPositiveButton("Buka", (d, w) -> { if (e.getText().toString().equals(Store.pin(this))) render(); else { Toast.makeText(this, "PIN salah", Toast.LENGTH_SHORT).show(); finish(); } })
                .setNegativeButton("Batal", (d, w) -> finish())
                .show();
    }

    private void render() {
        int y = sv.getScrollY();
        LinearLayout c = Ui.column(this);
        int p = Ui.dp(this, 20);
        c.setPadding(p, Ui.dp(this, 24), p, Ui.dp(this, 40));
        c.addView(Ui.hero(this, "Aturan Pemakaian", "Disepakati bersama orang tua atau guru. Aturan yang disepakati lebih mudah dijalankan daripada larangan sepihak.", R.drawable.il_privacy));

        // 1. batas harian
        c.addView(Ui.label(this, "1 · Batas harian per aplikasi"));
        c.addView(Ui.text(this, "Ketuk aplikasi untuk memilih batas. Jika batas tercapai, aplikasi itu dijeda sampai besok (masih bisa dibuka darurat).", 13, Ui.MUTED, false));
        Map<String, Integer> lim = Store.limits(this);
        Map<String, Long> used = Usage.today(this);
        LinearLayout list = Ui.card(this);
        PackageManager pm = getPackageManager();
        Set<String> seen = new HashSet<>();
        int shown = 0;
        // aplikasi yang sudah diatur tampil paling atas
        for (int pass = 0; pass < 2; pass++) {
            for (ResolveInfo ri : Usage.launcherApps(this)) {
                String pkg = ri.activityInfo.packageName;
                if (pkg.equals(getPackageName()) || seen.contains(pkg)) continue;
                boolean has = lim.containsKey(pkg);
                if ((pass == 0) != has) continue;
                seen.add(pkg);
                shown++;
                LinearLayout r = Ui.row(this);
                r.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
                LinearLayout txt = Ui.column(this);
                txt.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                txt.addView(Ui.text(this, String.valueOf(ri.loadLabel(pm)), 15, Ui.NAVY, has));
                long u = used.getOrDefault(pkg, 0L);
                txt.addView(Ui.text(this, "Hari ini: " + Ui.mins(u) + "  ·  " + Usage.category(pkg), 12, Ui.MUTED, false));
                r.addView(txt);
                TextView v = Ui.text(this, has ? lim.get(pkg) + " mnt/hari" : "Tanpa batas", 13, has ? Color.WHITE : Ui.BLUE, true);
                v.setBackground(Ui.round(has ? Ui.BLUE : Ui.SOFT, Ui.dp(this, 14)));
                v.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
                r.addView(v);
                r.setOnClickListener(x -> pickLimit(pkg, String.valueOf(ri.loadLabel(pm))));
                list.addView(r);
            }
        }
        if (shown == 0) list.addView(Ui.text(this, "Tidak ada aplikasi ditemukan.", 14, Ui.MUTED, false));
        c.addView(list);

        // 2. intervensi bertingkat
        c.addView(Ui.label(this, "2 · Intervensi bertingkat"));
        LinearLayout t = Ui.card(this);
        long[] tier = Store.tiersMs(this);
        t.addView(Ui.text(this, "Untuk aplikasi yang diberi batas, saat dipakai terus tanpa jeda:", 13.5f, Ui.MUTED, false));
        t.addView(Ui.text(this, "Tingkat 1 · Kesadaran (" + tier[0] / 60000 + " mnt): kartu di tengah layar + pertanyaan pola pikir", 14, Ui.NAVY, false));
        t.addView(Ui.text(this, "Tingkat 2 · Alternatif (" + tier[1] / 60000 + " mnt): ajakan ke ruang meditasi atau kembali ke tugas", 14, Ui.NAVY, false));
        t.addView(Ui.text(this, "Tingkat 3 · Jeda disepakati (" + tier[2] / 60000 + " mnt): aplikasi dijeda " + Store.pauseMin(this) + " menit", 14, Ui.NAVY, false));
        TextView sl = Ui.text(this, "Jarak antar pengingat (menit):", 13, Ui.MUTED, false);
        sl.setPadding(0, Ui.dp(this, 10), 0, 0);
        t.addView(sl);
        LinearLayout sr = Ui.row(this);
        for (int m : new int[]{1, 3, 5, 10, 15}) {
            Button bt = Ui.button(this, m + "", Store.step(this) == m);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(Ui.dp(this, 3), Ui.dp(this, 6), Ui.dp(this, 3), 0);
            bt.setLayoutParams(lp);
            bt.setOnClickListener(v -> { Store.setStep(this, m); render(); });
            sr.addView(bt);
        }
        t.addView(sr);
        t.addView(Ui.text(this, "Bawaan 1 menit: pengingat langsung muncul di menit 1, 2, lalu jeda di menit 3.", 12.5f, Ui.MUTED, false));
        TextView eh = Ui.text(this, "Buka darurat (dihitung dari model di artikel)", 14.5f, Ui.NAVY, true);
        eh.setPadding(0, Ui.dp(this, 14), 0, 0);
        t.addView(eh);
        t.addView(Ui.text(this, "Kuota darurat = 10% batas harian (ruang di atas persentil ke-90 baseline 14 hari), minimal " + Emergency.MIN_Q + " dan maksimal "
                + Emergency.MAX_Q + " menit. Maksimal " + Emergency.MAX_TIMES + " kali sehari (tingkat intervensi 1–3), " + Emergency.SESSION
                + " menit sekali buka, dan selalu didahului jeda napas 1 menit. Jika habis, aplikasi tidak bisa dibuka sama sekali sampai besok, termasuk dengan PIN.", 12.5f, Ui.MUTED, false));
        for (java.util.Map.Entry<String, Integer> e : Store.limits(this).entrySet()) {
            if (e.getValue() <= 0) continue;
            TextView q = Ui.dot(this, Ui.BLUE, Usage.label(this, e.getKey()) + ": batas " + e.getValue() + " mnt → darurat " + Emergency.quotaMin(e.getValue())
                    + " mnt (terpakai " + Emergency.usedMin(this, e.getKey()) + ", " + Emergency.count(this, e.getKey()) + "/" + Emergency.MAX_TIMES + " kali)", 12.5f, Ui.NAVY, false);
            t.addView(q);
        }
        t.addView(Ui.text(this, "Lama jeda tingkat 3:", 13, Ui.MUTED, false));
        LinearLayout pr = Ui.row(this);
        for (int m : new int[]{1, 5, 10, 15, 30}) {
            Button bt = Ui.button(this, m + "", Store.pauseMin(this) == m);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(Ui.dp(this, 3), Ui.dp(this, 6), Ui.dp(this, 3), 0);
            bt.setLayoutParams(lp);
            bt.setOnClickListener(v -> { Store.setPauseMin(this, m); render(); });
            pr.addView(bt);
        }
        t.addView(pr);
        c.addView(t);

        // Filter konten & doomscrolling
        c.addView(Ui.label(this, "Filter konten & doomscrolling"));
        LinearLayout fc = Ui.card(this);
        Switch f1 = new Switch(this);
        f1.setText("Blokir konten 18+ dan judi online (TikTok, IG, X/Twitter, Telegram, browser, dll.)");
        f1.setTextColor(Ui.NAVY);
        f1.setChecked(Store.filterOn(this));
        f1.setOnCheckedChangeListener((x, v) -> { Store.setFilterOn(this, v); Store.log(this, "Filter 18+ & judi: " + (v ? "aktif" : "mati")); });
        fc.addView(f1);
        Switch f2 = new Switch(this);
        f2.setText("Deteksi doomscrolling (konten positif tetap boleh)");
        f2.setTextColor(Ui.NAVY);
        f2.setPadding(0, Ui.dp(this, 10), 0, 0);
        f2.setChecked(Store.doomOn(this));
        f2.setOnCheckedChangeListener((x, v) -> { Store.setDoomOn(this, v); Store.log(this, "Deteksi doomscrolling: " + (v ? "aktif" : "mati")); });
        fc.addView(f2);
        Switch f3 = new Switch(this);
        f3.setText("Mode ketat: blokir penuh X/Twitter, Telegram, Reddit, Tumblr, MiChat");
        f3.setTextColor(Ui.NAVY);
        f3.setPadding(0, Ui.dp(this, 10), 0, 0);
        f3.setChecked(Store.strictOn(this));
        f3.setOnCheckedChangeListener((x, v) -> { Store.setStrictOn(this, v); Store.log(this, "Mode ketat: " + (v ? "aktif" : "mati")); });
        fc.addView(f3);
        Switch f4 = new Switch(this);
        f4.setText("Kunci video & foto layar penuh di X/Twitter, Telegram, Reddit, serta X/Telegram versi web dan situs pengunduh videonya (disarankan)");
        f4.setTextColor(Ui.NAVY);
        f4.setPadding(0, Ui.dp(this, 10), 0, 0);
        f4.setChecked(Store.mediaLock(this));
        f4.setOnCheckedChangeListener((x, v) -> { Store.setMediaLock(this, v); Store.log(this, "Kunci media layar penuh: " + (v ? "aktif" : "mati")); });
        fc.addView(f4);
        // Filter DNS keluarga: memblokir situs dewasa di semua browser dan aplikasi
        LinearLayout dn = Ui.column(this);
        dn.setPadding(0, Ui.dp(this, 12), 0, 0);
        dn.addView(Ui.text(this, Store.dnsLocked(this) ? "✓ Filter DNS keluarga terpasang & dikunci" : "Lapisan tambahan: filter DNS keluarga", 14.5f, Store.dnsLocked(this) ? Ui.OK : Ui.NAVY, true));
        dn.addView(Ui.text(this, "Memblokir ribuan situs dewasa di semua browser (Chrome, dll.) dan mengaktifkan SafeSearch, tanpa membaca isi layar. Caranya: Pengaturan → Koneksi → Pengaturan koneksi lainnya → DNS Pribadi → pilih \"Nama host penyedia DNS pribadi\" → tempel: family.adguard-dns.com", 12.5f, Ui.MUTED, false));
        Button cp = Ui.button(this, "Salin alamat DNS & buka Pengaturan", false);
        cp.setOnClickListener(v -> {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("dns", "family.adguard-dns.com"));
            Toast.makeText(this, "Tersalin: family.adguard-dns.com — tempel di DNS Pribadi", Toast.LENGTH_LONG).show();
            try { startActivity(new Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS)); } catch (Exception ex) { startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)); }
        });
        dn.addView(cp);
        Button lk = Ui.button(this, Store.dnsLocked(this) ? "Buka kunci DNS" : "Sudah dipasang, kunci dengan PIN", !Store.dnsLocked(this));
        lk.setOnClickListener(v -> { Store.setDnsLocked(this, !Store.dnsLocked(this)); Store.log(this, "Kunci DNS keluarga: " + (Store.dnsLocked(this) ? "aktif" : "mati")); render(); });
        dn.addView(lk);
        fc.addView(dn);
        fc.addView(Ui.text(this, "Video/foto dewasa tanpa tulisan tidak bisa dikenali dari teks. Di aplikasi yang banyak konten seperti itu, mode ketat memblokir aplikasinya sepenuhnya (bisa dibuka 15 menit dengan PIN).", 12.5f, Ui.MUTED, false));
        int dm = Store.step(this);
        fc.addView(Ui.text(this, "Doomscrolling = " + ContentMonitor.minSwipes(dm) + "+ geseran dalam " + ContentMonitor.windowMs(dm) / 60000
                + " menit dengan konten mayoritas bukan positif. Konten edukatif, ibadah, olahraga, dan keterampilan tidak memakan batas harian dan tidak memicu pengingat.", 13, Ui.MUTED, false));
        if (!ProtectorService.active(this))
            fc.addView(Ui.text(this, "Butuh Pelindung (Aksesibilitas) aktif, lihat bagian Perlindungan di bawah.", 13, Ui.AMBER, true));
        c.addView(fc);

        // 3. PIN dan kesepakatan
        c.addView(Ui.label(this, "3 · Kesepakatan"));
        LinearLayout k = Ui.card(this);
        k.addView(Ui.text(this, "PIN orang tua / guru (opsional)", 15, Ui.NAVY, true));
        k.addView(Ui.text(this, "Jika diisi, mengubah aturan dan membuka jeda darurat membutuhkan PIN ini.", 13, Ui.MUTED, false));
        EditText pin = new EditText(this);
        pin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        pin.setHint(Store.pin(this).isEmpty() ? "Kosongkan jika tidak memakai PIN" : "PIN tersimpan (isi untuk mengganti)");
        k.addView(pin);
        k.addView(Ui.text(this, "Disepakati oleh", 15, Ui.NAVY, true));
        EditText who = new EditText(this);
        who.setHint("Contoh: " + Store.name(this) + " & Ibu");
        who.setText(Store.agreedBy(this));
        k.addView(who);
        if (!Store.agreedAt(this).isEmpty())
            k.addView(Ui.text(this, "Terakhir disepakati: " + Store.agreedAt(this), 12.5f, Ui.OK, true));
        c.addView(k);

        Button save = Ui.button(this, "Simpan kesepakatan & aktifkan penjaga", true);
        save.setOnClickListener(v -> {
            String ps = pin.getText().toString().trim();
            if (!ps.isEmpty()) {
                if (ps.length() < 4) { Toast.makeText(this, "PIN minimal 4 angka", Toast.LENGTH_SHORT).show(); return; }
                Store.setPin(this, ps);
            }
            if (Store.limits(this).isEmpty()) { Toast.makeText(this, "Pilih minimal satu aplikasi dan batas hariannya.", Toast.LENGTH_LONG).show(); return; }
            boolean first = Store.agreedAt(this).isEmpty();
            Store.setAgreed(this, who.getText().toString().trim().isEmpty() ? Store.name(this) : who.getText().toString().trim());
            Store.log(this, "Kesepakatan disimpan: " + Store.limits(this).size() + " aplikasi diberi batas harian, jeda " + Store.pauseMin(this) + " mnt" + ", pengingat tiap " + Store.step(this) + " mnt");
            if (!Perms.all(this)) { Toast.makeText(this, "Lengkapi izin di Profil → Izin agar penjaga bisa bekerja.", Toast.LENGTH_LONG).show(); }
            else { Store.setEnabled(this, true); startForegroundService(new Intent(this, GuardService.class)); }
            if (first) Store.addXp(this, 30);
            startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
            finish();
        });
        c.addView(save);
        c.addView(Ui.label(this, "Perlindungan uninstall"));
        LinearLayout pc = Ui.card(this);
        boolean act = AdminReceiver.active(this);
        pc.addView(Ui.text(this, act ? "✓  Aktif: aplikasi tidak bisa dihapus" : "Belum aktif", 15, act ? Ui.OK : Ui.NAVY, true));
        pc.addView(Ui.text(this, act
                ? "Untuk menghapus Smart Guardian secara resmi, tekan tombol di bawah. Semua perlindungan dibuka 10 menit untuk uninstall."
                : "Aktifkan supaya penjaga tidak bisa dihapus diam-diam saat aturan berjalan.", 13, Ui.MUTED, false));
        Button pb = Ui.button(this, act ? "Matikan perlindungan & izinkan uninstall" : "Aktifkan perlindungan", !act);
        pb.setOnClickListener(v -> {
            if (AdminReceiver.active(this)) {
                AdminReceiver.remove(this);
                Store.log(this, "Uninstall diizinkan 10 menit (disetujui dengan PIN)");
                Toast.makeText(this, "Perlindungan dimatikan. Silakan uninstall dalam 10 menit.", Toast.LENGTH_LONG).show();
                c.postDelayed(this::render, 600);
            } else startActivity(AdminReceiver.request(this));
        });
        pc.addView(pb);
        boolean prot = ProtectorService.active(this);
        TextView pt = Ui.text(this, prot ? "✓  Pelindung aktif: Paksa berhenti & cabut izin dikunci" : "Pelindung (Aksesibilitas) belum aktif", 15, prot ? Ui.OK : Ui.NAVY, true);
        pt.setPadding(0, Ui.dp(this, 14), 0, 0);
        pc.addView(pt);
        pc.addView(Ui.text(this, "Mencegah Smart Guardian dihentikan paksa, dicabut izinnya, atau pelindungnya dimatikan tanpa PIN, dan menyalakan ulang penjaga bila dimatikan sistem."
                + (prot ? "" : " Di menu Aksesibilitas pilih \"Pelindung Smart Guardian\" → Aktifkan. Jika tidak bisa dipilih: Info aplikasi → ⋮ → Izinkan pengaturan terbatas."), 13, Ui.MUTED, false));
        if (!prot) {
            Button ab = Ui.button(this, "Aktifkan pelindung", true);
            ab.setOnClickListener(v -> startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));
            pc.addView(ab);
        }
        if (Store.pin(this).isEmpty()) {
            TextView w = Ui.text(this, "Buat PIN pendamping di bagian 3 supaya perlindungan bisa dibuka dengan PIN.", 13, Ui.AMBER, true);
            w.setPadding(0, Ui.dp(this, 8), 0, 0);
            pc.addView(w);
        }
        c.addView(pc);

        if (Store.pin(this).length() > 0) {
            Button rm = Ui.button(this, "Hapus PIN", false);
            rm.setOnClickListener(v -> { Store.setPin(this, ""); render(); });
            c.addView(rm);
        }

        sv.removeAllViews();
        sv.addView(c);
        sv.post(() -> sv.scrollTo(0, y));
    }

    private void pickLimit(String pkg, String label) {
        String[] items = new String[LIMIT_OPTS.length];
        for (int i = 0; i < LIMIT_OPTS.length; i++) items[i] = LIMIT_OPTS[i] == 0 ? "Tanpa batas" : LIMIT_OPTS[i] + " menit per hari";
        new AlertDialog.Builder(this)
                .setTitle("Batas harian " + label)
                .setItems(items, (d, w) -> {
                    Map<String, Integer> m = Store.limits(this);
                    if (LIMIT_OPTS[w] == 0) m.remove(pkg); else m.put(pkg, LIMIT_OPTS[w]);
                    Store.setLimits(this, m);
                    render();
                })
                .show();
    }
}
