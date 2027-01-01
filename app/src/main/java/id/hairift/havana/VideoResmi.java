package id.hairift.havana;

import android.app.Dialog;
import android.graphics.Color;
import android.net.Uri;
import android.view.*;
import android.webkit.*;
import java.util.*;

final class VideoResmi {
  private VideoResmi() {}

  static String id(Uri uri) {
    if (!uri.isHierarchical() || !"https".equals(uri.getScheme())) return null;
    String host = uri.getHost(), id = null;
    if ("youtu.be".equals(host)) id = uri.getLastPathSegment();
    else if (Arrays.asList("www.youtube.com", "youtube.com", "music.youtube.com", "m.youtube.com")
        .contains(host)) {
      if ("/watch".equals(uri.getPath())) id = uri.getQueryParameter("v");
      else if (uri.getPath() != null && uri.getPath().startsWith("/shorts/"))
        id = uri.getLastPathSegment();
    }
    return id != null && id.matches("[A-Za-z0-9_-]{11}") ? id : null;
  }

  static Dialog tampil(Utama layar, String id) {
    return putar(layar, Collections.singletonList(id), false, false);
  }

  static Dialog putar(Utama layar, List<String> daftar, boolean vertikal, boolean radio) {
    if (daftar.isEmpty() || daftar.stream().anyMatch(i -> !i.matches("[A-Za-z0-9_-]{11}")))
      throw new IllegalArgumentException();
    int[] posisi = {0};
    String id = daftar.get(0);
    Dialog dialog = new Dialog(layar, android.R.style.Theme_Material_NoActionBar);
    var wadah = layar.grup(false);
    wadah.setBackgroundColor(Color.BLACK);
    var kembali = layar.tombol("←  " + layar.s(R.string.kembali), false, dialog::dismiss);
    var atas = layar.baris(wadah);
    atas.addView(kembali);
    layar.spasi(atas, 8);
    layar.isi(
        atas,
        layar.tombol(
            "YouTube ↗",
            false,
            () -> layar.bukaDiLuar("https://www.youtube.com/watch?v=" + daftar.get(posisi[0]))));
    var web = new WebView(layar);
    web.setBackgroundColor(Color.BLACK);
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setMediaPlaybackRequiresUserGesture(false);
    web.getSettings().setDomStorageEnabled(true);
    web.getSettings().setAllowFileAccess(false);
    web.getSettings().setAllowContentAccess(false);
    web.getSettings().setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
    web.setWebViewClient(
        new WebViewClient() {
          @Override
          public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest permintaan) {
            if (!permintaan.isForMainFrame()) return false;
            if (permintaan.hasGesture()) layar.bukaDiLuar(permintaan.getUrl().toString());
            return true;
          }
        });
    layar.isi(wadah, web);
    var aliran = new AliranVideo(layar, dialog, web, daftar, posisi);
    if (vertikal) {
      var arah = layar.baris(wadah);
      var hitung = layar.label("1 / " + daftar.size(), 16, Color.WHITE, true);
      java.util.function.IntConsumer geser =
          delta -> {
            int baru = posisi[0] + delta;
            Runnable jumlah = () -> hitung.setText((posisi[0] + 1) + " / " + daftar.size());
            if (baru < 0 || baru >= daftar.size()) {
              if (baru >= daftar.size()) aliran.lanjut(jumlah);
              return;
            }
            posisi[0] = baru;
            aliran.lanjut(jumlah);
            hitung.setText((baru + 1) + " / " + daftar.size());
            web.loadUrl(
                "https://www.youtube.com/embed/" + daftar.get(baru) + "?autoplay=1",
                Collections.singletonMap("Referer", "https://" + layar.getPackageName() + "/"));
          };
      layar.isi(arah, layar.tombol("↑", false, () -> geser.accept(-1)));
      arah.addView(hitung);
      layar.isi(arah, layar.tombol("↓", false, () -> geser.accept(1)));
      // Jarak tetap bekerja saat WebView lambat dan kecepatan usapan mendekati nol.
      float[] awal = new float[2];
      boolean[] tunggal = {false};
      web.setOnTouchListener(
          (v, e) -> {
            switch (e.getActionMasked()) {
              case MotionEvent.ACTION_DOWN -> {
                awal[0] = e.getX();
                awal[1] = e.getY();
                tunggal[0] = true;
              }
              case MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> tunggal[0] = false;
              case MotionEvent.ACTION_UP -> {
                float dx = e.getX() - awal[0], dy = e.getY() - awal[1];
                if (tunggal[0]
                    && Math.abs(dy) > layar.dp(72)
                    && Math.abs(dy) > Math.abs(dx) * 1.4f) {
                  int langkah = dy < 0 ? 1 : -1;
                  web.post(
                      () -> {
                        if (dialog.isShowing()) geser.accept(langkah);
                      });
                }
                tunggal[0] = false;
              }
            }
            return false;
          });
    }
    dialog.setContentView(wadah);
    dialog.setOnDismissListener(
        d -> {
          web.stopLoading();
          wadah.removeView(web);
          web.destroy();
        });
    dialog.show();
    wadah.setOnApplyWindowInsetsListener(
        (v, inset) -> {
          v.setPadding(
              inset.getSystemWindowInsetLeft(),
              inset.getSystemWindowInsetTop(),
              inset.getSystemWindowInsetRight(),
              inset.getSystemWindowInsetBottom());
          return inset;
        });
    wadah.requestApplyInsets();
    if (radio) {
      aliran.radio();
      return dialog;
    }
    web.loadUrl(
        "https://www.youtube.com/embed/"
            + id
            + "?autoplay=1"
            + (vertikal || daftar.size() == 1
                ? ""
                : "&playlist=" + String.join(",", daftar.subList(1, Math.min(daftar.size(), 100)))),
        Collections.singletonMap("Referer", "https://" + layar.getPackageName() + "/"));
    return dialog;
  }
}
