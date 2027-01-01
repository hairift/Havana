package id.hairift.havana;

import android.content.*;
import android.media.audiofx.Equalizer;
import android.os.*;
import androidx.media3.common.*;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.session.*;

@androidx.annotation.OptIn(markerClass = androidx.media3.common.util.UnstableApi.class)
public final class Pemutar extends MediaSessionService implements Player.Listener {
  private ExoPlayer mesin;
  private Tembolok cache;
  private Transisi transisi;
  private long cekAwal;
  private MediaSession sesi;
  private Pustaka pustaka;
  private final Handler jam = new Handler(Looper.getMainLooper());
  private String aktif = "";
  private long sejak, total;
  private long simpanTerakhir;
  static Equalizer efek;
  static Penguat penguat;

  @Override
  public void onCreate() {
    super.onCreate();
    pustaka = new Pustaka(this);
    cache = new Tembolok(this, pustaka.data);
    mesin =
        new ExoPlayer.Builder(this)
            .setMediaSourceFactory(cache.sumber(this))
            .setAudioAttributes(AudioAttributes.DEFAULT, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build();
    transisi = new Transisi(this, mesin, cache);
    mesin.addListener(this);
    sesi = new MediaSession.Builder(this, mesin).build();
    jam.post(this::periksa);
  }

  @Override
  public MediaSession onGetSession(MediaSession.ControllerInfo info) {
    return info.getUid() == android.os.Process.myUid() || info.isTrusted() ? sesi : null;
  }

  @Override
  public void onPositionDiscontinuity(
      Player.PositionInfo sebelum, Player.PositionInfo sesudah, int alasan) {
    if (alasan == Player.DISCONTINUITY_REASON_SEEK) transisi.bergeser();
  }

  private void hitung() {
    if (sejak != 0) total += SystemClock.elapsedRealtime() - sejak;
    sejak = mesin.isPlaying() ? SystemClock.elapsedRealtime() : 0;
  }

  private void simpanPosisi() {
    var item = mesin.getCurrentMediaItem();
    if (item != null)
      pustaka
          .data
          .edit()
          .putString("posisiId", item.mediaId)
          .putLong("posisi", Math.max(0, mesin.getCurrentPosition()))
          .apply();
  }

  @Override
  public void onTimelineChanged(Timeline garis, int alasan) {
    if (alasan != Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) return;
    var alamat = new java.util.ArrayList<String>();
    for (int i = 0; i < mesin.getMediaItemCount(); i++) alamat.add(mesin.getMediaItemAt(i).mediaId);
    pustaka.ubah("antrean", alamat);
  }

  private void rekam() {
    hitung();
    if (!aktif.isEmpty()) pustaka.catat(aktif, total);
    total = 0;
  }

  @Override
  public void onMediaItemTransition(MediaItem lagu, int alasan) {
    transisi.pindah(alasan);
    rekam();
    aktif = lagu == null ? "" : lagu.mediaId;
    pustaka.data.edit().putString("terakhir", aktif).apply();
    Widget.segarkan(this, mesin);
  }

  @Override
  public void onIsPlayingChanged(boolean jalan) {
    hitung();
    if (!jalan) {
      if (!mesin.getPlayWhenReady()) transisi.batal();
      rekam();
      simpanPosisi();
    }
    Widget.segarkan(this, mesin);
  }

  @Override
  public void onAudioSessionIdChanged(int id) {
    if (penguat != null) {
      penguat.lepas();
      penguat = null;
    }
    if (efek != null) efek.release();
    efek = null;
    try {
      penguat = new Penguat(id, pustaka.data);
      efek = new Equalizer(0, id);
      for (short i = 0; i < efek.getNumberOfBands(); i++)
        efek.setBandLevel(i, (short) pustaka.data.getInt("eq" + i, 0));
      efek.setEnabled(pustaka.data.getBoolean("equalizer", true));
    } catch (RuntimeException diabaikan) {
      /* Beberapa perangkat tidak menyediakan efek audio. */
    }
  }

  @Override
  public void onPlayWhenReadyChanged(boolean putar, int alasan) {
    if (!putar) transisi.batal();
    if (!putar && alasan == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) {
      pustaka.data.edit().remove("tidur").apply();
      mesin.setPauseAtEndOfMediaItems(false);
      mesin.setVolume(1);
    }
  }

  @Override
  public void onPlaybackStateChanged(int keadaan) {
    if (keadaan != Player.STATE_ENDED
        || !mesin.getPlayWhenReady()
        || !pustaka.data.getBoolean("radio", false)
        || pustaka.data.getLong("tidur", 0) == -1) return;
    var sumber = new Pustaka(this);
    var lagu = new java.util.ArrayList<>(sumber.koleksi.values());
    if (lagu.size() < 2) return;
    lagu.removeIf(l -> l.alamat().equals(aktif));
    java.util.Collections.shuffle(lagu);
    var data = new Ringkasan(sumber, 0);
    var sebelumnya = sumber.koleksi.get(aktif);
    lagu.sort(
        java.util.Comparator.comparingInt(
            l -> {
              int nilai = data.terbaru.contains(l.alamat()) ? 5 : 0;
              if (sebelumnya != null && sebelumnya.artis().equals(l.artis())) nilai -= 3;
              if (data.artis.containsKey(l.artis())) nilai--;
              return nilai;
            }));
    mesin.setMediaItems(
        lagu.stream()
            .limit(25)
            .map(laguMedia -> laguMedia.media(this))
            .collect(java.util.stream.Collectors.toList()));
    mesin.prepare();
    mesin.play();
  }

  private void periksa() {
    long batas = pustaka.data.getLong("tidur", 0);
    mesin.setPauseAtEndOfMediaItems(batas == -1);
    long sisa =
        batas == -1
            ? mesin.getDuration() - mesin.getCurrentPosition()
            : batas - System.currentTimeMillis();
    if (batas != 0 && (batas > 0 || mesin.getDuration() > 0)) {
      transisi.batal();
      if (sisa <= 0 && batas > 0) {
        mesin.pause();
        pustaka.data.edit().remove("tidur").apply();
        mesin.setVolume(1);
      } else mesin.setVolume(Aturan.pudar(sisa));
    } else if (!transisi.proses(pustaka.data.getInt("transisi", 0))) mesin.setVolume(1);
    if (SystemClock.elapsedRealtime() > cekAwal) {
      int indeks = mesin.getNextMediaItemIndex();
      cache.siapkan(mesin.isPlaying() && indeks >= 0 ? mesin.getMediaItemAt(indeks).mediaId : "");
      cekAwal = SystemClock.elapsedRealtime() + 1500;
    }
    mesin.setSkipSilenceEnabled(pustaka.data.getBoolean("hening", false));
    if (mesin.isPlaying() && SystemClock.elapsedRealtime() - simpanTerakhir >= 5000) {
      simpanTerakhir = SystemClock.elapsedRealtime();
      simpanPosisi();
      Widget.segarkan(this, mesin);
    }
    jam.postDelayed(this::periksa, transisi.aktif() || batas != 0 && sisa < 11000 ? 60 : 400);
  }

  @Override
  public void onDestroy() {
    simpanPosisi();
    rekam();
    jam.removeCallbacksAndMessages(null);
    transisi.batal();
    cache.tutup();
    mesin.removeListener(this);
    sesi.release();
    mesin.release();
    if (penguat != null) {
      penguat.lepas();
      penguat = null;
    }
    if (efek != null) efek.release();
    efek = null;
    super.onDestroy();
  }
}
