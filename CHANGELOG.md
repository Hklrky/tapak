# Changelog TAPAK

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
