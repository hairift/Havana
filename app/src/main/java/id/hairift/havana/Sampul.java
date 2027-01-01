package id.hairift.havana;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Ilustrasi untuk rekaman tanpa gambar album. Warna tetap sama setiap kali dibuka. */
final class Sampul extends Drawable {
  private final int benih;
  private final Paint tinta = new Paint(Paint.ANTI_ALIAS_FLAG);
  private static final int[][] PALET = {
    {0xff26372f, 0xffa4dc99, 0xffefc457}, {0xff482743, 0xffe49cb8, 0xffffba78},
    {0xff17295c, 0xff8aaffe, 0xffe5f196}, {0xff72352e, 0xfffc844f, 0xffffe3ac},
    {0xff212a48, 0xffb29afb, 0xfffb7c67}, {0xff005857, 0xff85dbcd, 0xffffd2b2}
  };

  Sampul(String nama) {
    benih = nama.hashCode() & Integer.MAX_VALUE;
  }

  @Override
  public void draw(Canvas kanvas) {
    var area = getBounds();
    int[] warna = PALET[benih % PALET.length];
    kanvas.save();
    kanvas.translate(area.left, area.top);
    kanvas.scale(area.width() / 300f, area.height() / 300f);
    kanvas.drawColor(warna[0]);
    tinta.setColor(warna[2]);
    kanvas.drawCircle(85 + benih % 131, 104, 66, tinta);
    for (int i = 0; i < 25; i++) {
      Path garis = new Path();
      float y = 117 + i * 9;
      garis.moveTo(-8, y);
      garis.cubicTo(98, y - 105 + benih % 108, 192, y + 118 - i * 6, 308, y - 34);
      garis.lineTo(308, 340);
      garis.lineTo(-8, 340);
      tinta.setColor(i % 2 == 0 ? warna[1] : warna[0]);
      kanvas.drawPath(garis, tinta);
    }
    kanvas.restore();
  }

  @Override
  public void setAlpha(int nilai) {
    tinta.setAlpha(nilai);
  }

  @Override
  public void setColorFilter(ColorFilter filter) {
    tinta.setColorFilter(filter);
  }

  @Override
  public int getOpacity() {
    return PixelFormat.OPAQUE;
  }

  @Override
  public int getIntrinsicWidth() {
    return 600;
  }

  @Override
  public int getIntrinsicHeight() {
    return 600;
  }
}
