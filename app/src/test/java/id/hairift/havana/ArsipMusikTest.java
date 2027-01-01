package id.hairift.havana;

import static org.junit.Assert.*;

import org.json.*;
import org.junit.Test;

public class ArsipMusikTest {
  @Test
  public void spotify() throws Exception {
    var track =
        new JSONObject()
            .put("trackName", "Hujan")
            .put("artistName", "Sela")
            .put("trackUri", "spotify:track:1234567890123456789012");
    var lagu =
        new JSONArray()
            .put(new JSONObject().put("track", track))
            .put(new JSONObject().put("episode", "tes"));
    var daftar = new JSONObject().put("name", "Kelas").put("items", lagu);
    var hasil =
        ArsipMusik.baca(new JSONObject().put("playlists", new JSONArray().put(daftar)).toString());
    assertEquals(1, hasil.size());
    assertEquals(1, hasil.get(0).isi().size());
    assertEquals("Sela", hasil.get(0).isi().get(0).artis());
  }

  @Test
  public void csvDenganKutipan() throws Exception {
    var hasil =
        ArsipMusik.baca(
            "\uFEFFVideo ID,Title,Artist\r\n0123456789a,\"Satu, Dua\",Sela\r\n../,invalid,invalid");
    var lagu = hasil.get(0).isi();
    assertEquals(1, lagu.size());
    assertEquals("Satu, Dua", lagu.get(0).judul());
    assertEquals("https://music.youtube.com/watch?v=0123456789a", lagu.get(0).url());
  }

  @Test
  public void csvHanyaId() throws Exception {
    var hasil = ArsipMusik.baca("Video ID,Time Added\n1234567890a,2026");
    assertEquals("1234567890a", hasil.get(0).isi().get(0).judul());
  }

  @Test
  public void abaikanArsipTidakValid() {
    assertThrows(JSONException.class, () -> ArsipMusik.baca("{\"playlists\":[]}"));
    assertThrows(JSONException.class, () -> ArsipMusik.baca("Video ID,Title\n../,file"));
  }
}
