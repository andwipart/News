# IHSG & Berita Trending Ticker (Android Overlay App v1.1)

Aplikasi Android (Kotlin) untuk menampilkan notifikasi teks berjalan (*running text*) di atas layar HP dengan fitur:
- **Berita trending & populer dari berbagai kanal sekaligus (campur bergantian + hapus duplikat)**:
  - **Google News Trending ID** (merangkum berita paling ramai dari semua kanal berita Indonesia)
  - **CNBC Indonesia**
  - **CNN Indonesia**
  - **Detik News**
  - **Antara News**
  - **Tempo Nasional**
  - **Republika Terpopuler**
  - **Multi-URL RSS custom** (pisahkan dengan koma atau baris baru untuk menambahkan kanal berita mana pun)
- **Harga IHSG real-time** (`^JKSE`) beserta perubahan persentase & panah naik/turun (bisa dinyalakan/dimatikan).
- **4 pilihan posisi layar**:
  - Atas tengah (tepat di bawah ikon sinyal / status bar)
  - Layar bawah (horizontal)
  - Vertikal di tepi kanan
  - Vertikal di tepi kiri
- **Interval penampilan**: mode selalu tampil atau tampil berkala (durasi tampil X detik setiap Y menit), ditambah interval refresh data (mulai 1 menit).
- **Transparansi background fill** (0%–100%), pilihan **warna background**, **warna tulisan** (swatch + kode Hex), ukuran teks, dan kecepatan jalan.
- **Tembus sentuh (`FLAG_NOT_TOUCHABLE`)** sehingga tidak mengganggu saat mengetik atau membuka aplikasi lain.

## Cara Build Menjadi File `.apk`

### Opsi 1: Tanpa Install Android Studio (GitHub Actions)
1. Buat repository baru di GitHub (gratis).
2. Upload seluruh isi folder proyek ini (termasuk folder `.github/workflows/build-apk.yml`).
3. Buka tab **Actions** → pilih workflow **Build Android APK** → klik **Run workflow**.
4. Setelah selesai (±2–3 menit), download artifact **`IHSGNewsTicker-debug-apk`** yang berisi file **`app-debug.apk`**.
5. Install `app-debug.apk` ke HP Android Anda.

### Opsi 2: Menggunakan Android Studio
1. Buka folder `IHSGNewsTicker` di Android Studio.
2. Tunggu proses Gradle Sync selesai.
3. Klik menu **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. File `.apk` akan tersedia di `app/build/outputs/apk/debug/app-debug.apk`.
