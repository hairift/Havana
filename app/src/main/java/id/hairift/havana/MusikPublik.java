package id.hairift.havana;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;
import org.json.*;

/** Metadata publik untuk beranda, pencarian dan antrean. */
final class MusikPublik {
  private MusikPublik() {}

  static final String ASAL = "https://music.youtube.com/";
  static final String[] FILTER = {
    "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D",
    "EgWKAQIQAWoKEAkQChAFEAMQBA%3D%3D",
    "EgWKAQIYAWoKEAkQChAFEAMQBA%3D%3D",
    "EgWKAQIgAWoKEAkQChAFEAMQBA%3D%3D",
    "EgeKAQQoAEABagoQAxAEEAoQCRAF"
  };

  private static JSONObject minta(String metode, JSONObject isi) throws Exception {
    String versi = "1." + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".01.00";
    JSONObject klien =
        new JSONObject()
            .put("clientName", "WEB_REMIX")
            .put("clientVersion", versi)
            .put("hl", "en")
            .put("gl", "ID");
    isi.put("context", new JSONObject().put("client", klien));
    return new JSONObject(
        Jejaring.kirim(
            ASAL + "youtubei/v1/" + metode + "?prettyPrint=false", null, isi.toString(), true));
  }

  private static void telusuri(Object data, String nama, List<JSONObject> hasil, int tingkat) {
    if (tingkat > 45) return;
    if (data instanceof JSONObject obj) {
      JSONObject nilai = obj.optJSONObject(nama);
      if (nilai != null) {
        hasil.add(nilai);
        return;
      }
      for (Iterator<String> k = obj.keys(); k.hasNext(); )
        telusuri(obj.opt(k.next()), nama, hasil, tingkat + 1);
    } else if (data instanceof JSONArray a)
      for (int i = 0; i < a.length(); i++) telusuri(a.opt(i), nama, hasil, tingkat + 1);
  }

  static List<JSONObject> semua(Object data, String kunci) {
    var hasil = new ArrayList<JSONObject>();
    telusuri(data, kunci, hasil, 0);
    return hasil;
  }

  private static JSONObject awal(Object data, String kunci) {
    var daftar = semua(data, kunci);
    return daftar.isEmpty() ? new JSONObject() : daftar.get(0);
  }

  private static String teks(JSONObject o) {
    if (o == null) return "";
    JSONArray a = o.optJSONArray("runs");
    if (a == null) return o.optString("simpleText", "");
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < a.length(); i++)
      if (a.optJSONObject(i) != null) b.append(a.optJSONObject(i).optString("text"));
    return b.toString().trim();
  }

  private static String kolom(JSONObject entri, int i) {
    var kolom = entri.optJSONArray("flexColumns");
    if (kolom == null)
      return teks(
          entri.optJSONObject(
              i == 0 ? "title" : entri.has("shortBylineText") ? "shortBylineText" : "subtitle"));
    return teks(
        awal(kolom.opt(i), "musicResponsiveListItemFlexColumnRenderer").optJSONObject("text"));
  }

  static List<Katalog.Hasil> urai(JSONObject data, boolean kategori) {
    var unik = new LinkedHashMap<String, Katalog.Hasil>();
    for (String jenis :
        new String[] {
          "musicResponsiveListItemRenderer", "playlistPanelVideoRenderer", "musicTwoRowItemRenderer"
        }) {
      for (var item : semua(data, jenis)) {
        String nama = kolom(item, 0), info = kolom(item, 1);
        if (nama.isEmpty()) continue;
        String id = item.optString("videoId", "");
        if (item.has("playlistItemData"))
          id = item.optJSONObject("playlistItemData").optString("videoId", "");
        String grup =
            awal(item.opt("navigationEndpoint"), "browseEndpoint").optString("browseId", "");
        String alamat;
        if (kategori && grup.matches("(VL|UC|MPRE|MPLA)[A-Za-z0-9_-]+"))
          alamat = ASAL + "browse/" + grup;
        else if (!kategori && id.matches("[A-Za-z0-9_-]{11}")) alamat = ASAL + "watch?v=" + id;
        else continue;
        String[] pecah = info.split(" • ");
        String artis =
            pecah.length > 1 && pecah[0].matches("Album|Single|EP|Song|Video|Playlist")
                ? pecah[1]
                : pecah[0];
        String waktu = teks(item.optJSONObject("lengthText"));
        if (pecah.length > 1 && pecah[pecah.length - 1].matches("[0-9:]+"))
          waktu = pecah[pecah.length - 1];
        var gambar = awal(item, "musicThumbnailRenderer").optJSONObject("thumbnail");
        if (gambar == null) gambar = item.optJSONObject("thumbnail");
        String foto = "";
        if (gambar != null && gambar.optJSONArray("thumbnails") != null) {
          var list = gambar.optJSONArray("thumbnails");
          for (int j = 0; j < list.length(); j++) {
            var ukuran = list.optJSONObject(j);
            if (ukuran != null && ukuran.optString("url").startsWith("https://")) {
              foto = ukuran.optString("url");
              if (ukuran.optInt("width") >= 480) break;
            }
          }
        }
        unik.putIfAbsent(
            alamat,
            new Katalog.Hasil(nama, artis, foto.startsWith("https://") ? foto : "", alamat, waktu));
      }
    }
    return new ArrayList<>(unik.values());
  }

  record Beranda(List<Katalog.Hasil> lagu, List<Katalog.Hasil> daftar) {}

  static Beranda beranda() throws Exception {
    JSONObject data = minta("browse", new JSONObject().put("browseId", "FEmusic_home"));
    return new Beranda(urai(data, false), urai(data, true));
  }

  static Katalog.Hasil tautan(String id) throws Exception {
    String alamat = AudioYouTube.alamat(id);
    String url =
        "https://www.youtube.com/oembed?format=json&url=https%3A%2F%2Fwww.youtube.com%2Fwatch%3Fv%3D"
            + id;
    var data = new JSONObject(Jejaring.baca(url, null, null));
    return new Katalog.Hasil(
        data.getString("title"),
        data.optString("author_name", "YouTube"),
        "https://i.ytimg.com/vi/" + id + "/hqdefault.jpg",
        alamat,
        "");
  }

  static List<Katalog.Hasil> cari(String kata, int filter) throws Exception {
    return urai(
        minta("search", new JSONObject().put("query", kata).put("params", FILTER[filter])),
        filter >= 2);
  }

  static List<Katalog.Hasil> radio(String id) throws Exception {
    if (!id.matches("[A-Za-z0-9_-]{11}")) throw new IOException();
    return urai(
        minta("next", new JSONObject().put("videoId", id).put("playlistId", "RDAMVM" + id)), false);
  }

  static List<Katalog.Hasil> tangga(String negara) throws Exception {
    var data =
        minta(
            "browse",
            new JSONObject()
                .put("browseId", "FEmusic_charts")
                .put(
                    "formData",
                    new JSONObject().put("selectedValues", new JSONArray().put(negara))));
    var pilihan = urai(data, true);
    for (String awal : new String[] {"Top 100", "Daily Top"})
      for (var h : pilihan)
        if (h.nama().startsWith(awal) && h.tautan().startsWith(ASAL + "browse/VL")) {
          var hasil = buka(h.tautan().substring((ASAL + "browse/").length()), false).lagu();
          if (!hasil.isEmpty()) return hasil;
        }
    var lagu = urai(data, false);
    if (lagu.isEmpty()) throw new IOException();
    return lagu;
  }

  record Halaman(String nama, List<Katalog.Hasil> lagu) {}

  static Halaman buka(String id, boolean lengkap) throws Exception {
    if (!id.matches("[A-Za-z0-9_-]{2,180}")) throw new IOException();
    var data = minta("browse", new JSONObject().put("browseId", id));
    String nama = teks(awal(data, "musicResponsiveHeaderRenderer").optJSONObject("title"));
    var hasil = urai(data, false);
    var lanjut = new HashSet<String>();
    while (lengkap && lanjut.size() < 50) {
      String kunci = awal(data, "nextContinuationData").optString("continuation", "");
      if (kunci.isEmpty()) kunci = awal(data, "continuationCommand").optString("token", "");
      if (kunci.isEmpty() || !lanjut.add(kunci)) break;
      data = minta("browse", new JSONObject().put("continuation", kunci));
      var tambahan = urai(data, false);
      if (tambahan.isEmpty()) break;
      hasil.addAll(tambahan);
    }
    return new Halaman(nama.isEmpty() ? id : nama, hasil);
  }

  static Katalog.Hasil pasangan(Penyedia.Entri item, List<Katalog.Hasil> calon) {
    String utama = item.artis().split(", | & | feat[.] ", 2)[0];
    for (var lagu : calon) {
      if (Aturan.cocok(item.judul(), item.artis(), lagu.nama(), lagu.artis())
          || Aturan.cocok(
              item.judul(), utama, lagu.nama(), lagu.artis().split(", | & | feat[.] ", 2)[0]))
        return lagu;
    }
    return null;
  }

  static Penyedia.Daftar daftar(String id) throws Exception {
    var data = buka("VL" + id, true);
    var hasil = new ArrayList<Penyedia.Entri>();
    for (var lagu : data.lagu())
      hasil.add(new Penyedia.Entri(lagu.nama(), lagu.artis(), lagu.tautan()));
    if (hasil.isEmpty()) throw new IOException();
    return new Penyedia.Daftar(
        "YouTube · " + data.nama() + " · " + id.substring(Math.max(0, id.length() - 5)), hasil);
  }

  static Penyedia.Daftar spotify(String html, String id) throws Exception {
    Matcher blok =
        Pattern.compile(
                "<script[^>]*id=[\"']__NEXT_DATA__[\"'][^>]*>(.*?)</script>", Pattern.DOTALL)
            .matcher(html);
    if (!blok.find()) throw new IOException();
    JSONObject data =
        new JSONObject(blok.group(1))
            .getJSONObject("props")
            .getJSONObject("pageProps")
            .getJSONObject("state")
            .getJSONObject("data")
            .getJSONObject("entity");
    if (!id.equals(data.getString("id"))) throw new IOException();
    JSONArray lagu = data.getJSONArray("trackList");
    var entri = new ArrayList<Penyedia.Entri>();
    for (int i = 0; i < lagu.length(); i++) {
      var baris = lagu.optJSONObject(i);
      if (baris == null || !baris.optString("uri").matches("spotify:track:[A-Za-z0-9]{22}"))
        continue;
      entri.add(
          new Penyedia.Entri(
              baris.optString("title"),
              baris.optString("subtitle"),
              "https://open.spotify.com/track/" + baris.getString("uri").substring(14)));
    }
    if (entri.isEmpty()) throw new IOException();
    return new Penyedia.Daftar(
        "Spotify · " + data.getString("name") + " · " + id.substring(id.length() - 5), entri);
  }
}
