package id.hairift.havana;

import android.net.Uri;
import androidx.media3.common.*;
import org.json.*;

record Lagu(
    String alamat,
    String judul,
    String artis,
    String album,
    String gambar,
    long durasi,
    String genre,
    String format) {
  Lagu(String alamat, String judul, String artis, String album, String gambar, long durasi) {
    this(alamat, judul, artis, album, gambar, durasi, "", "[]");
  }

  MediaItem media(android.content.Context c) {
    String sumber = c.getSharedPreferences("unduhan", 0).getString("berkas:" + alamat, alamat);
    if (sumber.equals(alamat)
        && alamat.startsWith("https://")
        && !AudioYouTube.sumber(alamat)
        && !format.equals("[]")
        && "hemat".equals(c.getSharedPreferences("pustaka", 0).getString("jaringan", "otomatis"))) {
      var pilihan = Unduhan.format(this, "");
      if (!pilihan.isEmpty()) sumber = Unduhan.berdasarkanUkuran(pilihan, true).alamat();
    }
    return mediaDari(sumber);
  }

  MediaItem mediaDari(String sumber) {
    var info = new MediaMetadata.Builder().setTitle(judul).setArtist(artis).setAlbumTitle(album);
    if (!gambar.isEmpty()) info.setArtworkUri(Uri.parse(gambar));
    return new MediaItem.Builder()
        .setMediaId(alamat)
        .setUri(sumber)
        .setMediaMetadata(info.build())
        .build();
  }

  JSONArray simpan() {
    return new JSONArray()
        .put(alamat)
        .put(judul)
        .put(artis)
        .put(album)
        .put(gambar)
        .put(durasi)
        .put(genre)
        .put(format);
  }

  static Lagu baca(JSONArray data) throws JSONException {
    String uri = data.getString(0);
    if (!uri.startsWith("content://") && !uri.startsWith("https://"))
      throw new JSONException("URI");
    String sampul = data.getString(4);
    if (!sampul.startsWith("content://media/") && !sampul.startsWith("https://")) sampul = "";
    return new Lagu(
        uri,
        data.getString(1),
        data.getString(2),
        data.getString(3),
        sampul,
        Math.max(0, data.getLong(5)),
        data.optString(6, ""),
        data.optString(7, "[]"));
  }
}
