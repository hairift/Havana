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

  record Daftar(String nama, List<Entri> isi, String sumber) {
    Daftar(String nama, List<Entri> isi) {
      this(nama, isi, "");
    }
  }

  record Sinkron(String profil, List<Daftar> daftar, int terlewat) {}

  interface Permintaan {
    JSONObject baca(String alamat) throws Exception;
  }

  private static String berikut(JSONObject data, boolean spotify, Set<String> lalu)
      throws IOException {
    String kunci = spotify ? "next" : "nextPageToken";
    String token = data.isNull(kunci) ? "" : data.optString(kunci, "");
    if (!token.isEmpty() && !lalu.add(token)) throw new IOException("Halaman berulang");
    return token;
  }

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

  static String idAkun(String sumber) {
    return sumber.matches("(yt|sp):[A-Za-z0-9_-]{1,180}") ? sumber.substring(3) : "";
  }

  static String daftarMusik(String sumber) {
    if (!sumber.matches("(yt|y):[A-Za-z0-9_-]{1,180}")) return "";
    return "https://music.youtube.com/playlist?list=" + sumber.substring(sumber.indexOf(':') + 1);
  }

  static Daftar segarkan(String nama, String sumber, Permintaan api) throws Exception {
    String id = idAkun(sumber);
    if (id.isEmpty()) throw new IOException("ID daftar tidak valid");
    return new Daftar(nama, lagu(sumber.startsWith("sp:"), id, api), sumber);
  }

  static Sinkron impor(boolean spotify, String id, Permintaan api) throws Exception {
    var hasil = new ArrayList<Daftar>();
    String profil = "", suka = "";
    if (id.isEmpty()) {
      try {
        if (spotify) {
          JSONObject akun = api.baca(SP + "me");
          profil = akun.optString("display_name", akun.optString("id", ""));
        } else {
          JSONArray kanal =
              api.baca(YT + "channels?part=snippet,contentDetails&mine=true").getJSONArray("items");
          if (kanal.length() > 0) {
            JSONObject info = kanal.getJSONObject(0);
            profil = info.getJSONObject("snippet").optString("title");
            if (info.has("contentDetails"))
              suka =
                  info.getJSONObject("contentDetails")
                      .getJSONObject("relatedPlaylists")
                      .optString("likes", "");
          }
        }
      } catch (IOException | JSONException e) {
        // Profil opsional. Izin baca daftar bisa tersedia tanpa profil.
      }
    }
    int posisi = 0, terlewat = 0;
    var lalu = new HashSet<String>();
    var unik = new HashSet<String>();
    String halaman = "";
    do {
      String url =
          spotify
              ? SP + (id.isEmpty() ? "me/playlists?limit=50&offset=" + posisi : "playlists/" + id)
              : YT
                  + "playlists?part=snippet&maxResults=50&"
                  + (id.isEmpty() ? "mine=true" : "id=" + id)
                  + "&pageToken="
                  + java.net.URLEncoder.encode(halaman, "UTF-8");
      JSONObject isi = api.baca(url);
      JSONArray daftar =
          spotify && !id.isEmpty() ? new JSONArray().put(isi) : isi.getJSONArray("items");
      for (int i = 0; i < daftar.length(); i++) {
        var item = daftar.optJSONObject(i);
        if (item == null) {
          terlewat++;
          continue;
        }
        String kode = item.optString("id", "");
        if (!kode.matches("[A-Za-z0-9_-]+") || !unik.add(kode)) continue;
        String nama =
            spotify ? item.getString("name") : item.getJSONObject("snippet").getString("title");
        try {
          var lagu = lagu(spotify, kode, api);
          hasil.add(
              new Daftar(
                  (spotify ? "Spotify" : "YouTube")
                      + " · "
                      + nama
                      + " · "
                      + kode.substring(Math.max(0, kode.length() - 5)),
                  lagu,
                  (spotify ? "sp:" : "yt:") + kode));
        } catch (IOException gagal) {
          if (!id.isEmpty() || !Arrays.asList("HTTP 403", "HTTP 404").contains(gagal.getMessage()))
            throw gagal;
          terlewat++;
        }
      }
      posisi += daftar.length();
      if (!id.isEmpty() || (spotify && daftar.length() == 0)) break;
      halaman = berikut(isi, spotify, lalu);
    } while (!halaman.isEmpty());
    if (suka.matches("[A-Za-z0-9_-]+") && unik.add(suka)) {
      try {
        var favorit = lagu(false, suka, api);
        hasil.add(new Daftar("YouTube · ♥ · " + profil, favorit, "yt:" + suka));
      } catch (IOException | JSONException e) {
        terlewat++;
      }
    }
    return new Sinkron(profil, hasil, terlewat);
  }

  static List<Entri> lagu(boolean spotify, String kode, Permintaan api) throws Exception {
    var data = new ArrayList<Entri>();
    String halaman = "";
    var lalu = new HashSet<String>();
    int offset = 0;
    do {
      String url =
          spotify
              ? SP + "playlists/" + kode + "/items?limit=50&offset=" + offset
              : YT
                  + "playlistItems?part=snippet&maxResults=50&playlistId="
                  + kode
                  + "&pageToken="
                  + java.net.URLEncoder.encode(halaman, "UTF-8");
      var isi = api.baca(url);
      var daftar = isi.getJSONArray("items");
      for (int i = 0; i < daftar.length(); i++) {
        var item = daftar.optJSONObject(i);
        if (item == null) continue;
        var lagu = entri(item, spotify);
        if (lagu != null) data.add(lagu);
      }
      offset += daftar.length();
      if (spotify && daftar.length() == 0) break;
      halaman = berikut(isi, spotify, lalu);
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
