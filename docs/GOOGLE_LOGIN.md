# Login Google — DIHAPUS di TAPAK v2.2.0

**Sejak v2.2.0, TAPAK tidak lagi memakai login sama sekali.**

Dokumen ini dulu berisi panduan pendaftaran SHA-1 keystore di Firebase,
OAuth consent screen, dan pemecahan masalah login Google. Semua itu sudah
tidak relevan:

- `LoginActivity.java` — **dihapus**
- `FirebaseAuthHelper.java` — **dihapus**
- `app/google-services.json` — **dihapus dari repo**
- Dependensi `firebase-auth`, `firebase-database`, `play-services-auth`
  dan plugin `google-services` — **dihapus dari `build.gradle`**
- `activity_login.xml` + drawable login (`bg_login_*`, `bg_logo_orb`) — **dihapus**
- Entri `LoginActivity` di `AndroidManifest.xml` — **dihapus**; `MainActivity`
  sekarang langsung menjadi LAUNCHER

## Yang menggantikan login

- Aplikasi langsung masuk ke layar utama — **tidak ada layar login yang
  memblokir**.
- Profil pengguna bersifat **lokal**: nama bisa diedit di Pengaturan →
  `etUserName`, tersimpan di `SharedPreferences` (`SettingsManager.userName()`),
  tidak pernah dikirim ke server mana pun.
- Tidak ada data akun yang dikumpulkan (lihat `website/privacy.html`).

## Bila kamu masih melihat layar login / tombol Google

Berarti APK lama (v2.1.0 ke bawah) masih terpasang. Perbarui ke v2.2.0 dari
GitHub Releases — update checker di dalam aplikasi tetap bekerja seperti
biasa.
