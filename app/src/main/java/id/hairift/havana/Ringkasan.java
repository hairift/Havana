package id.hairift.havana;

import java.time.*;
import java.util.*;

final class Ringkasan {
  final Map<String, Long> lagu = new LinkedHashMap<>(),
      artis = new LinkedHashMap<>(),
      genre = new LinkedHashMap<>();
  final long[] hari = new long[7], jam = new long[24];
  final List<String> terbaru = new ArrayList<>();
  final Set<Integer> tahun = new TreeSet<>(Collections.reverseOrder());
  long total;
  int sesi;

  Ringkasan(Pustaka pustaka, int pilihan) {
    LocalDate sekarang = LocalDate.now();
    for (String entri : pustaka.daftar("riwayat")) {
      var bagian = entri.split("\\|", 3);
      var saat = Instant.ofEpochMilli(Long.parseLong(bagian[0])).atZone(ZoneId.systemDefault());
      tahun.add(saat.getYear());
      if (pilihan != 0 && saat.getYear() != pilihan) continue;
      long lama = Long.parseLong(bagian[1]);
      var item = pustaka.koleksi.get(bagian[2]);
      if (item == null) continue;
      if (terbaru.size() < 50 && !terbaru.contains(bagian[2])) terbaru.add(bagian[2]);
      lagu.merge(bagian[2], lama, Long::sum);
      artis.merge(item.artis(), lama, Long::sum);
      if (!item.genre().isEmpty()) genre.merge(item.genre(), lama, Long::sum);
      long selisih = sekarang.toEpochDay() - saat.toLocalDate().toEpochDay();
      if (selisih >= 0 && selisih < 7) hari[6 - (int) selisih] += lama;
      jam[saat.getHour()] += lama;
      total += lama;
      sesi++;
    }
  }

  static List<String> peringkat(Map<String, Long> data) {
    var kunci = new ArrayList<>(data.keySet());
    kunci.sort(Comparator.comparingLong(data::get).reversed());
    return kunci;
  }

  int puncak() {
    int hasil = 0;
    for (int i = 1; i < 24; i++) if (jam[i] > jam[hasil]) hasil = i;
    return hasil;
  }
}
