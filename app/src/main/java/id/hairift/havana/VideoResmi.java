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
            "YouTube ↗", false, () -> layar.bukaDiLuar("https://www.youtube.com/watch?v=" + id)));
    var web = new WebView(layar);
    web.setBackgroundColor(Color.BLACK);
    web.getSettings().setJavaScriptEnabled(true);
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
    web.loadUrl(
        "https://www.youtube.com/embed/" + id,
        Collections.singletonMap("Referer", "https://" + layar.getPackageName() + "/"));
    return dialog;
  }
}
