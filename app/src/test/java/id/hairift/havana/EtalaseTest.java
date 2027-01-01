package id.hairift.havana;

import static org.junit.Assert.*;

import java.util.*;
import org.json.JSONObject;
import org.junit.Test;

public class EtalaseTest {
  private final Katalog.Hasil satu = new Katalog.Hasil("Judul", "Artis", "foto", "a", "3:20");
  private final Katalog.Hasil dua = new Katalog.Hasil("Judul", "Artis", "foto", "b", "");

  @Test
  public void simpanTigaBagianTerpisah() {
    var isi = new Etalase.Isi(List.of(satu, dua), List.of(dua), List.of(satu));
    assertEquals(isi, Etalase.baca(Etalase.simpan(isi)));
  }

  @Test
  public void batasiUkuranTembolok() {
    var isi = new Etalase.Isi(Collections.nCopies(85, satu), List.of(), List.of());
    assertEquals(60, Etalase.baca(Etalase.simpan(isi)).lagu().size());
  }

  @Test
  public void abaikanDataRusak() {
    assertTrue(Etalase.baca("[[],").lagu().isEmpty());
  }

  @Test
  public void pertahankanUrutanDanBedakanRekamanSejudul() {
    assertEquals(List.of(dua, satu), Etalase.gabung(List.of(dua), List.of(satu, dua)));
  }

  @Test
  public void ambilIdLaguDanGambarBesar() throws Exception {
    var data =
        new JSONObject(
            """
{"musicResponsiveListItemRenderer":{"title":{"simpleText":"Judul"},"subtitle":{"simpleText":"Artis"},
 "playlistItemData":{"videoId":"abcdefghijk"},"thumbnail":{"musicThumbnailRenderer":{
 "thumbnail":{"thumbnails":[{"width":60,"url":"https://kecil"},{"width":480,"url":"https://besar"}]}}}}}
""");
    var hasil = MusikPublik.urai(data, false).get(0);
    assertEquals("https://besar", hasil.gambar());
    assertTrue(hasil.tautan().endsWith("watch?v=abcdefghijk"));
    assertTrue(MusikPublik.urai(data, true).isEmpty());
  }
}
