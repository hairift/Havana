package id.hairift.havana;

import android.content.Context;
import androidx.media3.common.*;
import androidx.media3.exoplayer.ExoPlayer;

@androidx.annotation.OptIn(markerClass = androidx.media3.common.util.UnstableApi.class)
final class Transisi {
  private final ExoPlayer utama;
  private final Context konteks;
  private final Tembolok cache;
  private ExoPlayer kedua;
  private int indeks = -1;
  private boolean serah;
  private long batas;

  Transisi(Context konteks, ExoPlayer utama, Tembolok cache) {
    this.konteks = konteks;
    this.utama = utama;
    this.cache = cache;
  }

  void batal() {
    if (kedua != null) {
      kedua.release();
      kedua = null;
      utama.setVolume(1);
    }
    indeks = -1;
    serah = false;
  }

  void pindah(int alasan) {
    if (kedua == null) return;
    if (alasan != Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
        || utama.getCurrentMediaItemIndex() != indeks
        || !kedua.isPlaying()) {
      batal();
      return;
    }
    // Pertahankan suara lagu berikut sampai dekoder utama siap pada posisi yang sama.
    serah = true;
    batas = android.os.SystemClock.elapsedRealtime() + 1200;
    utama.setVolume(0);
    utama.seekTo(kedua.getCurrentPosition());
  }

  void bergeser() {
    if (!serah) batal();
  }

  boolean proses(int detik) {
    long sisa = utama.getDuration() - utama.getCurrentPosition();
    if (detik <= 0
        || !utama.getPlayWhenReady()
        || utama.getPlaybackSuppressionReason() != 0
        || utama.getRepeatMode() == Player.REPEAT_MODE_ONE) {
      batal();
      return false;
    }
    if (serah) {
      if (utama.isPlaying() || android.os.SystemClock.elapsedRealtime() > batas) {
        batal();
        return false;
      }
      return true;
    }
    int berikut = utama.getNextMediaItemIndex();
    long rentang = Math.min(detik * 1000L, utama.getDuration() / 2);
    if (berikut < 0
        || berikut == utama.getCurrentMediaItemIndex()
        || !utama.isPlaying()
        || rentang <= 0
        || sisa > rentang + 2500
        || utama.getVideoSize().width > 0) {
      batal();
      return false;
    }
    var item = utama.getMediaItemAt(berikut);
    if (!cache.diizinkan(item.mediaId)) {
      batal();
      return false;
    }
    if (berikut != indeks || kedua == null || !item.equals(kedua.getCurrentMediaItem())) {
      batal();
      indeks = berikut;
      kedua =
          new ExoPlayer.Builder(konteks)
              .setMediaSourceFactory(cache.sumber(konteks))
              .setAudioAttributes(AudioAttributes.DEFAULT, false)
              .build();
      kedua.setVolume(0);
      kedua.setMediaItem(item);
      kedua.prepare();
    }
    if (kedua.getPlaybackState() != Player.STATE_READY
        || sisa > rentang
        || kedua.getDuration() <= rentang) {
      if (kedua.getPlayWhenReady()) batal();
      return false;
    }
    kedua.setPlaybackParameters(utama.getPlaybackParameters());
    if (!kedua.getPlayWhenReady()) kedua.play();
    float nilai = Aturan.campuran(sisa, rentang);
    kedua.setVolume((float) Math.sqrt(nilai));
    utama.setVolume((float) Math.sqrt(1 - nilai));
    return true;
  }

  boolean aktif() {
    return kedua != null;
  }
}
