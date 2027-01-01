package id.hairift.havana;

import android.content.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.text.*;
import androidx.core.content.FileProvider;
import java.io.*;

final class Kartu {
  private Kartu() {}

  static void bagikan(Layar layar, String kutipan, String sumber, Drawable gambar) {
    Bitmap hasil = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888);
    Canvas kanvas = new Canvas(hasil);
    kanvas.drawColor(layar.latar);
    TextPaint tinta = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    tinta.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    tinta.setColor(layar.aksen);
    tinta.setTextSize(46);
    kanvas.drawText("Havana", 80, 115, tinta);
    if (gambar != null) {
      Rect asal = new Rect(gambar.getBounds());
      kanvas.save();
      Path batas = new Path();
      batas.addRoundRect(new RectF(80, 190, 600, 710), 44, 44, Path.Direction.CW);
      kanvas.clipPath(batas);
      gambar.setBounds(80, 190, 600, 710);
      gambar.draw(kanvas);
      gambar.setBounds(asal);
      kanvas.restore();
    }
    tinta.setColor(layar.teks);
    tinta.setTextSize(gambar == null ? 68 : 78);
    var baris =
        StaticLayout.Builder.obtain(kutipan, 0, kutipan.length(), tinta, 920)
            .setMaxLines(gambar == null ? 10 : 3)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build();
    kanvas.save();
    kanvas.translate(80, gambar == null ? 235 : 785);
    baris.draw(kanvas);
    kanvas.restore();
    tinta.setColor(layar.aksen);
    tinta.setTextSize(40);
    kanvas.drawText(
        TextUtils.ellipsize(sumber, tinta, 920, TextUtils.TruncateAt.END).toString(),
        80,
        1240,
        tinta);
    File folder = new File(layar.getCacheDir(), "kartu");
    folder.mkdirs();
    File tujuan = new File(folder, "Havana-" + System.currentTimeMillis() + ".png");
    try (var aliran = new FileOutputStream(tujuan)) {
      hasil.compress(Bitmap.CompressFormat.PNG, 100, aliran);
      var uri = FileProvider.getUriForFile(layar, layar.getPackageName() + ".kartu", tujuan);
      Intent kirim =
          new Intent(Intent.ACTION_SEND)
              .setType("image/png")
              .putExtra(Intent.EXTRA_STREAM, uri)
              .putExtra(Intent.EXTRA_TEXT, kutipan + "\n" + sumber)
              .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
      layar.startActivity(Intent.createChooser(kirim, layar.s(R.string.bagikan)));
    } catch (IOException | ActivityNotFoundException gagal) {
      layar.pesan(layar.s(R.string.gagal));
    } finally {
      hasil.recycle();
    }
  }
}
