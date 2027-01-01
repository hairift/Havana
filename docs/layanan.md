# Koneksi layanan dan privasi

Havana dapat memutar berkas lokal tanpa masuk akun. Fitur jaringan memakai layanan terpisah. Pilih **Cari** untuk membuka katalog. Pada layar kosong, gunakan **Beranda** dari pengantar untuk masuk ke navigasi utama.

| Tindakan | Tujuan data | Yang dikirim |
|---|---|---|
| Pencarian Apple Music dan radar | Apple | Kata kunci, wilayah atau nama hingga lima artis teratas |
| Tangga lagu | YouTube Music atau Apple Music Marketing Tools | Kode wilayah |
| Daftar publik | Spotify atau YouTube Music | ID daftar putar |
| Musik terbuka | Internet Archive | Kueri, identitas album dan berkas, serta judul dan artis setelah persetujuan pencarian pasangan |
| Radio dan video | YouTube Music dan pemutar YouTube | ID video, daftar putar dan alamat aplikasi |
| Pencarian YouTube Music | Katalog publik atau YouTube Data API | Kueri, atau judul dan artis saat mencari video |
| Sinkronisasi satu arah | Google atau Spotify | Izin baca, ID daftar putar dan token sesi |
| Pencarian lirik | LRCLIB | Judul, artis, album dan durasi |
| Pemeriksaan versi | GitHub | Permintaan daftar rilis dan, bila dipilih, berkas APK |
| Impor, gambar dan pemutaran | Server penyedia berkas | Alamat yang dipilih dan permintaan byte media |

## Katalog dan daftar putar

- Ketik kueri di **Cari**, lalu pilih **Apple Music** atau **YouTube Music**. Pilihan tautan resmi membuka penyedia di luar Havana. Pencarian melalui YouTube Data API memerlukan otorisasi Google.
- **Beranda → Dunia** dan **Tangga lagu · ID** membuka tangga YouTube Music untuk dunia dan Indonesia. Havana mengambil daftar Top 100 atau daftar harian bila tersedia. **Cari → Tangga lagu** tetap menyediakan pilihan wilayah Apple Music dan peringkat gabungan Havana.
- **Rilis artis** mengambil hingga tiga album per artis dari tiga artis teratas berdasarkan riwayat dan favorit. Havana mengurutkan hingga sembilan rilis dari yang terbaru dan menyimpan hasil selama 30 menit di memori. Pencarian dikirim setelah persetujuan.
- **Pilihan hari ini · Apple Music** menampilkan nama hingga lima artis sebelum meminta izin pencarian. Havana menyaring judul yang sudah ada di pustaka, menghapus duplikat, lalu memilih hingga lima lagu per artis dengan urutan harian. Ketuk judul untuk membuka layanan resmi. Pencarian ini memakai katalog Indonesia.
- Gunakan **Koleksi → Daftar putar → Impor daftar putar**, tempel tautan dari penyedia, atau bagikan tautan ke Havana melalui Android. Sinkronisasi membaca daftar yang dapat diakses akun. Havana tidak menulis perubahan ke penyedia.
- Metadata diimpor ke daftar putar. Judul dan artis dicocokkan dengan pustaka yang tersedia. Buka daftar lalu tekan **Cocok di perangkat** setelah menambahkan rekaman. Jumlah di Koleksi mengikuti entri yang diimpor. Angka pada **Cocok di perangkat** menunjukkan berapa lagu yang tersedia di perangkat. Daftar menampilkan 25 entri sekaligus. Tekan **Berikutnya** untuk menampilkan judul lain. Ketuk judul untuk membuka tautan atau mencari lagu tersebut. Pencocokan dapat melewatkan versi konser, remix, atau judul yang berbeda.
- Menu **Video · YouTube Music** di pemutar mencari metadata video dengan kecocokan nama artis dan judul. Jika judul dan artis cocok, Havana membuka pemutar resmi YouTube di dalam aplikasi. Pilihan pencarian melalui akun menampilkan daftar hasil. Penyematan membutuhkan izin dari pemilik video. Havana menjeda sesi lokal saat pemutar resmi dibuka dan menutupnya ketika aplikasi masuk latar belakang. Pemutaran video di dalam Havana memakai berkas pilihan pengguna atau pustaka yang telah diizinkan.

## Koleksi YouTube di Havana

Buka **Koleksi → Daftar putar → YouTube · Koleksi**. Layar ini memuat daftar publik yang diimpor, arsip CSV YouTube dan daftar dari akun Google. Ketuk judul untuk membuka isi daftar di Havana. **Sinkronkan pustaka** memakai persetujuan Google melalui layanan Android. Penerbit perlu mendaftarkan klien OAuth terlebih dahulu. Havana tidak membaca kuki aplikasi lain.

Dari dalam daftar yang terhubung, pilih **Sinkronkan pustaka** untuk memuat ulang semua halaman daftar tersebut. Daftar kosong tetap terhubung. Jika permintaan gagal, salinan sebelumnya tetap tersedia. Daftar CSV hanya berubah ketika diimpor ulang.

## Audio dari katalog

1. Pilih **Audio · Havana** dari hasil pencarian YouTube Music, detail daftar YouTube, atau menu satu lagu. Untuk tautan video tanpa metadata, Havana meminta judul dan kanal dari YouTube melalui oEmbed.
2. Havana memeriksa pasangan yang sudah disimpan dan judul serta artis di Koleksi. Untuk lagu yang belum tersedia, Havana meminta izin sebelum mengirim judul dan nama artis ke Internet Archive. Pilih **Batal** untuk menghentikan pencarian. Untuk satu lagu, gunakan **Pasangkan rekaman** jika berkas sudah ada di Koleksi.
3. Pencarian memeriksa rekaman dengan penanda lisensi Creative Commons atau domain publik. Judul dan artis harus cocok pada rilis dan berkas. Havana melewati hasil ganda. Konfirmasikan daftar yang ditemukan sebelum menyimpan pasangan. Kesamaan metadata tidak menjamin rekaman identik.
4. Pilih **Putar** untuk memakai pemutar audio Havana, **Unduh** untuk memilih format satu atau beberapa lagu, atau **Pilih format** untuk memutar satu rekaman daring dalam format tertentu. Angka di judul menunjukkan jumlah lagu tersedia dibanding seluruh entri. Buka **Koleksi → Unduh** untuk melihat progres.
5. Sumber audio adalah berkas Koleksi atau Internet Archive. Jika tidak tersedia, video YouTube tetap dapat diputar di layar depan menggunakan pemutar tersemat sesuai izin penyedia. Havana tidak mengambil atau menyimpan aliran audio YouTube. Lihat [kebijakan layanan YouTube](https://developers.google.com/youtube/terms/developer-policies).

## Memeriksa unduhan Havana

Pada **Koleksi → Unduh**, baris **Siap luring** menghitung berkas yang sudah selesai. Bilah menunjukkan bagian byte yang diterima jika semua ukuran diketahui. Jika ada ukuran yang belum diketahui, bilah menunjukkan bagian lagu yang selesai. **Putar · Siap luring** hanya memutar hasil yang lengkap. **Coba lagi** membuka pilihan format untuk unduhan yang gagal. Entri yang masih menunggu jaringan tetap ditangani Android.

## Mendengarkan dari katalog publik

1. Di **Cari**, isi judul atau artis lalu ketuk **YouTube Music**. Pilih lagu, video, album, artis atau daftar putar. Pilihan **Hubungkan akun** memakai otorisasi Google terpisah.
2. Pada hasil lagu, pilih **Putar** untuk membuka antrean melalui pemutar YouTube atau **Jelajah** untuk berpindah video dengan usapan vertikal dan tombol panah. Ketuk satu lagu untuk memulai radio dari lagu itu.
3. Gunakan **Impor daftar putar → URL** untuk menempelkan tautan biasa atau ID. Pilih **Impor daftar publik**. Spotify dapat membatasi jumlah lagu yang ditampilkan dalam sematan publik. Buka daftar yang sudah diimpor lalu ketuk **Sinkronkan pustaka** untuk meminta ulang metadata publik.
4. Dari daftar, gunakan **YouTube Music · Putar** untuk membuka lagu YouTube atau mencari padanan lagu Spotify secara berurutan. Judul dan artis dikirim setelah persetujuan. Pasangan disimpan di perangkat. Hasil menunjukkan jumlah yang cocok dibandingkan dengan jumlah entri. Pindah halaman untuk menghentikan pencarian berikutnya.

Katalog publik memakai struktur data halaman penyedia yang dapat berubah. Tidak ada kata sandi atau kuki akun yang diminta. Pemutar YouTube memerlukan koneksi dan izin penyematan. Beberapa video memerlukan interaksi atau pembukaan di aplikasi YouTube. Antrean biasa memuat hingga 100 video. Radio dan Jelajah meminta rekomendasi tambahan dari lagu aktif ketika tersisa paling banyak empat entri. Havana melewati ID yang sudah masuk antrean. Jika hasil kosong atau koneksi terputus, daftar yang sudah dimuat tetap tersedia. Pemutar ditutup ketika Havana masuk latar belakang.

## Memutar rekaman sendiri dari hasil pencarian

1. Tambahkan berkas audio, daftar HTTPS atau album Internet Archive ke Koleksi. Cari lagu melalui YouTube Music.
2. Havana mencocokkan judul dan artis dengan rekaman di Koleksi. Bila ada beberapa versi yang sama, pilih **⋯ → Pasangkan rekaman** pada hasil yang diinginkan. Pasangan manual tersimpan di perangkat. Untuk membatalkannya, buka menu yang sama dan pilih **Lepas pasangan**. Ikon di tiap baris daftar impor juga dapat digunakan untuk memasangkan rekaman.
3. **Putar koleksi** membuka antrean audio dari pasangan yang tersedia. Gunakan widget, notifikasi atau layar kunci saat aplikasi berada di latar belakang. Tombol **Putar** pada hasil video tetap membuka pemutar resmi YouTube di layar depan.
4. Jika pasangan mempunyai sumber berkas HTTPS, pilih **Unduh** pada baris atau bagian atas daftar. Havana mengambil salinan dari alamat rekaman di Koleksi. Tautan YouTube dan Spotify hanya digunakan sebagai identitas katalog. Pasangan manual, nama profil dan token akun tidak disertakan dalam cadangan.

## Mendengarkan dan mengunduh rekaman terbuka

Di **Cari**, masukkan kata kunci lalu pilih **Internet Archive · Creative Commons**. Jika kolom kosong, pencarian memakai kata *ambient*. Pilih album dan periksa tautan sumber serta lisensi yang dicantumkan pengunggah. Pilih **Putar** untuk streaming atau **Unduh** untuk memilih format yang tersedia. Untuk satu lagu saja, tambahkan album ke daftar putar dan buka menu lagu. Tindakan tersebut juga memasukkan metadata album ke koleksi. Periksa status unduhan melalui **Koleksi → Unduh**.

Havana mengelompokkan salinan MP3, FLAC, OGG, WAV, M4A atau Opus berdasarkan berkas asal. Tidak semua album memiliki beberapa format. Penyedia dapat membatasi ketersediaan atau menghapus berkas. Unduhan tidak menyalin aliran dari pemutar YouTube atau Spotify.

## Impor dari berkas

Pada menu impor, pilih **Spotify JSON / YouTube CSV** untuk membaca salinan data milik sendiri melalui pemilih dokumen Android. Proses membaca berkas dan mencocokkan metadata berjalan di perangkat tanpa meminta token.

- Untuk Spotify, pilih JSON berisi `playlists` dengan daftar `items`. Setiap `track` memakai `trackName`, `artistName` dan `trackUri`. Episode dan entri tanpa ID trek dilewati.
- Untuk YouTube, pilih satu CSV dengan kolom `Video ID`. Kolom `Title` dan `Artist` bersifat opsional. Jika hanya ID tersedia, daftar menyimpan tautan ke pemutar resmi. Pencocokan lokal memerlukan judul dan artis.
- Gunakan **YouTube · Video** untuk membuka URL video secara langsung. Jika penyematan tidak tersedia, gunakan tombol YouTube untuk membuka layanan di luar aplikasi.

## Konfigurasi penerbit

Integrasi akun memerlukan pendaftaran aplikasi pada penyedia. Kunci privat penandatanganan, rahasia klien, dan token OAuth tidak boleh dibagikan atau dimasukkan ke Git.

Saat sinkronisasi berhasil, menu impor menampilkan nama profil bila tersedia. Sinkronisasi membaca halaman lanjutan untuk daftar dan isinya. Daftar privat dikenali berdasarkan ID penyedia. Perubahan nama di layanan tidak mengganti nama yang sudah tersimpan di perangkat. Daftar yang tak bisa dibaca karena izin atau karena sudah dihapus dilewati. Havana tidak menghapus salinan lokal hanya karena daftar tidak lagi dapat diakses. Jika izin memungkinkan, sinkronisasi YouTube juga membaca daftar video yang disukai.

### Google

1. Pada proyek Google Cloud milik penerbit, aktifkan YouTube Data API v3 dan atur layar persetujuan OAuth. Tambahkan pengguna uji bila proyek masih dalam pengujian.
2. Daftarkan klien Android dengan paket `id.hairift.havana` serta SHA-1 sertifikat APK yang digunakan. Untuk APK resmi v0.5.0, SHA-1 sertifikat adalah `4D:BB:3F:C3:E8:E5:F7:F3:EC:08:3D:F1:F7:EA:F1:76:D2:5B:FC:3D`. Build debug dan fork memerlukan pendaftaran sertifikat sendiri.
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

Alamat contoh harus diganti dengan sumber yang benar-benar tersedia. Durasi menggunakan milidetik. Ukuran ditaksir dari bitrate bila `bytes` tidak diberikan. Untuk unduhan massal, aplikasi menawarkan format yang sama pada semua rekaman yang dapat diunduh. Jika format atau ukuran beragam, tersedia pilihan ukuran terkecil atau terbesar per lagu selama pilihan itu menghasilkan kombinasi berbeda. Havana mengutamakan ukuran yang diketahui dan memakai pilihan pertama bila semua ukuran tidak diketahui. Mode hemat data juga mengutamakan berkas yang lebih kecil untuk pemutaran baru. Menu lagu menampilkan format unduhan, jumlah byte dan progres. Untuk memilih sendiri sumber pemutaran jaringan, ketuk **⋯ → Putar · Pilih format**. Manifes HLS dan DASH membutuhkan berkas alternatif untuk disimpan luring. Tidak ada konversi codec atau ekstraksi berkas dari penyedia katalog.

**Koleksi → Unduh** menampilkan status. Tanda centang menunjukkan unduhan selesai. Tanda seru menunjukkan kegagalan. Pada Android 10 atau lebih baru berkas masuk ke Downloads/Havana. Pada versi sebelumnya berkas masuk ke direktori unduhan khusus aplikasi. Pemutar memprioritaskan salinan lokal ketika antrean dibuka kembali.

Cache pemutaran dibatasi 256 MiB dan membuang bagian yang paling lama tidak digunakan. Mode otomatis menyiapkan hingga 256 KiB pertama dari rekaman berikut melalui Wi-Fi tanpa pengukuran. Mode instan mengizinkan pemuatan awal pada jaringan seluler. Hemat data menonaktifkan pemuatan awal tambahan dan transisi tumpang tindih untuk sumber jaringan. Pemutaran aktif tetap dapat menggunakan data.

## Pembaruan

Pemeriksaan harian memakai JobScheduler saat ada jaringan. Jadwal dapat tertunda karena penghematan baterai. Pemeriksaan bisa dimatikan di Pengaturan. **Periksa sekarang** membaca rilis GitHub termasuk versi pratinjau. Sesudah pengguna memilih unduh, Havana memeriksa SHA-256, paket, versi, dan sertifikat. Android tetap meminta persetujuan pemasangan. Jika pemasangan diblokir, gunakan [halaman rilis](https://github.com/hairift/Havana/releases).
