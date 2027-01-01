package id.hairift.havana;

import android.net.Uri;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;

final class Katalog {
  static String identitas(String artis, String nama) {
    return Aturan.normal(artis) + "|" + Aturan.judul(nama);
  }

  static List<Hasil> pilih(
      List<Hasil> calon, String artis, Set<String> dikenal, boolean lagu, long hari) {
    var hasil = new ArrayList<Hasil>();
    var unik = new HashSet<String>();
    for (var h : calon) {
      if (!Aturan.normal(h.artis()).equals(Aturan.normal(artis)) || h.nama().trim().isEmpty())
        continue;
      String id = identitas(h.artis(), h.nama());
      if (lagu && (dikenal.contains(id) || !unik.add(id))) continue;
      hasil.add(h);
    }
    if (lagu) Collections.shuffle(hasil, new Random(hari ^ artis.hashCode()));
    else {
      hasil.sort(Comparator.comparing(Hasil::tanggal).reversed());
      hasil.removeIf(h -> !unik.add(identitas(h.artis(), h.nama())));
    }
    return hasil.subList(0, Math.min(lagu ? 5 : 3, hasil.size()));
  }

  static List<Hasil> pilihanArtis(List<String> artis, Set<String> dikenal, boolean rekomendasi)
      throws Exception {
    var layanan = java.util.concurrent.Executors.newFixedThreadPool(3);
    try {
      var tugas = new ArrayList<java.util.concurrent.Callable<List<Hasil>>>();
      long hari = java.time.LocalDate.now().toEpochDay();
      for (String nama : artis)
        tugas.add(
            () ->
                pilih(
                    temukan(nama, rekomendasi ? "song" : "album", "id"),
                    nama,
                    dikenal,
                    rekomendasi,
                    hari));
      var unik = new LinkedHashMap<String, Hasil>();
      boolean berhasil = false;
      for (var hasil : layanan.invokeAll(tugas, 15, java.util.concurrent.TimeUnit.SECONDS)) {
        if (hasil.isCancelled()) continue;
        try {
          for (var h : hasil.get()) unik.putIfAbsent(h.tautan(), h);
          berhasil = true;
        } catch (java.util.concurrent.ExecutionException gagal) {
          // Gangguan pada satu artis tidak membuang hasil artis lain.
        }
      }
      if (!berhasil) throw new IOException();
      return new ArrayList<>(unik.values());
    } finally {
      layanan.shutdownNow();
    }
  }

  static List<Hasil> dunia() throws Exception {
    Map<String, Integer> poin = new HashMap<>();
    Map<String, Hasil> unik = new HashMap<>();
    int berhasil = 0;
    for (String negara :
        new String[] {"id", "jp", "us", "fr", "es", "cn", "br", "in", "kr", "gb"}) {
      if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
      try {
        int nilai = 25;
        for (Hasil h : temukan("", "chart", negara)) {
          String k = Aturan.normal(h.artis() + " " + h.nama());
          poin.merge(k, nilai--, Integer::sum);
          unik.put(k, h);
        }
        berhasil++;
      } catch (IOException | JSONException diabaikan) {
        /* Beberapa wilayah tidak menyediakan tangga lagu. */
      }
    }
    if (berhasil < 5) throw new IOException();
    return poin.keySet().stream()
        .sorted(Comparator.comparingInt(poin::get).reversed())
        .limit(25)
        .map(unik::get)
        .collect(java.util.stream.Collectors.toList());
  }

  record Hasil(String nama, String artis, String gambar, String tautan, String tanggal) {}

  private static JSONObject baca(String alamat) throws Exception {
    var koneksi = (HttpURLConnection) new URL(alamat).openConnection();
    koneksi.setConnectTimeout(8000);
    koneksi.setReadTimeout(12000);
    koneksi.setRequestProperty("User-Agent", "Havana/" + BuildConfig.VERSION_NAME + "");
    try (var aliran = koneksi.getInputStream();
        var isi = new ByteArrayOutputStream()) {
      byte[] blok = new byte[8192];
      int ukuran;
      while ((ukuran = aliran.read(blok)) != -1) {
        if (isi.size() + ukuran > 2097152) throw new IOException();
        isi.write(blok, 0, ukuran);
      }
      return new JSONObject(isi.toString("UTF-8"));
    } finally {
      koneksi.disconnect();
    }
  }

  static List<Hasil> temukan(String kata, String jenis, String negara) throws Exception {
    boolean tangga = jenis.equals("chart");
    JSONArray hasil =
        tangga
            ? baca("https://rss.marketingtools.apple.com/api/v2/"
                    + negara
                    + "/music/most-played/25/songs.json")
                .getJSONObject("feed")
                .getJSONArray("results")
            : baca("https://itunes.apple.com/search?term="
                    + Uri.encode(kata)
                    + "&country="
                    + negara
                    + "&media=music&entity="
                    + jenis
                    + "&limit=25")
                .getJSONArray("results");
    List<Hasil> daftar = new ArrayList<>();
    for (int i = 0; i < hasil.length(); i++) {
      var data = hasil.getJSONObject(i);
      String nama =
          data.optString(
              "name",
              data.optString(
                  "trackName", data.optString("collectionName", data.optString("artistName"))));
      String tautan =
          data.optString(
              "url",
              data.optString(
                  "trackViewUrl",
                  data.optString("collectionViewUrl", data.optString("artistLinkUrl"))));
      if (!tautan.startsWith("https://music.apple.com/")
          && !tautan.startsWith("https://itunes.apple.com/")) continue;
      String gambar = data.optString("artworkUrl100", "");
      if (!gambar.startsWith("https://")) gambar = "";
      String tanggal = data.optString("releaseDate", "");
      daftar.add(
          new Hasil(
              nama,
              data.optString("artistName", ""),
              gambar,
              tautan,
              tanggal.length() >= 10 ? tanggal.substring(0, 10) : ""));
    }
    return daftar;
  }
}
