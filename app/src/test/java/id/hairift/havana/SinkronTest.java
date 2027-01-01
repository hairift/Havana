package id.hairift.havana;

import static org.junit.Assert.*;

import java.io.IOException;
import java.util.*;
import org.json.*;
import org.junit.Test;

public class SinkronTest {
  private JSONObject video(int nomor) throws Exception {
    return new JSONObject()
        .put(
            "snippet",
            new JSONObject()
                .put("title", "Lagu " + nomor)
                .put("videoOwnerChannelTitle", "Nusa")
                .put("resourceId", new JSONObject().put("videoId", "abcdefghij" + nomor)));
  }

  @Test
  public void bacaSemuaHalamanDanFavorit() throws Exception {
    var hasil =
        Penyedia.impor(
            false,
            "",
            url -> {
              if (url.contains("/channels?"))
                return new JSONObject(
                    "{items:[{snippet:{title:'Nusa'},contentDetails:{relatedPlaylists:{likes:'LL'}}}]}");
              if (url.contains("/playlists?")) {
                if (url.endsWith("a%2Bb%3D"))
                  return new JSONObject("{items:[{id:'PL2',snippet:{title:'B'}}]}");
                return new JSONObject(
                    "{items:[{id:'PL1',snippet:{title:'A'}}],nextPageToken:'a+b='}");
              }
              if (url.contains("playlistId=PL1") && !url.endsWith("lanjut")) {
                var item = new JSONArray();
                for (int i = 0; i < 50; i++) item.put(video(i));
                return new JSONObject().put("items", item).put("nextPageToken", "lanjut");
              }
              return new JSONObject().put("items", new JSONArray().put(video(50)));
            });
    assertEquals("Nusa", hasil.profil());
    assertEquals(3, hasil.daftar().size());
    assertEquals(51, hasil.daftar().get(0).isi().size());
    assertEquals("Lagu 50", hasil.daftar().get(0).isi().get(50).judul());
    assertEquals("yt:PL2", hasil.daftar().get(1).sumber());
    assertEquals("yt:LL", hasil.daftar().get(2).sumber());
  }

  @Test
  public void spotifyMenjagaAlamatPenyedia() throws Exception {
    var hasil =
        Penyedia.impor(
            true,
            "",
            url -> {
              assertTrue(url.startsWith(Penyedia.SP));
              if (url.endsWith("/me")) return new JSONObject("{display_name:'Eva'}");
              if (url.contains("me/playlists"))
                return url.endsWith("offset=0")
                    ? new JSONObject(
                        "{items:[{id:'barat',name:'Laut'}],next:'https://lain.invalid'}")
                    : new JSONObject("{items:[{id:'timur',name:'Laut'}],next:null}");
              if (url.contains("barat")) throw new IOException("HTTP 403");
              return new JSONObject(
                  "{items:[{item:{name:'Satu',id:'abc',artists:[{name:'Simpul'}]}}],next:null}");
            });
    assertEquals("Eva", hasil.profil());
    assertEquals(1, hasil.terlewat());
    assertEquals(1, hasil.daftar().size());
    assertEquals("sp:timur", hasil.daftar().get(0).sumber());
  }

  @Test(expected = IOException.class)
  public void putusSiklusHalaman() throws Exception {
    Penyedia.lagu(false, "id", url -> new JSONObject("{items:[],nextPageToken:'ulangi'}"));
  }

  @Test
  public void padananGandaButuhPilihanManual() {
    var a = new Lagu("content://a", "Sore", "Nusa", "Album", "", 1);
    var b = new Lagu("content://b", "Sore", "Nusa", "Koleksi", "", 2);
    var kumpulan = new HashMap<String, Lagu>();
    kumpulan.put(a.alamat(), a);
    var pertama = new Padanan(kumpulan, k -> "");
    assertEquals(a, pertama.cari("id", "Sore", "Nusa - Topic"));
    assertNull(pertama.cari("id", "Sore (Live)", "Nusa"));
    kumpulan.put(b.alamat(), b);
    var ganda = new Padanan(kumpulan, k -> k.equals("pilih") ? b.alamat() : "");
    assertNull(ganda.cari("id", "Sore", "Nusa"));
    assertEquals(b, ganda.cari("pilih", "Sore", "Nusa"));
  }

  @Test
  public void unduhanCampuranTidakMengulangLagu() {
    var a =
        new Lagu(
            "https://contoh.invalid/a.m3u8",
            "A",
            "",
            "",
            "",
            1,
            "",
            "[{url:'https://contoh.invalid/a.mp3',format:'MP3',bytes:32},{url:'https://contoh.invalid/a.flac',format:'FLAC',bytes:125}]");
    var b =
        new Lagu(
            "https://contoh.invalid/b.mpd",
            "B",
            "",
            "",
            "",
            2,
            "",
            "[{url:'https://contoh.invalid/b.ogg',format:'OGG',bytes:42}]");
    var opsi = Unduhan.paket(Arrays.asList(a, b, a), "asal", "kecil", "besar");
    assertEquals(2, opsi.size());
    assertEquals(74, opsi.get(0).ukuran());
    assertEquals(167, opsi.get(1).ukuran());
    assertEquals("OGG", opsi.get(1).isi().get(b).nama());
  }

  @Test
  public void varianBukanManifes() {
    var a =
        new Lagu(
            "https://contoh.invalid/a.m3u8",
            "A",
            "",
            "",
            "",
            1,
            "",
            "[{url:'https://contoh.invalid/b.mpd?x=1',format:'MPD'}]");
    assertTrue(Unduhan.format(a, "asal").isEmpty());
  }

  @Test
  public void daftarSukaLangsungMengambilSemuaHalaman() throws Exception {
    var hasil =
        Penyedia.segarkan(
            "Favorit",
            "yt:LL",
            url -> {
              assertTrue(url.startsWith(Penyedia.YT + "playlistItems?"));
              assertTrue(url.contains("playlistId=LL&"));
              if (url.endsWith("dua"))
                return new JSONObject().put("items", new JSONArray().put(video(2)));
              return new JSONObject()
                  .put("items", new JSONArray().put(video(1)))
                  .put("nextPageToken", "dua");
            });
    assertEquals("Favorit", hasil.nama());
    assertEquals("yt:LL", hasil.sumber());
    assertEquals(2, hasil.isi().size());
  }

  @Test
  public void daftarKosongTetapTerhubung() throws Exception {
    var hasil =
        Penyedia.segarkan(
            "Santai",
            "sp:abc",
            url -> {
              assertTrue(url.startsWith(Penyedia.SP + "playlists/abc/items?"));
              return new JSONObject("{items:[]}");
            });
    assertEquals("sp:abc", hasil.sumber());
    assertTrue(hasil.isi().isEmpty());
  }

  @Test
  public void tautanHanyaUntukDaftarYouTube() {
    String alamat = "https://music.youtube.com/playlist?list=PL_A-b";
    assertEquals(alamat, Penyedia.daftarMusik("y:PL_A-b"));
    assertEquals(alamat, Penyedia.daftarMusik("yt:PL_A-b"));
    assertEquals("", Penyedia.daftarMusik("sp:PL_A-b"));
    assertEquals("", Penyedia.daftarMusik("yt:PL&v=video"));
    assertEquals("", Penyedia.idAkun("y:PL_A-b"));
  }

  @Test
  public void progresMenimbangUkuranBerkasDanMemisahkanKegagalan() {
    var a = new Lagu("a", "A", "", "", "", 0);
    var b = new Lagu("b", "B", "", "", "", 0);
    var c = new Lagu("c", "C", "", "", "", 0);
    var status = new HashMap<String, Unduhan.Status>();
    status.put("a", new Unduhan.Status(android.app.DownloadManager.STATUS_SUCCESSFUL, 10, 10));
    status.put("b", new Unduhan.Status(android.app.DownloadManager.STATUS_RUNNING, 20, 90));
    status.put("c", new Unduhan.Status(android.app.DownloadManager.STATUS_FAILED, 0, 10));
    var hasil = Unduhan.rangkum(Arrays.asList(a, b, c), status);
    assertEquals(30, hasil.diterima());
    assertEquals(110, hasil.total());
    assertEquals(Collections.singletonList(a), hasil.siap());
    assertEquals(Collections.singletonList(c), hasil.gagal());
  }

  @Test
  public void progresTidakMenebakJumlahByte() {
    var a = new Lagu("a", "A", "", "", "", 0);
    var b = new Lagu("b", "B", "", "", "", 0);
    var hasil =
        Unduhan.rangkum(
            Arrays.asList(a, b),
            Collections.singletonMap(
                "a", new Unduhan.Status(android.app.DownloadManager.STATUS_PAUSED, 12, -1)));
    assertEquals(-1, hasil.total());
    assertEquals(12, hasil.diterima());
    assertTrue(hasil.siap().isEmpty());
    assertTrue(hasil.gagal().isEmpty());
  }
}
