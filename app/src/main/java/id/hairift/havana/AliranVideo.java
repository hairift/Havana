package id.hairift.havana;

import android.app.Dialog;
import android.net.Uri;
import android.webkit.WebView;
import java.util.*;
import org.json.JSONArray;

/** Menyiapkan halaman radio berikutnya tanpa mengganggu video yang sedang diputar. */
final class AliranVideo {
  private final Utama layar;
  private final Dialog dialog;
  private final WebView web;
  private final List<String> daftar;
  private final int[] posisi;
  private boolean sibuk;
  private long cobaLagi;

  AliranVideo(Utama layar, Dialog dialog, WebView web, List<String> daftar, int[] posisi) {
    this.layar = layar;
    this.dialog = dialog;
    this.web = web;
    this.daftar = daftar;
    this.posisi = posisi;
  }

  static List<String> baru(List<String> lama, List<String> calon) {
    Set<String> ada = new HashSet<>(lama);
    List<String> hasil = new ArrayList<>();
    for (String kode : calon)
      if (kode != null && kode.matches("[a-zA-Z0-9_-]{11}") && ada.add(kode)) hasil.add(kode);
    return hasil;
  }

  void lanjut(Runnable selesai) {
    if (sibuk
        || posisi[0] + 4 < daftar.size()
        || android.os.SystemClock.elapsedRealtime() < cobaLagi) return;
    sibuk = true;
    String acuan = daftar.get(posisi[0]);
    layar.jalankan(
        () -> {
          var kandidat = new ArrayList<String>();
          try {
            for (var h : MusikPublik.radio(acuan))
              kandidat.add(VideoResmi.id(Uri.parse(h.tautan())));
          } catch (Exception gagal) {
            if (gagal instanceof InterruptedException) Thread.currentThread().interrupt();
          }
          return () -> {
            sibuk = false;
            if (!dialog.isShowing()) return;
            var tambahan = baru(daftar, kandidat);
            if (tambahan.isEmpty()) {
              cobaLagi = android.os.SystemClock.elapsedRealtime() + 30000;
              return;
            }
            daftar.addAll(tambahan);
            selesai.run();
          };
        });
  }

  private int mulai, akhir;

  void radio() {
    akhir = daftar.size();
    String halaman =
        """
<!doctype html><html><head><meta name="viewport" content="width=device-width, initial-scale=1">
<style>body,html,#video{margin:0;width:100%;height:100%;background:#000;border:0}</style></head>
<body><div id="video"></div><script>
let mesin;
function onYouTubeIframeAPIReady(){
  mesin=new YT.Player('video',{width:'100%',height:'100%',playerVars:{playsinline:1},
    events:{onReady:()=>mesin.loadPlaylist(%s,0,0)}});
}
function keadaan(){
  if(!mesin || !mesin.getPlaylistIndex)return -1;
  const i=mesin.getPlaylistIndex();
  if(i<0)return -1;
  return 2*i+(mesin.getPlayerState()===0?1:0);
}
</script><script src="https://www.youtube.com/iframe_api"></script></body></html>
"""
            .replace("%s", new JSONArray(daftar).toString());
    web.loadDataWithBaseURL(
        "https://" + layar.getPackageName() + "/", halaman, "text/html", "UTF-8", null);
    web.postDelayed(this::pantau, 1500);
  }

  private void pantau() {
    if (!dialog.isShowing()) return;
    web.evaluateJavascript(
        "typeof keadaan==='function'?keadaan():-1",
        nilai -> {
          if (!dialog.isShowing()) return;
          try {
            int status = Integer.parseInt(nilai);
            if (status >= 0 && mulai + status / 2 < akhir) {
              posisi[0] = mulai + status / 2;
              lanjut(() -> {});
              if (status % 2 == 1 && posisi[0] == akhir - 1 && akhir < daftar.size()) {
                mulai = akhir;
                akhir = daftar.size();
                var batch = new JSONArray(daftar.subList(mulai, akhir));
                web.evaluateJavascript("mesin.loadPlaylist(" + batch + ",0,0)", null);
              }
            }
          } catch (NumberFormatException belumSiap) {
            // Dokumen pemutar belum selesai dimuat.
          }
          web.postDelayed(this::pantau, 1500);
        });
  }
}
