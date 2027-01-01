package id.hairift.havana;

import android.content.SharedPreferences;
import android.media.audiofx.*;
import android.widget.*;

final class Penguat {
  private BassBoost bas;
  private LoudnessEnhancer volume;
  private final SharedPreferences data;

  Penguat(int id, SharedPreferences data) {
    this.data = data;
    try {
      bas = new BassBoost(0, id);
      bas.setStrength((short) data.getInt("bas", 0));
      bas.setEnabled(data.getInt("bas", 0) > 0);
    } catch (RuntimeException gagal) {
      if (bas != null) bas.release();
      bas = null;
    }
    try {
      volume = new LoudnessEnhancer(id);
      volume.setTargetGain(data.getInt("penguat", 0));
      volume.setEnabled(data.getInt("penguat", 0) > 0);
    } catch (RuntimeException gagal) {
      if (volume != null) volume.release();
      volume = null;
    }
  }

  void kontrol(Layar layar, LinearLayout wadah) {
    for (String nama : new String[] {"bas", "penguat"}) {
      boolean bass = nama.equals("bas");
      if ((bass && bas == null) || (!bass && volume == null)) continue;
      var label = new TextView(layar);
      var bilah = new SeekBar(layar);
      bilah.setMax(bass ? 1000 : 600);
      bilah.setProgress(data.getInt(nama, 0));
      String awal = bass ? "Bass Boost" : "Loudness";
      label.setText(awal + " · " + bilah.getProgress() / 10 + (bass ? "%" : " × 0.1 dB"));
      bilah.setOnSeekBarChangeListener(
          new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar v) {}

            public void onStopTrackingTouch(SeekBar v) {}

            public void onProgressChanged(SeekBar v, int nilai, boolean pengguna) {
              try {
                if (bass && bas != null) {
                  bas.setStrength((short) nilai);
                  bas.setEnabled(nilai > 0);
                } else if (!bass && volume != null) {
                  volume.setTargetGain(nilai);
                  volume.setEnabled(nilai > 0);
                } else return;
                data.edit().putInt(nama, nilai).apply();
                label.setText(awal + " · " + (bass ? nilai / 10 + "%" : nilai / 100f + " dB"));
              } catch (RuntimeException gagal) {
                v.setEnabled(false);
                layar.pesan(layar.s(R.string.gagal));
              }
            }
          });
      wadah.addView(label);
      wadah.addView(bilah, -1, layar.dp(42));
    }
  }

  void lepas() {
    if (bas != null) bas.release();
    if (volume != null) volume.release();
    bas = null;
    volume = null;
  }
}
