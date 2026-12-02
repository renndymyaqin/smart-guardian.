# Smart Guardian · Aplikasi Android (versi lengkap)

Aplikasi ini menjalankan model **Smart Guardian** dari artikel Briliant (2026) langsung di ponsel Android, lengkap seperti prototipe UI.

## Fitur
| Fitur | Isi |
|---|---|
| **Onboarding** | nama, persetujuan privasi, izin, tujuan, tes minat RIASEC 12 butir → arketipe + radar minat |
| **Aturan pemakaian** | tiap aplikasi diberi **batas harian** (15–180 menit) yang **disepakati** pengguna dan pendamping (nama + PIN). Batas hanya bisa diubah dengan PIN |
| **Blokir di tengah layar** | saat batas harian habis, aplikasi dikunci sampai besok. Kartu muncul **di tengah layar** dengan latar gelap, berisi **pertanyaan growth mindset** yang wajib dijawab dulu, lalu tombol **Masuk ruang meditasi** |
| **Intervensi bertingkat** | pemakaian tanpa jeda: Tingkat 1 pengingat (40 mnt), Tingkat 2 pilihan alihan (55 mnt), Tingkat 3 jeda paksa (70 mnt). Mode demo: 1, 2, 3 menit. Semua berupa kartu tengah + pertanyaan growth mindset |
| **Ruang meditasi** | napas 4-6, napas kotak, body scan, demo 30 detik, lalu check-in suasana hati |
| **Jurnal pendeteksi growth mindset** | tulis kalimat bebas → aplikasi mendeteksi frasa pola pikir tetap ("aku tidak bisa", "aku bodoh", …) dan kata bertumbuh ("belajar", "mencoba", "belum", …), memberi skor, label, dan **saran kalimat pengganti** |
| **Insights & Quests** | waktu layar, pickups, keseimbangan kategori, progres batas harian, misi harian + XP dan peringkat |
| **Pencegahan uninstall** | izin *admin perangkat* membuat Android menolak menghapus Smart Guardian. Layar untuk mematikan perlindungan dijaga kartu PIN di tengah layar. Uninstall resmi: **Aturan pemakaian → Matikan perlindungan & izinkan uninstall** (perlu PIN, berlaku 10 menit) |
| **Pelindung (Aksesibilitas)** | selama aturan berjalan, halaman *Paksa berhenti*, *Copot pemasangan*, pencabutan izin *Akses penggunaan* / *Tampil di atas aplikasi lain*, dan mematikan Pelindung sendiri langsung ditutup lalu muncul kartu PIN di tengah layar. PIN benar = akses dibuka 3 menit. Pelindung juga menyalakan ulang penjaga bila dimatikan sistem |
| **Profil** | arketipe, statistik mindset, riwayat jurnal, izin, log keputusan |

Buka darurat 5 menit: dengan PIN pendamping (atau tekan lama jika PIN belum dibuat). Semua data hanya disimpan di ponsel.

## Mengambil APK
Setiap push ke `main` otomatis dibangun oleh GitHub Actions. Buka tab **Actions** → proses terbaru bercentang hijau → **Artifacts** → unduh **SmartGuardian-APK** (berisi `app-debug.apk`).

## Memasang di HP
1. Kirim `app-debug.apk` ke HP lalu buka. Izinkan **Instal aplikasi tidak dikenal**; bila Play Protect memperingatkan, pilih **Tetap instal**.
2. Ikuti onboarding dan berikan izin **Akses penggunaan**, **Tampil di atas aplikasi lain**, **Notifikasi**.
3. Di **Aturan pemakaian**, pilih aplikasi dan batas hariannya, isi nama yang menyepakati dan PIN, lalu **Simpan kesepakatan**.
4. Samsung/Xiaomi/Oppo: **Info aplikasi → Baterai → Tidak dibatasi**. Jika izin abu-abu: **Info aplikasi → ⋮ → Izinkan pengaturan terbatas**.

Tips presentasi: biarkan **Mode demo** menyala dan beri batas 15 menit pada satu aplikasi; kartu tingkat 1 muncul setelah 1 menit pemakaian.
