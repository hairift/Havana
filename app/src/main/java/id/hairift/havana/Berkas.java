package id.hairift.havana;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

abstract class Berkas extends Layar {
  static final int AUDIO = 10, CADANGAN = 11, PULIHKAN = 12, LIRIK = 13;
  final ExecutorService pekerja = Executors.newSingleThreadExecutor();

  abstract void segarkan();

  abstract void hentikan();

  String tujuanLirik;

  void jalankan(Callable<Runnable> tugas) {
    pekerja.execute(
        () -> {
          try {
            Runnable selesai = tugas.call();
            runOnUiThread(
                () -> {
                  if (!isDestroyed()) selesai.run();
                });
          } catch (Exception gagal) {
            runOnUiThread(() -> pesan(s(R.string.gagal)));
          }
        });
  }

  void tambah() {
    pilih(
        s(R.string.tambah),
        new String[] {s(R.string.pindai), s(R.string.berkas), s(R.string.impor), s(R.string.pulih)},
        i -> {
          if (i == 0) pindai();
          if (i == 1) buka(AUDIO);
          if (i == 2) masukan(s(R.string.impor), this::impor);
          if (i == 3) buka(PULIHKAN);
        });
  }

  void pindai() {
    String izin =
        Build.VERSION.SDK_INT >= 33
            ? "android.permission.READ_MEDIA_AUDIO"
            : "android.permission.READ_EXTERNAL_STORAGE";
    if (checkSelfPermission(izin) != 0) requestPermissions(new String[] {izin}, 44);
    else
      jalankan(
          () -> {
            var baru = pustaka.pindai();
            return () -> {
              pustaka
                  .koleksi
                  .values()
                  .removeIf(l -> l.alamat().startsWith("content://media/external/audio/media/"));
              masukkan(baru, false);
            };
          });
  }

  @Override
  public void onRequestPermissionsResult(int kode, String[] izin, int[] hasil) {
    super.onRequestPermissionsResult(kode, izin, hasil);
    if (kode == 44 && hasil.length > 0 && hasil[0] == 0) pindai();
    else if (kode == 44) buka(AUDIO);
  }

  void masukkan(List<Lagu> daftar, boolean langsung) {
    for (Lagu lagu : daftar) pustaka.koleksi.put(lagu.alamat(), lagu);
    pustaka.simpan();
    pustaka.data.edit().putBoolean("mulai", true).apply();
    segarkan();
    if (langsung && !daftar.isEmpty()) putar(daftar, 0);
    else pesan(daftar.size() + " " + s(R.string.lagu));
  }

  abstract void putar(List<Lagu> daftar, int indeks);

  void buka(int kode) {
    Intent pilih =
        new Intent(kode == CADANGAN ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT);
    pilih.setType(kode == AUDIO ? "audio/*" : kode == CADANGAN ? "application/json" : "*/*");
    pilih.addCategory(Intent.CATEGORY_OPENABLE);
    if (kode == AUDIO)
      pilih
          .setType("*/*")
          .putExtra(Intent.EXTRA_MIME_TYPES, new String[] {"audio/*", "video/*"})
          .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
    if (kode == CADANGAN) pilih.putExtra(Intent.EXTRA_TITLE, "Havana.json");
    startActivityForResult(pilih, kode);
  }

  void audio(Intent hasil, boolean langsung) {
    var berkas = new ArrayList<Uri>();
    if (hasil.getClipData() != null) {
      for (int i = 0; i < hasil.getClipData().getItemCount(); i++)
        berkas.add(hasil.getClipData().getItemAt(i).getUri());
    } else if (hasil.getData() != null) berkas.add(hasil.getData());
    jalankan(
        () -> {
          var lagu = new ArrayList<Lagu>();
          for (Uri uri : berkas) {
            if (!"content".equals(uri.getScheme())) continue;
            try {
              getContentResolver()
                  .takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (SecurityException diabaikan) {
              /* Izin sekali pakai dari aplikasi lain. */
            }
            try {
              lagu.add(pustaka.baca(uri));
            } catch (Exception diabaikan) {
              /* Lanjut ke berkas berikut. */
            }
          }
          if (lagu.isEmpty()) throw new IOException();
          return () -> masukkan(lagu, langsung);
        });
  }

  private String teks(InputStream sumber) throws IOException {
    try (var aliran = sumber;
        var isi = new ByteArrayOutputStream()) {
      byte[] blok = new byte[8192];
      int ukuran;
      while ((ukuran = aliran.read(blok)) != -1) {
        if (isi.size() + ukuran > 8388608) throw new IOException();
        isi.write(blok, 0, ukuran);
      }
      return isi.toString("UTF-8");
    }
  }

  @Override
  protected void onActivityResult(int kode, int status, Intent hasil) {
    super.onActivityResult(kode, status, hasil);
    if (status != RESULT_OK || hasil == null) return;
    if (kode == AUDIO) {
      audio(hasil, false);
      return;
    }
    Uri uri = hasil.getData();
    if (uri == null) return;
    jalankan(
        () -> {
          if (kode == CADANGAN) {
            pustaka.data.edit().putString("lagu", pref("lagu", "[]")).apply();
            try (var keluar = getContentResolver().openOutputStream(uri, "wt")) {
              keluar.write(pustaka.cadangan().getBytes(StandardCharsets.UTF_8));
            }
            return () -> pesan(s(R.string.cadang) + " ✓");
          }
          String isi = teks(getContentResolver().openInputStream(uri));
          if (kode == LIRIK && (isi.length() > 65536 || Lirik.baca(isi).size() > 500))
            throw new IOException();
          if (kode == LIRIK)
            return () -> {
              if (tujuanLirik != null)
                pustaka.data.edit().putString("lrc:" + tujuanLirik, isi).apply();
              segarkan();
            };
          return () ->
              new AlertDialog.Builder(this)
                  .setMessage(R.string.timpa)
                  .setNegativeButton(R.string.batal, null)
                  .setPositiveButton(
                      android.R.string.ok,
                      (d, i) -> {
                        try {
                          pustaka.pulihkan(isi);
                          hentikan();
                          recreate();
                        } catch (JSONException gagal) {
                          pesan(s(R.string.gagal));
                        }
                      })
                  .show();
        });
  }

  private void impor(String alamat) {
    jalankan(
        () -> {
          if (!alamat.startsWith("https://")) throw new IOException();
          var koneksi = (HttpURLConnection) new URL(alamat).openConnection();
          koneksi.setConnectTimeout(10000);
          koneksi.setReadTimeout(15000);
          var daftar = new ArrayList<Lagu>();
          try {
            var json = new JSONArray(teks(koneksi.getInputStream()));
            for (int i = 0; i < json.length(); i++) {
              var lagu = Lagu.baca(json.getJSONArray(i));
              if (!lagu.alamat().startsWith("https://") || lagu.gambar().startsWith("content:"))
                throw new IOException();
              daftar.add(lagu);
            }
          } finally {
            koneksi.disconnect();
          }
          return () -> masukkan(daftar, false);
        });
  }

  void unduh(Lagu lagu) {
    var permintaan =
        new DownloadManager.Request(Uri.parse(lagu.alamat()))
            .setTitle(lagu.judul())
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
    if (Build.VERSION.SDK_INT >= 29) {
      String nama = Uri.parse(lagu.alamat()).getLastPathSegment();
      if (nama == null || nama.isEmpty()) nama = "audio.m4a";
      permintaan.setDestinationInExternalPublicDir(
          Environment.DIRECTORY_DOWNLOADS, "Havana/" + nama.replaceAll("[^a-zA-Z0-9._-]", "_"));
    }
    try {
      getSystemService(DownloadManager.class).enqueue(permintaan);
      pesan(s(R.string.unduh));
    } catch (RuntimeException gagal) {
      pesan(s(R.string.gagal));
    }
  }
}
