package id.hairift.havana;

import java.io.IOException;
import java.net.URI;
import java.util.*;
import java.util.regex.*;
import org.json.*;
import org.schabi.newpipe.extractor.*;
import org.schabi.newpipe.extractor.stream.*;

/** ID dan format tetap bisa dipakai setelah tautan sementara penyedia kedaluwarsa. */
final class AudioYouTube {
  private static final String ASAL = "https://music.youtube.com/watch?v=";
  private static final Pattern POLA =
      Pattern.compile(Pattern.quote(ASAL) + "([a-zA-Z0-9_-]{11})(?:&itag=([0-9]{1,6}))?");
  private static final Map<String, Hasil> tersimpan = new LinkedHashMap<>();
  private static boolean siap;

  private AudioYouTube() {}

  record Varian(int kode, String jenis, int kbps, long ukuran, String lokasi) {}

  record Hasil(String nama, String artis, long durasi, List<Varian> format, long batas) {}

  static boolean sumber(String alamat) {
    return POLA.matcher(alamat).matches();
  }

  static String alamat(String id) {
    if (!id.matches("[a-zA-Z0-9_-]{11}")) throw new IllegalArgumentException();
    return ASAL + id;
  }

  static boolean media(String url) {
    try {
      URI uri = URI.create(url);
      return "https".equals(uri.getScheme())
          && uri.getHost() != null
          && uri.getHost().endsWith(".googlevideo.com")
          && uri.getRawUserInfo() == null
          && uri.getPort() == -1;
    } catch (IllegalArgumentException e) {
      return false;
    }
  }

  static Varian pilih(List<Varian> daftar, int kode, boolean hemat) throws IOException {
    Varian hasil = null;
    for (var v : daftar) {
      if (kode > 0) {
        if (v.kode() == kode) return v;
        continue;
      }
      if (hasil == null || (hemat ? v.kbps() < hasil.kbps() : v.kbps() > hasil.kbps())) hasil = v;
    }
    if (hasil == null) throw new IOException("Format tidak tersedia");
    return hasil;
  }

  static synchronized Hasil baca(String id) throws IOException {
    var lama = tersimpan.get(id);
    if (lama != null && lama.batas() > System.nanoTime()) return lama;
    try {
      if (!siap) {
        NewPipe.init(new KlienNewPipe());
        siap = true;
      }
      var sumber = ServiceList.YouTube.getStreamExtractor(alamat(id));
      sumber.fetchPage();
      if (sumber.getStreamType() != StreamType.VIDEO_STREAM)
        throw new IOException("Siaran langsung");
      var daftar = new LinkedHashMap<Integer, Varian>();
      for (var v : sumber.getAudioStreams()) {
        if (!v.isUrl()
            || v.getDeliveryMethod() != DeliveryMethod.PROGRESSIVE_HTTP
            || v.getFormat() == null
            || !media(v.getContent())
            || v.getItag() <= 0
            || (v.getAudioTrackType() != null && v.getAudioTrackType() != AudioTrackType.ORIGINAL))
          continue;
        int laju =
            v.getAverageBitrate() > 0 ? v.getAverageBitrate() : Math.max(0, v.getBitrate() / 1000);
        long ukuran = v.getItagItem() == null ? 0 : v.getItagItem().getContentLength();
        daftar.putIfAbsent(
            v.getItag(),
            new Varian(v.getItag(), v.getFormat().getSuffix(), laju, ukuran, v.getContent()));
      }
      if (daftar.isEmpty()) throw new IOException("Audio tidak tersedia");
      var hasil =
          new Hasil(
              sumber.getName(),
              sumber.getUploaderName(),
              Math.max(0, sumber.getLength()) * 1000,
              new ArrayList<>(daftar.values()),
              System.nanoTime() + 600_000_000_000L);
      if (tersimpan.size() >= 64) tersimpan.remove(tersimpan.keySet().iterator().next());
      tersimpan.put(id, hasil);
      return hasil;
    } catch (Exception e) {
      throw new IOException("Audio YouTube tidak tersedia", e);
    }
  }

  static Varian aliran(String alamat, boolean hemat) throws IOException {
    var cocok = POLA.matcher(alamat);
    if (!cocok.matches()) throw new IOException("Alamat tidak valid");
    int kode = cocok.group(2) == null ? 0 : Integer.parseInt(cocok.group(2));
    return pilih(baca(cocok.group(1)).format(), kode, hemat);
  }

  static Lagu lagu(String id, Hasil hasil) throws JSONException {
    var format = new JSONArray();
    for (var v : hasil.format()) {
      var isi =
          new JSONObject()
              .put("url", alamat(id) + "&itag=" + v.kode())
              .put("format", v.jenis().toUpperCase(Locale.ROOT))
              .put("kbps", v.kbps());
      if (v.ukuran() > 0) isi.put("bytes", v.ukuran());
      format.put(isi);
    }
    return new Lagu(
        alamat(id),
        hasil.nama(),
        hasil.artis(),
        "YouTube",
        "https://i.ytimg.com/vi/" + id + "/hqdefault.jpg",
        hasil.durasi(),
        "",
        format.toString());
  }
}
