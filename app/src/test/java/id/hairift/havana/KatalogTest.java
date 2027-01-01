package id.hairift.havana;

import static org.junit.Assert.*;

import java.util.*;
import org.junit.Test;

public class KatalogTest {
  private Katalog.Hasil item(String nama, String tahun) {
    return new Katalog.Hasil(nama, "Simpul", "", "", tahun);
  }

  @Test
  public void saringDuplikatDanKoleksi() {
    var calon =
        Arrays.asList(
            item("Gunung", "2025"),
            item("Laut", "2023"),
            item("Laut (Official Video)", "2025"),
            new Katalog.Hasil("Lain", "Tamu", "", "", "2026"));
    assertEquals(
        Collections.singletonList(calon.get(1)),
        Katalog.pilih(
            calon,
            "simpul",
            Collections.singleton(Katalog.identitas("Simpul", "Gunung")),
            true,
            1));
  }

  @Test
  public void radarMemilihTerbaru() {
    var calon = Arrays.asList(item("Album", "2023"), item("Album", "2025"), item("Laut", "2024"));
    assertEquals(
        Arrays.asList(calon.get(1), calon.get(2)),
        Katalog.pilih(calon, "Simpul", Collections.emptySet(), false, 2));
  }

  @Test
  public void pilihanHarianStabil() {
    var calon = new ArrayList<Katalog.Hasil>();
    for (int i = 0; i < 15; i++) calon.add(item("Lagu " + i, "2026"));
    var hari = Katalog.pilih(calon, "Simpul", Collections.emptySet(), true, 3);
    assertEquals(5, hari.size());
    assertEquals(hari, Katalog.pilih(calon, "Simpul", Collections.emptySet(), true, 3));
    assertNotEquals(hari, Katalog.pilih(calon, "Simpul", Collections.emptySet(), true, 4));
  }
}
