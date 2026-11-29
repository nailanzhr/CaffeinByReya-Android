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

## Teknologi
Kotlin, XML + Material Design 3, ViewBinding, MVVM (ViewModel + Repository), Room, Glide, Coroutines.

## Unduh dan instal
Unduh APK terbaru di halaman [Releases](https://github.com/nailanzhr/CaffeinByReya-Android/releases/latest), lalu instal di perangkat Android (minimal Android 7.0).

## Build dari source
Buka folder proyek di Android Studio, tunggu Gradle sync, lalu jalankan modul `app`.