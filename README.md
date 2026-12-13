# Marzuki TV — Film & Drama untuk Android TV

Aplikasi Android TV (Kotlin + Jetpack Compose + Media3/ExoPlayer) dengan tampilan ala Netflix:
hero banner, baris kategori, halaman detail, riwayat "Lanjutkan menonton", dan pemutar
video dengan pemilihan subtitle otomatis.

**Dibuat untuk / oleh:** Tri Marzuki — Jasa Buat Website, Aplikasi & Digital Branding
- Website: https://trimarzuki.my.id
- WhatsApp: 0822-1302-8718 (+62 822-1302-8718)
- Foto profil: https://trimarzuki.my.id/images/tri-marzuki.webp
  (dipakai di splash screen, footer home, dan halaman profil)

## Sumber konten (penting)

Aplikasi ini **pemutar**, bukan penyedia film. Sumber yang didukung:

| Sumber | Keterangan | Legal? |
|---|---|---|
| Berkas pribadi di perangkat / SD / USB | MP4, MKV, dll. milikmu sendiri; dihitung dari MediaStore | Ya, jika file milikmu / berlisensi |
| Internet Archive `collection:(feature_films)` | Ribuan film publik domain, API resmi archive.org | Ya, bebas lisensi |
| YouTube resmi (`assets/youtube_channels.json`) | Kanal resmi/publik domain (Popcornflix, Timeless Classic Movies, YOUKU, WeTV, iQIYI, Blender, NASA). Video diputar **di dalam aplikasi** memakai pemutar embed resmi YouTube | Ya — pemutar resmi YouTube (iframe), tanpa membuka aplikasi lain |
| Scraper Facebook / situs streaming bajakan | **tidak diimplementasikan** | Tidak — melanggar hak cipta & ToS |

Kalau ada yang menjual "API film full gratis" dari hasil scrape, itu bukan sesuatu yang
bisa dipakai untuk aplikasi yang mau dibagikan: cepat mati, berisi malware, dan berisiko hukum.
Untuk drama Cina dengan subtitle Indonesia, sumber resmi (WeTV, iQIYI, Viu, kanal YouTube
resmi Youku/Tencent) menyediakan aplikasinya sendiri.

## Fitur

- **Home**: hero + baris kategori (Film, per-folder Drama/Serial, YouTube per kanal, Publik Domain).
- **Lanjutkan menonton**: posisi terakhir disimpan per film (maks 15 entri).
- **Detail film**: poster, metadata, sumber, tombol putar / lanjutkan / dari awal.
- **Player**: Media3 ExoPlayer, kontrol D-pad, dukungan HLS & MP4/MKV, subtitle embedded.
- **Subtitle otomatis**: pilih track bahasa `id` lebih dulu, lalu `en`; bisa diganti/dimatikan
  dari tombol di kanan atas pemutar dan dari halaman Profil.
- **Subtitle eksternal**: file `.srt` / `.vtt` di folder yang sama, mis.
  `Film Saya (2024).id.srt`, `Film Saya (2024).srt`.
- **Deteksi episode**: pola `E01`, `Ep 1`, `Episode 1`, `S01E01`, `第1集`.
- **Kategori YouTube**: baris terpisah per kanal resmi (film gratis, film Indonesia, film klasik, drama Cina, animasi, dokumenter).
- **Fokus 2020–2026**: katalog utama hanya menampilkan konten terbaru; film klasik publik domain bisa diaktifkan lewat **Semua tahun** di Profil.
- **Auto perbarui**: katalog diambil ulang otomatis tiap 5 menit dan setiap aplikasi dibuka (bisa dimatikan di Profil).
- **Pembaruan aplikasi**: tombol **Profil & Update → Cek pembaruan**, mengunduh APK dari GitHub Release lalu memasangnya. Cek versi juga otomatis saat aplikasi dibuka.
- **Branding**: foto, layanan, website, dan tombol WhatsApp di splash, footer, dan Profil.

## Build

Prasyarat: JDK 17, Android SDK (platform 35), Gradle wrapper sudah disertakan.

```bat
cd "D:\Program Marzuki\Android TV\movie"
gradlew.bat :app:assembleDebug
```

Hasil: `app\build\outputs\apk\debug\app-debug.apk` (sudah diuji build sukses).

## Install ke Android TV

1. Aktifkan **Developer options** + **USB debugging** / **Network debugging** di TV.
2. Lewat kabel/Wi-Fi:
   ```bat
   adb connect 192.168.1.xx:5555
   adb install -r "app\build\outputs\apk\debug\app-debug.apk"
   ```
   Atau salin APK ke flashdisk dan pasang dengan file manager di TV.
3. Aplikasi muncul di launcher TV sebagai **Marzuki TV** (banner TV tersedia).

## Menambah film

1. Salin file ke folder `Movies` (internal/SD/USB). Nama file menentukan judul:
   `Film Saya (2024).mkv` → "Film Saya (2024)".
2. Untuk serial: taruh satu folder per drama. Nama folder jadi nama baris kategori,
   nomor episode dibaca dari nama file.
3. Subtitle: taruh `.srt`/`.vtt` di folder yang sama, awalan sama dengan nama video.
4. Buka aplikasi → **Muat ulang**.

Android 13+ membatasi akses file non-video, sehingga subtitle `.srt` eksternal bisa tidak
terbaca. Tombol **"Beri akses semua file (opsional)"** di halaman Profil membuka pengaturan
izin tersebut.

## Struktur kode

```
app/src/main/java/com/marzuki/movietv/
├── Brand.kt                     # semua data profil/branding (foto, WA, layanan)
├── MainActivity.kt
├── data/
│   ├── Models.kt                # Movie, CatalogRow, Playable, SubtitleTrack
│   ├── MediaLibrary.kt          # scan MediaStore + subtitle sidecar + deteksi episode
│   ├── ArchiveOrg.kt            # API archive.org (publik domain)
│   ├── YouTubeCatalog.kt        # RSS kanal YouTube resmi → baris kategori
│   ├── AppUpdate.kt             # cek & unduh APK dari GitHub Release
│   ├── CatalogRepository.kt     # gabung baris katalog + resolve URI putar
│   ├── WatchHistory.kt          # posisi terakhir / lanjutkan menonton
│   ├── AppSettings.kt           # preferensi bahasa subtitle
│   └── Http.kt                  # HTTP client ringan (tanpa dependency tambahan)
├── media/PlayerItems.kt         # Playable → MediaItem Media3
├── ui/
│   ├── AppRoot.kt               # navigasi + splash
│   ├── HomeScreen.kt            # hero, baris, empty state
│   ├── DetailScreen.kt
│   ├── PlayerScreen.kt          # ExoPlayer + kontrol subtitle
│   ├── ProfileScreen.kt         # branding, WhatsApp, pengaturan subtitle
│   ├── Components.kt            # TvButton, MediaCard, MediaRow, TopBar, footer
│   └── theme/Theme.kt
└── util/Intents.kt              # buka URL / pengaturan izin
```

## Mengganti branding

**Branding dikunci: aplikasi ini selalu atas nama Tri Marzuki.** Aplikasi dibagikan gratis
dan sekaligus menjadi media branding Tri Marzuki, jadi nama, foto, layanan, WhatsApp, dan
website tidak boleh diganti/dihapus saat aplikasi dipasang ulang atau diperbarui.

Semua teks kontak ada di `Brand.kt`. Nama aplikasi ada di `res/values/strings.xml`;
banner TV di `res/drawable/app_banner.xml`.

## Menambah kanal YouTube

Edit `app/src/main/assets/youtube_channels.json`, tambah entri:

```json
{ "id": "UCxxxxxxxxxxxxxxxxxxxxxx", "name": "YouTube · Nama Kanal", "category": "Film" }
```

`id` adalah channel ID YouTube (bukan nama `@handle`). Kanal akan tampil sebagai baris
kategori tersendiri. Video diputar di dalam aplikasi lewat pemutar embed resmi YouTube;
kalau pemilik video melarang embed, YouTube akan menampilkan pesan "video tidak tersedia".

## Pembaruan aplikasi (GitHub Release)

- Repo: https://github.com/marzuki46/Marzuki-TV
- Rilis: https://github.com/marzuki46/Marzuki-TV/releases
- Di aplikasi: **Profil & Update → Cek pembaruan**. Kalau ada versi baru, tekan
  **Unduh & pasang**; aplikasi mengunduh APK rilis lalu membuka pemasang Android.
- Saat pertama kali, izinkan **"Pasang aplikasi tidak dikenal"** untuk Marzuki TV
  (tombol **Buka izin pemasangan** disediakan).

### Membuat rilis baru

1. Naikkan `versionCode` dan `versionName` di `app/build.gradle.kts`
   (mis. 4 → 5 dan `1.1.0` → `1.2.0`).
2. Build: `gradlew.bat :app:assembleRelease`
3. Upload `app/build/outputs/apk/release/app-release.apk` ke GitHub Release baru
   dengan tag `v1.2.0` (tag harus berupa versi, boleh diawali `v`).

### Kunci tanda tangan (PENTING)

APK rilis ditandatangani dengan `keystore/marzuki-tv.jks`; kata sandinya ada di
`keystore.properties`. Keduanya **sengaja tidak di-commit** ke GitHub. Simpan cadangan
kedua file itu — tanpa kunci yang sama, pembaruan tidak bisa dipasang di atas versi lama.

## Fitur v1.5.0

- Klik kartu langsung fullscreen dan auto-play (Home, Kategori, rekomendasi). Tombol Putar tetap ada di Detail dan Hero.
- Autoplay berikutnya: selesai satu video, video selanjutnya dari kategori/baris yang sama langsung diputar (embed YouTube via IFrame API, file lokal via ExoPlayer).
- Smart Cognitive Engine: hanya film/episode utuh minimal 15 menit yang tampil (klip, trailer, promo, dan Shorts dibuang), judul tidak pernah dobel, tahun "terbaru" selalu mengikuti tahun berjalan, dan judul yang sudah ditonton diturunkan dari rekomendasi.
- Kategori: Film Indonesia, Anak, Lucu, Cinta, Persahabatan, Aksi, Horor, Drama Cina, Animasi, Dokumenter, Film.
- Konten Indonesia resmi: MD Entertainment, MNC Pictures, MD Pictures.
- Pembaruan aplikasi otomatis: banner muncul sendiri di Home bila ada versi baru di GitHub Release.
- Watermark mengambang "MARZUKI TV" dengan foto pemilik di layar putar, dengan margin aman dari tepi.
- Ikon launcher dan banner TV memakai foto pemilik dengan teks emas "MARZUKI TV".

## Batasan yang diketahui

- Tampilan memakai Material 3 + efek fokus sendiri (belum memakai `androidx.tv:tv-material`).
- Belum ada pencarian teks dan pengaturan ukuran subtitle manual.
- Film publik domain memakai berkas terbesar dari tiap item archive.org (kualitas bervariasi).
- Hanya subtitle teks SRT/VTT; ASS/SSA dan subtitle bitmap (PGS) belum didukung.
