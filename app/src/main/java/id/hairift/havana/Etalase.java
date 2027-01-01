package id.hairift.havana;

import java.util.*;
import org.json.*;

final class Etalase {
  private Etalase() {}

  record Isi(List<Katalog.Hasil> lagu, List<Katalog.Hasil> daftar, List<Katalog.Hasil> tangga) {}

  static Isi baca(String teks) {
    try {
      var data = new JSONArray(teks);
      return new Isi(
          baca(data.getJSONArray(0)), baca(data.getJSONArray(1)), baca(data.getJSONArray(2)));
    } catch (JSONException rusak) {
      return new Isi(Collections.emptyList(), Collections.emptyList(), Collections.emptyList());
    }
  }

  static String simpan(Isi isi) {
    return new JSONArray()
        .put(tulis(isi.lagu()))
        .put(tulis(isi.daftar()))
        .put(tulis(isi.tangga()))
        .toString();
  }

  private static JSONArray tulis(List<Katalog.Hasil> daftar) {
    var data = new JSONArray();
    for (var item : daftar) {
      if (data.length() == 60) break;
      data.put(
          new JSONArray()
              .put(item.nama())
              .put(item.artis())
              .put(item.gambar())
              .put(item.tautan())
              .put(item.tanggal()));
    }
    return data;
  }

  private static List<Katalog.Hasil> baca(JSONArray data) throws JSONException {
    var hasil = new ArrayList<Katalog.Hasil>();
    for (int i = 0; i < data.length(); i++) {
      var h = data.getJSONArray(i);
      hasil.add(
          new Katalog.Hasil(
              h.getString(0), h.getString(1), h.getString(2), h.getString(3), h.getString(4)));
    }
    return hasil;
  }

  static List<Katalog.Hasil> gabung(List<Katalog.Hasil> a, List<Katalog.Hasil> b) {
    var unik = new LinkedHashMap<String, Katalog.Hasil>();
    for (var daftar : Arrays.asList(a, b)) for (var h : daftar) unik.putIfAbsent(h.tautan(), h);
    return new ArrayList<>(unik.values());
  }
}
