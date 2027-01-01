package id.hairift.havana;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.content.*;
import android.net.Uri;
import com.google.android.gms.auth.api.identity.*;
import com.google.android.gms.common.api.Scope;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;
import java.util.function.Consumer;
import org.json.JSONObject;

final class Akun {
  private static final String BALIK = "id.hairift.havana://oauth/spotify";
  static final int IZIN = 187, PILIH_AKUN = 188;
  private final Utama layar;
  private Consumer<String> lanjut;
  private String rahasia, status;
  private String daftarSpotify;
  private final Scope baca = new Scope("https://www.googleapis.com/auth/youtube.readonly");

  Akun(Utama layar) {
    this.layar = layar;
  }

  void gagal() {
    if (akunDipilih != null) layar.pustaka.data.edit().remove("akunGoogle").apply();
    akunDipilih = null;
    tujuanGoogle = null;
    lanjut = null;
    layar.pesan(layar.s(R.string.akses));
  }

  private String tujuanGoogle;

  void imporGoogle(String id) {
    tujuanGoogle = id;
    google(token -> sinkron(false, id, token));
  }

  void google(Consumer<String> berikut) {
    lanjut = berikut;
    String nama = layar.pref("akunGoogle", "");
    if (!nama.isEmpty()) {
      otorisasi(nama);
      return;
    }
    try {
      layar.startActivityForResult(
          AccountManager.newChooseAccountIntent(
              null, null, new String[] {"com.google"}, null, null, null, null),
          PILIH_AKUN);
    } catch (ActivityNotFoundException | SecurityException e) {
      gagal();
    }
  }

  private String akunDipilih;

  private void otorisasi(String nama) {
    akunDipilih = nama;
    var permintaan =
        AuthorizationRequest.builder()
            .setAccount(new Account(nama, "com.google"))
            .setRequestedScopes(Collections.singletonList(baca))
            .build();
    Identity.getAuthorizationClient(layar)
        .authorize(permintaan)
        .addOnSuccessListener(
            layar,
            hasil -> {
              try {
                if (hasil.hasResolution())
                  layar.startIntentSenderForResult(
                      hasil.getPendingIntent().getIntentSender(), IZIN, null, 0, 0, 0);
                else selesai(hasil.getAccessToken());
              } catch (Exception masalah) {
                gagal();
              }
            })
        .addOnFailureListener(layar, e -> gagal());
  }

  void hasil(int kode, Intent data) {
    if (kode != IZIN && kode != PILIH_AKUN) return;
    if (data == null) {
      akunDipilih = null;
      tujuanGoogle = null;
      lanjut = null;
      return;
    }
    if (kode == PILIH_AKUN) {
      String nama = data.getStringExtra(AccountManager.KEY_ACCOUNT_NAME);
      if (nama == null
          || nama.isEmpty()
          || !"com.google".equals(data.getStringExtra(AccountManager.KEY_ACCOUNT_TYPE))) gagal();
      else otorisasi(nama);
      return;
    }
    try {
      selesai(
          Identity.getAuthorizationClient(layar)
              .getAuthorizationResultFromIntent(data)
              .getAccessToken());
    } catch (Exception masalah) {
      gagal();
    }
  }

  private void selesai(String token) {
    var aksi = lanjut;
    tujuanGoogle = null;
    lanjut = null;
    if (token == null || aksi == null) {
      gagal();
      return;
    }
    if (akunDipilih != null) layar.pustaka.data.edit().putString("akunGoogle", akunDipilih).apply();
    akunDipilih = null;
    aksi.accept(token);
  }

  private String acak() {
    byte[] data = new byte[32];
    new SecureRandom().nextBytes(data);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(data);
  }

  void spotify(String daftar) {
    String klien = layar.pref("spotifyId", "");
    if (klien.isEmpty()) {
      layar.masukan(
          "Spotify Client ID",
          id -> {
            if (!id.matches("[a-zA-Z0-9]{32}")) {
              gagal();
              return;
            }
            layar.pustaka.data.edit().putString("spotifyId", id).apply();
            spotify(daftar);
          });
      return;
    }
    try {
      status = acak();
      rahasia = acak();
      daftarSpotify = daftar;
      String tantangan =
          Base64.getUrlEncoder()
              .withoutPadding()
              .encodeToString(
                  MessageDigest.getInstance("SHA-256")
                      .digest(rahasia.getBytes(StandardCharsets.US_ASCII)));
      Uri url =
          Uri.parse("https://accounts.spotify.com/authorize")
              .buildUpon()
              .appendQueryParameter("response_type", "code")
              .appendQueryParameter("client_id", klien)
              .appendQueryParameter("redirect_uri", BALIK)
              .appendQueryParameter("scope", "playlist-read-private playlist-read-collaborative")
              .appendQueryParameter("state", status)
              .appendQueryParameter("code_challenge", tantangan)
              .appendQueryParameter("code_challenge_method", "S256")
              .build();
      layar.startActivity(new Intent(Intent.ACTION_VIEW, url));
    } catch (Exception gagal) {
      gagal();
    }
  }

  void simpan(android.os.Bundle b) {
    b.putString("akunDipilih", akunDipilih);
    b.putString("tujuanGoogle", tujuanGoogle);
    if (status != null) {
      b.putString("oauthStatus", status);
      b.putString("oauthBukti", rahasia);
      b.putString("oauthDaftar", daftarSpotify);
    }
  }

  void pulih(android.os.Bundle b) {
    akunDipilih = b.getString("akunDipilih");
    tujuanGoogle = b.getString("tujuanGoogle");
    if (tujuanGoogle != null) {
      String id = tujuanGoogle;
      lanjut = token -> sinkron(false, id, token);
    }
    status = b.getString("oauthStatus");
    rahasia = b.getString("oauthBukti");
    daftarSpotify = b.getString("oauthDaftar");
  }

  boolean kembali(Uri uri) {
    if (uri == null || !"id.hairift.havana".equals(uri.getScheme())) return false;
    if (!uri.isHierarchical() || status == null || rahasia == null) {
      gagal();
      return true;
    }
    if (!BALIK.equals(uri.buildUpon().clearQuery().fragment(null).build().toString())
        || status == null
        || !status.equals(uri.getQueryParameter("state"))) return true;
    String kode = uri.getQueryParameter("code"), bukti = rahasia, id = daftarSpotify;
    status = rahasia = null;
    if (kode == null) {
      gagal();
      return true;
    }
    layar.jalankan(
        () -> {
          String respons =
              Jejaring.baca(
                  "https://accounts.spotify.com/api/token",
                  null,
                  "grant_type=authorization_code&code="
                      + Uri.encode(kode)
                      + "&client_id="
                      + Uri.encode(layar.pref("spotifyId", ""))
                      + "&redirect_uri="
                      + Uri.encode(BALIK)
                      + "&code_verifier="
                      + bukti);
          String token = new JSONObject(respons).getString("access_token");
          return () -> sinkron(true, id, token);
        });
    return true;
  }

  private String label(boolean spotify) {
    String nama = layar.pref(spotify ? "profilSpotify" : "profilGoogle", "");
    return (spotify ? "Spotify" : "YouTube")
        + " · "
        + layar.s(R.string.sinkron)
        + (nama.isEmpty() ? "" : " · " + nama);
  }

  void menu() {
    layar.pilih(
        layar.s(R.string.imporakun),
        new String[] {
          label(false),
          label(true),
          "URL · Spotify / YouTube",
          layar.s(R.string.putus),
          "Spotify JSON / YouTube CSV",
          "YouTube · Video",
          "YouTube · " + layar.s(R.string.koleksi)
        },
        i -> {
          if (i == 6) layar.pustakaYouTube();
          if (i == 0) imporGoogle("");
          if (i == 1) spotify("");
          if (i == 4) layar.buka(Berkas.ARSIP);
          if (i == 5)
            layar.masukan(
                "YouTube URL",
                alamat -> {
                  if (VideoResmi.id(Uri.parse(alamat)) != null) layar.tautan(alamat);
                  else gagal();
                });
          if (i == 2) layar.masukan("URL", this::tautan);
          if (i == 3) {
            status = rahasia = null;
            lanjut = null;
            tujuanGoogle = null;
            layar.pilih(
                layar.s(R.string.putus),
                new String[] {"Google", "Spotify"},
                j -> {
                  var editor = layar.pustaka.data.edit();
                  if (j == 0) editor.remove("profilGoogle").remove("akunGoogle");
                  else editor.remove("profilSpotify").remove("spotifyId");
                  editor.apply();
                  layar.tautan(
                      j == 0
                          ? "https://myaccount.google.com/connections"
                          : "https://www.spotify.com/account/apps/");
                });
          }
        });
  }

  void tautan(String alamat) {
    alamat = alamat.trim();
    if (alamat.matches("[a-zA-Z0-9]{22}")) {
      imporPublik(true, alamat);
      return;
    }
    if (alamat.matches("(PL|OLAK5uy_|RD|UU)[A-Za-z0-9_-]{10,140}")) {
      imporPublik(false, alamat);
      return;
    }
    Uri uri = Uri.parse(alamat);
    if (!uri.isHierarchical()) {
      gagal();
      return;
    }
    String host = uri.getHost();
    String kode = uri.getQueryParameter("list");
    if (kode == null && VideoResmi.id(uri) != null) {
      layar.tautan(alamat);
      return;
    }
    if ("open.spotify.com".equals(host)
        && uri.getPathSegments().contains("playlist")
        && uri.getLastPathSegment() != null
        && uri.getLastPathSegment().matches("[A-Za-z0-9]+"))
      imporPublik(true, uri.getLastPathSegment());
    else if (Arrays.asList("music.youtube.com", "www.youtube.com", "youtube.com", "youtu.be")
            .contains(host)
        && kode != null
        && kode.matches("[A-Za-z0-9_-]+")) imporPublik(false, kode);
    else gagal();
  }

  private void imporPublik(boolean spotify, String id) {
    if (spotify && id.length() != 22 || id.length() > 180) {
      gagal();
      return;
    }
    layar.pilih(
        spotify ? "Spotify" : "YouTube Music",
        new String[] {layar.s(R.string.publik), layar.s(R.string.hubungkan)},
        i -> {
          if (i == 1) {
            if (spotify) spotify(id);
            else imporGoogle(id);
            return;
          }
          layar.pesan(layar.s(R.string.imporakun) + " …");
          layar.jalankan(
              () -> {
                var hasil =
                    spotify
                        ? MusikPublik.spotify(
                            Jejaring.baca(
                                "https://open.spotify.com/embed/playlist/" + id, null, null),
                            id)
                        : MusikPublik.daftar(id);
                return () -> {
                  layar
                      .pustaka
                      .data
                      .edit()
                      .putString("asal:p:" + hasil.nama(), (spotify ? "s:" : "y:") + id)
                      .apply();
                  layar.terimaArsip(Collections.singletonList(hasil));
                };
              });
        });
  }

  void segarkanPublik(String kunci, String asal) {
    if (!asal.matches("[sy]:[A-Za-z0-9_-]{2,180}")) return;
    String id = asal.substring(2);
    layar.pesan(layar.s(R.string.sinkron) + " …");
    layar.jalankan(
        () -> {
          var hasil =
              asal.startsWith("s:")
                  ? MusikPublik.spotify(
                      Jejaring.baca("https://open.spotify.com/embed/playlist/" + id, null, null),
                      id)
                  : MusikPublik.daftar(id);
          return () -> {
            if (asal.equals(layar.pref("asal:" + kunci, "")))
              terima(
                  Collections.singletonList(new Penyedia.Daftar(kunci.substring(2), hasil.isi())));
          };
        });
  }

  void segarkanAkun(String sumber) {
    String id = Penyedia.idAkun(sumber);
    if (id.isEmpty()) gagal();
    else if (sumber.startsWith("sp:")) spotify(id);
    else imporGoogle(id);
  }

  void sinkron(boolean spotify, String kode, String token) {
    // Daftar suka juga dapat dibaca langsung tanpa meminta metadata daftar.
    if (!kode.isEmpty()) {
      String sumber = (spotify ? "sp:" : "yt:") + kode;
      for (String nama : layar.pustaka.daftar("daftar")) {
        String kunci = "akun:p:" + nama;
        if (!sumber.equals(layar.pref(kunci, ""))) continue;
        layar.pesan(layar.s(R.string.sinkron) + " …");
        layar.jalankan(
            () -> {
              var daftar = Penyedia.segarkan(nama, sumber, url -> Jejaring.json(url, token));
              return () -> {
                if (sumber.equals(layar.pref(kunci, ""))) terima(Collections.singletonList(daftar));
              };
            });
        return;
      }
    }
    layar.pesan(layar.s(R.string.sinkron) + " …");
    layar.jalankan(
        () -> {
          var hasil = Penyedia.impor(spotify, kode, url -> Jejaring.json(url, token));
          return () -> {
            if (kode.isEmpty())
              layar
                  .pustaka
                  .data
                  .edit()
                  .putString(spotify ? "profilSpotify" : "profilGoogle", hasil.profil())
                  .apply();
            layar.terimaArsip(hasil.daftar());
            if (!spotify && kode.isEmpty()) layar.pustakaYouTube();
            if (hasil.terlewat() > 0)
              layar.pesan(
                  layar.s(R.string.sinkron)
                      + " · "
                      + hasil.daftar().size()
                      + " ✓ · "
                      + hasil.terlewat()
                      + " !");
          };
        });
  }

  void terima(List<Penyedia.Daftar> hasil) {
    for (var daftar : hasil) {
      String nama = daftar.nama();
      if (!daftar.sumber().isEmpty()) {
        var sebelumnya = layar.pustaka.daftar("daftar");
        for (String lama : sebelumnya) {
          if (daftar.sumber().equals(layar.pref("akun:p:" + lama, ""))) {
            nama = lama;
            break;
          }
        }
        String asal = layar.pref("akun:p:" + nama, "");
        if (!asal.isEmpty() && !asal.equals(daftar.sumber())) nama += " · " + daftar.sumber();
        layar.pustaka.data.edit().putString("akun:p:" + nama, daftar.sumber()).apply();
      }
      if (!layar.pustaka.daftar("daftar").contains(nama)) layar.pustaka.balik("daftar", nama);
      var isi = new ArrayList<String>();
      for (var lagu : daftar.isi()) isi.add(lagu.simpan());
      layar.pustaka.ubah("luar:p:" + nama, isi);
      layar.pustaka.cocokkan("p:" + nama);
    }
    layar.pesan(hasil.size() + " " + layar.s(R.string.daftar));
    layar.segarkan();
  }
}
