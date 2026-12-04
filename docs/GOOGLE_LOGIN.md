# Google Login TAPAK — Cara Konfigurasi

Login Google TAPAK memakai Firebase Authentication. Kalau login selalu
"dibatalkan" padahal kamu tidak membatalkannya, itu hampir pasti masalah
konfigurasi di bawah ini — bukan bug di HP kamu.

> Proyek Firebase: **tapak-hub** · Package name: **com.tapak.tracker**

## 1. Daftarkan SHA-1 di Firebase (paling sering jadi penyebab)

SHA-1 adalah sidik jari keystore penandatangan. Keystore **debug** dan
keystore **release** punya SHA-1 yang **berbeda** — keduanya harus ada di
Firebase Console > Project settings > Your apps > com.tapak.tracker >
"Add fingerprint".

**SHA-1 debug** (keystore bawaan Android Studio):

```bash
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android
```

**SHA-1 release** (keystore konsisten TAPAK, dibuat sekali dengan
`tools/make-keystore.sh`):

```bash
keytool -list -v -keystore tapak-release.keystore -alias tapak
```

Salin baris `SHA1:` dari masing-masing, lalu tambahkan keduanya sebagai
fingerprint di Firebase.

## 2. Download google-services.json terbaru

Setelah menambah SHA-1, download ulang file konfigurasi:

1. Firebase Console > Project settings > Your apps > com.tapak.tracker
2. Unduh `google-services.json`
3. Timpa file `app/google-services.json` di repo, lalu build ulang

File lama tidak berisi OAuth client yang baru — tanpa ini, aplikasi tidak
mendapat `idToken` dan login gagal.

## 3. Isi OAuth consent screen

Google Cloud Console > APIs & Services > OAuth consent screen:

1. Isi **App name** (TAPAK) dan **User support email**.
2. Kalau status masih **Testing**: tambahkan akun Google kamu di
   **Test users** — akun di luar daftar itu akan ditolak.
3. Kalau sudah siap dipakai semua orang: tekan **Publish App** supaya
   status jadi **In production**.

## 4. Package name harus sama

`com.tapak.tracker` harus sama di tiga tempat: Firebase Console,
`app/build.gradle` (`applicationId`), dan `AndroidManifest.xml`.
Beda satu huruf saja, login gagal.

## 5. Cara cek error (logcat)

Sambungkan HP, jalankan:

```bash
adb logcat -s TAPAK_AUTH
```

Atau lihat pesan di aplikasi — TAPAK menampilkan kode status Google:

| Kode | Arti | Yang harus dilakukan |
|------|------|----------------------|
| 10 | DEVELOPER_ERROR — konfigurasi tidak cocok | SHA-1 belum terdaftar (langkah 1) atau `google-services.json` lama (langkah 2) |
| 12501 | Dibatalkan | Kamu menutup pemilih akun Google |
| 7 | NETWORK_ERROR | Tidak ada internet |
| 8 | INTERNAL_ERROR | Coba lagi sebentar lagi |
| 12500 | SIGN_IN_FAILED | Coba lagi, atau pakai login email |
| Token kosong | `default_web_client_id` tidak ditemukan | `google-services.json` lama/hilang (langkah 2) |

## 6. Setelah ganti keystore, ulangi langkah 1

Keystore baru = SHA-1 baru. Setiap kali keystore diganti (misalnya
keystore hilang dan dibuat ulang), daftarkan SHA-1 barunya di Firebase
dan download ulang `google-services.json`. Pengguna lama yang sudah
install dari keystore lama tidak bisa update tanpa uninstall dulu —
itulah kenapa TAPAK memakai **satu keystore yang sama selamanya**
(lihat README bagian "Keystore & Update").

## Di dalam aplikasi

Layar login punya tombol **"Kenapa Google Login gagal?"** yang
menampilkan checklist di atas. Tidak ada secret yang ditampilkan di
aplikasi.
