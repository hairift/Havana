package id.hairift.havana;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.view.View;
import android.widget.RemoteViews;
import androidx.core.content.ContextCompat;
import androidx.media3.common.Player;
import androidx.media3.session.*;

public class Widget extends AppWidgetProvider {
  public static class Ringkas extends Widget {}

  public static class Lebar extends Widget {}

  public static class Acak extends Widget {}

  public static class Favorit extends Widget {}

  static final Class<?>[] jenis = {Ringkas.class, Lebar.class, Acak.class, Favorit.class};

  @Override
  public void onUpdate(Context c, AppWidgetManager pengelola, int[] id) {
    segarkan(c, null);
  }

  static void segarkan(Context c, Player mesin) {
    var pengelola = AppWidgetManager.getInstance(c);
    for (int i = 0; i < jenis.length; i++) {
      var komponen = new ComponentName(c, jenis[i]);
      if (pengelola.getAppWidgetIds(komponen).length == 0) continue;
      var tampilan = new RemoteViews(c.getPackageName(), R.layout.widget);
      boolean jalan = mesin != null && mesin.isPlaying();
      CharSequence nama =
          i == 2
              ? c.getString(R.string.acak)
              : i == 3
                  ? c.getString(R.string.suka)
                  : mesin == null || mesin.getCurrentMediaItem() == null
                      ? "Havana"
                      : mesin.getMediaMetadata().title;
      if (mesin != null && i == 1 && mesin.getMediaMetadata().artist != null)
        nama = nama + "\n" + mesin.getMediaMetadata().artist;
      tampilan.setTextViewText(R.id.nama, nama);
      int aksen = c.getSharedPreferences("pustaka", 0).getInt("aksenWidget", 0xffcef583);
      if (androidx.core.graphics.ColorUtils.calculateContrast(aksen, 0xff222329) < 3)
        aksen = androidx.core.graphics.ColorUtils.blendARGB(aksen, 0xffffffff, .65f);
      for (int tombol : new int[] {R.id.putar, R.id.lalu, R.id.lanjut})
        tampilan.setInt(tombol, "setColorFilter", aksen);
      tampilan.setContentDescription(
          R.id.putar, c.getString(jalan && i < 2 ? R.string.jeda : R.string.putar));
      tampilan.setViewVisibility(R.id.progres, i == 1 ? View.VISIBLE : View.GONE);
      if (mesin != null && mesin.getDuration() > 0)
        tampilan.setProgressBar(
            R.id.progres,
            100,
            (int) (100 * mesin.getCurrentPosition() / mesin.getDuration()),
            false);
      tampilan.setImageViewResource(
          R.id.putar, jalan && i < 2 ? R.drawable.jeda : R.drawable.putar);
      int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
      tampilan.setOnClickPendingIntent(
          R.id.nama, PendingIntent.getActivity(c, 0, new Intent(c, Utama.class), flags));
      for (int id : new int[] {R.id.lalu, R.id.putar, R.id.lanjut}) {
        if (i >= 2 && id != R.id.putar) tampilan.setViewVisibility(id, View.GONE);
        Intent aksi = new Intent(c, jenis[i]).setAction("id.hairift.KONTROL").putExtra("aksi", id);
        tampilan.setOnClickPendingIntent(id, PendingIntent.getBroadcast(c, id, aksi, flags));
      }
      pengelola.updateAppWidget(komponen, tampilan);
    }
  }

  @Override
  public void onReceive(Context penerima, Intent intent) {
    super.onReceive(penerima, intent);
    // Android melarang koneksi layanan melalui konteks BroadcastReceiver.
    Context c = penerima.getApplicationContext();
    if (!"id.hairift.KONTROL".equals(intent.getAction())) return;
    var tugas = goAsync();
    var koneksi =
        new MediaController.Builder(c, new SessionToken(c, new ComponentName(c, Pemutar.class)))
            .buildAsync();
    koneksi.addListener(
        () -> {
          try {
            var mesin = koneksi.get();
            int aksi = intent.getIntExtra("aksi", 0);
            if (this instanceof Acak || this instanceof Favorit || mesin.getMediaItemCount() == 0) {
              var pustaka = new Pustaka(c);
              var daftar =
                  this instanceof Favorit
                      ? pustaka.ambil(pustaka.daftar("suka"))
                      : new java.util.ArrayList<>(pustaka.koleksi.values());
              if (this instanceof Acak) java.util.Collections.shuffle(daftar);
              boolean kembali = !(this instanceof Acak || this instanceof Favorit);
              if (kembali && !pustaka.daftar("antrean").isEmpty())
                daftar = pustaka.ambil(pustaka.daftar("antrean"));
              if (daftar.isEmpty()) return;
              mesin.setMediaItems(
                  daftar.stream()
                      .map(laguMedia -> laguMedia.media(c))
                      .collect(java.util.stream.Collectors.toList()));
              if (kembali) {
                var akhir = pustaka.koleksi.get(pustaka.data.getString("posisiId", ""));
                int indeks = daftar.indexOf(akhir);
                if (indeks >= 0) mesin.seekTo(indeks, pustaka.data.getLong("posisi", 0));
                if (aksi == R.id.lalu) mesin.seekToPrevious();
                if (aksi == R.id.lanjut) mesin.seekToNext();
              }
              mesin.prepare();
              mesin.play();
            } else if (aksi == R.id.lalu) mesin.seekToPrevious();
            else if (aksi == R.id.lanjut) mesin.seekToNext();
            else if (mesin.isPlaying()) mesin.pause();
            else {
              mesin.prepare();
              mesin.play();
            }
          } catch (Exception gagal) {
            android.util.Log.w("Havana", "Widget", gagal);
          } finally {
            MediaController.releaseFuture(koneksi);
            tugas.finish();
          }
        },
        ContextCompat.getMainExecutor(c));
  }
}
