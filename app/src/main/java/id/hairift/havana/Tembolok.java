package id.hairift.havana;

import android.content.*;
import android.net.*;
import androidx.media3.database.StandaloneDatabaseProvider;
import androidx.media3.datasource.*;
import androidx.media3.datasource.cache.*;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import java.io.*;
import java.util.concurrent.*;

@androidx.annotation.OptIn(markerClass = androidx.media3.common.util.UnstableApi.class)
final class Tembolok {
  private static SimpleCache penyimpanan;
  private final ConnectivityManager jaringan;
  private final SharedPreferences data;
  private final CacheDataSource.Factory pabrik;
  private final ExecutorService tugas = Executors.newSingleThreadExecutor();
  private CacheWriter penulis;
  private String tujuan = "";

  private static synchronized SimpleCache buka(Context c) {
    if (penyimpanan == null)
      penyimpanan =
          new SimpleCache(
              new File(c.getCacheDir(), "audio"),
              new LeastRecentlyUsedCacheEvictor(256L * 1024 * 1024),
              new StandaloneDatabaseProvider(c.getApplicationContext()));
    return penyimpanan;
  }

  Tembolok(Context c, SharedPreferences data) {
    this.data = data;
    jaringan = c.getSystemService(ConnectivityManager.class);
    pabrik =
        new CacheDataSource.Factory()
            .setCache(buka(c))
            .setUpstreamDataSourceFactory(
                new DefaultHttpDataSource.Factory()
                    .setUserAgent("Havana/" + BuildConfig.VERSION_NAME + "")
                    .setConnectTimeoutMs(10000)
                    .setReadTimeoutMs(20000))
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR);
  }

  DefaultMediaSourceFactory sumber(Context c) {
    return new DefaultMediaSourceFactory(
        new ResolvingDataSource.Factory(
            new DefaultDataSource.Factory(c, pabrik),
            spesifikasi -> {
              String alamat = spesifikasi.uri.toString();
              var lokal = Unduhan.lokal(c, alamat);
              if (lokal != null) return spesifikasi.withUri(lokal);
              if (!AudioYouTube.sumber(alamat)) return spesifikasi;
              boolean hemat = "hemat".equals(data.getString("jaringan", "otomatis"));
              var aliran = AudioYouTube.aliran(alamat, hemat);
              return spesifikasi
                  .buildUpon()
                  .setUri(aliran.lokasi())
                  .setKey(alamat + "#" + aliran.kode())
                  .build();
            }));
  }

  boolean diizinkan(String alamat) {
    if (!alamat.startsWith("https://")) return true;
    var koneksi = jaringan.getNetworkCapabilities(jaringan.getActiveNetwork());
    return Aturan.muatAwal(
        data.getString("jaringan", "otomatis"),
        koneksi != null
            && koneksi.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            && !jaringan.isActiveNetworkMetered());
  }

  void siapkan(String alamat) {
    if (!alamat.startsWith("https://")
        || AudioYouTube.sumber(alamat)
        || !diizinkan(alamat)
        || alamat.contains(".m3u8")
        || alamat.contains(".mpd")) alamat = "";
    if (tujuan.equals(alamat)) return;
    tujuan = alamat;
    if (penulis != null) penulis.cancel();
    if (alamat.isEmpty()) return;
    var spesifikasi = new DataSpec.Builder().setUri(alamat).setLength(262144).build();
    penulis = new CacheWriter(pabrik.createDataSource(), spesifikasi, null, null);
    CacheWriter aktif = penulis;
    tugas.execute(
        () -> {
          try {
            aktif.cache();
          } catch (IOException diabaikan) {
            /* Pemutar dapat mencoba lagi saat lagu dipilih. */
          }
        });
  }

  void tutup() {
    if (penulis != null) penulis.cancel();
    tugas.shutdownNow();
  }
}
