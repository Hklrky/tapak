# Changelog TAPAK

## v2.2.0 — 2026-12-06 (versionCode 8)

**Login dihapus total + 30+ fitur besar** (permintaan user):

- **Tanpa login.** `LoginActivity`, `FirebaseAuthHelper`, `google-services.json`,
  dependensi Firebase Auth/Database + `play-services-auth`, plugin
  `google-services`, layout + drawable login — semuanya dihapus. Aplikasi
  langsung masuk ke layar utama. Pengganti: profil lokal (nama di Pengaturan,
  tersimpan di HP saja). `MainActivity` kini LAUNCHER di manifest.
- **Sensor & keselamatan:** sensor detak jantung Bluetooth (BLE) + zona detak
  5 zona dengan peringatan suara; deteksi jatuh (hitung mundur SOS 10 detik);
  SOS darurat (telepon 112 / SMS lokasi ke kontak darurat / bagikan lokasi
  live); altimeter/barometer terkalibrasi GPS; kompas live; langkah (mode
  treadmill/indoor).
- **Latihan:** interval kerja/istirahat × putaran; rencana latihan mingguan
  (5K/10K/Half); mode triathlon/multi-olahraga (segmen tersimpan); lap manual
  + auto-lap; pengumuman suara per km yang bisa dikustom (pace/detak).
- **Rute & peta:** ikuti rute GPX (peringatan keluar rute > 50 m, garis rute
  di peta); layer peta (standar/sepeda/satelit/transportasi); unduh peta
  offline per wilayah; peta panas rute; profil elevasi interaktif (sentuh
  grafik); mode malam peta otomatis 18.00–06.00.
- **Data & analisis:** rekor pribadi per jarak (1K–42K); prediksi waktu lomba
  (Riegel); penasihat pemulihan (6–72 jam); perbandingan split antar sesi;
  kalender latihan; ekspor TCX (Strava/Garmin); impor CSV; backup ZIP semua
  data + restore ZIP.
- **Sosial & cerdas:** tantangan mingguan + papan peringkat lokal; grup/teman;
  cuaca saat ini di layar rekam (Open-Meteo, tanpa API key) + pengingat
  cerdas berbasis cuaca; sinkron Health Connect (langkah + detak istirahat);
  kontrol musik di layar rekam; mode hemat baterai cerdas; widget lebih kaya.
- **Permission baru:** `BLUETOOTH_SCAN`/`BLUETOOTH_CONNECT`, `BODY_SENSORS`,
  `SEND_SMS` (hanya saat SOS diketuk), `HIGH_SAMPLING_RATE_SENSORS` — semua
  dijelaskan di `strings.xml` + Pengaturan.
- **Website ikut diperbarui:** FAQ login diganti (tanpa login), privasi &
  syarat disesuaikan (tidak ada data akun yang dikumpulkan), `website/README.md`
  tanpa bagian OAuth. Detail lengkap: `FEATURES_TAPAK.md` (fitur #31–#67).
- **Cara rilis:** tag `v2.2.0` → build APK + GitHub Release otomatis (seperti
  v2.1.0). Tag dibuat user setelah push ini.

## v2.1.0 — 2026-12-05 (versionCode 7)

Tampilan hidup + rilis otomatis ke GitHub Releases (permintaan user):

- **Tampilan aplikasi tidak lagi kaku.** Semua tombol utama punya efek
  tekan (mengecil sedikit saat ditekan), transisi geser halus. Layar
  utama: kartu statistik lebih membulat + bayangan lembut, animasi masuk
  bertahap saat dibuka (header → kartu waktu → kartu jarak → baris pace →
  tombol MULAI), angka jarak berubah mulus (hitung naik, bukan lompat),
  tombol MULAI berubah warna dengan transisi halus (hijau ↔ oranye),
  pindah tab Rekam/Linimasa dengan fade, ganti mode Lari/Gowes/Jalan
  memberi denyut kecil, item riwayat masuk satu per satu. Semua animasi
  memakai API Android standar (`UiAnimations.java`, `res/anim/`) — tanpa
  dependensi baru, tanpa mengubah logika GPS/perekaman. Penanganan
  WindowInsets edge-to-edge dari v2.0.2 tetap dipertahankan.
- **Website ikut berubah** (`website/`): bahasa desain sama dengan aplikasi
  — hero dengan glow bergerak, mockup HP mengambang, pin peta berdenyut,
  kartu membulat + naik saat disentuh, animasi masuk saat di-scroll
  (IntersectionObserver). Info rilis di landing page kini **otomatis**
  dari GitHub API (`/repos/Hklrky/tapak/releases/latest`): nomor versi,
  tanggal rilis, dan tombol unduh APK mengikuti rilis terbaru — dengan
  fallback statis bila API gagal/offline. Ditambah `website/.htaccess`
  supaya `/privacy` dan `/terms` (tanpa `.html`) bisa dibuka di hosting
  statis cPanel, plus panduan verifikasi domain di Google Search Console
  (DNS TXT via Zone Editor).
- **Rilis otomatis ke GitHub Releases — bukan folder release di repo.**
  `release.yml`: tag `v*.*.*` → build APK release → GitHub Release berisi
  APK + `update.json` sebagai asset, release notes diambil dari seksi versi
  ini di CHANGELOG.md (fallback: daftar commit). `build-apk.yml` (push ke
  main) kini hanya build + verifikasi + upload APK sebagai workflow
  artifact — tanpa commit apa pun ke repo. `UpdateChecker.java`: sumber
  utama update menjadi asset `update.json` di rilis terbaru
  (`.../releases/latest/download/update.json`), fallback tetap GitHub
  Releases API. Folder `releases/` dan file `update.json` di root repo
  **dihapus** — APK tidak lagi disimpan di repo.
- **Cara rilis baru:** cukup buat tag (`git tag v2.1.0 && git push origin
  v2.1.0`) — sisanya otomatis. Tag v2.1.0 sengaja belum dibuat di commit
  ini; user yang membuat tag saat siap.

## v2.0.2 — 2026-12-05 (versionCode 6)

Tampilan responsif + login pihak ketiga (laporan user dari HP, 12.27 WIB) — login dihapus di v2.2.0:

- **Header tidak lagi tertutup status bar (FIXES.md #29).** Penyebabnya:
  `targetSdk 35` memaksa edge-to-edge di Android 15 — status bar &
  navigation bar jadi transparan, konten digambar di belakangnya, dan
  `setStatusBarColor` diabaikan. Sekarang `MainActivity` dan
  `LoginActivity` memakai `WindowCompat.setDecorFitsSystemWindows(false)`
  + `ViewCompat.setOnApplyWindowInsetsListener`: header diberi padding
  `statusBarInsets`, bottom nav diberi padding `navigationBarInsets`
  (padding dasar dicatat dulu supaya tidak menumpuk). Teks status GPS
  dipendekkan ("GPS: Lemah (10m)") dan pill dibatasi 150dp + ellipsize,
  tombol Update jadi ikon saja — header muat di layar 360dp.
- **Tab Rekam responsif (FIXES.md #29).** `layoutRecord` jadi
  `ConstraintLayout`: peta mengisi sisa ruang, kartu bawah dibungkus
  `NestedScrollView` (`constrainedHeight`) sehingga bisa di-scroll bila
  layar pendek — tombol MULAI selalu bisa dijangkau. Judul riwayat di
  `item_activity.xml` dipotong dengan ellipsize bila terlalu panjang.
- **Login pihak ketiga selalu "dibatalkan" (FIXES.md #30).** Diagnosis dari
  kode: `FirebaseAuthHelper` memakai `default_web_client_id` dari
  `google-services.json` (proyek tapak-hub, package com.tapak.tracker,
  ada 1 OAuth client web) — file itu ada dan benar. Penyebab paling
  mungkin: SHA-1 keystore (debug & release berbeda) belum didaftarkan
  di Firebase → Google mengembalikan kode 10 (DEVELOPER_ERROR) yang
  berakhir sebagai RESULT_CANCELED, jadi terlihat "dibatalkan" padahal
  user tidak membatalkan. Perbaikan kode: pesan error diterjemahkan
  ke Bahasa Indonesia per kode status (10/7/8/12501/12500/4),
  `hasWebClientId()` mencegah membuka pemilih akun yang pasti gagal
  bila web client ID hilang, tombol bantuan di layar login menampilkan
  dialog checklist, dan panduan lengkap di
  `docs/GOOGLE_LOGIN.md` (daftar SHA-1 debug + release, download
  ulang google-services.json, OAuth consent screen, cek logcat).
- Dependensi baru: `androidx.core:core:1.13.1` (WindowInsets API).
  `LoginActivity` memakai `windowSoftInputMode="adjustResize"` supaya
  keyboard tidak menutupi kolom email/password.

## v2.0.1 — 2026-12-05 (versionCode 5, perbaikan build)

Perbaikan build yang gagal di GitHub Actions (log: `MainActivity.java:1242:
cannot find symbol: method onDestroy()`):

- `MainActivity.onDestroy()`: `mapView.onDestroy()` → `mapView.onDetach()`
  (OSMDroid `MapView` tidak punya `onDestroy()`; `onDetach()` adalah API
  cleanup yang benar). Lihat FIXES.md #25.
- Android Gradle Plugin 8.2.0 → **8.5.2** (teruji untuk `compileSdk 35`,
  kompatibel Gradle 8.7 yang dipakai workflow). Warning
  "AGP hanya teruji sampai compileSdk 34" hilang.
- `minSdk` 24 → **26 (Android 8.0+)** di `app/build.gradle`, `update.json`,
  kedua workflow, dan `UpdateChecker` (default fallback).
- Keystore konsisten: `signingConfigs.release` baru di `app/build.gradle`
  (baca `keystore.properties` / env, v1 + v2 signing). Workflow
  `build-apk.yml` dan `release.yml` kini **wajib** memakai secret
  `KEYSTORE_BASE64` + `KEYSTORE_PASSWORD`/`KEY_ALIAS`/`KEY_PASSWORD` dan
  GAGAL dengan pesan jelas bila secret belum diisi — tidak ada lagi
  keystore acak tiap runner yang membuat APK update gagal terpasang
  (signature mismatch). Langkah `apksigner sign` ulang pada APK yang
  sudah ditandatangani dihapus, diganti `apksigner verify --verbose`.
- Baru: `tools/make-keystore.sh` (buat keystore sekali di PC, cetak
  fingerprint, instruksi isi GitHub Secrets) dan `.gitignore`
  (`keystore.properties`, `*.keystore`, `*.jks` tidak di-commit).
- **Yang harus dilakukan user sekali:** jalankan
  `bash tools/make-keystore.sh`, isi 4 GitHub Secrets di atas, lalu
  push/tag ulang. Sampai secret diisi, workflow build akan gagal —
  itu disengaja.

## v2.0.0 — 2026-12-04 (versionCode 5)

### 30 fitur baru
Lihat daftar lengkap bernomor di `FEATURES_TAPAK.md`:
update checker realtime + notifikasi global + download & pasang update di dalam
APK (verifikasi SHA-256), pause/resume, auto-pause, split per km, grafik pace &
elevasi, ekspor GPX/CSV, impor GPX, bagikan aktivitas, target harian/bulanan,
streak harian, badge/pencapaian, mode offline peta, dark/light + mode malam peta,
unit metrik/imperial, voice feedback per km, layar kunci saat lari, filter &
pencarian riwayat, statistik mingguan/bulanan, deteksi GPS lemah, hemat baterai,
backup/restore JSON, widget home, pengingat olahraga, foto aktivitas, catatan
per aktivitas, ETA target, perbandingan dengan aktivitas sebelumnya, dan
polyline bergradasi + marker Start/Finish.

### Bug yang diperbaiki
24 bug — lihat `FIXES.md` (GPS listener bocor, NPE Gson null, total mingguan
salah, GPX rusak, `bg_liquid_glass_pill.xml` bukan drawable, `proguard-rules.pro`
hilang, dan lain-lain).

### Tampilan
Tema gelap modern + aksen neon lime `#A3E635` / hijau `#22C55E` (senada Kebell),
kartu liquid glass diperluas, statistik live lebih besar, bottom navigation
tetap 2 tab (Rekam / Linimasa) dengan tombol Update & Pengaturan di header.

### Otomatisasi
- `build-apk.yml`: `update.json` kini berisi `sha256` (file APK), `min_sdk`,
  `force_update`, `apk_url`.
- `release.yml` (baru): `git tag v2.0.0 && git push origin v2.0.0` → build APK,
  buat GitHub Release otomatis + upload APK & `update.json`, commit
  `update.json` + `releases/tapak-latest.apk` kembali ke `main`.

## v1.3 — sebelumnya (versionCode 4)
peta OSMDroid realtime, statistik live,
Lari/Gowes/Jalan, target mingguan, Kudos, kartu PNG, build APK otomatis.
