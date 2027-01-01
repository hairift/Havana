package id.hairift.havana;

import static org.junit.Assert.*;

import java.util.*;
import org.junit.Test;

public class RekamanTerbukaTest {
  private final Katalog.Hasil asal =
      new Katalog.Hasil(
          "Nusa - Pulang (Official Audio)",
          "Nusa - Topic",
          "",
          "https://music.youtube.com/watch?v=abcdefghijk",
          "");

  private ArsipTerbuka.Album album(String id, String judul, String artis) {
    return new ArsipTerbuka.Album(id, judul, artis, "https://creativecommons.org/licenses/by/4.0/");
  }

  private final ArsipTerbuka.Album asli = album("asli", "Pulang", "Nusa");

  @Test
  public void kueriTidakMembawaIdentitasAkunAtauTautan() {
    String q = RekamanTerbuka.kueri(Arrays.asList(asal, asal));
    assertTrue(q.contains("title:\"pulang\" AND creator:\"nusa\""));
    assertFalse(q.contains("abcdefghijk"));
    assertFalse(q.contains(" OR "));
  }

  @Test
  public void versiDanArtisHarusSama() {
    assertNull(
        RekamanTerbuka.pilih(
            asal,
            Arrays.asList(
                album("konser", "Pulang (Live)", "Nusa"),
                album("lain", "Pulang", "Nusa Dua"),
                album("remix", "Pulang Remix", "Nusa"))));
    assertEquals(asli, RekamanTerbuka.pilih(asal, Collections.singletonList(asli)));
  }

  @Test
  public void tidakMemilihSalahSatuDariDuaRilis() {
    assertNull(RekamanTerbuka.pilih(asal, Arrays.asList(asli, album("kedua", "Pulang", "Nusa"))));
  }

  @Test
  public void periksaNamaBerkasDanPertahankanFormat() {
    var cocok =
        new Lagu(
            "https://archive.org/download/asli/Pulang.mp3",
            "Pulang.wav",
            "Nusa",
            "Pulang",
            "",
            10000,
            "",
            "[{\"format\":\"MP3\"}]");
    var lain =
        new Lagu("https://archive.org/download/asli/Lain.mp3", "Lain", "Nusa", "Pulang", "", 10000);
    assertSame(cocok, RekamanTerbuka.lagu(asal, asli, Arrays.asList(lain, cocok)));
    assertNull(RekamanTerbuka.lagu(asal, asli, Collections.singletonList(lain)));
    assertNull(RekamanTerbuka.lagu(asal, asli, Arrays.asList(cocok, cocok)));
  }

  @Test
  public void abaikanJudulTanpaArtis() {
    var tanpa = new Katalog.Hasil("Pulang", "", "", "", "");
    assertEquals("", RekamanTerbuka.kueri(Collections.singletonList(tanpa)));
    assertNull(RekamanTerbuka.pilih(tanpa, Collections.singletonList(asli)));
  }
}
