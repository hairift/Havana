package id.hairift.havana;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import androidx.core.content.FileProvider;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.concurrent.*;
import org.json.*;

public final class Pembaruan extends JobService {
  private static final int ID = 205;
  private static final String KANAL = "versi";
  private static final String RILIS = "https://github.com/hairift/Havana/releases/download/";

  record Paket(String versi, String url, String hash, long ukuran) {}

  private final ExecutorService tugas = Executors.newSingleThreadExecutor();
  private Future<?> aktif;

  static void jadwal(Context c, boolean aktif) {
    var pengelola = c.getSystemService(JobScheduler.class);
    if (!aktif) {
      pengelola.cancel(ID);
      return;
    }
    if (pengelola.getPendingJob(ID) != null) return;
    pengelola.schedule(
        new JobInfo.Builder(ID, new ComponentName(c, Pembaruan.class))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPersisted(true)
            .setPeriodic(TimeUnit.DAYS.toMillis(1))
            .build());
  }

  static Paket baca(JSONArray daftar, String versi) throws JSONException {
    Paket terbaru = null;
    for (int i = 0; i < daftar.length(); i++) {
      var r = daftar.getJSONObject(i);
      String tag = r.optString("tag_name", "");
      if (r.optBoolean("draft")
          || !tag.startsWith("v")
          || !Aturan.lebihBaru(tag, terbaru == null ? versi : terbaru.versi())) continue;
      String baru = tag.substring(1);
      JSONArray aset = r.getJSONArray("assets");
      for (int j = 0; j < aset.length(); j++) {
        var file = aset.getJSONObject(j);
        String url = RILIS + tag + "/Havana-" + baru + ".apk";
        String hash = file.optString("digest", "");
        long ukuran = file.optLong("size");
        if (url.equals(file.optString("browser_download_url"))
            && hash.matches("sha256:[a-f0-9]{64}")
            && ukuran > 0
            && ukuran < 150000000) terbaru = new Paket(baru, url, hash.substring(7), ukuran);
      }
    }
    return terbaru;
  }

  static Paket periksa(Context c) throws Exception {
    String lokal = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
    return baca(
        new JSONArray(
            Jejaring.baca(
                "https://api.github.com/repos/hairift/Havana/releases?per_page=20", null, null)),
        lokal);
  }

  static void tampil(Berkas c) {
    c.pesan(c.s(R.string.pembaruan) + " …");
    c.jalankan(
        () -> {
          var paket = periksa(c);
          return () -> {
            if (paket == null) {
              c.pesan(c.s(R.string.terkini));
              return;
            }
            new AlertDialog.Builder(c)
                .setTitle("Havana " + paket.versi())
                .setMessage(paket.ukuran() / 1024 + " KiB")
                .setNegativeButton(R.string.batal, null)
                .setPositiveButton(R.string.unduh, (d, i) -> pasang(c, paket))
                .show();
          };
        });
  }

  private static void pasang(Berkas c, Paket paket) {
    c.pesan(c.s(R.string.unduh) + " …");
    c.jalankan(
        () -> {
          File folder = new File(c.getCacheDir(), "rilis");
          folder.mkdirs();
          File file = new File(folder, "Havana-" + paket.versi() + ".apk");
          var hash = MessageDigest.getInstance("SHA-256");
          var http = (HttpURLConnection) new URL(paket.url()).openConnection();
          http.setConnectTimeout(10000);
          http.setReadTimeout(30000);
          try (var aliran = http.getInputStream();
              var keluar = new FileOutputStream(file)) {
            byte[] blok = new byte[32768];
            int n;
            long total = 0;
            while ((n = aliran.read(blok)) != -1) {
              total += n;
              if (total > paket.ukuran()) throw new IOException();
              keluar.write(blok, 0, n);
              hash.update(blok, 0, n);
            }
            if (total != paket.ukuran()) throw new IOException();
          } finally {
            http.disconnect();
          }
          StringBuilder nilai = new StringBuilder();
          for (byte b : hash.digest())
            nilai.append(String.format(java.util.Locale.ROOT, "%02x", b & 255));
          var pm = c.getPackageManager();
          var baru =
              pm.getPackageArchiveInfo(file.getAbsolutePath(), PackageManager.GET_SIGNATURES);
          var lama = pm.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNATURES);
          if (!paket.hash().equals(nilai.toString())
              || baru == null
              || !lama.packageName.equals(baru.packageName)
              || baru.versionCode <= lama.versionCode
              || !paket.versi().equals(baru.versionName)
              || baru.signatures == null
              || baru.signatures.length == 0
              || !java.util.Arrays.equals(baru.signatures, lama.signatures)) {
            file.delete();
            throw new IOException();
          }
          var uri = FileProvider.getUriForFile(c, c.getPackageName() + ".kartu", file);
          return () -> {
            try {
              c.startActivity(
                  new Intent(Intent.ACTION_VIEW)
                      .setDataAndType(uri, "application/vnd.android.package-archive")
                      .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
            } catch (RuntimeException gagal) {
              c.pesan(c.s(R.string.gagal));
            }
          };
        });
  }

  @Override
  public boolean onStartJob(JobParameters parameter) {
    aktif =
        tugas.submit(
            () -> {
              try {
                var paket = periksa(this);
                getSharedPreferences("pustaka", 0)
                    .edit()
                    .putString("versiBaru", paket == null ? "" : paket.versi())
                    .apply();
                var pengelola = getSystemService(NotificationManager.class);
                if (paket != null && pengelola.areNotificationsEnabled()) {
                  pengelola.createNotificationChannel(
                      new NotificationChannel(
                          KANAL,
                          getString(R.string.pembaruan),
                          NotificationManager.IMPORTANCE_DEFAULT));
                  var buka =
                      PendingIntent.getActivity(
                          this,
                          ID,
                          new Intent(this, Utama.class).setAction("id.hairift.PERIKSA"),
                          PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                  pengelola.notify(
                      ID,
                      new Notification.Builder(this, KANAL)
                          .setSmallIcon(R.drawable.logo)
                          .setContentTitle(getString(R.string.pembaruan))
                          .setContentText("Havana " + paket.versi())
                          .setContentIntent(buka)
                          .setAutoCancel(true)
                          .build());
                }
              } catch (Exception diabaikan) {
                /* Jadwal berikut akan memeriksa lagi. */
              } finally {
                jobFinished(parameter, false);
              }
            });
    return true;
  }

  @Override
  public boolean onStopJob(JobParameters p) {
    if (aktif != null) aktif.cancel(true);
    return false;
  }

  @Override
  public void onDestroy() {
    tugas.shutdownNow();
    super.onDestroy();
  }
}
