# WA Web Mobile APK

Aplikasi Android ringan berbasis **WebView** yang membungkus **WhatsApp Web (`web.whatsapp.com`)** menjadi aplikasi mobile yang responsif — tanpa server luar, tanpa `gomobile`, dan proses build GitHub Actions super cepat (~1-2 menit).

## Fitur Utama
- **Desktop User-Agent Otomatis:** Tetap bisa memuat `web.whatsapp.com` di HP tanpa diarahkan ke halaman download.
- **Tampilan Mobile Responsif (CSS/JS Injection):** Daftar chat dan ruang chat tampil satu kolom penuh (bukan terbelah kecil kayak di layar PC).
- **Tombol Back Cerdas:** Tombol *back* HP akan kembali ke daftar chat, bukan langsung menutup aplikasi.
- **Support Media:** Upload foto/file, mikrofon (voice note), kamera, dan simpan sesi login otomatis.
- **Mode Toggle:** Ada tombol menu melayang kecil untuk *Reload* atau ganti antara **Mobile View** dan **Desktop View** (berguna saat scan QR pertama kali jika QR terpotong).

## Cara Build APK
1. Extract `wa-web-mobile-apk.zip`.
2. Push isi folder `wa-web-mobile-apk` ke branch `main` repository GitHub kamu.
3. Buka tab **Actions** -> tunggu **Build WA Web Mobile APK** selesai.
4. Download APK di bagian **Artifacts** (`WA-Web-Mobile-Debug-APK`).
