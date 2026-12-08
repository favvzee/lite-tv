# LITE TV

Launcher Android TV yang ringan, cepat, dan bebas iklan dengan tampilan gelap minimalis ala tvOS serta navigasi D-pad yang halus.

## Fitur Utama

- **Baris Aplikasi Rapi:** *Pinned* (disematkan), *Recently Used* (terakhir dibuka), dan *All Apps* dengan dukungan navigasi remote D-pad.
- **Tampilan Sinematik:** Pilihan backdrop preset (*Midnight Sapphire*, *Obsidian Ember*, *Aurora Slate*, *Senja Pegunungan*, *Malam Kyoto*, *Laut Berbulan*) dengan shadow scrim dan *ambient focus tint*.
- **Pencarian Cepat:** Cari aplikasi lewat ketik atau pencarian suara (jika didukung TV).
- **Screensaver Jadwal Salat (Offline):** Menampilkan jam, tanggal Masehi & Hijriah, pengingat singkat, dan jadwal 6 waktu salat untuk 38 kota di Indonesia (WIB/WITA/WIT) dengan pilihan metode hisab (Kemenag RI, Muhammadiyah, MWL) serta koreksi waktu ±5 menit.
- **Pengaturan Lengkap:** Atur urutan aplikasi (*Manual*, *Paling Sering Dibuka*, *A–Z*, *Terakhir Digunakan*), warna aksen, margin layar (overscan), format jam, sembunyikan/pulihkan aplikasi, serta bahasa **Indonesia** & **Inggris**.

## Tampilan

- [Home (Alpine Dusk)](docs/screenshots/home-alpine.png) · [Home (Midnight Sapphire)](docs/screenshots/home-midnight.png)
- [Screensaver Jadwal Salat](docs/screenshots/screensaver-prayer-times.jpg)
- [Pengaturan Cepat](docs/screenshots/quick-settings.png) · [Pilih Backdrop](docs/screenshots/artwork-picker.png)
- [Pencarian](docs/screenshots/search.png) · [Opsi Aplikasi](docs/screenshots/app-actions.png)

---

## Cara Install ke Android TV

### Cara 1 — Langsung dari TV / HP (Tanpa PC)
1. Buka aplikasi **Downloader** di Android TV lalu masukkan kode **`6629912`** (atau link `http://aftv.news/6629912`).
   *Alternatif:* download langsung [`app-release.apk`](https://github.com/favvzee/lite-tv/releases/latest/download/app-release.apk) dari halaman **GitHub Releases**.
2. Jika diminta, izinkan **Install unknown apps** untuk aplikasi Downloader / File Manager.
3. Install lalu buka **LITE TV**.
4. Untuk menjadikannya launcher utama, buka **Pengaturan → Jadikan Launcher Default** di dalam LITE TV.

### Cara 2 — Lewat PC via Wi-Fi (Developer Mode)
Pastikan **Developer Options → USB / Network Debugging** di TV sudah aktif dan berada di Wi-Fi yang sama dengan PC, lalu jalankan:

```powershell
.\scripts\install-to-tv.ps1
```

Masukkan IP TV saat diminta. Script akan otomatis mendownload/memasang APK dan menawarkan opsi untuk langsung menjadikan LITE TV sebagai launcher utama.

---

## Untuk Developer (Build Sendiri)

- **Kebutuhan:** JDK 17, Android SDK platform 36, Android TV (API 26+).
- **Build & Test:**
  ```powershell
  .\gradlew.bat testDebugUnitTest lintDebug assembleDebug
  ```
- **Release Signing:** Salin `keystore.properties.example` ke `keystore.properties`, isi detail keystore, lalu jalankan:
  ```powershell
  .\gradlew.bat assembleRelease
  ```
