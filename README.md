# GPS FREEZE PRO

Aplikasi Android native untuk **pengelolaan privasi lokasi**, **pemantauan akses lokal**, dan **laboratorium pengujian GPS** yang transparan, ringan, dan bebas pelacakan.

## Fitur Utama

1. **Dashboard**
   - Radar status GPS perangkat (Layanan lokasi, izin presisi/perkiraan, sensor GPS & jaringan).
   - Telemetri lokasi nyata dari `LocationManager` (Latitude, Longitude, Accuracy, Altitude, Speed, Bearing, Timestamp, Provider).
   - Ringkasan status privasi dan pintasan langsung ke Pengaturan Privasi / Izin Android.

2. **Pemilih Lokasi (Lokasi)**
   - Peta interaktif Compose Canvas dengan dukungan tile OpenStreetMap (saat online + cache lokal) dan **Grid Koordinat Offline** otomatis.
   - Sentuh peta untuk memilih koordinat, geser/pan, zoom +/-, dan tombol pusatkan ke lokasi aktual.
   - Pencarian alamat (`Geocoder`) serta input koordinat manual (mendukung tempel langsung format `lat, lon`).
   - Penyimpanan **Lokasi Favorit** lokal (Tambah, Edit, Hapus) via Room Database.

3. **GPS Test Lab**
   - **Simulasi Internal App**: aman, terisolasi di dalam aplikasi tanpa Opsi Pengembang.
   - **Android Test Provider (Opsi Pengembang)**: opsional & transparan melalui `LocationManager.addTestProvider`. Flag mock location Android tidak pernah disembunyikan atau dimanipulasi.
   - Perbandingan langsung koordinat Aktual vs Simulasi beserta selisih jarak.
   - Pengaturan akurasi, altitude, label sesi, dan timestamp kustom.
   - Riwayat sesi pengujian tersimpan lokal.

4. **Privasi & Monitor**
   - **Manajer Izin**: daftar aplikasi peluncur yang terlihat (patuh kebijakan Play tanpa `QUERY_ALL_PACKAGES`) beserta status izin lokasi dan pintasan ke halaman izin sistem masing-masing aplikasi.
   - **Monitor Akses**: penjelasan jujur tentang pembatasan API Android serta log nyata pembacaan lokasi oleh aplikasi ini.
   - **Panduan Privasi**: penjelasan pilihan izin lokasi Android, perbedaan lokasi Presisi vs Perkiraan, dan cara menonaktifkan lokasi perangkat.

5. **Pengaturan**
   - Tema Gelap (Navy/Black) / Terang, toggle Glassmorphism, format koordinat DD / DMS, mode tile peta online/offline, dan bersihkan cache tile.
   - Ekspor data lokal (JSON / CSV) melalui Android Share Sheet.
   - Hapus riwayat atau reset seluruh data lokal.
   - Log audit perubahan konfigurasi dan penjelasan lengkap setiap izin di `AndroidManifest.xml`.

## Prinsip Keamanan & Transparansi

- Tidak membutuhkan akses **root**.
- Tidak mengirim koordinat atau data pengguna ke server eksternal.
- Tidak menyembunyikan status mock location atau mengakali deteksi aplikasi lain.
- Tidak melakukan hooking atau intersepsi layanan lokasi sistem.
- Izin lokasi diminta hanya saat diperlukan.

## Petunjuk Build APK

```bash
# Build Debug APK
./gradlew assembleDebug

# Lokasi output APK debug
app/build/outputs/apk/debug/app-debug.apk
```
