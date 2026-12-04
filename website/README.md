# Website TAPAK — tapak.bayarkuy.web.id

Website statis resmi TAPAK. Vanilla HTML + CSS + JS, tanpa CDN atau framework
eksternal — cepat dan jalan di hosting statis cPanel apa pun.

## File

```text
website/
├── index.html          # Landing page (/)
├── privacy.html        # Kebijakan Privasi (/privacy)
├── terms.html          # Syarat Layanan (/terms)
├── README.md           # File ini
└── assets/
    ├── style.css       # Satu CSS untuk semua halaman
    ├── script.js       # Menu mobile + tahun footer
    └── favicon.svg     # Logo pin lokasi
```

## Deploy ke cPanel

1. Di cPanel, buat subdomain **tapak.bayarkuy.web.id** (Subdomains →
   buat subdomain `tapak`, document root-nya `public_html/tapak` atau folder
   yang kamu pilih).
2. Upload **isi** folder `website/` ini ke document root subdomain tersebut
   (bukan folder `website/`-nya — file `index.html` harus langsung ada di
   document root).
3. Cek di browser:
   - `https://tapak.bayarkuy.web.id/` → landing page
   - `https://tapak.bayarkuy.web.id/privacy` → Kebijakan Privasi
   - `https://tapak.bayarkuy.web.id/terms` → Syarat Layanan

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
