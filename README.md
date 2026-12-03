# Caffein by Reya

Aplikasi Android katalog dan pemesanan coffeeshop. Tugas UAS Mobile Programming, Universitas Malikussaleh.

**Pembuat:** Naila Nafisa Zuhra (NIM 240170006)

## Fitur
- Registrasi, login, sesi, dan logout (password di-hash SHA-256 + salt)
- CRUD menu dengan foto dari kamera atau galeri
- Pencarian, filter kategori, dan pengurutan
- Opsi produk, keranjang, kode promo, checkout, riwayat pesanan per akun
- Peta lokasi outlet (OpenStreetMap)
- Mode gelap

## Peran Pengguna
- **Pelanggan**: melihat menu, memesan (keranjang, promo, checkout), dan memantau riwayat pesanan sendiri.
- **Admin**: mengelola menu (tambah, ubah, hapus) dan memproses pesanan masuk dari semua pelanggan.

Akun admin bawaan untuk mencoba: `admin@caffeinbyreya.com` / `admin123`
Akun pelanggan: daftar lewat halaman Registrasi.

## Teknologi
Kotlin, XML + Material Design 3, ViewBinding, MVVM (ViewModel + Repository), Room, Glide, Coroutines.

## Unduh dan instal
Unduh APK terbaru di halaman [Releases](https://github.com/nailanzhr/CaffeinByReya-Android/releases/latest), lalu instal di perangkat Android (minimal Android 7.0).

## Build dari source
Buka folder proyek di Android Studio, tunggu Gradle sync, lalu jalankan modul `app`.