# Smart Guardian · Aplikasi Android (MVP)

Aplikasi ini menjalankan logika **intervensi bertingkat** dari artikel Smart Guardian (Briliant, 2026) langsung di ponsel Android:

| Tingkat | Kapan | Yang terjadi |
|---|---|---|
| 1 · Kesadaran | pemakaian aplikasi pilihan tanpa jeda ≥ 40 menit (demo: 1 menit) | notifikasi lembut + getar singkat |
| 2 · Alternatif | ≥ 55 menit (demo: 2 menit) | kartu pilihan di layar: jeda napas 1 menit, kembali ke tugas, atau nanti saja |
| 3 · Jeda disepakati | ≥ 70 menit (demo: 3 menit) | aplikasi itu **diblokir** layar penuh selama 1, 5, 10, atau 15 menit sesuai kesepakatan. Telepon, pesan, dan aplikasi lain tetap bisa dipakai |

Hitungan di-reset otomatis bila kamu berhenti sendiri selama 2 menit. Ada tombol **Buka darurat** (tahan lama) di layar jeda. Ada juga latihan napas **Active Calm** 1 menit dan log keputusan untuk ditunjukkan ke penguji.

Privasi: semua data disimpan di ponsel (SharedPreferences). Tidak ada internet, rekam layar, atau keylogger. Integrasi smartband belum dipasang di versi ini.

---

## Cara membuat file APK

### Cara A — lewat GitHub, tanpa instal apa pun (disarankan)
1. Buat akun di github.com, lalu klik **New repository** → beri nama `smart-guardian` → **Create**.
2. Klik **uploading an existing file**, lalu seret **seluruh isi folder ini** (termasuk folder `.github`, `app`, `gradle`) → **Commit changes**.
   - Kalau folder `.github` tidak ikut terunggah (tersembunyi), buat manual: **Add file → Create new file**, ketik nama `.github/workflows/build-apk.yml`, lalu tempel isi file `build-apk.yml` dari folder ini.
3. Buka tab **Actions**. Proses "Build APK Smart Guardian" berjalan sekitar 3–6 menit.
4. Setelah ada centang hijau, klik proses itu → bagian **Artifacts** → unduh **SmartGuardian-APK** (berisi `app-debug.apk`).

### Cara B — lewat Android Studio di laptop
1. Instal Android Studio, lalu **File → Open** → pilih folder ini.
2. Tunggu sinkronisasi Gradle selesai (butuh internet).
3. **Build → Build App Bundle(s) / APK(s) → Build APK(s)**. File ada di `app/build/outputs/apk/debug/app-debug.apk`.

## Cara memasang di HP
1. Kirim `app-debug.apk` ke HP (WhatsApp ke diri sendiri / Google Drive), lalu buka filenya.
2. Izinkan **Instal aplikasi tidak dikenal** untuk aplikasi yang membuka file itu. Jika Play Protect memberi peringatan, pilih **Tetap instal** (wajar untuk aplikasi buatan sendiri).
3. Buka **Smart Guardian**, lalu:
   - Bagian 1: berikan izin **Akses penggunaan**, **Tampil di atas aplikasi lain**, dan **Notifikasi**.
   - Bagian 2: pilih aplikasi yang ingin dikendalikan (mis. TikTok, Instagram, YouTube, game).
   - Bagian 3: biarkan **Mode demo** menyala untuk presentasi (ambang 1, 2, 3 menit), pilih lama jeda.
   - Tekan **Aktifkan penjaga**.
4. Khusus Samsung/Xiaomi/Oppo: buka **Pengaturan → Aplikasi → Smart Guardian → Baterai → Tidak dibatasi (Unrestricted)** supaya penjaga tidak dimatikan sistem.
   - Jika izin tampak abu-abu ("pengaturan terbatas"), buka **Info aplikasi → titik tiga ⋮ → Izinkan pengaturan terbatas**, lalu ulangi.

## Skenario demo di depan penguji (mode demo)
1. Buka TikTok/Instagram dan scroll terus.
2. Menit ke-1: notifikasi + getar (tingkat 1).
3. Menit ke-2: kartu pilihan muncul di atas aplikasi (tingkat 2).
4. Menit ke-3: aplikasi diblokir layar penuh dengan hitung mundur (tingkat 3). Coba buka lagi aplikasinya, layar jeda muncul lagi.
5. Kembali ke Smart Guardian dan tunjukkan **Log keputusan** dan statistik hari ini.

Struktur kode: `GuardService.java` (mesin intervensi), `MainActivity.java` (pengaturan & izin), `AppPickerActivity.java`, `BreathActivity.java` (Active Calm), `Store.java` (penyimpanan lokal).
