package id.hairift.havana;

import java.util.*;
import org.json.*;

final class ArsipMusik {
  private ArsipMusik() {}

  static List<Penyedia.Daftar> baca(String teks) throws JSONException {
    String sumber = teks.replaceFirst("^\\uFEFF", "").trim();
    var hasil = new ArrayList<Penyedia.Daftar>();
    if (sumber.startsWith("{")) {
      var data = new JSONObject(sumber);
      JSONArray daftar = data.optJSONArray("playlists");
      if (daftar == null) daftar = new JSONArray().put(data);
      for (int i = 0; i < daftar.length(); i++) {
        var item = daftar.getJSONObject(i);
        var lagu = item.optJSONArray("items");
        if (lagu == null) continue;
        var entri = new ArrayList<Penyedia.Entri>();
        for (int j = 0; j < lagu.length(); j++) {
          var track = lagu.getJSONObject(j).optJSONObject("track");
          if (track == null) continue;
          String id = track.optString("trackUri", "").replaceFirst("^spotify:track:", "");
          if (!id.matches("[A-Za-z0-9]{22}")) continue;
          entri.add(
              new Penyedia.Entri(
                  track.optString("trackName"),
                  track.optString("artistName"),
                  "https://open.spotify.com/track/" + id));
        }
        if (!entri.isEmpty())
          hasil.add(
              new Penyedia.Daftar(
                  "Spotify · " + item.optString("name", "Playlist " + (i + 1)), entri));
      }
    } else {
      var lagu = new ArrayList<Penyedia.Entri>();
      int kolom = -1, nama = -1, artis = -1;
      for (String baris : sumber.split("\\r?\\n")) {
        var data = kolom(baris);
        if (data.contains("Video ID")) {
          kolom = data.indexOf("Video ID");
          nama = data.indexOf("Title");
          artis = data.indexOf("Artist");
          continue;
        }
        if (kolom < 0 || kolom >= data.size()) continue;
        String id = data.get(kolom);
        if (!id.matches("[A-Za-z0-9_-]{11}")) continue;
        lagu.add(
            new Penyedia.Entri(
                nama >= 0 && nama < data.size() ? data.get(nama) : id,
                artis >= 0 && artis < data.size() ? data.get(artis) : "YouTube",
                "https://music.youtube.com/watch?v=" + id));
      }
      if (!lagu.isEmpty()) hasil.add(new Penyedia.Daftar("YouTube · " + lagu.get(0).judul(), lagu));
    }
    if (hasil.isEmpty()) throw new JSONException("Arsip");
    return hasil;
  }

  private static List<String> kolom(String baris) {
    var kolom = new ArrayList<String>();
    boolean kutip = false;
    var nilai = new StringBuilder();
    for (int i = 0; i < baris.length(); i++) {
      char c = baris.charAt(i);
      if (c == '"') {
        if (kutip && i + 1 < baris.length() && baris.charAt(i + 1) == '"') {
          nilai.append('"');
          i++;
        } else kutip = !kutip;
      } else if (c == ',' && !kutip) {
        kolom.add(nilai.toString().trim());
        nilai.setLength(0);
      } else nilai.append(c);
    }
    kolom.add(nilai.toString().trim());
    return kolom;
  }
}
