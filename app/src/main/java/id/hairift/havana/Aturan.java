package id.hairift.havana;

import java.text.Normalizer;
import java.util.*;

final class Aturan {
  private Aturan() {}

  static float pudar(long sisa) {
    return Math.min(1f, Math.max(0f, sisa / 10000f));
  }

  static float campuran(long sisa, long rentang) {
    if (rentang <= 0) return 0;
    return Math.max(0f, Math.min(1f, 1 - sisa / (float) rentang));
  }

  static boolean muatAwal(String mode, boolean wifi) {
    return mode.equals("instan") || (mode.equals("otomatis") && wifi);
  }

  static String normal(String teks) {
    return Normalizer.normalize(teks.toLowerCase(Locale.ROOT), Normalizer.Form.NFKD)
        .replaceAll("\\p{M}+", "")
        .replaceAll("[^\\p{L}\\p{N}]+", " ")
        .trim()
        .replaceAll(" +", " ");
  }

  static String judul(String teks) {
    return normal(
        teks.replaceAll(
            "(?iu)\\s*[\\[(](official|video|lyrics?|audio|feat\\.|ft\\.|music video)[^\\])]*[\\])]",
            ""));
  }

  static boolean cocok(String nama, String artis, String target, String penyanyi) {
    String a = judul(nama),
        b = judul(target),
        x = normal(artis),
        y = normal(penyanyi.replaceAll("(?i) - topic$", ""));
    if (a.isEmpty() || b.isEmpty() || x.isEmpty() || y.isEmpty()) return false;
    if (!x.equals(y) && !x.startsWith(y + " ") && !y.startsWith(x + " ")) return false;
    return a.equals(b) || b.equals(x + " " + a) || a.equals(y + " " + b);
  }

  static boolean lebihBaru(String versi, String lokal) {
    if (!versi.matches("v?\\d{1,5}\\.\\d{1,5}\\.\\d{1,5}")) return false;
    String[] a = versi.replace("v", "").split("\\."), b = lokal.split("\\.");
    for (int i = 0; i < 3; i++) {
      int beda = Integer.parseInt(a[i]) - Integer.parseInt(b[i]);
      if (beda != 0) return beda > 0;
    }
    return false;
  }
}
