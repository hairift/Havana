package id.hairift.havana;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.schabi.newpipe.extractor.downloader.*;

/** Kanal publik terpisah dari otorisasi Google dan sesi WebView. */
final class KlienNewPipe extends Downloader {
  @Override
  public Response execute(Request permintaan) throws IOException {
    URL tujuan = new URL(permintaan.url());
    if (!tujuan.getProtocol().equals("https")) throw new IOException("HTTPS");
    HttpURLConnection koneksi = (HttpURLConnection) tujuan.openConnection();
    try {
      koneksi.setConnectTimeout(10000);
      koneksi.setReadTimeout(15000);
      koneksi.setRequestMethod(permintaan.httpMethod());
      for (var header : permintaan.headers().entrySet()) {
        if ("Cookie".equalsIgnoreCase(header.getKey())
            || "Authorization".equalsIgnoreCase(header.getKey())) continue;
        for (String isi : header.getValue()) koneksi.addRequestProperty(header.getKey(), isi);
      }
      byte[] data = permintaan.dataToSend();
      if (data != null) {
        koneksi.setDoOutput(true);
        try (var keluar = koneksi.getOutputStream()) {
          keluar.write(data);
        }
      }
      int kode = koneksi.getResponseCode();
      if (kode == 429 || kode == 403 || kode == 401) throw new IOException("HTTP " + kode);
      var header = new HashMap<>(koneksi.getHeaderFields());
      header.remove(null);
      var isi = new ByteArrayOutputStream();
      try (InputStream masuk = kode >= 400 ? koneksi.getErrorStream() : koneksi.getInputStream()) {
        if (masuk != null) {
          byte[] blok = new byte[16384];
          for (int n; (n = masuk.read(blok)) != -1; ) {
            if (isi.size() + n > 16 * 1024 * 1024 || Thread.currentThread().isInterrupted())
              throw new IOException();
            isi.write(blok, 0, n);
          }
        }
      }
      return new Response(
          kode,
          koneksi.getResponseMessage(),
          header,
          isi.toString(StandardCharsets.UTF_8.name()),
          koneksi.getURL().toString());
    } finally {
      koneksi.disconnect();
    }
  }
}
