# TAPAK v2.0 — 30 Fitur Baru

Semua fitur di bawah ini benar-benar ada di kode (bukan hanya daftar).
Versi: **2.1.0** (versionCode 7). Fitur lama v1.3 tetap ada.

## v2.1.0 — tampilan hidup & rilis otomatis ke GitHub Releases (2026-12-05)

- Tampilan hidup: login dengan gradient beranimasi + logo mengambang +
  kartu meluncur masuk + efek tekan tombol; layar utama dengan animasi
  masuk bertahap, angka jarak berubah mulus, warna tombol MULAI bertransisi
  halus, pindah tab dengan fade, item riwayat masuk satu per satu
  (`UiAnimations.java`, `res/anim/`).
- Website ikut berubah: animasi masuk saat di-scroll, hero glow bergerak,
  mockup HP mengambang; info rilis otomatis dari GitHub Releases API
  (versi + tanggal + tombol unduh), fallback statis bila offline.
- Rilis otomatis: tag `v*.*.*` → GitHub Release (APK + `update.json`
  sebagai asset, notes dari CHANGELOG.md); APK tidak lagi disimpan di repo
  (folder `releases/` + `update.json` root dihapus); `UpdateChecker`
  membaca asset `update.json` di rilis terbaru, fallback Releases API.

## v2.0.2 — tampilan responsif & Google Login (2026-12-05)

- Tampilan edge-to-edge: header & bottom nav memakai WindowInsets, tidak
  lagi tertutup status bar / gesture bar (FIXES.md #29).
- Tab Rekam responsif: kartu bawah bisa di-scroll di layar kecil, tombol
  MULAI selalu terjangkau (FIXES.md #29, #31).
- Google Login: pesan error diterjemahkan per kode status, dialog bantuan
  "Kenapa Google Login gagal?" di layar login, panduan
  `docs/GOOGLE_LOGIN.md` (FIXES.md #30).

| # | Fitur | File implementasi |
|---|-------|-------------------|
| 1 | Update checker realtime — cek asset `update.json` di GitHub Release terbaru saat aplikasi dibuka + WorkManager tiap 6 jam, fallback GitHub Releases API | `UpdateChecker.java`, `UpdateCheckWorker.java` |
| 2 | Download & install update di dalam APK — DownloadManager, progres di notifikasi, verifikasi SHA-256 file, instal via FileProvider | `ApkInstaller.java` |
| 3 | Notifikasi global update — NotificationChannel, muncul walau aplikasi ditutup, tombol Download / Nanti | `UpdateNotificationHelper.java`, `UpdateActionReceiver.java` |
| 4 | Pause / resume aktivitas (tombol JEDA / LANJUT, waktu dijeda dengan benar) | `MainActivity.java` (`pauseTracking`/`resumeTracking`) |
| 5 | Auto-pause saat berhenti 10 detik (kecepatan < 0,5 m/s), lanjut otomatis saat bergerak lagi | `MainActivity.java` (`checkAutoPause`) |
| 6 | Split per km — waktu tiap kilometer tersimpan, diumumkan suara, tampil di detail | `MainActivity.java` (`checkSplit`), `ActivityModel.splitsSeconds` |
| 7 | Grafik pace & elevasi — batang pace/km + garis profil elevasi, tanpa library eksternal | `PaceChartView.java` |
| 8 | Ekspor GPX (XML di-escape) & CSV semua riwayat | `GpxUtil.java`, `MainActivity.java` |
| 9 | Impor GPX — pilih file, jadi aktivitas baru dengan jarak dihitung haversine | `GpxUtil.java`, `MainActivity.java` (`importGpxFromUri`) |
| 10 | Bagikan aktivitas — teks, kartu PNG, file GPX/CSV via FileProvider | `ShareHelper.java` |
| 11 | Target harian & bulanan (diatur di Pengaturan, progres di Linimasa) | `SettingsManager.java`, `MainActivity.updateWeeklyGoalUI` |
| 12 | Streak harian (bukan mingguan — bug lama diperbaiki) | `StatsCalculator.dailyStreak` |
| 13 | Pencapaian / badge — 7 badge (5K, 10K, streak 3/7, 100/500 km) | `Achievements.java` |
| 14 | Mode offline peta — cache tile OSMDroid di folder aplikasi | `MainActivity.onCreate` (Configuration) |
| 15 | Dark / light mengikuti sistem (DayNight) + mode malam peta (filter gelap tile) | `res/values/themes.xml`, `MainActivity.applyNightMap` |
| 16 | Unit metrik / imperial (km/mi, pace & kecepatan ikut berubah) | `SettingsManager.java`, `MainActivity.updateLiveStatsUI` |
| 17 | Voice feedback per km (TextToSpeech Bahasa Indonesia) | `VoiceFeedback.java` |
| 18 | Layar kunci saat lari — overlay kunci + layar tetap menyala | `MainActivity.setLocked`, `activity_main.xml` (`layoutLock`) |
| 19 | Riwayat dengan filter olahraga & pencarian teks | `ActivityAdapter.java` (filter), `activity_main.xml` (`etSearch`, `rgFilter`) |
| 20 | Statistik mingguan (hanya minggu ini — bug lama diperbaiki) & bulanan | `StatsCalculator.java` |
| 21 | Deteksi GPS lemah — titik akurasi > 50 m ditolak, status "GPS: Lemah" | `MainActivity.onLocationChanged`, `onProviderDisabled/Enabled` |
| 22 | Hemat baterai — GPS 5 dtk/10 m + timer 2 dtk | `SettingsManager.batterySaver`, `MainActivity.startLocationUpdates` |
| 23 | Backup / restore riwayat JSON (tulis + baca file, bagikan) | `ActivityStore.java`, dialog Pengaturan |
| 24 | Widget home — total minggu ini, streak, jumlah aktivitas | `TapakWidget.java`, `res/layout/widget_tapak.xml`, `res/xml/tapak_widget_info.xml` |
| 25 | Pengingat olahraga harian (jam 07.00, WorkManager 24 jam, tidak ganggu bila sudah olahraga) | `ReminderWorker.java` |
| 26 | Foto aktivitas — kamera, foto dilampirkan ke aktivitas yang disimpan | `MainActivity.capturePhoto`, `ActivityModel.photoUri` |
| 27 | Catatan per aktivitas — diisi saat simpan, tampil di kartu & detail | `MainActivity.showSaveDialog`, `ActivityModel.note` |
| 28 | Estimasi waktu selesai (ETA) ke target harian | `StatsCalculator.estimateFinishSeconds`, `tvEta` |
| 29 | Perbandingan dengan aktivitas sebelumnya (jarak, durasi, pace) | `StatsCalculator.compareWithPrevious` |
| 30 | Polyline bergradasi menurut kecepatan + marker Start/Finish di peta | `MainActivity.addRouteSegment`, `placeStartFinishMarkers` |

## Fitur lama yang tetap ada
Peta OSMDroid realtime, statistik live (durasi/jarak/pace/kalori), Lari/Gowes/Jalan, login Google + email (Firebase — bila Google Login gagal, lihat `docs/GOOGLE_LOGIN.md`),
target mingguan, Kudos, kartu PNG (dengan/tanpa background), login Google + email
(Firebase), build APK otomatis via GitHub Actions.
