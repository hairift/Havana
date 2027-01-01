package id.hairift.havana;

import android.net.Uri;
import java.io.*;
import java.util.*;
import org.json.*;

final class Penyedia {
  static final String YT = "https://www.googleapis.com/youtube/v3/";
  static final String SP = "https://api.spotify.com/v1/";

  record Entri(String judul, String artis, String url) {
    String simpan() {
      return new JSONArray().put(judul).put(artis).put(url).toString();
    }

    static Entri baca(String data) throws JSONException {
      JSONArray a = new JSONArray(data);
      return new Entri(a.getString(0), a.getString(1), a.getString(2));
    }
  }

  record Daftar(String nama, List<Entri> isi) {}

  private Penyedia() {}

  static List<Katalog.Hasil> cari(String kata, String token, boolean video) throws Exception {
    var hasil = new ArrayList<Katalog.Hasil>();
    String permintaan =
        "search?part=snippet&type=video&videoCategoryId=10&maxResults=25&q="
            + Uri.encode(kata + (video ? " official music video" : ""));
    JSONArray daftar = Jejaring.json(YT + permintaan, token).getJSONArray("items");
    for (int i = 0; i < daftar.length(); i++) {
      var item = daftar.getJSONObject(i);
      var isi = item.getJSONObject("snippet");
      String id = item.getJSONObject("id").getString("videoId");
      String nama = android.text.Html.fromHtml(isi.getString("title"), 0).toString();
      hasil.add(
          new Katalog.Hasil(
              nama,
              isi.getString("channelTitle"),
              isi.getJSONObject("thumbnails").getJSONObject("default").getString("url"),
              "https://music.youtube.com/watch?v=" + id,
              isi.optString("publishedAt", "").split("T")[0]));
    }
    return hasil;
  }

  static List<Daftar> impor(boolean spotify, String id, String token) throws Exception {
    List<Daftar> hasil = new ArrayList<>();
    String halaman = "";
    int posisi = 0;
    do {
      String api =
          spotify
              ? SP + (id.isEmpty() ? "me/playlists?limit=50&offset=" + posisi : "playlists/" + id)
              : YT
                  + "playlists?part=snippet&maxResults=50&"
                  + (id.isEmpty() ? "mine=true" : "id=" + id)
                  + "&pageToken="
                  + Uri.encode(halaman);
      JSONObject isi = Jejaring.json(api, token);
      JSONArray daftar =
          spotify && !id.isEmpty() ? new JSONArray().put(isi) : isi.getJSONArray("items");
      for (int i = 0; i < daftar.length(); i++) {
        var item = daftar.getJSONObject(i);
        String nama =
            spotify ? item.getString("name") : item.getJSONObject("snippet").getString("title");
        String kode = item.getString("id");
        if (!kode.matches("[A-Za-z0-9_-]+")) continue;
        try {
          List<Entri> lagu = lagu(spotify, kode, token);
          if (!lagu.isEmpty())
            hasil.add(
                new Daftar(
                    (spotify ? "Spotify" : "YouTube")
                        + " · "
                        + nama
                        + " · "
                        + kode.substring(Math.max(0, kode.length() - 5)),
                    lagu));
        } catch (IOException gagal) {
          if (!id.isEmpty()
              || !("HTTP 403".equals(gagal.getMessage()) || "HTTP 404".equals(gagal.getMessage())))
            throw gagal;
        }
      }
      halaman =
          spotify
              ? (isi.isNull("next") ? "" : isi.optString("next", ""))
              : isi.optString("next", "");
      posisi += daftar.length();
      if (!id.isEmpty() || daftar.length() == 0) break;
    } while (!halaman.isEmpty());
    return hasil;
  }

  static List<Entri> lagu(boolean spotify, String kode, String token) throws Exception {
    List<Entri> data = new ArrayList<>();
    String halaman = "";
    int offset = 0;
    do {
      String alamat =
          spotify
              ? SP + "playlists/" + kode + "/items?limit=50&offset=" + offset
              : YT
                  + "playlistItems?part=snippet&maxResults=50&playlistId="
                  + kode
                  + "&pageToken="
                  + Uri.encode(halaman);
      JSONObject isi = Jejaring.json(alamat, token);
      var daftar = isi.getJSONArray("items");
      for (int i = 0; i < daftar.length(); i++) {
        var item = daftar.optJSONObject(i);
        if (item == null) continue;
        var entri = entri(item, spotify);
        if (entri != null) data.add(entri);
      }
      offset += daftar.length();
      halaman =
          spotify
              ? (isi.isNull("next") ? "" : isi.optString("next", ""))
              : isi.optString("next", "");
      if (daftar.length() == 0) break;
    } while (!halaman.isEmpty());
    return data;
  }

  static Entri entri(JSONObject item, boolean spotify) {
    if (spotify) {
      JSONObject lagu = item.optJSONObject("item");
      if (lagu == null) lagu = item.optJSONObject("track");
      if (lagu == null
          || lagu.optJSONArray("artists") == null
          || lagu.optJSONArray("artists").optJSONObject(0) == null
          || !lagu.optString("id", "").matches("[a-zA-Z0-9]+")) return null;
      return new Entri(
          lagu.optString("name"),
          lagu.optJSONArray("artists").optJSONObject(0).optString("name"),
          "https://open.spotify.com/track/" + lagu.optString("id"));
    }
    var lagu = item.optJSONObject("snippet");
    if (lagu == null
        || lagu.optJSONObject("resourceId") == null
        || !lagu.has("videoOwnerChannelTitle")) return null;
    return new Entri(
        lagu.optString("title"),
        lagu.optString("videoOwnerChannelTitle"),
        "https://music.youtube.com/watch?v="
            + lagu.optJSONObject("resourceId").optString("videoId"));
  }
}
