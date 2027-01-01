# Rancangan Havana

## Alur pendengar

```mermaid
flowchart TD
    A[Buka Havana] --> B{Sudah memiliki koleksi?}
    B -->|Belum| C[Pilih berkas, pindai perangkat, atau pulihkan]
    C --> D[Beranda]
    B -->|Sudah| D
    D --> E[Vibes]
    D --> F[Cari]
    D --> G[Koleksi]
    F --> H[Katalog eksternal]
    E --> I[Sesi pemutaran]
    F --> I
    G --> I
    I --> J[Pemutar mini dan layar penuh]
    J --> K[Lirik, antrean, equalizer, mode berkendara]
    I --> L[Widget dan kontrol Android]
    I --> M[Riwayat, statistik, rekap tahunan]
```

Beranda meminta katalog publik dan tangga lagu secara terpisah. Etalase menyimpan hingga 60 entri per bagian dan menggabungkan hasil berdasarkan URL. Vibes mengutamakan artis yang sering didengar dan memakai koleksi perangkat ketika katalog kosong. Antrean memakai ID rekaman sehingga pemutar dapat meminta alamat audio saat diperlukan.

Antarmuka Java memakai tema Material 3 dengan BottomNavigationView untuk empat tab, Chip untuk filter, MaterialButton untuk tindakan dan LinearProgressIndicator untuk pemuatan. Kartu sampul dan daftar lagu disusun khusus untuk Havana.

## Komponen

| Kelas | Tanggung jawab |
| --- | --- |
| `Layar` | Warna, bahasa, ukuran, tombol, ikon dan dialog |
| `Utama` | Navigasi layar, daftar lagu, kontrol dan pengamatan sesi |
| `Berkas` | Pemilih dokumen Android, izin, impor HTTPS dan DownloadManager |
| `Pustaka` | Akses MediaStore, daftar putar, riwayat, cadangan dan preferensi |
| `Lagu` | Representasi metadata dan konversi ke MediaItem |
| `Pemutar` | MediaSessionService, ExoPlayer, fokus audio, waktu dengar, timer dan efek |
| `Widget` | Empat penyedia AppWidget dan perintah MediaController |
| `Ringkasan` | Agregasi menurut lagu, artis, tanggal dan jam lokal |
| `Lirik` | Penguraian stempel waktu dan pengurutan baris |
| `Sampul`, `Kartu` | Ilustrasi lokal dan pembuatan kartu PNG |
| `Katalog` | Metadata iTunes Search dan Apple Music Marketing Tools |
| `Transisi`, `Penguat` | Tumpang tindih dua dekoder, kontrol bas dan penguatan audio |
| `Tembolok`, `Unduhan` | Cache LRU, pramuat, format sumber dan status DownloadManager |
| `Akun`, `Penyedia`, `ArsipMusik` | Otorisasi, pembacaan daftar putar dan impor berkas |
| `AudioYouTube`, `KlienNewPipe` | Format audio publik, pemilihan bitrate dan penyegaran tautan berdasarkan ID video. Akses akun dipisahkan dari akses media. |
| `PencariLirik`, `VideoResmi` | Pencarian LRCLIB dan pemutar sematan YouTube |
| `Pembaruan` | Jadwal pemeriksaan, verifikasi paket dan pemasang Android |

## Data dan pemutaran

```mermaid
sequenceDiagram
    participant A as Antarmuka
    participant P as Pustaka
    participant S as MediaSession
    participant E as ExoPlayer
    A->>P: Ambil daftar lagu
    P-->>A: URI dan metadata
    A->>S: Atur antrean dan indeks
    S->>E: Siapkan dan putar
    E-->>S: Perubahan status
    S-->>A: Perbarui judul dan kontrol
    S->>P: Simpan posisi secara berkala
    S->>P: Catat durasi pada jeda atau perpindahan
```

Pustaka memakai URI sebagai identitas. Daftar putar dan favorit menyimpan referensi yang sama. Aplikasi menyimpan data di SharedPreferences dalam ruang privat Android. Riwayat dibatasi hingga 10.000 sesi. Waktu dengar berasal dari durasi saat pemutar aktif sehingga menggeser posisi lagu tidak menambah menit secara langsung. Grafik mencakup tujuh tanggal terakhir. Rekap tersedia untuk setiap tahun yang memiliki data.

Posisi pemutaran disimpan kira-kira setiap lima detik, saat jeda dan saat layanan berhenti. Setelah proses berakhir, pemutar menyiapkan antrean terakhir tanpa langsung mengeluarkan suara. Sumber yang izinnya dicabut harus dipilih lagi.

## Keputusan tampilan

- Huruf H pada logo mengikuti alur pita dengan titik pusat menyerupai lubang piringan. Warna utama memakai hijau muda di atas abu gelap.
- Empat tujuan navigasi tetap berada di sisi bawah. Pemutar mini membuka pemutar penuh. Tombol kembali mengembalikan pengguna ke layar sebelumnya.
- Untuk rekaman tanpa sampul, nama album atau judul menentukan palet dan bentuk gelombang. Dua lagu dari album yang sama memperoleh ilustrasi serupa.
- Mode berkendara memperbesar kontrol dan menahan layar tetap menyala. Atur sebelum kendaraan bergerak.
- Warna aksen disesuaikan terhadap latar agar kontras tetap terbaca. Palet karakter hanya memakai nama dan kombinasi warna.

## Batas rancangan

Daftar panjang dirender bertahap. Penyimpanan JSON saat ini ditujukan untuk koleksi pribadi dan belum diukur untuk puluhan ribu berkas. Pemindaian ulang mengganti indeks MediaStore. Lagu yang ditambahkan lewat pemilih dokumen memiliki URI berbeda sehingga satu berkas bisa muncul dua kali jika dimasukkan lewat dua jalur. Ketersediaan efek audio dan dekoder bergantung perangkat. Pemutar tidak menyediakan akun, proksi musik, atau penyimpanan daring sendiri.


## Kompatibilitas audio

Pencarian tautan membaca judul dan kanal melalui oEmbed. Setelah pengguna memilih lagu, Media3 meminta aliran audio melalui ID video. Alamat aliran sementara tidak menjadi identitas lagu.

Sebagian versi Android hanya menyediakan metode pengodean URL yang menerima nama charset. Saat membuat APK, Gradle menyesuaikan pemanggilan di pustaka ekstraksi agar menggunakan nama dari charset yang sama. Desugaring menyediakan dukungan tambahan untuk API Java pada Android lama.

Untuk menguji perubahan dependensi, pasang APK di Android 12 dan versi terbaru yang tersedia. Mulai tanpa akun dan tanpa koleksi, lalu periksa Beranda. Di Cari, tempel tautan video publik yang boleh diputar. Pastikan judul dan kanal muncul. Ketuk hasil, pastikan pemutar tetap di Havana dan posisi sesi media bertambah. Jeda, lanjutkan, lalu periksa apakah posisi tetap sesuai.
