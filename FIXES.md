# TAPAK v2.0 — Daftar Bug yang Diperbaiki

Semua bug di bawah ini ditemukan dengan membaca kode v1.3 (bukan karangan),
dan perbaikannya ada di kode.

| # | Bug (v1.3) | Lokasi lama | Perbaikan (v2.0) |
|---|-----------|-------------|------------------|
| 1 | GPS listener tidak pernah dilepas — `requestLocationUpdates` tanpa `removeUpdates`, `MyLocationNewOverlay` tidak dimatikan, tidak ada `onDestroy` | `MainActivity.java` | `onDestroy()` + `onPause()` (bila tidak merekam): `removeUpdates`, `disableMyLocation`, `mapView.onDestroy()`, Handler & TTS dilepas |
| 2 | `Gson.fromJson` bisa kembalikan `null` (JSON `"null"`/rusak) → `activityList` null → NPE di adapter, streak, simpan | `MainActivity.loadActivities` | `ActivityStore.load()` tidak pernah kembalikan null; data rusak dicadangkan ke `activities_corrupt_backup` |
| 3 | `holder.getAdapterPosition()` bisa `NO_POSITION` (-1) → `activityList.get(-1)` crash | `ActivityAdapter` + listener di `MainActivity` | Dicek `NO_POSITION` di adapter; listener memakai item hasil filter (`getShownItem`) |
| 4 | "Lanjut Rekam" di dialog simpan tidak memulihkan `segmentStartRealtimeMs` → waktu berhenti dihitung | `MainActivity.showSaveDialog` | `pauseTracking()` dulu, "Lanjut" memanggil `resumeTracking()` yang memulihkan segment |
| 5 | "Total mingguan" menjumlah SEMUA riwayat, bukan minggu ini | `MainActivity.updateWeeklyGoalUI` | `StatsCalculator.weeklyTotalKm` — hanya minggu ISO ini (Senin awal, minimal 4 hari) |
| 6 | Hanya `GPS_PROVIDER`, tanpa fallback, tanpa filter akurasi — di dalam ruangan tidak ada lokasi; titik lompat merusak jarak | `MainActivity.startLocationUpdates`, `onLocationChanged` | Tambah `NETWORK_PROVIDER`, tolak titik akurasi > 50 m, status "GPS: Lemah" |
| 7 | Interval GPS 2 dtk / 3 m — tidak realtime | `MainActivity` | 1 dtk / 2 m saat aktif (5 dtk / 10 m bila hemat baterai) |
| 8 | `onLocationChanged` memanggil `animateTo` di setiap titik — peta meloncat terus | `MainActivity` | Hanya ikuti bila sedang merekam |
| 9 | Ekspor GPX: judul tidak di-escape XML (`&`, `<`, `>` merusak file) + `getExternalStoragePublicDirectory` deprecated | `MainActivity.exportActivityAsGpx` | `GpxUtil.escapeXml` + tulis ke `getExternalFilesDir` + bagikan FileProvider |
| 10 | Kartu PNG: judul panjang meluber keluar kartu | `MainActivity.exportActivityAsPng` | Judul dipotong dengan `breakText` + `…` |
| 11 | Update hanya dialog saat dibuka, tombolnya buka browser — tanpa notifikasi, tanpa download in-app, tanpa verifikasi | `LiveUpdateManager` | `UpdateChecker` + notifikasi global + `ApkInstaller` (SHA-256) + WorkManager 6 jam |
| 12 | `LiveUpdateManager` memegang Activity kuat di Thread mentah → leak | `LiveUpdateManager` | `WeakReference<Activity>` + `ExecutorService`; error tidak lagi ditelan diam-diam tanpa jejak |
| 13 | `FirebaseAuthHelper` memakai context Activity untuk `GoogleSignInClient` → leak | `FirebaseAuthHelper` | Pakai `applicationContext` |
| 14 | `saveUserToDatabase` tanpa listener — gagal simpan profil diam-diam | `FirebaseAuthHelper` | `addOnFailureListener` + log |
| 15 | Login email hanya cek tidak kosong — "abc" lolos lalu gagal di Firebase | `LoginActivity.handleEmail` | Validasi `Patterns.EMAIL_ADDRESS` |
| 16 | `bg_liquid_glass_pill.xml` berisi `RelativeLayout` lengkap di folder drawable — bukan drawable valid, bisa gagal build | `res/drawable/bg_liquid_glass_pill.xml` | Diganti shape pill glass yang benar |
| 17 | `proguard-rules.pro` dirujuk di `build.gradle` tapi filenya tidak ada — build release gagal | `app/build.gradle` | File `app/proguard-rules.pro` ditambahkan |
| 18 | `update.json` tidak punya `sha256`, `min_sdk`, `force_update` — update tidak bisa diverifikasi | `update.json`, workflow | Field baru + workflow mengisi SHA-256 file APK otomatis |
| 19 | Streak dilabeli "Weekly Streak" padahal menghitung minggu, dan `WEEK_OF_YEAR` tanpa `minimalDaysInFirstWeek` — minggu pergantian tahun salah | `MainActivity.calculateWeeklyStreak` | Diganti streak HARIAN (`StatsCalculator.dailyStreak`) |
| 20 | Kalori memakai angka tetap per km, tanpa berat badan & durasi | `MainActivity.calculateCalories` | Rumus MET × berat × durasi (fallback rumus lama bila berat tidak diisi) |
| 21 | GPS mati tidak ada pemberitahuan (`onProviderDisabled` tidak di-override) | `MainActivity` | `onProviderDisabled/Enabled` + cek `isProviderEnabled` saat mulai |
| 22 | Izin lokasi ditolak tidak ada penjelasan | `MainActivity.onRequestPermissionsResult` | Status GPS + Toast penjelasan; izin notifikasi Android 13+ diminta terpisah |
| 23 | `build-apk.yml`: `apksigner sign` pada APK debug yang sudah ditandatangani + `update.json` tidak lengkap | `.github/workflows/build-apk.yml` | SHA-256 file dihitung & ditulis ke `update.json`; workflow release baru menangani rilis bertag |
| 24 | Tidak ada cara release bertag — APK hanya di-commit ke repo (membengkak) | — | `.github/workflows/release.yml`: tag `v*.*.*` → GitHub Release + APK + `update.json` otomatis |

## Yang belum bisa diverifikasi di VM ini
Tidak ada Android SDK di VM, jadi APK **tidak** di-build di sini. Build pertama
harus lewat GitHub Actions (push/tag) dan diuji di perangkat Android sungguhan,
terutama: GPS realtime, instal update in-app (izin unknown sources), dan widget.
