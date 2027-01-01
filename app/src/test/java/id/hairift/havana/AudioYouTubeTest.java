package id.hairift.havana;

import static org.junit.Assert.*;

import java.io.IOException;
import java.util.*;
import org.junit.Test;

public class AudioYouTubeTest {
  private static final String ID = "abcdefghijk";
  private final AudioYouTube.Varian m4a =
      new AudioYouTube.Varian(140, "m4a", 128, 1234, "https://contoh.googlevideo.com/media1");
  private final AudioYouTube.Varian webm =
      new AudioYouTube.Varian(251, "webm", 160, 4567, "https://contoh.googlevideo.com/media2");
  private final List<AudioYouTube.Varian> semua = Arrays.asList(webm, m4a);

  private Lagu lagu(String id) throws Exception {
    return AudioYouTube.lagu(id, new AudioYouTube.Hasil("Judul", "Kanal", 90000, semua, 0));
  }

  @Test
  public void identitasTidakMenyimpanAlamatSementara() throws Exception {
    var lagu = lagu(ID);
    var simpan = lagu.simpan();
    assertFalse(simpan.toString().contains("googlevideo"));
    var baca = Lagu.baca(simpan);
    assertEquals("https://music.youtube.com/watch?v=" + ID, baca.alamat());
    assertTrue(AudioYouTube.sumber(baca.alamat()));
    assertEquals(lagu, baca);
  }

  @Test
  public void pilihanPersisMengalahkanModeHemat() throws Exception {
    assertEquals(m4a, AudioYouTube.pilih(semua, 0, true));
    assertEquals(webm, AudioYouTube.pilih(semua, 0, false));
    assertEquals(webm, AudioYouTube.pilih(semua, 251, true));
    assertThrows(IOException.class, () -> AudioYouTube.pilih(semua, 99, false));
    assertThrows(IOException.class, () -> AudioYouTube.pilih(Collections.emptyList(), 0, false));
  }

  @Test
  public void formatTidakMenawarkanHalamanWebSebagaiBerkas() throws Exception {
    var daftar = Unduhan.format(lagu(ID), "asal");
    assertEquals(2, daftar.size());
    assertEquals(4567, daftar.get(0).ukuran());
    assertTrue(daftar.get(0).nama().contains("160 kbps"));
    assertEquals(AudioYouTube.alamat(ID) + "&itag=140", daftar.get(1).alamat());
    assertTrue(AudioYouTube.sumber(daftar.get(1).alamat()));
  }

  @Test
  public void unduhanMassalMenghitungSatuKaliPerVideo() throws Exception {
    var a = lagu(ID);
    var b = lagu("ABCDEFGHIJK");
    var paket = Unduhan.paket(Arrays.asList(a, b, a), "asal", "hemat", "lengkap");
    assertEquals(2, paket.size());
    assertEquals(2, paket.get(0).isi().size());
    assertEquals(9134, paket.get(0).ukuran());
  }

  @Test
  public void batasiKeAlamatMediaDanIdValid() {
    assertTrue(AudioYouTube.media(m4a.lokasi()));
    assertFalse(AudioYouTube.media("https://googlevideo.com.contoh.org/media"));
    assertFalse(AudioYouTube.media("http://a.googlevideo.com/media"));
    assertFalse(AudioYouTube.media("https://akun@a.googlevideo.com/media"));
    assertFalse(AudioYouTube.sumber(AudioYouTube.alamat(ID) + "&next=abc"));
    assertThrows(IllegalArgumentException.class, () -> AudioYouTube.alamat("pendek"));
  }

  @Test
  public void idVideoDidahulukanDariPadananJudul() throws Exception {
    var asli = lagu(ID);
    var lain = lagu("ABCDEFGHIJK");
    var koleksi = new HashMap<String, Lagu>();
    koleksi.put(asli.alamat(), asli);
    koleksi.put(lain.alamat(), lain);
    assertSame(
        asli, new Padanan(koleksi, x -> lain.alamat()).cari(asli.alamat(), "Judul", "Kanal"));
  }
}
