# Koneksi layanan dan privasi

Havana dapat memutar berkas lokal tanpa masuk akun. Fitur jaringan memakai layanan terpisah. Pilih **Cari** untuk membuka katalog. Pada layar kosong, gunakan **Beranda** dari pengantar untuk masuk ke navigasi utama.

| Tindakan | Tujuan data | Yang dikirim |
|---|---|---|
| Pencarian Apple Music dan radar | Apple | Kata kunci, wilayah atau nama hingga lima artis teratas |
| Tangga lagu | Apple Music Marketing Tools | Kode wilayah |
| Pencarian YouTube Music | YouTube Data API | Kueri, atau judul dan artis saat mencari video |
| Sinkronisasi satu arah | Google atau Spotify | Izin baca, ID daftar putar dan token sesi |
| Pencarian lirik | LRCLIB | Judul, artis, album dan durasi |
| Pemeriksaan versi | GitHub | Permintaan daftar rilis dan, bila dipilih, berkas APK |
| Impor, gambar dan pemutaran | Server penyedia berkas | Alamat yang dipilih dan permintaan byte media |

## Katalog dan daftar putar

- Ketik kueri di **Cari**, lalu pilih **Apple Music** atau **YouTube Music**. Pilihan tautan resmi membuka penyedia di luar Havana. Pencarian melalui YouTube Data API memerlukan otorisasi Google.
- **Beranda → Dunia** menyusun peringkat Havana dari 25 lagu teratas per wilayah di Indonesia, Jepang, Amerika Serikat, Prancis, Spanyol, Tiongkok, Brasil, India, Korea Selatan, dan Britania Raya. Posisi pertama bernilai 25 poin, posisi terakhir satu poin. Judul dan artis dinormalisasi sebelum poin dijumlahkan. Hasil ditampilkan bila setidaknya lima wilayah merespons. Peringkat resmi tiap negara dapat dilihat di **Cari → Tangga lagu**.
- **Rilis artis** mencari album terbaru yang tersedia pada hasil pencarian untuk artis teratas di riwayat dengar atau dari lagu favorit. Pencarian dikirim setelah persetujuan.
- **Pilihan hari ini · Apple Music** menampilkan nama hingga lima artis sebelum meminta izin pencarian. Havana menyaring judul yang sudah ada di pustaka, menghapus duplikat, lalu memilih hingga lima lagu per artis dengan urutan harian. Ketuk judul untuk membuka layanan resmi. Pencarian ini memakai katalog Indonesia.
- Gunakan **Koleksi → Daftar putar → Impor daftar putar**, tempel tautan dari penyedia, atau bagikan tautan ke Havana melalui Android. Sinkronisasi membaca daftar yang dapat diakses akun. Havana tidak menulis perubahan ke penyedia.
- Metadata diimpor ke daftar putar. Judul dan artis dicocokkan dengan pustaka yang tersedia. Buka daftar lalu tekan **Cocok di perangkat** setelah menambahkan rekaman. Gunakan **Buka tautan resmi** untuk melihat hasil dari penyedia. Pencocokan dapat melewatkan versi konser, remix, atau judul yang berbeda.
- Menu **Video · YouTube Music** di pemutar mencari metadata video dengan kecocokan nama artis dan judul. Pilih hasil untuk membuka pemutar resmi YouTube di dalam aplikasi atau ikuti tautan penyedia. Penyematan membutuhkan izin dari pemilik video. Havana menjeda sesi lokal saat pemutar resmi dibuka dan menutupnya ketika aplikasi masuk latar belakang. Pemutaran video di dalam Havana memakai berkas pilihan pengguna atau pustaka yang telah diizinkan.

## Impor dari berkas

Pada menu impor, pilih **Spotify JSON / YouTube CSV** untuk membaca salinan data milik sendiri melalui pemilih dokumen Android. Proses membaca berkas dan mencocokkan metadata berjalan di perangkat tanpa meminta token.

- Untuk Spotify, pilih JSON berisi `playlists` dengan daftar `items`. Setiap `track` memakai `trackName`, `artistName` dan `trackUri`. Episode dan entri tanpa ID trek dilewati.
- Untuk YouTube, pilih satu CSV dengan kolom `Video ID`. Kolom `Title` dan `Artist` bersifat opsional. Jika hanya ID tersedia, daftar menyimpan tautan ke pemutar resmi. Pencocokan lokal memerlukan judul dan artis.
- Gunakan **YouTube · Video** untuk membuka URL video secara langsung. Jika penyematan tidak tersedia, gunakan tombol YouTube untuk membuka layanan di luar aplikasi.

## Konfigurasi penerbit

Integrasi akun memerlukan pendaftaran aplikasi pada penyedia. Kunci privat penandatanganan, rahasia klien, dan token OAuth tidak boleh dibagikan atau dimasukkan ke Git.

### Google

1. Pada proyek Google Cloud milik penerbit, aktifkan YouTube Data API v3 dan atur layar persetujuan OAuth. Tambahkan pengguna uji bila proyek masih dalam pengujian.
2. Daftarkan klien Android dengan paket `id.hairift.havana` serta SHA-1 sertifikat APK yang digunakan. Untuk APK resmi v0.2.1, SHA-1 sertifikat adalah `4D:BB:3F:C3:E8:E5:F7:F3:EC:08:3D:F1:F7:EA:F1:76:D2:5B:FC:3D`. Build debug dan fork memerlukan pendaftaran sertifikat sendiri.
3. Gunakan perangkat dengan Google Play Services dan berikan cakupan `youtube.readonly` saat diminta. Coba impor satu daftar milik akun uji. Pastikan tautan dapat dibuka dan lagu yang cocok muncul di daftar lokal.

Rujukan teknis tersedia di [otorisasi Android](https://developer.android.com/identity/authorization) dan [YouTube Data API](https://developers.google.com/youtube/v3/docs/playlistItems/list).

### Spotify

1. Daftarkan aplikasi pada dasbor pengembang Spotify. Tambahkan URI pengalihan persis `id.hairift.havana://oauth/spotify`.
2. Pilih sinkronisasi Spotify di Havana, masukkan **Client ID** publik, lalu setujui akses di peramban. Havana menggunakan Authorization Code dengan PKCE. Jangan memasukkan Client Secret.
3. Uji dengan daftar putar milik sendiri. Akses bergantung pada cakupan aplikasi, akun dan kebijakan penyedia. Playlist editorial atau daftar milik pihak lain dapat ditolak.

Rujukan teknis tersedia di [alur PKCE](https://developer.spotify.com/documentation/web-api/tutorials/code-pkce-flow) dan [item daftar putar](https://developer.spotify.com/documentation/web-api/reference/get-playlists-items).

Otorisasi dijalankan saat fitur dipakai. Token tidak disalin ke cadangan. Untuk memutus hubungan, buka menu impor dan pilih **Putuskan akun**. Cabut izin pada halaman penyedia. Data impor yang sudah disimpan tetap dapat dihapus dari Koleksi.

## Pustaka HTTPS dan unduhan

Daftar enam kolom pada versi 0.1 tetap dapat diimpor. Kolom ketujuh memuat genre. Kolom kedelapan berisi pilihan berkas alternatif. Gunakan hanya media milik sendiri atau yang diizinkan.

```json
[
  [
    "https://example.org/rekaman.m3u8",
    "Sesi kelas",
    "Studio kampus",
    "Praktikum",
    "",
    120000,
    "Ambient",
    [
      {"format":"M4A AAC","url":"https://example.org/rekaman.m4a","kbps":128,"bytes":1920000},
      {"format":"WebM Opus","url":"https://example.org/rekaman.webm","kbps":96}
    ]
  ]
]
```

Alamat contoh harus diganti dengan sumber yang benar-benar tersedia. Durasi menggunakan milidetik. Ukuran ditaksir dari bitrate bila `bytes` tidak diberikan. Untuk unduhan massal, aplikasi menawarkan format yang sama pada semua rekaman yang dapat diunduh. Manifes HLS dan DASH membutuhkan berkas alternatif untuk disimpan luring. Tidak ada konversi codec atau ekstraksi berkas dari penyedia katalog.

**Koleksi → Unduh** menampilkan status. Tanda centang menunjukkan unduhan selesai. Tanda seru menunjukkan kegagalan. Pada Android 10 atau lebih baru berkas masuk ke Downloads/Havana. Pada versi sebelumnya berkas masuk ke direktori unduhan khusus aplikasi. Pemutar memprioritaskan salinan lokal ketika antrean dibuka kembali.

Cache pemutaran dibatasi 256 MiB dan membuang bagian yang paling lama tidak digunakan. Mode otomatis menyiapkan hingga 256 KiB pertama dari rekaman berikut melalui Wi-Fi tanpa pengukuran. Mode instan mengizinkan pemuatan awal pada jaringan seluler. Hemat data menonaktifkan pemuatan awal tambahan dan transisi tumpang tindih untuk sumber jaringan. Pemutaran aktif tetap dapat menggunakan data.

## Pembaruan

Pemeriksaan harian memakai JobScheduler saat ada jaringan. Jadwal dapat tertunda karena penghematan baterai. Pemeriksaan bisa dimatikan di Pengaturan. **Periksa sekarang** membaca rilis GitHub termasuk versi pratinjau. Sesudah pengguna memilih unduh, Havana memeriksa SHA-256, paket, versi, dan sertifikat. Android tetap meminta persetujuan pemasangan. Jika pemasangan diblokir, gunakan [halaman rilis](https://github.com/hairift/Havana/releases).
