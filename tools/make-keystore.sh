#!/usr/bin/env bash
# TAPAK — Buat keystore penandatangan SEKALI, pakai selamanya.
#
# Jalankan di PC/laptop yang punya keytool (JDK / Android Studio), BUKAN
# di VM Muse (tidak ada keytool di sana) dan BUKAN di GitHub Actions.
#   bash tools/make-keystore.sh
#
# Skrip ini:
#   1. Meminta password keystore + password key (tidak ditampilkan saat
#      diketik, tidak ditulis ke file, tidak dicetak ke log).
#   2. Membuat tapak-release.keystore (RSA 2048, berlaku 10000 hari,
#      alias "tapak") di folder ini.
#   3. Membuat tapak-keystore.b64 (base64 keystore) untuk GitHub Secret
#      KEYSTORE_BASE64.
#   4. Mencetak fingerprint SHA-1 / SHA-256 untuk dicocokkan dengan APK.
#
# PENTING: keystore ini adalah identitas TAPAK. Bila hilang atau diganti,
# pengguna lama TIDAK BISA update (signature mismatch) dan harus uninstall
# dulu. Simpan file .keystore + password di tempat aman (password manager),
# JANGAN commit ke GitHub, JANGAN kirim lewat chat.
set -euo pipefail

OUT_DIR="$(cd "$(dirname "$0")/.." && pwd)/tools"
KEYSTORE="$OUT_DIR/tapak-release.keystore"
B64_FILE="$OUT_DIR/tapak-keystore.b64"

command -v keytool >/dev/null 2>&1 || { echo "ERROR: keytool tidak ditemukan. Instal JDK 17 / Android Studio dulu."; exit 1; }

if [ -f "$KEYSTORE" ]; then
  echo "ERROR: $KEYSTORE sudah ada. Jangan buat keystore baru — pakai yang lama."
  echo "Bila memang hilang dan sadar risikonya (pengguna lama harus uninstall), hapus file itu dulu lalu jalankan lagi."
  exit 1
fi

echo "=== TAPAK — buat keystore (sekali saja) ==="
echo "Password TIDAK ditampilkan saat diketik dan TIDAK disimpan di file."
read -r -s -p "Password keystore (min. 6 karakter): " STORE_PASS; echo
read -r -s -p "Ulangi password keystore: " STORE_PASS2; echo
read -r -s -p "Password key (boleh sama dengan password keystore): " KEY_PASS; echo
[ -n "$STORE_PASS" ] && [ "$STORE_PASS" = "$STORE_PASS2" ] || { echo "ERROR: password kosong atau tidak cocok."; exit 1; }
[ -n "$KEY_PASS" ] || { echo "ERROR: password key kosong."; exit 1; }

keytool -genkeypair -v \
  -keystore "$KEYSTORE" \
  -alias tapak \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass "$STORE_PASS" -keypass "$KEY_PASS" \
  -dname "CN=TAPAK, OU=Dev, O=TAPAK, L=Surabaya, S=East Java, C=ID"

base64 -w 0 "$KEYSTORE" > "$B64_FILE"

echo ""
echo "=== Selesai. Simpan ini di tempat aman, JANGAN commit ke GitHub ==="
echo "Keystore : $KEYSTORE"
echo "Base64   : $B64_FILE"
echo ""
keytool -list -v -keystore "$KEYSTORE" -storepass "$STORE_PASS" -alias tapak \
  | grep -E "SHA1:|SHA256:|Alias name|Valid from" || true
echo ""
echo "=== Isi GitHub Secrets (repo Hklrky/tapak > Settings > Secrets and variables > Actions) ==="
echo "  KEYSTORE_BASE64    : isi file $B64_FILE (satu baris, tanpa spasi)"
echo "  KEYSTORE_PASSWORD  : password keystore yang baru kamu ketik"
echo "  KEY_ALIAS          : tapak"
echo "  KEY_PASSWORD       : password key yang baru kamu ketik"
echo ""
echo "Setelah secret diisi, push / tag ulang — workflow akan memakai keystore ini untuk SEMUA build."
