# Website TAPAK — tapak.bayarkuy.web.id

Website statis resmi TAPAK. Vanilla HTML + CSS + JS, tanpa CDN atau framework
eksternal — cepat dan jalan di hosting statis cPanel apa pun.

## File

```text
website/
├── .htaccess           # Apache: /privacy -> privacy.html, /terms -> terms.html
├── index.html          # Landing page (/)
├── privacy.html        # Kebijakan Privasi (/privacy)
├── terms.html          # Syarat Layanan (/terms)
├── README.md           # File ini
└── assets/
    ├── style.css       # Satu CSS untuk semua halaman (+ animasi v2.1.0)
    ├── script.js       # Menu mobile + tahun footer + info rilis GitHub
    └── favicon.svg     # Logo pin lokasi
```

File `.htaccess` WAJIB ikut ter-upload: tanpanya, URL `/privacy` (tanpa
`.html`) yang dipakai di form OAuth akan 404 di hosting statis cPanel —
padahal file `privacy.html` ada. Aturannya membuat `/privacy` dan
`/privacy.html` sama-sama bisa dibuka (begitu juga `/terms` dan
`/terms.html`). Jangan paksa HTTPS di `.htaccess` (SSL subdomain belum
tentu aktif saat pertama upload).

## Deploy ke cPanel

1. Di cPanel, buat subdomain **tapak.bayarkuy.web.id** (Subdomains →
   buat subdomain `tapak`, document root-nya `public_html/tapak` atau folder
   yang kamu pilih).
2. Upload **isi** folder `website/` ini ke document root subdomain tersebut
   (bukan folder `website/`-nya — file `index.html` harus langsung ada di
   document root).
3. Cek di browser (KEDUA bentuk URL harus bisa dibuka — Google memeriksa
   keduanya, dan form OAuth memakai yang tanpa `.html`):
   - `https://tapak.bayarkuy.web.id/` → landing page
   - `https://tapak.bayarkuy.web.id/privacy` → Kebijakan Privasi
   - `https://tapak.bayarkuy.web.id/privacy.html` → Kebijakan Privasi (sama)
   - `https://tapak.bayarkuy.web.id/terms` → Syarat Layanan
   - `https://tapak.bayarkuy.web.id/terms.html` → Syarat Layanan (sama)
   Bila yang tanpa `.html` 404 tapi yang `.html` bisa dibuka, berarti file
   `.htaccess` belum ter-upload (atau mod_rewrite mati) — perbaiki dulu
   sebelum minta verifikasi ke Google.

## Verifikasi domain di Google (Search Console)

Google menolak verifikasi branding OAuth bila kepemilikan domain belum
terbukti ("Website is not registered to you"). Langkah ini hanya bisa
dilakukan pemilik domain (tidak bisa dari kode):

1. Buka [Google Search Console](https://search.google.com/search-console)
   → **Add property** → pilih **Domain** → isi `tapak.bayarkuy.web.id`.
2. Google memberi kode verifikasi **DNS TXT** — salin kode itu.
3. Di cPanel → **Zone Editor** → pilih domain `bayarkuy.web.id` → tambah
   record **TXT** untuk host `tapak` dengan isi kode dari Google.
   (Alternatif: pilih verifikasi **HTML file** di Search Console, lalu
   upload file HTML yang diberikan Google ke document root subdomain.)
4. Kembali ke Search Console → **Verify**. Bila DNS baru diubah, tunggu
   propagasi (biasanya menit–jam).
5. **TUNGGU 24 JAM** setelah domain terverifikasi, baru minta verifikasi
   ulang branding di Google Cloud Console (OAuth consent screen) — Google
   sendiri yang menulis aturan 24 jam itu; minta lebih cepat akan ditolak
   lagi dengan alasan yang sama.

Urutan yang benar: **upload website dulu** (supaya home page & privacy
policy bisa dibuka) → **verifikasi Search Console** → **tunggu 24 jam** →
minta verifikasi ulang branding.

## Pemetaan ke OAuth consent screen Google

Isian di Google Cloud Console → proyek `tapak-hub` → APIs &amp; Services →
OAuth consent screen harus cocok dengan URL di atas:

| Isian OAuth | URL |
|---|---|
| Application home page | `https://tapak.bayarkuy.web.id` |
| Application privacy policy link | `https://tapak.bayarkuy.web.id/privacy` |
| Application terms of service link | `https://tapak.bayarkuy.web.id/terms` |

Halaman-halaman itu harus benar-benar bisa dibuka, kalau tidak Google bisa
menolak verifikasi aplikasi saat OAuth consent screen dipublikasikan.
