package id.hairift.havana;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

final class Jejaring {
  private Jejaring() {}

  static String baca(String alamat, String token, String formulir) throws IOException {
    return kirim(alamat, token, formulir, false);
  }

  static String kirim(String alamat, String token, String formulir, boolean json)
      throws IOException {
    var http = (HttpURLConnection) new URL(alamat).openConnection();
    http.setConnectTimeout(9000);
    http.setReadTimeout(13000);
    http.setRequestProperty(
        "User-Agent",
        "Havana/" + BuildConfig.VERSION_NAME + " (https://github.com/hairift/Havana)");
    http.setInstanceFollowRedirects(false);
    if (token != null) http.setRequestProperty("Authorization", "Bearer " + token);
    try {
      if (formulir != null) {
        http.setRequestMethod("POST");
        http.setDoOutput(true);
        http.setRequestProperty(
            "Content-Type",
            json ? "application/json; charset=utf-8" : "application/x-www-form-urlencoded");
        try (var keluar = http.getOutputStream()) {
          keluar.write(formulir.getBytes(StandardCharsets.UTF_8));
        }
      }
      if (http.getResponseCode() != 200) throw new IOException("HTTP " + http.getResponseCode());
      try (var aliran = http.getInputStream();
          var data = new ByteArrayOutputStream()) {
        byte[] blok = new byte[8192];
        int n;
        while ((n = aliran.read(blok)) != -1) {
          if (data.size() + n > (json ? 12582912 : 4194304)
              || Thread.currentThread().isInterrupted()) throw new IOException();
          data.write(blok, 0, n);
        }
        return data.toString("UTF-8");
      }
    } finally {
      http.disconnect();
    }
  }

  static JSONObject json(String alamat, String token) throws Exception {
    return new JSONObject(baca(alamat, token, null));
  }
}
