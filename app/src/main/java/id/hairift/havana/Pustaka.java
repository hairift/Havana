package id.hairift.havana;

import android.content.*;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.provider.MediaStore.Audio.Media;
import java.util.*;
import org.json.*;

final class Pustaka {
  final SharedPreferences data;
  final Map<String, Lagu> koleksi = new LinkedHashMap<>();
  private final Context konteks;

  Pustaka(Context konteks) {
    this.konteks = konteks.getApplicationContext();
    data = konteks.getSharedPreferences("pustaka", 0);
    try {
      tambah(new JSONArray(data.getString("lagu", "[]")));
    } catch (JSONException diabaikan) {
      koleksi.clear();
    }
  }

  void tambah(JSONArray daftar) throws JSONException {
    var hasil = new ArrayList<Lagu>();
    for (int i = 0; i < daftar.length(); i++) hasil.add(Lagu.baca(daftar.getJSONArray(i)));
    for (Lagu lagu : hasil) koleksi.put(lagu.alamat(), lagu);
  }

  void simpan() {
    var daftar = new JSONArray();
    for (Lagu lagu : koleksi.values()) daftar.put(lagu.simpan());
    data.edit().putString("lagu", daftar.toString()).apply();
  }

  List<Lagu> pindai() {
    var hasil = new ArrayList<Lagu>();
    Uri sumber = Media.EXTERNAL_CONTENT_URI;
    String[] kolom = android.os.Build.VERSION.SDK_INT>=30 ? new String[]{Media._ID, Media.TITLE, Media.ARTIST, Media.ALBUM, Media.ALBUM_ID, Media.DURATION,"genre"}:new String[]{
      Media._ID, Media.TITLE, Media.ARTIST, Media.ALBUM, Media.ALBUM_ID, Media.DURATION
    };
    try (var k =
        konteks
            .getContentResolver()
            .query(sumber, kolom, Media.IS_MUSIC + "!=0", null, Media.DATE_ADDED + " DESC")) {
      if (k == null) throw new IllegalStateException();
      while (k.moveToNext()) {
        hasil.add(
            new Lagu(
                ContentUris.withAppendedId(sumber, k.getLong(0)).toString(),
                k.getString(1),
                Objects.toString(k.getString(2), ""),
                Objects.toString(k.getString(3), ""),
                "content://media/external/audio/albumart/" + k.getLong(4),
                k.getLong(5),k.getColumnCount()>6?Objects.toString(k.getString(6),""):"","[]"));
      }
    }
    return hasil;
  }

  Lagu baca(Uri uri) throws Exception {
    var pembaca = new MediaMetadataRetriever();
    try {
      pembaca.setDataSource(konteks, uri);
      return new Lagu(
          uri.toString(),
          Objects.toString(pembaca.extractMetadata(7), uri.getLastPathSegment()),
          Objects.toString(pembaca.extractMetadata(2), ""),
          Objects.toString(pembaca.extractMetadata(1), ""),
          "",
          Long.parseLong(pembaca.extractMetadata(9)),Objects.toString(pembaca.extractMetadata(6),""),"[]");
    } finally {
      pembaca.release();
    }
  }

  List<String> daftar(String kunci) {
    List<String> isi = new ArrayList<>();
    try {
      var json = new JSONArray(data.getString(kunci, "[]"));
      for (int i = 0; i < json.length(); i++) isi.add(json.getString(i));
    } catch (JSONException diabaikan) {
      return new ArrayList<>();
    }
    return isi;
  }

  void ubah(String kunci, List<String> isi) {
    data.edit().putString(kunci, new JSONArray(isi).toString()).apply();
  }

  void balik(String kunci, String id) {
    var isi = daftar(kunci);
    if (!isi.remove(id)) isi.add(0, id);
    ubah(kunci, isi);
  }

  List<Lagu> ambil(List<String> id) {
    var hasil = new ArrayList<Lagu>();
    for (String alamat : id) if (koleksi.containsKey(alamat)) hasil.add(koleksi.get(alamat));
    return hasil;
  }

  void catat(String id, long milidetik) {
    if (milidetik < 1000) return;
    var riwayat = daftar("riwayat");
    riwayat.add(0, System.currentTimeMillis() + "|" + milidetik + "|" + id);
    ubah("riwayat", riwayat.subList(0, Math.min(riwayat.size(), 10000)));
  }

  void cocokkan(String kunci){
     List<String> sumber=daftar("luar:"+kunci);
     if(sumber.isEmpty())return;
     var cocok=new ArrayList<String>();
     for(String teks:sumber)try{
       var entri=Penyedia.Entri.baca(teks);
       for(var lagu:koleksi.values()) if(Aturan.cocok(lagu.judul(),lagu.artis(),entri.judul(),entri.artis())){
         cocok.add(lagu.alamat());break;
       }
     }catch(JSONException diabaikan){ /* Lewati metadata yang tidak lengkap. */ }
     ubah(kunci,cocok);
   }
   private boolean dicadangkan(String nama) {
    return nama.equals("lagu")
        || nama.equals("suka")
        || nama.equals("daftar")
        || nama.startsWith("p:") || nama.startsWith("luar:p:") || nama.equals("cari") || nama.equals("arsip")
        || nama.equals("riwayat")
        || nama.equals("tema")
        || nama.equals("mode")
        || nama.startsWith("lrc:");
  }

  String cadangan() throws JSONException {
    JSONObject hasil = new JSONObject();
    for (var entri : data.getAll().entrySet())
      if (dicadangkan(entri.getKey())) hasil.put(entri.getKey(), entri.getValue());
    return hasil.toString();
  }

  void pulihkan(String isi) throws JSONException {
    var json = new JSONObject(isi);
    var lagu = new JSONArray(json.getString("lagu"));
    var editor =
        data.edit().remove("terakhir").remove("tidur").remove("antrean").remove("posisiId");
    for (String nama : data.getAll().keySet()) if (dicadangkan(nama)) editor.remove(nama);
    for (var it = json.keys(); it.hasNext(); ) {
      String nama = it.next();
      if (dicadangkan(nama)) {
        String nilai = json.getString(nama);
        if (nama.startsWith("lrc:") && (nilai.length() > 65536 || Lirik.baca(nilai).size() > 500))
          throw new JSONException("LRC");
        if (nama.equals("riwayat")) {
          var baris = new JSONArray(nilai);
          for (int i = 0; i < baris.length(); i++)
            if (!baris.getString(i).matches("[0-9]{1,13}\\|[0-9]{1,10}\\|.+"))
              throw new JSONException("riwayat");
        }
        editor.putString(nama, nilai);
      }
    }
    for (int i = 0; i < lagu.length(); i++) Lagu.baca(lagu.getJSONArray(i));
    koleksi.clear();
    tambah(lagu);
    editor.putBoolean("mulai", true).apply();
  }
}
