# TAPAK — Daftar Fitur

Semua fitur di bawah ini benar-benar ada di kode (bukan hanya daftar).
Versi: **2.2.0** (versionCode 8). Fitur lama v1.3–v2.1.0 tetap ada, kecuali
login pihak ketiga yang **dihapus di v2.2.0** (lihat bagian v2.2.0).

## v2.2.0 — tanpa login + 30+ fitur besar (2026-12-06)

**Login dihapus total:** `LoginActivity.java`, `FirebaseAuthHelper.java`,
`app/google-services.json`, dependensi Firebase Auth / Database /
`play-services-auth` + plugin `google-services`, `activity_login.xml` dan
drawable login — semuanya dihapus. `MainActivity` langsung menjadi LAUNCHER.
Pengganti: profil lokal (nama di Pengaturan, `SharedPreferences`).

| # | Fitur baru v2.2.0 | File implementasi |
|---|-------|-------------------|
| 31 | Sensor detak jantung Bluetooth (BLE) — pindai sabuk dada/jam tangan (service 0x180D), detak live di layar rekam, detak maks/rata-rata tersimpan per aktivitas | `BleHeartRateManager.java`, `SettingsManager.hrSensorEnabled`, `MainActivity` (tombol + `tvHeartRate`) |
| 32 | Zona detak jantung (5 zona dari 220−umur) + zona pace, dengan peringatan suara bila keluar zona target | `HeartRateZones.java`, `VoiceFeedback.announceZoneWarning`, Pengaturan |
| 33 | Latihan interval — kerja/istirahat (detik) × putaran, state machine + pengumuman suara tiap fase | `IntervalTrainer.java`, Pengaturan (`etIntervalWork/Rest/Rounds`) |
| 34 | Rencana latihan mingguan — 5K / 10K / Half Marathon dari volume minggu lalu, 7 hari dengan tipe + jarak | `TrainingPlan.java`, dialog Pengaturan → Rencana |
| 35 | Ikuti rute GPX — navigasi rute, peringatan suara + toast bila keluar jalur (> 50 m), garis rute hijau di peta | `RouteFollower.java`, `MainActivity.drawFollowRouteOnMap`, dialog Ikuti Rute |
| 36 | Berbagi lokasi live — tautan Google Maps lokasi saat ini lewat aplikasi chat apa pun | `EmergencyManager.shareLiveLocation`, tombol di Pengaturan |
| 37 | SOS darurat — dialog: telepon 112, bagikan lokasi, SMS lokasi ke kontak darurat (izin SMS diminta saat dipakai) | `EmergencyManager.java`, tombol 🆘 di layar rekam |
| 38 | Deteksi jatuh — benturan > 25 m/s² lalu 1,5 detik tidak bergerak → hitung mundur 10 detik → SOS otomatis | `FallDetector.java`, `MainActivity.showFallSosDialog` |
| 39 | Mode triathlon / multi-olahraga — satu sesi berisi segmen Lari/Gowes/Jalan, tersimpan sebagai aktivitas "Triathlon" | `MultiSportManager.java`, `ActivityModel.SportSegment` |
| 40 | Mode treadmill / indoor — jarak diperkirakan dari langkah (sensor step counter), GPS tidak dipakai untuk jarak | `StepCounter.java`, Pengaturan |
| 41 | Layer peta — ganti layer dari tombol 🗺️: standar, sepeda (CycleMap), satelit (Esri), transportasi | `MapLayerManager.java`, tombol `btnMapLayer` |
| 42 | Unduh peta offline per wilayah — unduh tile area yang terlihat di layar via OSMDroid CacheManager | `OfflineMapManager.java`, tombol di Pengaturan |
| 43 | Foto di waypoint — foto + koordinat per titik, tersimpan di aktivitas | `WaypointManager.java`, `MainActivity.capturePhoto` (foto ikut koordinat) |
| 44 | Cuaca saat ini di layar rekam — suhu, angin, deskripsi Bahasa Indonesia (Open-Meteo, tanpa API key), peringatan bila hujan | `WeatherManager.java`, `tvLiveInfo` |
| 45 | Sinkron Health Connect — baca langkah hari ini + detak istirahat dari aplikasi kesehatan HP | `HealthConnectManager.java`, tombol di Pengaturan |
| 46 | Ekspor ke Strava — TCX (kompatibel Strava/Garmin) dari dialog unduh aktivitas | `TcxExporter.java`, `MainActivity.exportActivityAsTcx` |
| 47 | Impor dari CSV — impor riwayat format CSV TAPAK | `CsvImporter.java`, tombol Impor CSV di Pengaturan |
| 48 | Rekor pribadi per jarak — terbaik 1K / 5K / 10K / 21K / 42K dari riwayat, dialog Rekor | `PersonalRecords.java`, dialog Profil/Rekor |
| 49 | Prediksi waktu lomba — rumus Riegel (5K/10K/Half/Maraton) dari rekor 5K terbaik | `RacePredictor.java`, dialog Rekor |
| 50 | Penasihat pemulihan — saran jam istirahat (6–72 jam) setelah menyimpan aktivitas, dari jarak + durasi + detak | `RecoveryAdvisor.java`, toast setelah simpan |
| 51 | Tantangan mingguan + papan peringkat lokal — target km mingguan, peringkat kamu vs teman (data lokal) | `ChallengeManager.java`, `FriendManager.java`, dialog Tantangan |
| 52 | Grup / teman — tambah teman + km mingguannya ke papan peringkat lokal | `FriendManager.java`, dialog Tambah Teman |
| 53 | Peta panas rute (heatmap) — semua rute riwayat digambar samar di peta | `HeatmapManager.java`, Pengaturan |
| 54 | Profil elevasi interaktif — sentuh grafik pace/elevasi untuk melihat info per km | `PaceChartView.java` (touch + marker) |
| 55 | Perbandingan split antar sesi — bandingkan split tiap km dengan aktivitas sebelumnya di olahraga yang sama | `SplitComparator.java`, tombol di detail aktivitas |
| 56 | Kalender latihan — ringkasan bulan ini + kalender teks per hari | `TrainingCalendar.java`, dialog Kalender |
| 57 | Pengingat cerdas berbasis cuaca — pengingat harian mengecek cuaca dulu; bila hujan, sarankan treadmill/indoor | `ReminderWorker.java` + `WeatherManager` |
| 58 | Kontrol musik di layar rekam — tombol 🎵 putar/jeda (ketuk), lagu berikutnya (tahan) via media key | `MusicControls.java`, tombol `btnMusic` |
| 59 | Mode hemat baterai saat rekam — interval GPS adaptif menurut kecepatan + layar diredupkan saat merekam | `SmartBatteryManager.java`, Pengaturan |
| 60 | Kalibrasi altimeter / barometer — ketinggian dari sensor tekanan, dikalibrasi dari GPS di awal sesi | `BarometerAltimeter.java`, `tvAltitude` |
| 61 | Kompas — arah mata angin live dari sensor rotation vector | `CompassManager.java`, `tvCompass` |
| 62 | Lap manual + auto-lap per km — tombol 🏁 LAP + auto-lap tiap km, daftar lap tersimpan per aktivitas | `LapManager.java`, tombol `btnLap`, `ActivityModel.lapSeconds` |
| 63 | Pengumuman suara per km yang bisa dikustom — pace dan/atau detak jantung bisa diaktifkan terpisah | `VoiceFeedback.announceKmFull`, Pengaturan |
| 64 | Widget layar kunci yang lebih kaya — total km hari ini + judul aktivitas terakhir | `TapakWidget.java` |
| 65 | Backup cloud lokal (ZIP) + pulihkan — ekspor semua data (riwayat + pengaturan) sebagai ZIP, restore mendukung ZIP | `BackupZipManager.java`, tombol Backup ZIP di Pengaturan |
| 66 | Mode malam peta otomatis — peta gelap sendiri pukul 18.00–06.00 (bisa dimatikan di Pengaturan) | `MainActivity.applyNightMap`, Pengaturan |
| 67 | Profil lokal tanpa akun — nama pengguna di Pengaturan, tersimpan di HP saja | `SettingsManager.userName/ageYears/sosContact`, dialog Profil |

**Permission baru di v2.2.0** (`AndroidManifest.xml`, semua dijelaskan di `strings.xml`):
`BLUETOOTH_SCAN` + `BLUETOOTH_CONNECT` (sensor detak BLE, Android 12+),
`BODY_SENSORS` (detak dari sensor tubuh), `SEND_SMS` (SOS — hanya saat
pengguna mengetuk SOS), `HIGH_SAMPLING_RATE_SENSORS` (deteksi jatuh).

## v2.1.0 — tampilan hidup & rilis otomatis ke GitHub Releases (2026-12-05)

- Tampilan hidup: layar utama dengan animasi masuk bertahap, angka jarak
  berubah mulus, warna tombol MULAI bertransisi halus, pindah tab dengan
  fade, item riwayat masuk satu per satu (`UiAnimations.java`, `res/anim/`).
  (Animasi layar login v2.1.0 ikut terhapus bersama login di v2.2.0.)
- Website ikut berubah: animasi masuk saat di-scroll, hero glow bergerak,
  mockup HP mengambang; info rilis otomatis dari GitHub Releases API
  (versi + tanggal + tombol unduh), fallback statis bila offline.
- Rilis otomatis: tag `v*.*.*` → GitHub Release (APK + `update.json`
  sebagai asset, notes dari CHANGELOG.md); APK tidak lagi disimpan di repo
  (folder `releases/` + `update.json` root dihapus); `UpdateChecker`
  membaca asset `update.json` di rilis terbaru, fallback Releases API.

## v2.0.2 — tampilan responsif & login pihak ketiga (2026-12-05)

- Tampilan edge-to-edge: header & bottom nav memakai WindowInsets, tidak
  lagi tertutup status bar / gesture bar (FIXES.md #29).
- Tab Rekam responsif: kartu bawah bisa di-scroll di layar kecil, tombol
  MULAI selalu terjangkau (FIXES.md #29, #31).
- Login pihak ketiga: pesan error diterjemahkan per kode status, dialog
  bantuan di layar login, panduan `docs/GOOGLE_LOGIN.md` (FIXES.md #30).
  **Seluruh fitur login ini dihapus di v2.2.0.**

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
Peta OSMDroid realtime, statistik live (durasi/jarak/pace/kalori), Lari/Gowes/Jalan,
target mingguan, Kudos, kartu PNG (dengan/tanpa background), build APK otomatis
via GitHub Actions. Login pihak ketiga (dulu ada di v2.0–v2.1.0) **dihapus di
v2.2.0** — aplikasi kini tanpa login.
