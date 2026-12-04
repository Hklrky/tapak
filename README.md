# 🏃‍♂️ TAPAK — Android GPS Activity & Route Tracker

**TAPAK v2.0.0** adalah aplikasi pelacak aktivitas olahraga untuk **Android**
dengan tema gelap modern + aksen neon lime, peta **OpenStreetMap (OSMDroid)**
tanpa API peta berbayar, dan **update otomatis di dalam aplikasi**.

> 30 fitur baru + 24 bug diperbaiki di v2.0.0 — lihat `FEATURES_TAPAK.md`,
> `FIXES.md`, dan `CHANGELOG.md`.

---

## ✨ Fitur Utama v2.0

* **🔔 Update otomatis + notifikasi global:** aplikasi memeriksa `update.json`
  saat dibuka dan tiap 6 jam via WorkManager (walau aplikasi ditutup). Bila ada
  versi baru, muncul notifikasi dengan tombol **Download** / **Nanti**.
  Download memakai DownloadManager, APK diverifikasi **SHA-256** dari
  `update.json`, lalu dipasang lewat FileProvider — tanpa buka browser.
  Fallback: GitHub Releases API bila `update.json` tidak bisa dibaca.
  FCM sengaja tidak dipakai: cek berkala (pull) sudah cukup dan tanpa server.
* **⏸️ Pause / resume & auto-pause:** tombol JEDA/LANJUT, auto-pause bila
  berhenti 10 detik, lanjut otomatis saat bergerak lagi.
* **📊 Split per km, grafik pace & elevasi, ETA target** — plus voice feedback
  Bahasa Indonesia tiap kilometer.
* **🗺️ Peta realtime:** GPS 1 detik / 2 meter, polyline bergradasi menurut
  kecepatan, marker Start/Finish, mode malam peta, cache tile offline.
* **🏅 Target harian/bulanan, streak harian, badge** (5K, 10K, streak, 100/500 km).
* **💾 Ekspor GPX/CSV, impor GPX, bagikan aktivitas, backup/restore JSON,**
  catatan & foto per aktivitas, filter & pencarian riwayat.
* **📱 Widget home, pengingat olahraga harian, layar kunci saat lari,**
  unit metrik/imperial, hemat baterai, deteksi GPS lemah.
* **🔐 Login Google + email (Firebase)** seperti sebelumnya. Kalau Google
  Login selalu "dibatalkan", hampir pasti SHA-1 keystore belum didaftarkan
  di Firebase (debug & release punya SHA-1 berbeda, keduanya wajib ada) —
  panduan lengkap: [`docs/GOOGLE_LOGIN.md`](docs/GOOGLE_LOGIN.md). Di layar
  login ada tombol "Kenapa Google Login gagal?" dengan checklist yang sama.

---

## 🌐 Website

Website resmi TAPAK: **https://tapak.bayarkuy.web.id** — landing page,
Kebijakan Privasi (`/privacy`), dan Syarat Layanan (`/terms`). Kodenya ada di
folder [`website/`](website/) (HTML + CSS + JS statis, tanpa CDN/framework).

Deploy: upload isi folder `website/` ke document root subdomain
`tapak.bayarkuy.web.id` di cPanel — cara lengkapnya ada di
[`website/README.md`](website/README.md). URL home page dan privasi di atas
adalah yang diisi di OAuth consent screen Google (proyek `tapak-hub`), jadi
halaman-halaman itu harus benar-benar bisa dibuka.

---

## 🛠️ Teknologi

* **Bahasa & UI:** Java, XML Layouts, Material Components (DayNight)
* **Peta & Lokasi:** OSMDroid 6.1.20, Android `LocationManager` (GPS + Network)
* **Penyimpanan:** `SharedPreferences` + Gson (via `ActivityStore` — tahan JSON rusak)
* **Background:** WorkManager 2.9.0 (cek update 6 jam, pengingat harian)
* **Build:** Gradle, JDK 17, Android SDK (`compileSdk 35` / `targetSdk 35`),
  GitHub Actions

---

## 📁 Struktur Project (v2.0)

```text
tapak/
├── .github/workflows/
│   ├── build-apk.yml   # Build tiap push ke main/master
│   └── release.yml     # Release otomatis saat tag v*.*.* dibuat
├── app/
│   ├── build.gradle    # versionCode 5, versionName 2.0.0
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml   # FileProvider, widget, receiver update
│       ├── java/com/tapak/tracker/
│       │   ├── MainActivity.java        # pelacakan + semua fitur v2.0
│       │   ├── ActivityModel.java       # + note, foto, split, elevasi
│       │   ├── ActivityAdapter.java     # filter/pencarian, anti NO_POSITION
│       │   ├── ActivityStore.java       # simpan/baca/backup (tahan corrupt)
│       │   ├── StatsCalculator.java     # pace, kalori MET, streak, ETA
│       │   ├── GpxUtil.java             # ekspor/impor GPX + CSV
│       │   ├── Achievements.java        # badge
│       │   ├── VoiceFeedback.java       # TTS per km
│       │   ├── ShareHelper.java         # bagikan via FileProvider
│       │   ├── SettingsManager.java     # semua preferensi
│       │   ├── PaceChartView.java       # grafik pace & elevasi
│       │   ├── UpdateChecker.java       # cek update.json / Releases API
│       │   ├── UpdateCheckWorker.java   # WorkManager 6 jam
│       │   ├── UpdateNotificationHelper.java
│       │   ├── UpdateActionReceiver.java
│       │   ├── ApkInstaller.java        # download + SHA-256 + instal
│       │   ├── ReminderWorker.java      # pengingat harian
│       │   ├── TapakWidget.java         # widget home
│       │   ├── LiveUpdateManager.java   # wrapper kompatibilitas
│       │   ├── FirebaseAuthHelper.java
│       │   └── LoginActivity.java
│       └── res/
│           ├── layout/ (activity_main, activity_login, item_activity,
│           │            dialog_settings, widget_tapak)
│           ├── values/ (colors, dimens, themes, strings)
│           ├── drawable/ (liquid glass, stat card, button)
│           └── xml/ (file_paths, tapak_widget_info)
├── update.json           # sumber update: versionCode, apk_url, sha256, ...
├── FEATURES_TAPAK.md     # 30 fitur baru bernomor
├── FIXES.md              # 28 bug yang diperbaiki (24 di v2.0.0 + 4 di v2.0.1)
└── CHANGELOG.md
```

---

## 🔄 Cara Update di Dalam Aplikasi (untuk pengguna)

1. Buka TAPAK — bila ada update, muncul dialog atau notifikasi.
2. Tekan **Download** (atau **Download & Pasang** di dialog).
3. Izinkan **"Instal aplikasi tak dikenal"** untuk TAPAK bila diminta
   (Pengaturan → Aplikasi → TAPAK → Instal aplikasi tak dikenal).
4. APK diunduh ke `Download/TAPAK/`, dicek SHA-256-nya, lalu installer
   Android terbuka. Selesai — data riwayat tidak hilang.

Notifikasi update juga muncul walau aplikasi tidak dibuka (WorkManager
memeriksa tiap 6 jam). Tekan **Nanti** untuk mengabaikan versi itu.

## 🚀 Cara Membuat Release (untuk developer)

```bash
# 1. Naikkan versionCode/versionName di app/build.gradle
# 2. Commit & push
git add -A && git commit -m "feat: ..." && git push origin main
# 3. Buat tag — workflow release.yml jalan otomatis
git tag v2.0.0
git push origin v2.0.0
```

Workflow `release.yml` akan: build APK release (ditandatangani keystore
dari secret — bila secret belum diisi workflow GAGAL dengan pesan jelas,
bukan diam-diam memakai keystore acak), membuat **GitHub Release**
dengan changelog dari commit sejak tag sebelumnya, mengunggah APK +
`update.json` (berisi `versionCode`, `versionName`, `apk_url`, `sha256`,
`min_sdk`, `force_update`), lalu commit `update.json` +
`releases/tapak-latest.apk` kembali ke `main` (dengan `[skip ci]`).

Tanpa tag, workflow `build-apk.yml` tetap build tiap push ke `main` dan
memperbarui `update.json` + `releases/tapak-latest.apk`.

> Catatan: `update.json` di repo berisi `sha256: ""` sebagai placeholder
> sebelum release pertama v2.0.0 — workflow akan mengisinya otomatis.
> Bila `sha256` kosong, `ApkInstaller` melewati verifikasi hash (dan tetap
> menginstal dari URL yang sama dengan `update.json`).

---

## 🔑 Keystore & Update (baca dulu — sekali saja)

TAPAK memakai **satu keystore penandatangan yang sama selamanya**.
Keystore adalah identitas aplikasi: bila diganti, pengguna lama tidak
bisa update (Android menolak APK dengan sertifikat berbeda) dan harus
uninstall dulu — riwayat lokal mereka hilang.

**Syarat:** Android 8.0+ (`minSdk 26`). APK v2.0.0 ke atas tidak bisa
dipasang di Android 7 ke bawah.

**Cara membuat keystore (sekali saja, di PC yang punya keytool):**

```bash
bash tools/make-keystore.sh
```

Skrip itu meminta password (tidak ditampilkan, tidak disimpan di file),
membuat `tools/tapak-release.keystore` + `tools/tapak-keystore.b64`, dan
mencetak fingerprint SHA-1/SHA-256. Simpan keystore + password di password
manager. **Jangan commit keystore ke GitHub, jangan kirim lewat chat.**

**Isi GitHub Secrets** (repo `Hklrky/tapak` → Settings → Secrets and
variables → Actions):

| Secret | Isi |
|---|---|
| `KEYSTORE_BASE64` | isi file `tapak-keystore.b64` (satu baris) |
| `KEYSTORE_PASSWORD` | password keystore |
| `KEY_ALIAS` | `tapak` |
| `KEY_PASSWORD` | password key |

Setelah secret diisi, semua build (`build-apk.yml` tiap push dan
`release.yml` tiap tag) memakai keystore itu dan APK ditandatangani
v1 + v2. Bila secret belum diisi, workflow **gagal** dengan pesan jelas —
sengaja, supaya tidak pernah lagi ada keystore acak tiap runner yang
membuat update gagal terpasang.

## 📱 Catatan Penggunaan

* **Izin:** Lokasi (GPS), Notifikasi (Android 13+), dan "Instal aplikasi tak
  dikenal" untuk update in-app. Untuk pelacakan stabil saat layar mati, atur
  izin lokasi ke **Izinkan sepanjang waktu** bila diperlukan.
* **Pengaturan:** tombol ⚙️ di header — suara, auto-pause, hemat baterai,
  mode malam peta, pengingat, unit, berat badan, target, backup/restore,
  impor GPX, ekspor CSV, logout.

## ⚙️ Parameter yang Mudah Disesuaikan

* **Target mingguan:** konstanta `WEEKLY_GOAL_KM` di `MainActivity.java`
  (target harian/bulanan di Pengaturan aplikasi).
* **Interval GPS:** di `MainActivity.startLocationUpdates` (default 1 dtk/2 m,
  hemat baterai 5 dtk/10 m).
* **Interval cek update:** `UpdateCheckWorker` (default 6 jam).
* **Nama paket:** `applicationId` di `app/build.gradle`.
