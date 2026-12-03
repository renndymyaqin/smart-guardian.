# Smart Guardian · Aplikasi Android (versi lengkap)

Aplikasi ini menjalankan model **Smart Guardian** dari artikel Briliant (2026) langsung di ponsel Android, lengkap seperti prototipe UI.

## Fitur
| Fitur | Isi |
|---|---|
| **Login 3 peran** | **Pengguna** (anak/murid, semua fitur & seluruh datanya sendiri, PIN pribadi opsional), **Orang tua** (PIN pendamping; dasbor tren 7 hari teragregasi, ubah batas & aturan, pesan semangat, bahan obrolan mediasi aktif), **Guru** (PIN guru; dasbor tren, **jam belajar** yang mengunci aplikasi berbatas Senin–Jumat, **tantangan kelas** di Quests, profil minat RIASEC). Sesuai artikel: orang tua & guru hanya melihat tren teragregasi, tanpa isi jurnal, riwayat situs, atau isi chat. Laporan mingguan bisa dibagikan lewat WhatsApp |
| **Splash & kenalan awal** | layar pembuka beranimasi, lalu pertanyaan pendekatan: usia, gangguan yang dihadapi, pemakaian HP, latihan 3 napas sadar ("mari berkesadaran"), dan jurnal pagi pertama |
| **Pop-up jurnal pagi** | setiap hari saat HP/aplikasi pertama dipakai pagi hari (04.00–14.00) muncul kartu di tengah layar: perasaan, rasa syukur, "kamu mau apa hari ini?", dan langkah kecil pertama (otomatis jadi tugas Q1). Bisa ditunda 1 jam |
| **Visual motivasi sinematik** | 7 adegan bergaya film (fajar di puncak, tunas menembus tanah, pendaki menuju puncak, senja di tepi danau, hutan bercahaya, langit berbintang) dengan efek zoom pelan dan kalimat serif yang personal. Muncul di splash, beranda (pesan harian), setiap kartu jeda/blokir, setelah menjawab pertanyaan growth mindset, jurnal pagi, hasil jurnal, habit, meditasi, dan quests. Semua adegan dirender sendiri (bebas hak cipta), skripnya di `design/cinematic/` |
| **Panduan & navigasi** | tutorial terpandu (sorotan berdenyut + kartu penjelasan) saat pertama masuk, **menu samping** (tombol ☰ atau geser dari tepi kiri), bilah atas dengan judul halaman. Semua tombol, kartu, dan pilihan punya umpan balik sentuh: berubah biru saat ditekan, mengecil sedikit, riak, dan getar halus |
| **Onboarding** | nama, persetujuan privasi, izin, tujuan, tes minat RIASEC 48 pernyataan (8 per tipe, skala 5 poin, satu per layar) → kode Holland, rincian minat, arketipe + radar |
| **Aturan pemakaian** | tiap aplikasi diberi **batas harian** (15–180 menit) yang **disepakati** pengguna dan pendamping (nama + PIN). Batas hanya bisa diubah dengan PIN |
| **Blokir di tengah layar** | saat batas harian habis, aplikasi dikunci sampai besok. Kartu muncul **di tengah layar** dengan latar gelap, berisi **pertanyaan growth mindset** yang wajib dijawab dulu, lalu tombol **Masuk ruang meditasi** |
| **Intervensi bertingkat** | pemakaian tanpa jeda: Tingkat 1 pengingat, Tingkat 2 pilihan alihan, Tingkat 3 jeda paksa, muncul di menit 1, 2, 3 (jaraknya bisa diubah: 1/3/5/10/15 menit). Semua berupa kartu tengah + pertanyaan growth mindset |
| **Pendeteksi doomscrolling** | di TikTok, Instagram, Facebook, X/Twitter, YouTube Shorts, dll., setiap konten yang digeser digolongkan **positif** (edukasi, ibadah, olahraga, keterampilan…), **negatif** (kekerasan, drama, kata kasar, hoaks…) atau **netral**. Banyak geseran cepat dengan konten mayoritas bukan positif → kartu tengah "Terdeteksi doomscrolling" + pertanyaan growth mindset + ajakan tantangan offline / meditasi. **Konten positif tetap boleh** dan tidak memakan batas harian |
| **Blokir konten 18+ & judi online** | di media sosial, Telegram, Discord, MiChat, dan browser. Halaman langsung ditutup dan kartu blokir muncul di tengah layar. Label bawaan X/Twitter ("konten berpotensi sensitif", "konten dewasa") ikut terdeteksi. **Mode ketat** memblokir penuh X, Telegram, Reddit, Tumblr, MiChat, termasuk versi web-nya di Chrome/browser lain (buka 15 menit dengan PIN). Di browser, alamat situs dan kata pencarian juga diperiksa (daftar situs dewasa + kata kunci). Lapisan tambahan: panduan **DNS keluarga** (family.adguard-dns.com) yang dikunci PIN |
| **Tantangan offline + timer** | jalan kaki 10 menit (langkah dihitung sensor), peregangan 5 menit, baca buku 15 menit, bantu di rumah, ngobrol langsung, dll. Selama timer berjalan, media sosial & aplikasi berbatas dikunci |
| **Bank pertanyaan growth mindset** | 30 pertanyaan, masing-masing 4 jawaban (2 bertumbuh, 1 tetap, 1 menghindar), diacak di setiap kartu |
| **Rencana & habit (tab Rencana)** | tiap pagi ditanya **"Kamu mau apa hari ini?"** + alasan + energi. Tugas disusun dengan **matriks Eisenhower** (penting/mendesak → kerjakan sekarang, jadwalkan, singkat, kurangi). Habit baru memakai rumus *Setelah [pemicu], aku akan [kebiasaan kecil]* dan dilacak menuju 66 hari. Saran habit dan teknik fokus disesuaikan dengan **tipe RIASEC** |
| **Pengingat tugas saat diblokir** | setiap kartu blokir/pengingat menampilkan niat hari ini dan tugas Q1–Q2 yang belum selesai |
| **Ruang meditasi** | ilustrasi orang bermeditasi (posisi teratai) di tengah aura cahaya yang mengembang–mengempis mengikuti napas, latar berubah warna, partikel cahaya, busur kemajuan. **Musik latar** (Napas Tenang, Mangkuk Bernyanyi, Hujan & Piano, Alam Pagi, Senyap) disintesis sendiri tanpa hak cipta pihak lain, **lonceng** tiap fase napas + getar halus. Latihan: 4–6, box breathing, body scan, 4–7–8, reset kilat. Check-in emoji setelah sesi |
| **Jurnal pendeteksi growth mindset** | tulis kalimat bebas → aplikasi mendeteksi frasa pola pikir tetap ("aku tidak bisa", "aku bodoh", …) dan kata bertumbuh ("belajar", "mencoba", "belum", …), memberi skor, label, dan **saran kalimat pengganti** |
| **Insights & Quests** | waktu layar, pickups, keseimbangan kategori, progres batas harian, misi harian + XP dan peringkat |
| **Pencegahan uninstall** | izin *admin perangkat* membuat Android menolak menghapus Smart Guardian. Layar untuk mematikan perlindungan dijaga kartu PIN di tengah layar. Uninstall resmi: **Aturan pemakaian → Matikan perlindungan & izinkan uninstall** (perlu PIN, berlaku 10 menit) |
| **Pelindung (Aksesibilitas)** | selama aturan berjalan, halaman *Paksa berhenti*, *Copot pemasangan*, pencabutan izin *Akses penggunaan* / *Tampil di atas aplikasi lain*, dan mematikan Pelindung sendiri langsung ditutup lalu muncul kartu PIN di tengah layar. PIN benar = akses dibuka 3 menit. Pelindung juga menyalakan ulang penjaga bila dimatikan sistem |
| **Profil** | arketipe, statistik mindset, riwayat jurnal, izin, log keputusan |

Buka darurat dibatasi sesuai model artikel: kuota 10% dari batas harian (ruang di atas persentil ke-90 baseline 14 hari; min 2, maks 15 menit), maksimal 3 kali sehari (tingkat intervensi 1–3), 5 menit sekali buka, didahului jeda napas 1 menit. Setelah habis, aplikasi tidak bisa dibuka sama sekali sampai besok. Semua data hanya disimpan di ponsel.

## Mengambil APK
Setiap push ke `main` otomatis dibangun oleh GitHub Actions. Buka tab **Actions** → proses terbaru bercentang hijau → **Artifacts** → unduh **SmartGuardian-APK** (berisi `app-debug.apk`).

## Jika pemasangan diblokir
Sejak 30 September 2026, HP Android bersertifikat di Indonesia memeriksa apakah aplikasi berasal dari developer terverifikasi. Pilihan:
1. **Lewat laptop (ADB)**: aktifkan *Opsi pengembang → USB debugging*, sambungkan kabel, lalu `adb install -r SmartGuardian-vXX.apk`. Jalur ADB tidak terkena aturan ini.
2. **Alur lanjutan (sekali saja)**: aktifkan *Opsi pengembang*, ikuti pemeriksaan keamanan, mulai ulang HP, tunggu satu hari, lalu izinkan aplikasi dari developer belum terverifikasi dan pilih **Tetap instal**.
3. **Akun distribusi terbatas (gratis, tanpa KTP, maks. 20 perangkat)** di Android Developer Console, lalu daftarkan nama paket `id.unesa.smartguardian` dengan APK dari repo ini (kunci tanda tangan sudah tetap: `app/smartguardian.jks`).

Jika yang muncul peringatan **Play Protect**: ketuk **Detail lainnya → Tetap instal**.

## Memasang di HP
1. Kirim `app-debug.apk` ke HP lalu buka. Izinkan **Instal aplikasi tidak dikenal**; bila Play Protect memperingatkan, pilih **Tetap instal**.
2. Ikuti onboarding dan berikan izin **Akses penggunaan**, **Tampil di atas aplikasi lain**, **Notifikasi**.
3. Di **Aturan pemakaian**, pilih aplikasi dan batas hariannya, isi nama yang menyepakati dan PIN, lalu **Simpan kesepakatan**.
4. Samsung/Xiaomi/Oppo: **Info aplikasi → Baterai → Tidak dibatasi**. Jika izin abu-abu: **Info aplikasi → ⋮ → Izinkan pengaturan terbatas**.

Tips presentasi: beri batas 15 menit pada satu aplikasi; kartu tingkat 1 muncul setelah 1 menit pemakaian.
