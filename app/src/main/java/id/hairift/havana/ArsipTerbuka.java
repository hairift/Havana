package id.hairift.havana;

import java.io.*;
import java.net.URLEncoder;
import java.util.*;
import org.json.*;

/** Hanya rekaman publik yang menyertakan alamat lisensi Creative Commons. */
final class ArsipTerbuka {
  private ArsipTerbuka() {}

  record Album(String id, String nama, String artis, String lisensi) {}

  private static final String ASAL = "https://archive.org/";

  static String kode(String data) {
    try {
      return URLEncoder.encode(data, "UTF-8").replace("+", "%20");
    } catch (UnsupportedEncodingException e) {
      throw new AssertionError(e);
    }
  }

  private static String nilai(JSONObject data, String nama, String cadangan) {
    JSONArray daftar = data.optJSONArray(nama);
    return daftar == null ? data.optString(nama, cadangan) : daftar.optString(0, cadangan);
  }

  static Album album(JSONObject data) {
    String id = data.optString("identifier"),
        izin = nilai(data, "licenseurl", "").replace("http://", "https://");
    if (!id.matches("[a-zA-Z0-9_-][a-zA-Z0-9_.-]{0,160}")
        || !izin.matches(
            "https://creativecommons[.]org/(licenses/by(-nc)?(-nd|-sa)?|publicdomain/(zero|mark))/[1-4][.]0/([a-z]{2}/)?"))
      return null;
    return new Album(
        id, nilai(data, "title", id), nilai(data, "creator", "Internet Archive"), izin);
  }

  static List<Album> cari(String kata) throws Exception {
    String teks = Aturan.normal(kata);
    if (teks.isEmpty()) teks = "ambient";
    String q =
        "mediatype:audio AND subject:music AND licenseurl:*creativecommons.org* AND title:("
            + teks
            + ")";
    return telusuri(q);
  }

  static List<Album> telusuri(String q) throws Exception {
    var data =
        Jejaring.json(
                ASAL
                    + "advancedsearch.php?q="
                    + kode(q)
                    + "&fl[]=identifier&fl[]=title&fl[]=creator&fl[]=licenseurl&rows=35&output=json",
                null)
            .getJSONObject("response")
            .getJSONArray("docs");
    var hasil = new ArrayList<Album>();
    for (int i = 0; i < data.length(); i++) {
      var item = album(data.getJSONObject(i));
      if (item != null) hasil.add(item);
    }
    return hasil;
  }

  static List<Lagu> buka(Album album) throws Exception {
    return urai(Jejaring.json(ASAL + "metadata/" + album.id(), null), album);
  }

  static List<Lagu> urai(JSONObject data, Album album) throws Exception {
    var meta = data.getJSONObject("metadata");
    if (!album.equals(album(meta))
        || meta.optBoolean("access-restricted-item")
        || data.optBoolean("is_dark")) throw new IOException();
    var daftar = data.getJSONArray("files");
    var kelompok = new LinkedHashMap<String, List<JSONObject>>();
    for (int i = 0; i < daftar.length(); i++) {
      var f = daftar.getJSONObject(i);
      String nama = f.optString("name", "");
      if (f.optBoolean("private")
          || nama.contains("/")
          || nama.contains("\\")
          || !nama.matches("(?i).+[.](mp3|flac|ogg|wav|m4a|opus)")) continue;
      kelompok.computeIfAbsent(f.optString("original", nama), k -> new ArrayList<>()).add(f);
    }
    var hasil = new ArrayList<Lagu>();
    for (var entri : kelompok.entrySet()) {
      var berkas = entri.getValue();
      berkas.sort(
          Comparator.comparingInt(
              f -> f.optString("name").toLowerCase(Locale.ROOT).endsWith(".mp3") ? 0 : 1));
      var sumber =
          berkas.stream()
              .filter(f -> f.optString("name").equals(entri.getKey()))
              .findFirst()
              .orElse(berkas.get(0));
      var varian = new JSONArray();
      for (var f : berkas) {
        String nama = f.getString("name");
        varian.put(
            new JSONObject()
                .put("url", ASAL + "download/" + album.id() + "/" + kode(nama))
                .put("format", nama.substring(nama.lastIndexOf('.') + 1).toUpperCase(Locale.ROOT))
                .put("bytes", f.optLong("size", 0)));
      }
      hasil.add(
          new Lagu(
              varian.getJSONObject(0).getString("url"),
              sumber.optString("title", entri.getKey()),
              sumber.optString("artist", album.artis()),
              album.nama(),
              ASAL + "services/img/" + album.id(),
              Math.max(0, Math.round(sumber.optDouble("length", 0) * 1000)),
              sumber.optString("genre", ""),
              varian.toString()));
    }
    return hasil;
  }
}
