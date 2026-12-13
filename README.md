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
| Scraper Facebook / situs streaming bajakan | **tidak diimplementasikan** | Tidak — melanggar hak cipta & ToS |

Kalau ada yang menjual "API film full gratis" dari hasil scrape, itu bukan sesuatu yang
bisa dipakai untuk aplikasi yang mau dibagikan: cepat mati, berisi malware, dan berisiko hukum.
Untuk drama Cina dengan subtitle Indonesia, sumber resmi (WeTV, iQIYI, Viu, kanal YouTube
resmi Youku/Tencent) menyediakan aplikasinya sendiri.

## Fitur

- **Home**: hero + baris kategori (Film, per-folder Drama/Serial, Publik Domain).
- **Lanjutkan menonton**: posisi terakhir disimpan per film (maks 15 entri).
- **Detail film**: poster, metadata, sumber, tombol putar / lanjutkan / dari awal.
- **Player**: Media3 ExoPlayer, kontrol D-pad, dukungan HLS & MP4/MKV, subtitle embedded.
- **Subtitle otomatis**: pilih track bahasa `id` lebih dulu, lalu `en`; bisa diganti/dimatikan
  dari tombol di kanan atas pemutar dan dari halaman Profil.
- **Subtitle eksternal**: file `.srt` / `.vtt` di folder yang sama, mis.
  `Film Saya (2024).id.srt`, `Film Saya (2024).srt`.
- **Deteksi episode**: pola `E01`, `Ep 1`, `Episode 1`, `S01E01`, `第1集`.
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

Semua teks kontak ada di `Brand.kt`. Ganti `OWNER_NAME`, `OWNER_PHOTO`, `OWNER_TAGLINE`,
`WHATSAPP_NUMBER`, `OWNER_SITE`, dan daftar `services`. Nama aplikasi ada di
`res/values/strings.xml`; banner TV di `res/drawable/app_banner.xml`.

## Batasan yang diketahui

- Tampilan memakai Material 3 + efek fokus sendiri (belum memakai `androidx.tv:tv-material`).
- Belum ada pencarian teks dan pengaturan ukuran subtitle manual.
- Film publik domain memakai berkas terbesar dari tiap item archive.org (kualitas bervariasi).
- Hanya subtitle teks SRT/VTT; ASS/SSA dan subtitle bitmap (PGS) belum didukung.
