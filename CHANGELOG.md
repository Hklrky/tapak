# Changelog TAPAK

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
Login Google + email (Firebase), peta OSMDroid realtime, statistik live,
Lari/Gowes/Jalan, target mingguan, Kudos, kartu PNG, build APK otomatis.
