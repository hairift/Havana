package id.hairift.havana;

import java.util.*;

final class RekamanTerbuka {
  private RekamanTerbuka() {}

  private static String artis(String nama) {
    return Aturan.normal(nama.replaceFirst("(?i) - topic$", ""));
  }

  private static String judul(String nama, String artis) {
    String teks = Aturan.judul(nama);
    return teks.startsWith(artis + " ") ? teks.substring(artis.length() + 1) : teks;
  }

  static String kueri(List<Katalog.Hasil> daftar) {
    var syarat = new LinkedHashSet<String>();
    for (var item : daftar) {
      String penyanyi = artis(item.artis());
      String nama = judul(item.nama(), penyanyi);
      if (nama.isEmpty() || penyanyi.isEmpty() || nama.length() > 150 || penyanyi.length() > 100)
        continue;
      syarat.add("(title:\"" + nama + "\" AND creator:\"" + penyanyi + "\")");
    }
    if (syarat.isEmpty()) return "";
    return "mediatype:audio AND licenseurl:*creativecommons.org* AND ("
        + String.join(" OR ", syarat)
        + ")";
  }

  static ArsipTerbuka.Album pilih(Katalog.Hasil item, List<ArsipTerbuka.Album> daftar) {
    String penyanyi = artis(item.artis());
    String nama = judul(item.nama(), penyanyi);
    if (penyanyi.isEmpty() || nama.isEmpty()) return null;
    ArsipTerbuka.Album cocok = null;
    for (var album : daftar) {
      if (!penyanyi.equals(artis(album.artis())) || !nama.equals(judul(album.nama(), penyanyi)))
        continue;
      if (cocok != null && !cocok.id().equals(album.id())) return null;
      cocok = album;
    }
    return cocok;
  }

  static Lagu lagu(Katalog.Hasil item, ArsipTerbuka.Album album, List<Lagu> daftar) {
    if (pilih(item, Collections.singletonList(album)) == null) return null;
    String penyanyi = artis(item.artis());
    String nama = judul(item.nama(), penyanyi);
    Lagu cocok = null;
    for (var lagu : daftar) {
      if (!penyanyi.equals(artis(lagu.artis()))) continue;
      String judul = lagu.judul().replaceFirst("(?i)[.](mp3|ogg|opus|wav|flac|m4a)$", "");
      if (!nama.equals(judul(judul, penyanyi))) continue;
      if (cocok != null) return null;
      cocok = lagu;
    }
    return cocok;
  }
}
