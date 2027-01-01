package id.hairift.havana;

import android.net.Uri;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;

final class Katalog {
  record Hasil(String nama, String artis, String gambar, String tautan, String tanggal) {}

  private static JSONObject baca(String alamat) throws Exception {
    var koneksi = (HttpURLConnection) new URL(alamat).openConnection();
    koneksi.setConnectTimeout(8000);
    koneksi.setReadTimeout(12000);
    koneksi.setRequestProperty("User-Agent", "Havana/0.1.0");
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
