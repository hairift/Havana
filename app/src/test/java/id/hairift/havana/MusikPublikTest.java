package id.hairift.havana;

import static org.junit.Assert.*;

import java.io.IOException;
import java.util.*;
import org.json.*;
import org.junit.Test;

public class MusikPublikTest {
  @Test
  public void radioMenyambungTanpaMengulang() {
    var awal = Arrays.asList("12345678901", "aaaaaaaaaaa");
    var calon =
        Arrays.asList("12345678901", "bbbbbbbbbbb", null, "rusak", "bbbbbbbbbbb", "ccccccccccc");
    assertEquals(Arrays.asList("bbbbbbbbbbb", "ccccccccccc"), AliranVideo.baru(awal, calon));
    assertTrue(AliranVideo.baru(awal, awal).isEmpty());
  }

  @Test
  public void urutanRadioTidakMemuatDuplikat() throws Exception {
    var radio = new JSONArray();
    for (String id : new String[] {"12345678901", "12345678901", "id-rusak", "abcdefghijk"}) {
      radio.put(
          new JSONObject()
              .put(
                  "playlistPanelVideoRenderer",
                  new JSONObject()
                      .put("videoId", id)
                      .put("title", new JSONObject().put("simpleText", id))
                      .put(
                          "shortBylineText",
                          new JSONObject().put("simpleText", "Simpul • Nusa • 2026"))));
    }
    var hasil = MusikPublik.urai(new JSONObject().put("contents", radio), false);
    assertEquals(2, hasil.size());
    assertEquals("Simpul", hasil.get(0).artis());
    assertTrue(hasil.get(1).tautan().endsWith("abcdefghijk"));
  }

  @Test
  public void pasanganWajibArtisDanJudul() {
    var awal = new Penyedia.Entri("Sore", "Simpul, Nusa", "https://open.spotify.com/track/a");
    var benar = new Katalog.Hasil("Sore", "Simpul", "", "", "");
    var salah = new Katalog.Hasil("Sore", "Asing", "", "", "");
    var konser = new Katalog.Hasil("Sore (Live)", "Simpul", "", "", "");
    assertSame(benar, MusikPublik.pasangan(awal, Arrays.asList(salah, konser, benar)));
    assertNull(MusikPublik.pasangan(awal, Arrays.asList(salah, konser)));
  }

  @Test
  public void spotifyMelewatiEpisode() throws Exception {
    String id = "0123456789012345678901";
    String html =
        "<script id='__NEXT_DATA__'>{props:{pageProps:{state:{data:{entity:{id:'"
            + id
            + "',name:'Nusa',trackList:[{uri:'spotify:episode:"
            + id
            + "'},{uri:'spotify:track:"
            + id
            + "',title:'Judul',subtitle:'Nama'}]}}}}}}</script>";
    var daftar = MusikPublik.spotify(html, id);
    assertEquals(1, daftar.isi().size());
    assertEquals("https://open.spotify.com/track/" + id, daftar.isi().get(0).url());
  }

  @Test(expected = IOException.class)
  public void halamanBukanDaftar() throws Exception {
    MusikPublik.spotify("<html>Login</html>", "123456");
  }

  @Test
  public void kelompokFormatMengikutiBerkasAsal() throws Exception {
    var data =
        new JSONObject(
            "{metadata:{identifier:'uji',licenseurl:'https://creativecommons.org/licenses/by/4.0/',title:'Album'},files:[{name:'Satu.flac',length:'31.1',size:200},{name:'Satu"
                + " A.mp3',original:'Satu.flac',size:123},{name:'private.ogg',private:true},{name:'../rusak.mp3'}]}");
    var daftar = ArsipTerbuka.urai(data, ArsipTerbuka.album(data.getJSONObject("metadata")));
    assertEquals(1, daftar.size());
    assertEquals(31100, daftar.get(0).durasi());
    assertTrue(daftar.get(0).alamat().endsWith("/Satu%20A.mp3"));
    var format = Unduhan.format(daftar.get(0), "Asli");
    assertEquals(2, format.size());
    assertEquals(123, format.get(0).ukuran());
  }

  @Test
  public void tolakMetadataTanpaLisensi() throws Exception {
    assertNull(ArsipTerbuka.album(new JSONObject("{identifier:'uji'}")));
    assertNull(
        ArsipTerbuka.album(
            new JSONObject(
                "{identifier:'uji',licenseurl:'https://creativecommons.org.example.org/licenses/by/4.0/'}")));
  }
}
