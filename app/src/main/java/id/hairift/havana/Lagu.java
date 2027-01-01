package id.hairift.havana;

import android.net.Uri;
import androidx.media3.common.*;
import org.json.*;

record Lagu(String alamat, String judul, String artis, String album, String gambar, long durasi) {
  MediaItem media() {
    var info = new MediaMetadata.Builder().setTitle(judul).setArtist(artis).setAlbumTitle(album);
    if (!gambar.isEmpty()) info.setArtworkUri(Uri.parse(gambar));
    return new MediaItem.Builder()
        .setMediaId(alamat)
        .setUri(alamat)
        .setMediaMetadata(info.build())
        .build();
  }

  JSONArray simpan() {
    return new JSONArray().put(alamat).put(judul).put(artis).put(album).put(gambar).put(durasi);
  }

  static Lagu baca(JSONArray data) throws JSONException {
    String uri = data.getString(0);
    if (!uri.startsWith("content://") && !uri.startsWith("https://"))
      throw new JSONException("URI");
    String sampul = data.getString(4);
    if (!sampul.startsWith("content://media/") && !sampul.startsWith("https://")) sampul = "";
    return new Lagu(
        uri, data.getString(1), data.getString(2), data.getString(3), sampul, data.getLong(5));
  }
}
