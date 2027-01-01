package id.hairift.havana;

import android.net.Uri;
import java.util.*;
import org.json.*;

final class PencariLirik {
  private static final String API = "https://lrclib.net/api/";

  record Hasil(String nama, String teks) {}

  static Hasil uraikan(JSONObject data) {
    String isi = data.optString("syncedLyrics", "");
    if (isi.isEmpty() || isi.equals("null")) isi = data.optString("plainLyrics", "");
    if (isi.isEmpty() || isi.equals("null") || isi.length() > 65536 || Lirik.baca(isi).size() > 500)
      return null;
    return new Hasil(
        data.optString("trackName")
            + " · "
            + data.optString("artistName")
            + " · "
            + Layar.waktu(data.optLong("duration") * 1000L),
        isi);
  }

  static List<Hasil> cari(Lagu lagu) throws Exception {
    String judul = Uri.encode(lagu.judul()), artis = Uri.encode(lagu.artis());
    var hasil = new ArrayList<Hasil>();
    try {
      var cocok =
          uraikan(
              Jejaring.json(
                  API
                      + "get?track_name="
                      + judul
                      + "&artist_name="
                      + artis
                      + "&album_name="
                      + Uri.encode(lagu.album())
                      + "&duration="
                      + lagu.durasi() / 1000,
                  null));
      if (cocok != null) {
        hasil.add(cocok);
        return hasil;
      }
    } catch (java.io.IOException gagal) {
      if (!"HTTP 404".equals(gagal.getMessage()) && !"HTTP 400".equals(gagal.getMessage()))
        throw gagal;
    }
    String utama = lagu.artis().split("(?i),| feat\\.? | & | ft\\.? ", 2)[0];
    String bersih = Aturan.judul(lagu.judul());
    String latin =
        android.os.Build.VERSION.SDK_INT < 29
            ? bersih
            : android.icu.text.Transliterator.getInstance("Any-Latin; Latin-ASCII")
                .transliterate(bersih);
    for (String query :
        new LinkedHashSet<>(
            Arrays.asList(
                "track_name=" + judul + "&artist_name=" + artis,
                "track_name=" + Uri.encode(bersih) + "&artist_name=" + Uri.encode(utama),
                "q=" + Uri.encode(latin)))) {
      var data = new JSONArray(Jejaring.baca(API + "search?" + query, null, null));
      for (int i = 0; i < data.length() && hasil.size() < 15; i++) {
        var item = data.getJSONObject(i);
        var cocok = uraikan(item);
        if (cocok != null) hasil.add(cocok);
      }
      if (!hasil.isEmpty()) break;
    }
    return hasil;
  }

  static void tampil(Berkas c, Lagu lagu) {
    new android.app.AlertDialog.Builder(c)
        .setTitle("LRCLIB")
        .setMessage(R.string.izinkatalog)
        .setNegativeButton(R.string.batal, null)
        .setPositiveButton(
            R.string.cari,
            (d, i) -> {
              c.pesan("LRCLIB …");
              c.jalankan(
                  () -> {
                    var hasil = cari(lagu);
                    return () -> {
                      if (hasil.isEmpty()) {
                        c.pesan(c.s(R.string.hasil));
                        return;
                      }
                      c.pilih(
                          "LRCLIB",
                          hasil.stream().map(Hasil::nama).toArray(String[]::new),
                          j -> {
                            c.pustaka
                                .data
                                .edit()
                                .putString("lrc:" + lagu.alamat(), hasil.get(j).teks())
                                .apply();
                            c.segarkan();
                          });
                    };
                  });
            })
        .show();
  }
}
