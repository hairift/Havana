# Panduan Havana

## Mendengarkan tanpa akun

Buka **Beranda** dengan koneksi internet. Ketuk sampul utama atau baris lagu untuk memulai audio. Menu di samping lagu menyediakan tindakan lain, termasuk video. Jika koneksi putus, daftar yang tersimpan masih bisa dibaca. Audio daring memerlukan koneksi kecuali sudah tersedia di perangkat.

Di **Cari**, pilih jenis hasil lalu ketik judul atau nama artis. Untuk menjelajah tanpa mengetik, pilih suasana. Di **Koleksi**, gunakan pintasan untuk menemukan favorit, unduhan, daftar putar dan musik lokal.

## Menambahkan musik

1. Buka **Pindai perangkat** untuk membaca audio yang terdaftar di MediaStore. Android 13 ke atas memakai izin musik dan audio. Android 8 sampai 12 memakai izin baca penyimpanan.
2. Gunakan **Pilih berkas** untuk memilih audio atau video tertentu melalui pemilih dokumen Android. Cara ini juga bisa dipakai bila izin pindai ditolak.
3. Di Koleksi, tekan **＋** untuk menambahkan sumber baru. Setelah menyalin lagu ke ponsel, jalankan pemindaian lagi.

**Impor pustaka HTTPS** menerima URL berkas JSON UTF-8 dengan ukuran maksimum 8 MiB. Setiap entri berisi alamat media HTTPS, judul, artis, album, alamat sampul atau string kosong, lalu durasi dalam milidetik. Contoh ini memakai domain dokumentasi. Ganti dengan server media yang Anda kelola atau diizinkan untuk diakses.

```json
[
  ["https://example.org/rekaman.m4a", "Rekaman kelas", "Studio kampus", "Sesi pagi", "", 156000]
]
```

Gunakan URL langsung yang dapat dibaca pemutar. Hindari menyimpan token atau kata sandi di URL karena alamat masuk ke cadangan. Unduhan memakai berkas sumber tanpa mengubah kualitas. Android 10 ke atas menyimpan hasil di Downloads/Havana. Pada Android 8 dan 9 hasil disimpan di direktori unduhan khusus aplikasi. Buka hasil melalui pemilih berkas atau pindai lagi jika sudah diindeks Android. Periksa ruang kosong dan paket data sebelum mengunduh massal.

## Mencari dan mengatur antrean

- Ketik judul, artis, atau album di **Cari**. Tekan tombol selesai pada papan ketik atau pilih hasil untuk menyimpan pencarian. Saran album, artis dan daftar putar mengikuti isi koleksi. Hapus satu entri dengan tanda ×.
- **Apple Music** mencari metadata setelah Anda menyetujui pengiriman kata pencarian. **Tangga lagu** memakai wilayah yang dipilih. Hasil membuka halaman penyedia di aplikasi lain atau peramban. Daftar rilis pada detail artis mengurutkan hasil pencarian album berdasarkan tanggal.
- Pilih lagu untuk memutar daftar dari posisi tersebut. Ketuk pemutar mini untuk membuka layar penuh. Ketuk hati untuk menyimpan favorit.
- Pada menu **⋯** di samping lagu, pilih **Berikutnya**, **Antrean** atau **Daftar putar**. Di layar Antrean, tahan gagang di kiri lalu seret lagu ke posisi baru. Menu lagu juga menyediakan tombol pindah dan hapus.
- **Hapus** dari dalam daftar putar mengeluarkan lagu dari daftar tersebut. Di koleksi utama, tindakan ini menghapus entri pustaka. Pemindaian dapat menambahkannya kembali. Opsi penghapusan berkas asli tersedia untuk hasil pindai pada Android 11 ke atas dan meminta persetujuan sistem.
- **Vibes** memulai pemutaran. Usap ke atas atau bawah untuk berganti lagu. **Radio lokal** di Pengaturan melanjutkan pemutaran dengan pilihan acak lain saat antrean berakhir.

## Pemutar

Ketuk **⋯** di layar pemutar untuk memilih mode berkendara, pengatur tidur, kecepatan atau equalizer. Pengatur tidur dapat berhenti di akhir lagu atau setelah 15, 30, 60 atau 90 menit. Volume turun selama sepuluh detik terakhir. Di Pengaturan, **Crossfade** dapat diatur dari dua sampai dua belas detik. Peralihan dibatasi setengah durasi rekaman saat ini. Pengatur tidur, pengulangan satu lagu, video dan pembatasan data dapat menonaktifkan peralihan. Pada perangkat yang mendukungnya, equalizer memiliki preset, kontrol tiap pita frekuensi, Bass Boost dan Loudness. Tombol ulang berganti antara nonaktif, satu lagu dan seluruh antrean. Tombol Video muncul bila pemutar mendeteksi trek video.

Buka **Lirik** dan pilih berkas LRC atau TXT milik Anda. Untuk menggunakan LRCLIB, ketuk **Cari · LRCLIB** dan setujui pengiriman metadata. Pilih hasil yang sesuai. Berkas lokal tetap bisa digunakan saat layanan tidak tersedia. Batasnya 65.536 karakter dan 500 penanda waktu. Format LRC mendukung menit, detik, dan pecahan detik hingga tiga angka. Ketuk baris sinkron untuk berpindah posisi, tahan untuk membagikan kartu gambar. TXT ditampilkan sebagai teks biasa. Pada LRC, gunakan **Pilih baris** untuk membuat kartu dari beberapa baris. Ketuk **Bagikan** atau **Simpan ke galeri**. Pada Android 8 dan 9, pilih sendiri folder tujuan.

### Memasang Canvas

Di pemutar penuh, buka **⋯ → Canvas → Pilih berkas**. Pilih video dari perangkat. Havana mengulang klip tanpa suara di atas sampul ketika musik diputar. Klip ikut berhenti ketika musik dijeda atau aplikasi berada di latar belakang. Di Vibes, video bawaan lagu mendapat prioritas. Pilih **Canvas → Hapus** untuk melepas klip tanpa menghapus berkas aslinya.

Pilihan klip tersimpan di perangkat dan tidak disertakan dalam cadangan. Jika sumber dipindahkan atau izin baca dicabut, pilih ulang berkasnya.

## Statistik dan arsip

Buka Statistik untuk melihat grafik tujuh hari dan distribusi waktu dengar sepanjang hari. Ketuk batang jam untuk melihat durasi. Genre mengikuti metadata rekaman. Sesudah memperbarui dari 0.1.0, jalankan pemindaian ulang untuk membaca genre pada Android 11 atau lebih baru.

Ketuk **Rekap tahunan** lalu pilih tahun. Lihat delapan bagian, simpan kartu ke galeri, atau buat daftar putar berdasarkan waktu dengar tahun itu. Geser kartu ke kanan untuk mundur.

## Widget dan tampilan

Tahan area kosong layar utama Android, pilih **Widget**, lalu cari Havana. Pilih Ringkas, Lebar, Acak, atau Favorit. Dua widget pertama mengontrol antrean. Lebar menampilkan progres berkala. Acak dan Favorit memulai daftar masing-masing. Isi koleksi dan tandai lagu favorit terlebih dahulu. Setelah memperbarui aplikasi, buka Havana dan putar satu lagu untuk menyegarkan kontrol widget yang sudah terpasang.

Di Pengaturan, pilih palet atau mode gelap, terang, AMOLED, dan sistem. Pilihan warna sistem memerlukan Android 12 ke atas. Pilihan Sampul mengikuti perubahan lagu. Warna diambil dari sampul asli atau ilustrasi lokal. Bahasa aplikasi dapat diubah tanpa mengganti bahasa perangkat.

## Cadangan dan privasi

Buat cadangan dari Pengaturan. Simpan JSON di tempat pribadi. Cadangan menyimpan metadata, URI, favorit, daftar putar, riwayat dengar dan pencarian, lirik, bahasa, setelan suara, tema dan mode. Token akses tidak ikut disalin. Salin berkas media secara terpisah. Saat berpindah perangkat, izin dan URI lama mungkin tidak berlaku. Pemulihan mengganti isi pustaka setelah konfirmasi. Buat salinan data saat ini sebelum melanjutkan.

Aplikasi tidak mewajibkan akun. Pemutaran lokal tidak memerlukan internet. Permintaan metadata, gambar daring, tautan, impor HTTPS dan unduhan menghubungi penyedia terkait. Penerima kartu yang dibagikan melalui Android memperoleh isi gambar dan teks. Menghapus data aplikasi akan menghapus preferensi dan pustaka lokal.

Lihat [panduan layanan](layanan.md) untuk konfigurasi OAuth, format pustaka HTTPS, unduhan massal, dan pembaruan.

## Bila terjadi masalah

| Gejala | Langkah |
| --- | --- |
| APK ditolak | Pastikan Android minimal 8, cocokkan SHA-256, periksa ruang kosong dan kebijakan pemasangan perangkat. |
| Konflik tanda tangan | Gunakan pembaruan dari penerbit dan kunci yang sama. Cadangkan data sebelum mempertimbangkan penghapusan aplikasi lama. |
| Koleksi kosong | Periksa izin atau gunakan pemilih berkas. |
| Lagu tidak bisa dibuka | Periksa lokasi berkas, izin baca, jaringan atau format dekoder. |
| Equalizer tidak tersedia | Putar satu lagu terlebih dahulu. Dukungan efek audio bergantung perangkat. |
| Katalog kosong | Periksa koneksi dan ketersediaan metadata wilayah. |

