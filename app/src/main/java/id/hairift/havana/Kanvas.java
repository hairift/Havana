package id.hairift.havana;

import android.graphics.Matrix;
import android.net.Uri;
import android.view.TextureView;
import android.widget.FrameLayout;
import androidx.media3.common.*;
import androidx.media3.exoplayer.ExoPlayer;

/** Klip sampul tanpa suara. Hanya satu dekoder aktif pada layar yang terlihat. */
final class Kanvas {
  private ExoPlayer klip;
  private TextureView gambar;
  private boolean terlihat;

  void tampil(FrameLayout bingkai, String alamat, boolean jalan) {
    tutup();
    if (alamat.isEmpty() || !alamat.startsWith("content://")) return;
    var konteks = bingkai.getContext();
    var lapisan = new TextureView(konteks);
    gambar = lapisan;
    lapisan.setAlpha(0);
    bingkai.addView(lapisan, -1, -1);
    var pemutar = new ExoPlayer.Builder(konteks).build();
    klip = pemutar;
    pemutar.setTrackSelectionParameters(
        pemutar
            .getTrackSelectionParameters()
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
            .build());
    pemutar.setVolume(0);
    pemutar.setRepeatMode(Player.REPEAT_MODE_ONE);
    pemutar.setVideoTextureView(lapisan);
    pemutar.addListener(
        new Player.Listener() {
          @Override
          public void onRenderedFirstFrame() {
            if (klip == pemutar) lapisan.setAlpha(1);
          }

          @Override
          public void onVideoSizeChanged(VideoSize resolusi) {
            if (resolusi.height <= 0 || resolusi.width <= 0) return;
            lapisan.post(
                () -> {
                  if (klip != pemutar) return;
                  float rasio = resolusi.width * resolusi.pixelWidthHeightRatio / resolusi.height;
                  Matrix potong = new Matrix();
                  potong.setScale(
                      Math.max(1, rasio),
                      Math.max(1, 1 / rasio),
                      lapisan.getWidth() / 2f,
                      lapisan.getHeight() / 2f);
                  lapisan.setTransform(potong);
                });
          }

          @Override
          public void onPlayerError(PlaybackException kesalahan) {
            if (klip == pemutar) {
              lapisan.setAlpha(0);
              lapisan.post(
                  () -> {
                    if (klip == pemutar) tutup();
                  });
            }
          }
        });
    pemutar.setMediaItem(MediaItem.fromUri(Uri.parse(alamat)));
    pemutar.prepare();
    ikuti(jalan);
  }

  void visibilitas(boolean aktif, boolean jalan) {
    terlihat = aktif;
    ikuti(jalan);
  }

  void ikuti(boolean jalan) {
    if (klip != null) klip.setPlayWhenReady(terlihat && jalan);
  }

  void tutup() {
    if (klip != null) klip.release();
    if (gambar != null && gambar.getParent() instanceof FrameLayout induk) induk.removeView(gambar);
    gambar = null;
    klip = null;
  }
}
