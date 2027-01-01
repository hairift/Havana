package id.hairift.havana;

import java.util.*;
import java.util.function.Function;

/** Indeks sekali per layar. Dua rekaman dengan identitas sama perlu pilihan manual. */
final class Padanan {
  private final Map<String, Lagu> alamat;
  private final Map<String, Lagu> indeks = new HashMap<>();
  private final Set<String> ganda = new HashSet<>();
  private final Function<String, String> pilihan;

  Padanan(Map<String, Lagu> koleksi, Function<String, String> pilihan) {
    this.alamat = koleksi;
    this.pilihan = pilihan;
    for (var lagu : koleksi.values()) {
      String id = kunci(lagu.judul(), lagu.artis());
      if (indeks.putIfAbsent(id, lagu) != null) ganda.add(id);
    }
  }

  private static String kunci(String judul, String artis) {
    String nama = Aturan.normal(artis.replaceFirst("(?i) - topic$", ""));
    String lagu = Aturan.judul(judul);
    if (!nama.isEmpty() && lagu.startsWith(nama + " ")) lagu = lagu.substring(nama.length() + 1);
    return nama + "|" + lagu;
  }

  Lagu cari(String tautan, String judul, String artis) {
    var dipilih = alamat.get(pilihan.apply(tautan));
    if (dipilih != null) return dipilih;
    if (Aturan.judul(judul).isEmpty() || Aturan.normal(artis).isEmpty()) return null;
    String id = kunci(judul, artis);
    return ganda.contains(id) ? null : indeks.get(id);
  }

  List<Lagu> dariKatalog(List<Katalog.Hasil> daftar) {
    var hasil = new ArrayList<Lagu>();
    for (var item : daftar) {
      Lagu lagu = cari(item.tautan(), item.nama(), item.artis());
      if (lagu != null) hasil.add(lagu);
    }
    return hasil;
  }
}
