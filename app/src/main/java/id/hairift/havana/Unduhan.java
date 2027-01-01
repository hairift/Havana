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
    if (!AudioYouTube.sumber(lagu.alamat())
        && !(uri.startsWith("https://archive.org/download/") && !lagu.format().equals("[]"))
        && !uri.endsWith(".mpd")
        && !uri.endsWith(".m3u8")) hasil.add(new Format(asal, lagu.alamat(), 0));
    try {
      JSONArray pilihan = new JSONArray(lagu.format());
      for (int i = 0; i < pilihan.length(); i++) {
        JSONObject sumber = pilihan.getJSONObject(i);
        String alamat = sumber.getString("url"), nama = sumber.getString("format");
        if (!alamat.startsWith("https://")
            || nama.isEmpty()
            || alamat.toLowerCase(Locale.ROOT).matches(".*[.](m3u8|mpd)([?].*)?")) continue;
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

  record Paket(String nama, Map<Lagu, Format> isi) {
    long ukuran() {
      long hasil = 0;
      for (var f : isi.values()) {
        if (f.ukuran() <= 0 || Long.MAX_VALUE - hasil < f.ukuran()) return 0;
        hasil += f.ukuran();
      }
      return hasil;
    }
  }

  static Format berdasarkanUkuran(List<Format> semua, boolean kecil) {
    Format hasil = null;
    for (Format f : semua) {
      if (f.ukuran() <= 0) continue;
      if (hasil == null || (kecil ? f.ukuran() < hasil.ukuran() : f.ukuran() > hasil.ukuran()))
        hasil = f;
    }
    return hasil == null ? semua.get(0) : hasil;
  }

  static List<Paket> paket(List<Lagu> daftar, String asal, String kecil, String besar) {
    var grup = new LinkedHashMap<String, Map<Lagu, Format>>();
    var hemat = new LinkedHashMap<Lagu, Format>();
    var lengkap = new LinkedHashMap<Lagu, Format>();
    var unik = new HashSet<String>();
    for (var lagu : daftar) {
      if (!lagu.alamat().startsWith("https://") || !unik.add(lagu.alamat())) continue;
      var pilihan = format(lagu, asal);
      if (pilihan.isEmpty()) continue;
      for (var f : pilihan)
        grup.computeIfAbsent(f.nama(), k -> new LinkedHashMap<>()).putIfAbsent(lagu, f);
      hemat.put(lagu, berdasarkanUkuran(pilihan, true));
      lengkap.put(lagu, berdasarkanUkuran(pilihan, false));
    }
    var hasil = new ArrayList<Paket>();
    for (var grupFormat : grup.entrySet())
      if (grupFormat.getValue().size() == hemat.size())
        hasil.add(new Paket(grupFormat.getKey(), grupFormat.getValue()));
    if (hemat.size() > 1) {
      if (!grup.containsValue(hemat)) hasil.add(new Paket(kecil, hemat));
      if (!hemat.equals(lengkap) && !grup.containsValue(lengkap))
        hasil.add(new Paket(besar, lengkap));
    }
    return hasil;
  }

  void pilih(List<Lagu> daftar) {
    pilih(daftar, layar::segarkan);
  }

  void pilih(List<Lagu> daftar, Runnable selesai) {
    if (daftar.stream().anyMatch(l -> AudioYouTube.sumber(l.alamat()))) {
      new AlertDialog.Builder(layar)
          .setTitle(R.string.unduh)
          .setMessage(R.string.izinaudio)
          .setNegativeButton(R.string.batal, null)
          .setPositiveButton(R.string.lanjut, (d, i) -> pilihFormat(daftar, selesai))
          .show();
    } else pilihFormat(daftar, selesai);
  }

  private void pilihFormat(List<Lagu> daftar, Runnable selesai) {
    if (daftar.stream()
        .anyMatch(
            l -> AudioYouTube.sumber(l.alamat()) && l.format().equals("[]") && !ada(l.alamat()))) {
      layar.pesan(layar.s(R.string.memuatmusik));
      layar.jalankan(
          () -> {
            var siap = new ArrayList<Lagu>();
            for (var l : daftar) {
              if (!AudioYouTube.sumber(l.alamat()) || !l.format().equals("[]") || ada(l.alamat()))
                siap.add(l);
              else
                try {
                  String id = Uri.parse(l.alamat()).getQueryParameter("v");
                  siap.add(AudioYouTube.lagu(id, AudioYouTube.baca(id)));
                } catch (Exception gagal) {
                  /* Abaikan video yang tidak lagi tersedia. */
                }
            }
            return () -> {
              if (siap.isEmpty()) {
                layar.pesan(layar.s(R.string.tidakcocok));
                return;
              }
              for (var lagu : siap) layar.pustaka.koleksi.replace(lagu.alamat(), lagu);
              layar.pustaka.simpan();
              pilihFormat(siap, selesai);
            };
          });
      return;
    }
    var tersisa = new ArrayList<Lagu>();
    for (var lagu : daftar) {
      var nilai = status.get(lagu.alamat());
      if (!ada(lagu.alamat()) || nilai == null || nilai.kode() == DownloadManager.STATUS_FAILED)
        tersisa.add(lagu);
    }
    var pilihan =
        paket(
            tersisa,
            layar.s(R.string.asalsumber),
            layar.s(R.string.terkecil),
            layar.s(R.string.terbesar));
    if (pilihan.isEmpty()) {
      layar.pesan(tersisa.isEmpty() ? layar.s(R.string.terjadwal) : layar.s(R.string.hasil));
      return;
    }
    var opsi = new ArrayList<String>();
    for (var p : pilihan)
      opsi.add(
          p.nama() + (p.ukuran() > 0 ? " · ≈ " + Formatter.formatFileSize(layar, p.ukuran()) : ""));
    layar.pilih(
        layar.s(R.string.format) + " · " + pilihan.get(0).isi().size() + "/" + daftar.size(),
        opsi.toArray(new String[0]),
        i ->
            layar.jalankan(
                () -> {
                  periksa();
                  int masuk = 0;
                  for (var entri : pilihan.get(i).isi().entrySet())
                    if (mulai(entri.getKey(), entri.getValue())) masuk++;
                  int jumlah = masuk;
                  return () -> {
                    layar.pesan(
                        jumlah == 0
                            ? layar.s(R.string.terjadwal)
                            : layar.s(R.string.unduh) + " · " + jumlah);
                    selesai.run();
                  };
                }));
  }

  private synchronized boolean mulai(Lagu lagu, Format f) {
    String id = lagu.alamat();
    if (data.contains(id)
        && (!status.containsKey(id) || status.get(id).kode() != DownloadManager.STATUS_FAILED))
      return false;
    try {
      String lokasi = f.alamat();
      String ekstensi = Uri.parse(lokasi).getLastPathSegment();
      if (AudioYouTube.sumber(lokasi)) {
        var aliran = AudioYouTube.aliran(lokasi, false);
        lokasi = aliran.lokasi();
        ekstensi = "audio." + aliran.jenis();
      }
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
          new DownloadManager.Request(Uri.parse(lokasi))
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
      long lama = data.getLong(id, -1);
      data.edit()
          .putLong(id, kode)
          .putString("jenis:" + id, f.nama())
          .remove("berkas:" + id)
          .apply();
      if (lama >= 0)
        try {
          pengelola.remove(lama);
        } catch (RuntimeException diabaikan) {
          /* Entri sebelumnya sudah tidak tersedia. */
        }
      status.put(id, new Status(DownloadManager.STATUS_PENDING, 0, -1));
      return true;
    } catch (RuntimeException | java.io.IOException gagal) {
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

  private synchronized void periksa() {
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
          editor.remove(id).remove("berkas:" + id).remove("jenis:" + id);
        } else if (baru.get(id).kode() == DownloadManager.STATUS_SUCCESSFUL
            && !data.contains("berkas:" + id)) {
          Uri uri = lokal(layar, id);
          if (uri != null) editor.putString("berkas:" + id, uri.toString());
        }
        editor.apply();
      }
      status.putAll(baru);
      status.keySet().retainAll(baru.keySet());
    } catch (RuntimeException diabaikan) {
      /* Coba kembali pada pembaruan berikutnya. */
    }
  }

  record Ringkasan(List<Lagu> siap, List<Lagu> gagal, long diterima, long total) {}

  static Ringkasan rangkum(List<Lagu> daftar, Map<String, Status> keadaan) {
    var siap = new ArrayList<Lagu>();
    var gagal = new ArrayList<Lagu>();
    long diterima = 0, total = 0;
    boolean lengkap = true;
    for (var lagu : daftar) {
      var nilai = keadaan.get(lagu.alamat());
      if (nilai == null) {
        lengkap = false;
        continue;
      }
      if (nilai.kode() == DownloadManager.STATUS_SUCCESSFUL) siap.add(lagu);
      if (nilai.kode() == DownloadManager.STATUS_FAILED) gagal.add(lagu);
      diterima += Math.max(0, nilai.diterima());
      if (nilai.total() <= 0) lengkap = false;
      else total += nilai.total();
    }
    return new Ringkasan(siap, gagal, diterima, lengkap ? total : -1);
  }

  Ringkasan ringkasan(List<Lagu> daftar) {
    return rangkum(daftar, status);
  }

  boolean ada(String alamat) {
    return data.contains(alamat);
  }

  String rincian(String alamat) {
    String jenis = data.getString("jenis:" + alamat, "");
    var entri = status.get(alamat);
    if (entri == null) return jenis;
    String nilai = Formatter.formatShortFileSize(layar, entri.diterima());
    if (entri.total() > 0) nilai += " / " + Formatter.formatShortFileSize(layar, entri.total());
    return jenis + " · " + tanda(alamat) + " · " + nilai;
  }

  String tanda(String alamat) {
    var entri = status.get(alamat);
    if (entri == null) return "";
    if (entri.kode() == DownloadManager.STATUS_SUCCESSFUL) return "↓ ✓";
    if (entri.kode() == DownloadManager.STATUS_PAUSED) return "↓ Ⅱ";
    if (entri.kode() == DownloadManager.STATUS_PENDING) return "↓ …";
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
                data.edit()
                    .remove(alamat)
                    .remove("berkas:" + alamat)
                    .remove("jenis:" + alamat)
                    .apply();
                status.remove(alamat);
                layar.segarkan();
              } catch (RuntimeException gagal) {
                layar.pesan(layar.s(R.string.gagal));
              }
            })
        .show();
  }
}
