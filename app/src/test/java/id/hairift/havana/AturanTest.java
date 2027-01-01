package id.hairift.havana;

import static org.junit.Assert.*;

import org.json.*;
import org.junit.Test;

public class AturanTest {
  @Test
  public void volumeMenurunDalamSepuluhDetik() {
    assertEquals(1, Aturan.pudar(16000), 0);
    assertEquals(.5f, Aturan.pudar(5000), 0);
    assertEquals(0, Aturan.pudar(-1), 0);
  }

  @Test
  public void transisiTidakMelewatiRentang() {
    for (int rentang : new int[] {2000, 4000, 6000, 8000, 12000}) {
      float lalu = 0;
      for (int i = rentang + 10; i >= -10; i--) {
        float sekarang = Aturan.campuran(i, rentang);
        assertTrue(sekarang >= lalu && sekarang <= 1);
        assertEquals(
            1, Math.pow(Math.sqrt(sekarang), 2) + Math.pow(Math.sqrt(1 - sekarang), 2), .000001);
        lalu = sekarang;
      }
      assertEquals(1, lalu, 0);
      assertEquals(.5f, Aturan.campuran(rentang / 2, rentang), 0);
    }
    assertEquals(0, Aturan.campuran(0, 0), 0);
  }

  @Test
  public void hematTidakMemuatAwal() {
    for (boolean wifi : new boolean[] {true, false}) {
      assertFalse(Aturan.muatAwal("hemat", wifi));
      assertEquals(wifi, Aturan.muatAwal("otomatis", wifi));
      assertTrue(Aturan.muatAwal("instan", wifi));
    }
  }

  @Test
  public void artisHarusSama() {
    assertTrue(Aturan.cocok("Hujan", "Sela", "Sela - Hujan (Official Music Video)", "Sela"));
    assertTrue(Aturan.cocok("雨", "音", "雨", "音 - Topic"));
    assertFalse(Aturan.cocok("Hujan", "Sela", "Hujan", "Lain"));
    assertFalse(Aturan.cocok("Hujan", "Sela", "Hujan (Cover)", "Sela"));
    assertFalse(Aturan.cocok("", "", "", ""));
  }

  @Test
  public void versiSemantik() {
    assertTrue(Aturan.lebihBaru("v0.10.0", "0.9.4"));
    assertTrue(Aturan.lebihBaru("v1.0.0", "0.9.4"));
    for (String v :
        new String[] {"v0.2.0", "v0.1.9", "v1.2.x", "v1.2.4-alpha", "v123456.0.0", "../v1.1.1"})
      assertFalse(Aturan.lebihBaru(v, "0.2.0"));
  }

  @Test
  public void terimaHanyaAsetRilisResmi() throws Exception {
    String url = "https://github.com/hairift/Havana/releases/download/v0.3.0/Havana-0.3.0.apk";
    var file =
        new JSONObject()
            .put("browser_download_url", url)
            .put("digest", "sha256:" + "a".repeat(64))
            .put("size", 301);
    var rilis = new JSONObject().put("tag_name", "v0.3.0").put("assets", new JSONArray().put(file));
    var daftar = new JSONArray().put(rilis);
    assertEquals("0.3.0", Pembaruan.baca(daftar, "0.2.0").versi());
    assertNull(Pembaruan.baca(daftar, "0.3.0"));
    file.put("browser_download_url", "https://example.org/file.apk");
    assertNull(Pembaruan.baca(daftar, "0.2.0"));
    file.put("browser_download_url", url).put("digest", "");
    assertNull(Pembaruan.baca(daftar, "0.2.0"));
  }

  @Test
  public void metadataSpotifyLamaDanBaru() throws Exception {
    JSONObject lagu =
        new JSONObject()
            .put("id", "abc")
            .put("name", "Tes")
            .put("artists", new JSONArray().put(new JSONObject().put("name", "Studio")));
    for (String kunci : new String[] {"track", "item"}) {
      var entri = Penyedia.entri(new JSONObject().put(kunci, lagu), true);
      assertEquals("Studio", entri.artis());
      assertEquals(entri, Penyedia.Entri.baca(entri.simpan()));
    }
    assertNull(Penyedia.entri(new JSONObject(), true));
  }

  @Test
  public void metadataVideo() throws Exception {
    JSONObject video =
        new JSONObject()
            .put(
                "snippet",
                new JSONObject()
                    .put("title", "Tes")
                    .put("videoOwnerChannelTitle", "Studio")
                    .put("resourceId", new JSONObject().put("videoId", "xyz")));
    assertEquals("https://music.youtube.com/watch?v=xyz", Penyedia.entri(video, false).url());
    assertNull(Penyedia.entri(new JSONObject(), false));
  }

  @Test
  public void formatDanUkuran() throws Exception {
    String pilihan =
        new JSONArray()
            .put(
                new JSONObject()
                    .put("format", "Opus")
                    .put("url", "https://example.org/a.webm")
                    .put("kbps", 128))
            .put(new JSONObject().put("format", "AAC").put("url", "http://example.org/a.m4a"))
            .toString();
    var lagu =
        new Lagu("https://example.org/a.mp3", "Tes", "Studio", "", "", 10000, "Jazz", pilihan);
    assertEquals(lagu, Lagu.baca(lagu.simpan()));
    var hasil = Unduhan.format(lagu, "Asli");
    assertEquals(2, hasil.size());
    assertEquals(160000, hasil.get(1).ukuran());
  }

  @Test
  public void kompatibelCadanganLama() throws Exception {
    var sumber =
        new JSONArray()
            .put("content://media/external/audio/media/1")
            .put("Tes")
            .put("Studio")
            .put("")
            .put("")
            .put(100);
    assertEquals("[]", Lagu.baca(sumber).format());
    sumber.put(0, "file:///data/data/privat");
    assertThrows(JSONException.class, () -> Lagu.baca(sumber));
  }
}
