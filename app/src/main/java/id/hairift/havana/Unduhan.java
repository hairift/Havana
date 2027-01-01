package id.hairift.havana;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.text.format.Formatter;
import java.util.*;
import org.json.*;

final class Unduhan {
  private final Berkas layar;
  private final DownloadManager pengelola;
  private final SharedPreferences data;
  private final Map<String, Status> status = new java.util.concurrent.ConcurrentHashMap<>();
  private final java.util.concurrent.atomic.AtomicBoolean sibuk =
      new java.util.concurrent.atomic.AtomicBoolean();

  record Format(String nama, String alamat, long ukuran) {}

  record Status(int kode, long diterima, long total) {}

  Unduhan(Berkas layar) {
    this.layar = layar;
    data = layar.getSharedPreferences("unduhan", 0);
    pengelola = layar.getSystemService(DownloadManager.class);
  }

  static List<Format> format(Lagu lagu, String asal) {
    var hasil = new ArrayList<Format>();
    String uri = lagu.alamat().toLowerCase(Locale.ROOT).split("[?]", 2)[0];
    if (!(uri.startsWith("https://archive.org/download/") && !lagu.format().equals("[]"))
        && !uri.endsWith(".mpd")
        && !uri.endsWith(".m3u8")) hasil.add(new Format(asal, lagu.alamat(), 0));
    try {
      JSONArray pilihan = new JSONArray(lagu.format());
      for (int i = 0; i < pilihan.length(); i++) {
        JSONObject sumber = pilihan.getJSONObject(i);
        String alamat = sumber.getString("url"), nama = sumber.getString("format");
        if (!alamat.startsWith("https://") || nama.isEmpty()) continue;
        long laju = sumber.optLong("kbps", 0);
        hasil.add(
            new Format(
                nama + (laju > 0 ? " · " + laju + " kbps" : ""),
                alamat,
                sumber.optLong("bytes", laju * lagu.durasi() / 8)));
      }
    } catch (JSONException diabaikan) {
      /* Format asli tetap tersedia. */
    }
    return hasil;
  }

  void pilih(List<Lagu> daftar) {
    String asal = layar.s(R.string.asalsumber);
    List<Lagu> sumber = new ArrayList<>();
    List<String> pilihan = new ArrayList<>();
    for (var lagu : daftar) {
      if (!lagu.alamat().startsWith("https://")) continue;
      var nama = new ArrayList<String>();
      for (var f : format(lagu, asal)) nama.add(f.nama());
      if (nama.isEmpty()) continue;
      if (sumber.isEmpty()) pilihan.addAll(nama);
      else pilihan.retainAll(nama);
      sumber.add(lagu);
    }
    if (pilihan.isEmpty()) {
      layar.pesan(layar.s(R.string.hasil));
      return;
    }
    var opsi = new ArrayList<String>();
    for (String nama : pilihan) {
      long jumlah = 0;
      boolean lengkap = true;
      for (var lagu : sumber)
        for (var f : format(lagu, asal))
          if (f.nama().equals(nama)) {
            jumlah += f.ukuran();
            if (f.ukuran() <= 0) lengkap = false;
            break;
          }
      opsi.add(nama + (lengkap ? " · ≈ " + Formatter.formatFileSize(layar, jumlah) : ""));
    }
    layar.pilih(
        layar.s(R.string.format) + " · " + sumber.size() + "/" + daftar.size(),
        opsi.toArray(new String[0]),
        i ->
            layar.jalankan(
                () -> {
                  int masuk = 0;
                  for (var lagu : sumber)
                    for (var f : format(lagu, asal))
                      if (f.nama().equals(pilihan.get(i))) {
                        if (mulai(lagu, f)) masuk++;
                        break;
                      }
                  int jumlah = masuk;
                  return () -> {
                    layar.pesan(layar.s(R.string.unduh) + " · " + jumlah);
                    layar.segarkan();
                  };
                }));
  }

  private boolean mulai(Lagu lagu, Format f) {
    String id = lagu.alamat();
    if (data.contains(id)
        && (!status.containsKey(id) || status.get(id).kode() != DownloadManager.STATUS_FAILED))
      return false;
    try {
      String ekstensi = Uri.parse(f.alamat()).getLastPathSegment();
      String jenis =
          ekstensi != null && ekstensi.matches(".*[.][a-zA-Z0-9]{2,5}")
              ? ekstensi.substring(ekstensi.lastIndexOf('.'))
              : ".m4a";
      String nama = lagu.judul().replaceAll("[^\\p{L}\\p{N}._ -]", "_");
      nama =
          nama.substring(0, Math.min(nama.length(), 42))
              + "-"
              + UUID.randomUUID().toString().substring(0, 8)
              + jenis;
      var permintaan =
          new DownloadManager.Request(Uri.parse(f.alamat()))
              .setTitle(lagu.judul())
              .setDescription(lagu.artis() + " · " + f.nama())
              .setNotificationVisibility(
                  DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
      if (Build.VERSION.SDK_INT >= 29)
        permintaan.setDestinationInExternalPublicDir(
            Environment.DIRECTORY_DOWNLOADS, "Havana/" + nama);
      else
        permintaan.setDestinationInExternalFilesDir(layar, Environment.DIRECTORY_DOWNLOADS, nama);
      long kode = pengelola.enqueue(permintaan);
      data.edit().putLong(id, kode).apply();
      status.put(id, new Status(DownloadManager.STATUS_PENDING, 0, -1));
      return true;
    } catch (RuntimeException gagal) {
      layar.runOnUiThread(() -> layar.pesan(layar.s(R.string.gagalunduh)));
      return false;
    }
  }

  void perbarui() {
    if (!sibuk.compareAndSet(false, true)) return;
    layar.pekerja.execute(
        () -> {
          try {
            periksa();
          } finally {
            sibuk.set(false);
          }
        });
  }

  private void periksa() {
    var alamat = new HashMap<Long, String>();
    for (var entri : data.getAll().entrySet())
      if (entri.getValue() instanceof Long id) alamat.put(id, entri.getKey());
    if (alamat.isEmpty()) return;
    var baru = new HashMap<String, Status>();
    try (var k =
        pengelola.query(
            new DownloadManager.Query()
                .setFilterById(alamat.keySet().stream().mapToLong(Long::longValue).toArray()))) {
      if (k == null) return;
      while (k.moveToNext()) {
        String id = alamat.get(k.getLong(k.getColumnIndexOrThrow(DownloadManager.COLUMN_ID)));
        if (id == null) continue;
        baru.put(
            id,
            new Status(
                k.getInt(k.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)),
                k.getLong(k.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)),
                k.getLong(k.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))));
      }
      for (String id : alamat.values()) {
        var editor = data.edit();
        if (!baru.containsKey(id)) {
          editor.remove(id).remove("berkas:" + id);
        } else if (baru.get(id).kode() == DownloadManager.STATUS_SUCCESSFUL
            && !data.contains("berkas:" + id)) {
          Uri uri = lokal(layar, id);
          if (uri != null) editor.putString("berkas:" + id, uri.toString());
        }
        editor.apply();
      }
      status.clear();
      status.putAll(baru);
    } catch (RuntimeException diabaikan) {
      /* Coba kembali pada pembaruan berikutnya. */
    }
  }

  boolean ada(String alamat) {
    return data.contains(alamat);
  }

  String tanda(String alamat) {
    var entri = status.get(alamat);
    if (entri == null) return "";
    if (entri.kode() == DownloadManager.STATUS_SUCCESSFUL) return "↓ ✓";
    if (entri.kode() == DownloadManager.STATUS_FAILED) return "↓ !";
    if (entri.total() <= 0) return "↓ " + Formatter.formatShortFileSize(layar, entri.diterima());
    return "↓ " + Math.min(100, 100 * entri.diterima() / entri.total()) + "%";
  }

  static Uri lokal(Context c, String alamat) {
    if (!alamat.startsWith("https://")) return null;
    long id = c.getSharedPreferences("unduhan", 0).getLong(alamat, -1);
    if (id < 0) return null;
    try {
      return c.getSystemService(DownloadManager.class).getUriForDownloadedFile(id);
    } catch (RuntimeException gagal) {
      return null;
    }
  }

  void hapus(String alamat) {
    long id = data.getLong(alamat, -1);
    if (id < 0) return;
    new AlertDialog.Builder(layar)
        .setMessage(layar.s(R.string.hapus) + " · " + layar.s(R.string.unduh) + "?")
        .setNegativeButton(R.string.batal, null)
        .setPositiveButton(
            R.string.hapus,
            (d, i) -> {
              try {
                pengelola.remove(id);
                data.edit().remove(alamat).remove("berkas:" + alamat).apply();
                status.remove(alamat);
                layar.segarkan();
              } catch (RuntimeException gagal) {
                layar.pesan(layar.s(R.string.gagal));
              }
            })
        .show();
  }
}
