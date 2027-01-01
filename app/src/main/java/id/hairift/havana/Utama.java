package id.hairift.havana;

import static android.view.ViewGroup.LayoutParams.*;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import androidx.core.view.*;
import androidx.media3.common.*;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import com.google.common.util.concurrent.ListenableFuture;
import java.util.*;
import java.util.stream.Collectors;

public final class Utama extends Berkas implements Player.Listener {
  private final Akun akun = new Akun(this);
  private MediaController mesin;
  private final Kanvas kanvas = new Kanvas();
  private String tujuanKanvas;

  private void pilihKanvas(Lagu lagu) {
    if (lagu == null) return;
    String kunci = "kanvas:" + lagu.alamat();
    pilih(
        "Canvas",
        new String[] {s(R.string.berkas), s(R.string.hapus)},
        i -> {
          if (i == 0) {
            tujuanKanvas = kunci;
            startActivityForResult(
                new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("video/*"),
                89);
          } else {
            pustaka.data.edit().remove(kunci).apply();
            segarkan();
          }
        });
  }

  private ListenableFuture<MediaController> koneksi;
  private final Handler jam = new Handler(Looper.getMainLooper());
  private final Deque<Integer> jejak = new ArrayDeque<>();
  private LinearLayout akar, isi;
  private ScrollView gulir;
  private ImageButton kontrol;
  private TextureView video;
  private String sumberWarna = "";
  private final Map<Integer, FrameLayout> bingkaiVideo = new HashMap<>();
  private boolean tampilVideo;
  private int gayaLirik;
  private android.animation.ValueAnimator gerak;
  private final int KATALOG = 901;
  private List<Katalog.Hasil> temuan = new ArrayList<>();
  private String judulKatalog = "";
  private String hapusAsli;
  private volatile int permintaan;
  private final Map<TextView, Lagu> indikator = new WeakHashMap<>();
  private long cekUnduhan;
  private androidx.viewpager2.widget.ViewPager2 jelajah;
  private List<Lagu> racikan;
  private boolean menggulir;
  private SeekBar posisi;
  private TextView durasi, barisAktif;
  private final NavigableMap<Long, TextView> teksLirik = new TreeMap<>();
  private volatile int halaman = R.string.beranda, kategori = R.string.lagu, urutan;
  private String detail = "", kueri = "";
  private volatile String kunci = "";
  private List<Lagu> pilihan = new ArrayList<>();
  private final int[] menu = {R.string.beranda, R.string.jelajah, R.string.cari, R.string.koleksi};
  private final int[] simbol = {
    R.drawable.beranda, R.drawable.gelombang, R.drawable.cari, R.drawable.koleksi
  };

  @Override
  protected void onCreate(Bundle keadaan) {
    super.onCreate(keadaan);
    if (keadaan != null) tujuanKanvas = keadaan.getString("tujuanKanvas");
    gayaLirik = pustaka.data.getInt("gaya", 0);
    Pembaruan.jadwal(this, pustaka.data.getBoolean("cekVersi", true));
    akar = grup(false);
    setContentView(akar);
    var pembuka = new ImageView(this);
    pembuka.setImageResource(R.drawable.logo);
    akar.setGravity(Gravity.CENTER);
    akar.addView(pembuka, dp(84), dp(84));
    getOnBackPressedDispatcher()
        .addCallback(
            this,
            new androidx.activity.OnBackPressedCallback(true) {
              @Override
              public void handleOnBackPressed() {
                if (jejak.isEmpty()) moveTaskToBack(true);
                else kembali();
              }
            });
    ViewCompat.setOnApplyWindowInsetsListener(
        akar,
        (v, inset) -> {
          var ruang =
              inset.getInsets(
                  WindowInsetsCompat.Type.systemBars()
                      | WindowInsetsCompat.Type.ime()
                      | WindowInsetsCompat.Type.displayCutout());
          v.setPadding(ruang.left, ruang.top, ruang.right, ruang.bottom);
          return inset;
        });
    if (keadaan != null) {
      akun.pulih(keadaan);
      tujuanLirik = keadaan.getString("lirik");
      hapusAsli = keadaan.getString("hapus");
      int lama = keadaan.getInt("halaman", R.string.beranda);
      if (lama != KATALOG && lama != R.string.opsi && lama != R.string.jelajah) {
        halaman = lama;
        if (halaman != R.string.beranda) jejak.push(R.string.beranda);
      }
      tampilVideo = keadaan.getBoolean("video");
      kategori = keadaan.getInt("kategori", R.string.lagu);
    }
    koneksi =
        new MediaController.Builder(
                this, new SessionToken(this, new ComponentName(this, Pemutar.class)))
            .buildAsync();
    koneksi.addListener(
        () -> {
          if (isDestroyed()) return;
          try {
            mesin = koneksi.get();
          } catch (Exception gagal) {
            judul(akar, s(R.string.gagal));
            aksi(akar, "↻ Havana", this::recreate);
            return;
          }
          mesin.addListener(this);
          etalase = Etalase.baca(pref("etalase", ""));
          muatBeranda(false);
          if (mesin.getMediaItemCount() == 0) {
            Lagu akhir = pustaka.koleksi.get(pref("terakhir", ""));
            if (akhir != null) {
              var daftar = pustaka.ambil(pustaka.daftar("antrean"));
              if (!daftar.contains(akhir)) daftar.add(akhir);
              long posisi =
                  akhir.alamat().equals(pref("posisiId", ""))
                      ? pustaka.data.getLong("posisi", 0)
                      : 0;
              if (posisi >= akhir.durasi() - 1000) posisi = 0;
              mesin.setMediaItems(
                  daftar.stream()
                      .map(laguMedia -> laguMedia.media(this))
                      .collect(Collectors.toList()),
                  daftar.indexOf(akhir),
                  posisi);
            }
          }
          segarkan();
          if (keadaan == null || "id.hairift.havana".equals(getIntent().getScheme()))
            onNewIntent(getIntent());
          String baru = pustaka.data.getString("versiBaru", "");
          if (Aturan.lebihBaru(baru, BuildConfig.VERSION_NAME)
              && pustaka.data.getBoolean("cekVersi", true)
              && !baru.equals(pustaka.data.getString("versiDilihat", ""))) {
            pustaka.data.edit().putString("versiDilihat", baru).apply();
            new AlertDialog.Builder(this)
                .setTitle(R.string.pembaruan)
                .setMessage("Havana " + baru)
                .setPositiveButton(R.string.sekarang, (d, i) -> Pembaruan.tampil(this))
                .setNegativeButton(R.string.batal, null)
                .show();
          }
          perbarui();
        },
        androidx.core.content.ContextCompat.getMainExecutor(this));
  }

  @Override
  protected void onSaveInstanceState(Bundle data) {
    super.onSaveInstanceState(data);
    akun.simpan(data);
    data.putString("tujuanKanvas", tujuanKanvas);
    data.putString("lirik", tujuanLirik);
    data.putString("hapus", hapusAsli);
    data.putInt("halaman", halaman);
    data.putBoolean("video", tampilVideo);
    data.putInt("kategori", kategori);
  }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    if ("id.hairift.PERIKSA".equals(intent.getAction())) {
      Pembaruan.tampil(this);
      return;
    }
    if (akun.kembali(intent.getData())) return;
    if (Intent.ACTION_SEND.equals(intent.getAction())) {
      String teks = intent.getStringExtra(Intent.EXTRA_TEXT);
      if (teks != null) masukanTautan(teks);
      return;
    }
    if (Intent.ACTION_VIEW.equals(intent.getAction()) && mesin != null) audio(intent, true);
  }

  @Override
  protected void onDestroy() {
    kanvas.tutup();
    if (gerak != null) gerak.cancel();
    jam.removeCallbacksAndMessages(null);
    pekerja.shutdownNow();
    katalogDaring.shutdownNow();
    if (mesin != null) mesin.removeListener(this);
    MediaController.releaseFuture(koneksi);
    super.onDestroy();
  }

  private Lagu aktif() {
    MediaItem item = mesin.getCurrentMediaItem();
    return item == null
        ? null
        : pustaka.koleksi.getOrDefault(item.mediaId, sementara.get(item.mediaId));
  }

  @Override
  public void onPlayerError(PlaybackException galat) {
    Throwable akarGalat = galat;
    while (akarGalat.getCause() != null) akarGalat = akarGalat.getCause();
    android.util.Log.w(
        "Havana", galat.getErrorCodeName() + " / " + akarGalat.getClass().getSimpleName());
    pesan(s(R.string.gagal));
  }

  @Override
  public void onMediaItemTransition(MediaItem item, int alasan) {
    jam.post(
        () -> {
          if (isDestroyed()) return;
          if (aktif() != null && !pustaka.koleksi.containsKey(aktif().alamat())) {
            pustaka.koleksi.put(aktif().alamat(), aktif());
            pustaka.simpan();
          }
          if (aktif() != null
              && pref("tema", "").equals("cover")
              && !aktif().alamat().equals(sumberWarna)) {
            Lagu sumber = aktif();
            sumberWarna = sumber.alamat();
            jalankan(
                () -> {
                  int warna = warnaSampul(sumber);
                  return () -> {
                    if (!sumber.equals(aktif())) return;
                    pustaka.data.edit().putInt("warna", warna).apply();
                    terapkanPalet();
                    Widget.segarkan(this, mesin);
                    if (halaman != R.string.jelajah && halaman != R.string.cari) segarkan();
                  };
                });
          }
          if (halaman == R.string.jelajah && jelajah != null) {
            if (aktif() != null
                && racikan.contains(aktif())
                && jelajah.getScrollState()
                    == androidx.viewpager2.widget.ViewPager2.SCROLL_STATE_IDLE) {
              menggulir = true;
              jelajah.setCurrentItem(racikan.indexOf(aktif()), false);
              menggulir = false;
              jam.post(this::videoJelajah);
            }
            return;
          }
          if (halaman == R.string.cari || halaman == R.string.beranda || halaman == KATALOG) {
            if (miniatur != null) akar.removeView(miniatur);
            if (aktif() != null) mini();
          } else segarkan();
        });
  }

  @Override
  public void onIsPlayingChanged(boolean jalan) {
    kanvas.ikuti(jalan);
    perbaruiKontrol();
  }

  @Override
  public void onVideoSizeChanged(VideoSize ukuran) {
    if (halaman == R.string.jelajah) jam.post(this::videoJelajah);
    if (halaman == R.string.putar && ukuran.width > 0 && video == null) jam.post(this::segarkan);
  }

  private void perbaruiKontrol() {
    if (kontrol == null) return;
    kontrol.setImageResource(mesin.isPlaying() ? R.drawable.jeda : R.drawable.putar);
    kontrol.setContentDescription(s(mesin.isPlaying() ? R.string.jeda : R.string.putar));
  }

  private Runnable pantauUnduhan;

  private void perbarui() {
    if ((pantauUnduhan != null || !indikator.isEmpty())
        && SystemClock.elapsedRealtime() > cekUnduhan) {
      cekUnduhan = SystemClock.elapsedRealtime() + 1300;
      unduhan.perbarui();
      if (pantauUnduhan != null) pantauUnduhan.run();
      indikator.forEach(
          (v, l) -> {
            String tanda = unduhan.tanda(l.alamat());
            v.setText(tanda.isEmpty() ? waktu(l.durasi()) : tanda);
          });
    }
    long kini = mesin.getCurrentPosition();
    if (posisi != null && !posisi.isPressed()) {
      long panjang = mesin.getDuration();
      if (panjang <= 0 && aktif() != null) panjang = aktif().durasi();
      posisi.setMax((int) Math.min(Integer.MAX_VALUE, Math.max(1, panjang)));
      posisi.setProgress((int) kini);
      durasi.setText(waktu(kini) + "   /   " + waktu(panjang));
    }
    var entri = teksLirik.floorEntry(kini);
    if (entri == null && barisAktif != null) {
      barisAktif.setTextColor(redup);
      barisAktif = null;
    }
    if (entri != null && entri.getValue() != barisAktif) {
      if (barisAktif != null) {
        barisAktif.setTextColor(redup);
        barisAktif.animate().alpha(gayaLirik == 0 ? .6f : 1f).setDuration(200);
      }
      barisAktif = entri.getValue();
      barisAktif.setTextColor(aksen);
      barisAktif.animate().alpha(1).setDuration(200);
      gulir.smoothScrollTo(0, Math.max(0, barisAktif.getTop() - gulir.getHeight() / 3));
    }
    jam.postDelayed(this::perbarui, 350);
  }

  @Override
  void putar(List<Lagu> daftar, int indeks) {
    if (daftar.isEmpty() || indeks < 0 || indeks >= daftar.size()) return;
    mesin.setMediaItems(
        daftar.stream().map(laguMedia -> laguMedia.media(this)).collect(Collectors.toList()),
        indeks,
        0);
    mesin.prepare();
    mesin.play();
  }

  private void jeda() {
    if (mesin.isPlaying()) mesin.pause();
    else {
      if (mesin.getPlaybackState() == Player.STATE_ENDED) mesin.seekTo(0, 0);
      mesin.prepare();
      mesin.play();
    }
  }

  private void bukaHalaman(int tujuan) {
    if (halaman != tujuan) jejak.push(halaman);
    halaman = tujuan;
    segarkan();
  }

  private void kembali() {
    if (halaman == KATALOG && !jejakMusik.isEmpty()) {
      var lalu = jejakMusik.pop();
      judulKatalog = lalu.nama();
      temuan = lalu.lagu();
      segarkan();
      return;
    }
    if (jejak.isEmpty()) moveTaskToBack(true);
    else {
      halaman = jejak.pop();
      segarkan();
    }
  }

  @Override
  void segarkan() {
    kanvas.tutup();
    if (mesin == null) return;
    if (video != null) {
      mesin.clearVideoTextureView(video);
      video = null;
    }
    if (gerak != null) {
      gerak.cancel();
      gerak = null;
    }
    akar.setGravity(Gravity.TOP);
    akar.removeAllViews();
    miniatur = null;
    indikator.clear();
    pantauUnduhan = null;
    posisi = null;
    kontrol = null;
    teksLirik.clear();
    barisAktif = null;

    boolean penuh =
        halaman == R.string.putar || halaman == R.string.mobil || halaman == R.string.lirik;
    if (penuh && aktif() == null) {
      halaman = R.string.beranda;
      penuh = false;
    }
    if (halaman == R.string.mobil)
      getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    kepala();
    if (halaman == R.string.jelajah && (!etalase.lagu().isEmpty() || !pustaka.koleksi.isEmpty())) {
      jelajah();
      navigasi();
      return;
    }
    jelajah = null;
    gulir = new ScrollView(this);
    gulir.setVerticalScrollBarEnabled(false);
    isi = grup(false);
    isi.setGravity(Gravity.TOP);
    jarak(isi, 20, 8);
    gulir.addView(isi, MATCH_PARENT, WRAP_CONTENT);
    isi(akar, gulir);
    if (halaman == R.string.beranda) beranda();
    else if (halaman == R.string.jelajah) keadaanMusik(isi);
    else if (halaman == R.string.koleksi) koleksi();
    else if (halaman == R.string.cari) cari();
    else if (halaman == KATALOG) katalog();
    else if (halaman == R.string.statistik) statistik();
    else if (halaman == R.string.setelan) setelan();
    else if (halaman == R.string.antre) antrean();
    else if (halaman == R.string.lirik) lirik();
    else if (penuh) penuh();
    else if (halaman == R.string.opsi) detail();
    spasi(isi, 12);
    if (utama()) navigasi();
    if (!penuh && aktif() != null && halaman != R.string.antre) mini();
  }

  private void kepala() {
    var atas = baris(akar);
    jarak(atas, 12, 6);
    if (halaman == R.string.beranda) {
      var logo = new ImageView(this);
      logo.setImageResource(R.drawable.logo);
      atas.addView(logo, dp(42), dp(42));
      spasi(atas, 8);
    } else if (!jejak.isEmpty() && !utama())
      ikon(atas, R.drawable.kembali, R.string.kembali, 48, teks, this::kembali);
    String nama =
        halaman == R.string.beranda
            ? "Havana"
            : halaman == R.string.jelajah
                ? "Vibes"
                : halaman == KATALOG
                    ? judulKatalog
                    : halaman == R.string.opsi
                        ? detail
                        : halaman == R.string.putar ? "Havana" : s(halaman);
    isi(atas, label(nama, 25, teks, true));
    if (halaman == R.string.beranda || halaman == R.string.koleksi) {
      if (halaman == R.string.beranda)
        ikon(
            atas,
            R.drawable.statistik,
            R.string.statistik,
            48,
            teks,
            () -> bukaHalaman(R.string.statistik));
      else ikon(atas, R.drawable.tambah, R.string.tambah, 48, teks, this::tambah);
      ikon(
              atas,
              R.drawable.setelan,
              R.string.setelan,
              48,
              teks,
              () -> bukaHalaman(R.string.setelan))
          .setBackground(bentuk(panel, 24));
    } else if (halaman == R.string.jelajah) {
      ikon(
          atas,
          R.drawable.muat,
          R.string.ulangunduh,
          48,
          aksen,
          () -> {
            racikan = null;
            segarkan();
          });
    } else if (halaman == R.string.cari) {
      ikon(atas, R.drawable.opsi, R.string.lainnya, 48, teks, this::layanan);
    } else if (halaman == R.string.putar)
      ikon(atas, R.drawable.opsi, R.string.opsi, 48, teks, this::alat);
    else if (halaman == R.string.lirik)
      ikon(atas, R.drawable.tambah, R.string.berkas, 48, teks, this::pilihLirik);
  }

  private boolean utama() {
    return Arrays.stream(menu).anyMatch(x -> x == halaman);
  }

  private void navigasi() {
    bilah(
        akar,
        menu,
        simbol,
        halaman,
        tujuan -> {
          jejak.clear();
          jejakMusik.clear();
          if (tujuan != R.string.beranda) jejak.push(R.string.beranda);
          halaman = tujuan;
          segarkan();
        });
  }

  private void videoJelajah() {
    if (halaman != R.string.jelajah || jelajah == null) return;
    if (video != null) {
      mesin.clearVideoTextureView(video);
      if (video.getParent() instanceof FrameLayout tempat) tempat.removeView(video);
      video = null;
    }
    kanvas.tutup();
    var tempat = bingkaiVideo.get(jelajah.getCurrentItem());
    if (tempat != null && aktif() != null && mesin.getVideoSize().width <= 0) {
      kanvas.tampil(tempat, pref("kanvas:" + aktif().alamat(), ""), mesin.isPlaying());
      return;
    }
    var ukuran = mesin.getVideoSize();
    if (tempat == null || ukuran.width <= 0 || ukuran.height <= 0 || tempat.getWidth() <= 0) return;
    video = new TextureView(this);
    int sisi = tempat.getWidth();
    int w = Math.min(sisi, sisi * ukuran.width / ukuran.height),
        h = Math.min(sisi, sisi * ukuran.height / ukuran.width);
    tempat.addView(
        video, new FrameLayout.LayoutParams(Math.max(1, w), Math.max(1, h), Gravity.CENTER));
    mesin.setVideoTextureView(video);
  }

  private void jelajah() {
    bingkaiVideo.clear();
    racikan = new ArrayList<>(laguDaring(Etalase.gabung(etalase.lagu(), etalase.tangga())));
    if (racikan.isEmpty()) racikan.addAll(pustaka.koleksi.values());
    var ringkasan = new Ringkasan(pustaka, 0);
    Collections.shuffle(racikan);
    racikan.sort(
        Comparator.comparingLong((Lagu lagu) -> ringkasan.artis.getOrDefault(lagu.artis(), 0L))
            .reversed());
    jelajah = new androidx.viewpager2.widget.ViewPager2(this);
    jelajah.setOrientation(androidx.viewpager2.widget.ViewPager2.ORIENTATION_VERTICAL);
    jelajah.setOffscreenPageLimit(1);
    class Halaman extends androidx.recyclerview.widget.RecyclerView.ViewHolder {
      Halaman(LinearLayout induk) {
        super(induk);
      }
    }
    jelajah.setAdapter(
        new androidx.recyclerview.widget.RecyclerView.Adapter<Halaman>() {
          @Override
          public int getItemCount() {
            return racikan.size();
          }

          @Override
          public Halaman onCreateViewHolder(ViewGroup induk, int jenis) {
            var kartu = grup(false);
            kartu.setGravity(Gravity.CENTER);
            kartu.setLayoutParams(new ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT));
            jarak(kartu, 20, 8);
            return new Halaman(kartu);
          }

          @Override
          public void onBindViewHolder(Halaman halaman, int nomor) {
            var lagu = racikan.get(nomor);
            var kartu = (LinearLayout) halaman.itemView;
            kartu.removeAllViews();
            int sisi =
                Math.max(
                    80,
                    Math.min(
                        400,
                        Math.min(
                            getResources().getConfiguration().screenWidthDp - 48,
                            getResources().getConfiguration().screenHeightDp - 410)));
            var tempat = new FrameLayout(Utama.this);
            tempat.addView(sampul(lagu, sisi), MATCH_PARENT, MATCH_PARENT);
            bingkaiVideo.values().removeIf(v -> v.getParent() == kartu || !v.isAttachedToWindow());
            bingkaiVideo.put(nomor, tempat);
            kartu.addView(tempat, dp(sisi), dp(sisi));
            tempat.post(
                () -> {
                  if (jelajah != null && jelajah.getCurrentItem() == nomor) videoJelajah();
                });
            spasi(kartu, 24);
            var nama = label(lagu.judul(), 25, teks, true);
            nama.setGravity(Gravity.CENTER);
            nama.setMaxLines(2);
            kartu.addView(nama, MATCH_PARENT, WRAP_CONTENT);
            kartu.addView(label(lagu.artis(), 17, redup, false), WRAP_CONTENT, WRAP_CONTENT);
            spasi(kartu, 14);
            kartu.addView(
                label((nomor + 1) + "  /  " + racikan.size() + "   ↓", 14, aksen, true),
                WRAP_CONTENT,
                WRAP_CONTENT);
            klik(kartu, Utama.this::jeda);
          }
        });
    isi(akar, jelajah);
    var bawah = baris(akar);
    bawah.setGravity(Gravity.CENTER);
    jarak(bawah, 0, 12);
    ikon(
        bawah,
        R.drawable.suka,
        R.string.suka,
        56,
        aksen,
        () -> {
          if (aktif() != null) {
            pustaka.balik("suka", aktif().alamat());
            pesan(
                s(R.string.suka)
                    + (pustaka.daftar("suka").contains(aktif().alamat()) ? " ✓" : " −"));
          }
        });
    kontrol = ikon(bawah, R.drawable.putar, R.string.putar, 68, kontras, this::jeda);
    kontrol.setBackground(bentuk(aksen, 28));
    ikon(bawah, R.drawable.antre, R.string.putar, 56, teks, () -> bukaHalaman(R.string.putar));
    int awal = 0;
    jelajah.setCurrentItem(awal, false);
    mulaiAntrean(racikan, awal);
    jelajah.registerOnPageChangeCallback(
        new androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
          @Override
          public void onPageSelected(int indeks) {
            if (!menggulir
                && halaman == R.string.jelajah
                && indeks != mesin.getCurrentMediaItemIndex()) {
              mesin.seekToDefaultPosition(indeks);
              if (mesin.getPlaybackState() == Player.STATE_IDLE) mesin.prepare();
              mesin.play();
            }
          }
        });
    perbaruiKontrol();
  }

  private View miniatur;
  private final java.util.concurrent.ExecutorService katalogDaring =
      java.util.concurrent.Executors.newFixedThreadPool(3);
  private final Map<String, Lagu> sementara = new LinkedHashMap<>();
  private Etalase.Isi etalase = Etalase.baca("");
  private boolean memuat, gagalMuat;
  private int filterCari;
  private int giliranCari;

  private void muatBeranda(boolean paksa) {
    if (memuat) return;
    if (!paksa
        && !etalase.lagu().isEmpty()
        && System.currentTimeMillis() - pustaka.data.getLong("waktuEtalase", 0) < 3600000) return;
    memuat = true;
    gagalMuat = false;
    katalogDaring.execute(
        () -> {
          MusikPublik.Beranda hasil;
          try {
            hasil = MusikPublik.beranda();
            if (hasil.lagu().isEmpty()) throw new java.io.IOException();
          } catch (Exception jaringan) {
            try {
              hasil =
                  new MusikPublik.Beranda(
                      MusikPublik.cari("pop Indonesia", 0), Collections.emptyList());
            } catch (Exception gagal) {
              hasil = null;
            }
          }
          var baru = hasil;
          runOnUiThread(
              () -> {
                if (isDestroyed()) return;
                memuat = false;
                gagalMuat = baru == null || baru.lagu().isEmpty();
                if (!gagalMuat) {
                  etalase = new Etalase.Isi(baru.lagu(), baru.daftar(), etalase.tangga());
                  simpanEtalase();
                }
                if (halaman == R.string.beranda
                    || (halaman == R.string.jelajah && jelajah == null)
                    || (halaman == R.string.cari && kueri.isEmpty() && !mengetik())) segarkan();
              });
        });
    katalogDaring.execute(
        () -> {
          try {
            var hasil = MusikPublik.tangga("ID");
            if (hasil.isEmpty()) return;
            runOnUiThread(
                () -> {
                  if (isDestroyed()) return;
                  etalase =
                      new Etalase.Isi(
                          etalase.lagu().isEmpty() ? hasil : etalase.lagu(),
                          etalase.daftar(),
                          hasil);
                  simpanEtalase();
                  if (halaman == R.string.beranda) {
                    int posisi = gulir.getScrollY();
                    segarkan();
                    var layar = gulir;
                    layar.post(() -> layar.scrollTo(0, posisi));
                  } else if (halaman == R.string.jelajah && jelajah == null) segarkan();
                });
          } catch (Exception gagal) {
            /* Daftar terakhir tetap tersedia ketika jaringan terputus. */
          }
        });
  }

  private boolean mengetik() {
    return getCurrentFocus() instanceof EditText;
  }

  private void simpanEtalase() {
    pustaka
        .data
        .edit()
        .putString("etalase", Etalase.simpan(etalase))
        .putLong("waktuEtalase", System.currentTimeMillis())
        .apply();
  }

  private void keadaanMusik(LinearLayout wadah) {
    if (memuat) {
      var p = new com.google.android.material.progressindicator.LinearProgressIndicator(this);
      p.setIndicatorColor(aksen);
      p.setTrackColor(panel);
      p.setIndeterminate(true);
      wadah.addView(p, MATCH_PARENT, dp(5));
      spasi(wadah, 16);
      wadah.addView(label(s(R.string.memuatmusik), 16, redup, false));
    } else {
      judul(wadah, s(R.string.gagalmuat));
      aksi(
          wadah,
          s(R.string.ulangunduh),
          () -> {
            muatBeranda(true);
            segarkan();
          });
    }
  }

  private Lagu daring(Katalog.Hasil h) {
    String id = VideoResmi.id(Uri.parse(h.tautan()));
    if (id == null) return null;
    String alamat = AudioYouTube.alamat(id);
    var lama = pustaka.koleksi.get(alamat);
    if (lama != null) return lama;
    return new Lagu(alamat, h.nama(), h.artis(), "YouTube", h.gambar(), 0);
  }

  private List<Lagu> laguDaring(List<Katalog.Hasil> data) {
    var hasil = new ArrayList<Lagu>();
    for (var h : data) {
      var lagu = daring(h);
      if (lagu != null) hasil.add(lagu);
    }
    return hasil;
  }

  private void mulaiAntrean(List<Lagu> daftar, int indeks) {
    if (daftar.isEmpty()) return;
    sementara.clear();
    for (var lagu : daftar) sementara.put(lagu.alamat(), lagu);
    var dipilih = daftar.get(indeks);
    pustaka.koleksi.put(dipilih.alamat(), dipilih);
    pustaka.simpan();
    putar(daftar, indeks);
  }

  private void mainkan(List<Katalog.Hasil> data, Katalog.Hasil h) {
    var antrean = laguDaring(data);
    int indeks = antrean.indexOf(daring(h));
    if (indeks < 0) return;
    if (halaman == R.string.cari) ingat(kueri);
    mulaiAntrean(antrean, indeks);
    bukaHalaman(R.string.putar);
  }

  private void bukaHasil(String nama, List<Katalog.Hasil> hasil) {
    jejakMusik.clear();
    temuan = hasil;
    judulKatalog = nama;
    bukaHalaman(KATALOG);
  }

  private void barisMusik(LinearLayout induk, List<Katalog.Hasil> hasil, int i, boolean nomor) {
    var h = hasil.get(i);
    var lagu = daring(h);
    if (lagu == null) return;
    var r = baris(induk);
    jarak(r, 0, 7);
    if (nomor) {
      var peringkat =
          label(String.format(Locale.ROOT, "%02d", i + 1), 13, i < 3 ? aksen : redup, true);
      r.addView(peringkat, dp(30), WRAP_CONTENT);
    }
    r.addView(sampul(lagu, 52), dp(52), dp(52));
    spasi(r, 13);
    var info = grup(false);
    info.addView(label(h.nama(), 16, lagu.equals(aktif()) ? aksen : teks, true));
    spasi(info, 3);
    info.addView(label(h.artis(), 13, redup, false));
    isi(r, info);
    if (!h.tanggal().isEmpty() && h.tanggal().matches("[0-9:]+"))
      r.addView(label(h.tanggal(), 12, redup, false));
    ikon(r, R.drawable.opsi, R.string.opsi, 44, redup, () -> menuRekaman(h));
    klik(r, () -> mainkan(hasil, h));
  }

  private void sampulPilihan(LinearLayout induk, List<Katalog.Hasil> hasil, boolean daftar) {
    var jalur = rel(induk);
    int sisi = Math.min(168, (getResources().getConfiguration().screenWidthDp - 56) * 42 / 100);
    for (var h : hasil.subList(0, Math.min(12, hasil.size()))) {
      var kolom = grup(false);
      var lagu = new Lagu(h.tautan(), h.nama(), h.artis(), h.nama(), h.gambar(), 0);
      kolom.addView(sampul(lagu, sisi), dp(sisi), dp(sisi));
      spasi(kolom, 8);
      kolom.addView(label(h.nama(), 15, teks, true));
      kolom.addView(label(h.artis(), 13, redup, false));
      klik(
          kolom,
          () -> {
            if (daftar) bukaGrup(h);
            else mainkan(hasil, h);
          });
      jalur.addView(kolom, dp(sisi), WRAP_CONTENT);
      spasi(jalur, 13);
    }
  }

  private void sorotan(List<Katalog.Hasil> lagu) {
    var utama = lagu.get(0);
    var kartu = new FrameLayout(this);
    kartu.setBackground(bentuk(panel, 26));
    kartu.setClipToOutline(true);
    var gambar = sampul(daring(utama), 260);
    gambar.setClipToOutline(false);
    kartu.addView(gambar, MATCH_PARENT, MATCH_PARENT);
    var bayang = new View(this);
    bayang.setBackground(
        new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.BOTTOM_TOP,
            new int[] {0xf50b0c10, 0x860b0c10, 0x160b0c10}));
    kartu.addView(bayang, MATCH_PARENT, MATCH_PARENT);
    var info = grup(false);
    info.setGravity(Gravity.BOTTOM);
    jarak(info, 19, 18);
    var bawah = baris(info);
    var nama = grup(false);
    nama.addView(label(s(R.string.pilihan).toUpperCase(Locale.getDefault()), 11, aksen, true));
    spasi(nama, 4);
    var judul = label(utama.nama(), 25, Color.WHITE, true);
    judul.setMaxLines(2);
    nama.addView(judul);
    nama.addView(label(utama.artis(), 15, 0xffe2e2e2, false));
    isi(bawah, nama);
    spasi(bawah, 10);
    var main =
        ikon(bawah, R.drawable.putar, R.string.putar, 52, kontras, () -> mainkan(lagu, utama));
    main.setBackground(bentuk(aksen, 26));
    kartu.addView(info, MATCH_PARENT, MATCH_PARENT);
    klik(kartu, () -> mainkan(lagu, utama));
    isi.addView(kartu, MATCH_PARENT, dp(205));
  }

  private void beranda() {
    var lagu = etalase.lagu();
    var tangga = etalase.tangga();
    if (lagu.isEmpty()) keadaanMusik(isi);
    else {
      sorotan(lagu);
      if (lagu.size() > 1) {
        var pilih = lagu.subList(1, lagu.size());
        bagian(isi, s(R.string.cepat), () -> bukaHasil(s(R.string.cepat), lagu));
        var jalur = rel(isi);
        for (int i = 0; i < Math.min(16, pilih.size()); i += 4) {
          var blok = grup(false);
          jalur.addView(
              blok,
              dp(Math.min(420, getResources().getConfiguration().screenWidthDp - 66)),
              WRAP_CONTENT);
          for (int j = i; j < Math.min(i + 4, pilih.size()); j++) barisMusik(blok, pilih, j, false);
          spasi(jalur, 12);
        }
      }
    }
    if (!etalase.daftar().isEmpty()) {
      bagian(isi, s(R.string.daftar), null);
      sampulPilihan(isi, etalase.daftar(), true);
    }
    bagian(isi, s(R.string.tangga), () -> tanggaMusik("ID"));
    var pilih = rel(isi);
    pilih.addView(cip("Indonesia", true, () -> tanggaMusik("ID")));
    spasi(pilih, 8);
    pilih.addView(cip(s(R.string.global), false, () -> tanggaMusik("ZZ")));
    for (int i = 0; i < Math.min(5, tangga.size()); i++) barisMusik(isi, tangga, i, true);
    var ringkas = new Ringkasan(pustaka, 0);
    if (!ringkas.terbaru.isEmpty()) {
      bagian(isi, s(R.string.riwayat), () -> koleksi(R.string.riwayat));
      deret(isi, pustaka.ambil(ringkas.terbaru), 4);
    }
    if (!pustaka.daftar("suka").isEmpty() || !ringkas.terbaru.isEmpty()) {
      aksi(isi, s(R.string.rilis) + " · Apple Music", () -> radar(false));
      aksi(isi, s(R.string.pilihan) + " · Apple Music", () -> radar(true));
    }
    if (!pustaka.koleksi.isEmpty()) {
      bagian(isi, s(R.string.baru), () -> koleksi(R.string.lagu));
      deret(isi, new ArrayList<>(pustaka.koleksi.values()), 5);
    }
    aksi(isi, s(R.string.tambah), this::tambah);
  }

  private void kosong(LinearLayout induk) {
    if (halaman == R.string.koleksi) {
      var wadah = grup(false);
      wadah.setGravity(Gravity.CENTER);
      jarak(wadah, 12, 28);
      var simbol = new ImageView(this);
      simbol.setImageResource(
          kategori == R.string.suka
              ? R.drawable.suka
              : kategori == R.string.unduh ? R.drawable.unduhan : R.drawable.nada);
      simbol.setColorFilter(aksen);
      simbol.setBackground(bentuk(panelAksen(), 24));
      jarak(simbol, 18, 18);
      wadah.addView(simbol, dp(74), dp(74));
      spasi(wadah, 18);
      var nama =
          label(
              s(kategori == R.string.lagu ? R.string.kosongkoleksi : R.string.kosong),
              20,
              teks,
              true);
      nama.setMaxLines(2);
      nama.setGravity(Gravity.CENTER);
      wadah.addView(nama, WRAP_CONTENT, WRAP_CONTENT);
      spasi(wadah, 8);
      var info = label(s(R.string.petunjukkoleksi), 14, redup, false);
      info.setGravity(Gravity.CENTER);
      info.setMaxLines(4);
      wadah.addView(info);
      spasi(wadah, 18);
      wadah.addView(
          tombol(
              s(kategori == R.string.lokal ? R.string.pindai : R.string.cari),
              true,
              () -> {
                if (kategori == R.string.lokal) pindai();
                else bukaHalaman(R.string.cari);
              }),
          WRAP_CONTENT,
          WRAP_CONTENT);
      induk.addView(wadah, MATCH_PARENT, WRAP_CONTENT);
      return;
    }
    judul(induk, s(R.string.kosong));
    aksi(induk, s(R.string.tambah), this::tambah);
  }

  private void deret(LinearLayout induk, List<Lagu> daftar, int maks) {
    if (daftar.isEmpty()) {
      kosong(induk);
      return;
    }
    for (int i = 0; i < Math.min(maks, daftar.size()); i++) {
      int indeks = i;
      Lagu lagu = daftar.get(i);
      var baris = baris(induk);
      jarak(baris, 0, 6);
      baris.addView(sampul(lagu, 50), dp(50), dp(50));
      spasi(baris, 12);
      var nama = grup(false);
      nama.addView(label(lagu.judul(), 16, lagu.equals(aktif()) ? aksen : teks, true));
      nama.addView(label(lagu.artis(), 14, redup, false));
      isi(baris, nama);
      var tanda = label(waktu(lagu.durasi()), 12, redup, false);
      if (lagu.alamat().startsWith("https://")) {
        indikator.put(tanda, lagu);
        if (unduhan.ada(lagu.alamat())) tanda.setText(unduhan.tanda(lagu.alamat()));
      }
      baris.addView(tanda);
      ikon(baris, R.drawable.opsi, R.string.opsi, 44, redup, () -> opsi(lagu));
      klik(
          baris,
          () -> {
            putar(daftar, indeks);
            if (halaman == R.string.cari) {
              ingat(kueri);
              bukaHalaman(R.string.putar);
            }
          });
    }
    if (daftar.size() > maks && maks >= 50)
      aksi(
          induk,
          s(R.string.lanjut),
          () -> {
            induk.removeAllViews();
            deret(induk, daftar, maks + 50);
          });
  }

  private void opsi(Lagu lagu) {
    var opsi =
        new ArrayList<>(
            Arrays.asList(
                s(R.string.suka),
                s(R.string.lanjut),
                s(R.string.antre),
                s(R.string.daftar),
                s(R.string.artis),
                s(R.string.album),
                s(R.string.bagikan),
                s(R.string.hapus)));
    boolean daring = lagu.alamat().startsWith("https://");
    if (daring) {
      opsi.add(s(R.string.unduh));
      if (unduhan.ada(lagu.alamat())) {
        opsi.add(s(R.string.hapus) + " · " + s(R.string.unduh));
        opsi.add(unduhan.rincian(lagu.alamat()));
      }
    }
    int varian = opsi.size();
    if (daring) opsi.add(s(R.string.putar) + " · " + s(R.string.format));
    if (lagu.alamat().startsWith("content://media/external/audio/media/"))
      opsi.add(s(R.string.asli));
    pilih(
        lagu.judul(),
        opsi.toArray(new String[0]),
        i -> {
          if (daring && i == varian) {
            putarVarian(lagu);
            return;
          }
          if (i == 0) pustaka.balik("suka", lagu.alamat());
          if (i == 1)
            mesin.addMediaItem(
                Math.min(mesin.getMediaItemCount(), mesin.getCurrentMediaItemIndex() + 1),
                lagu.media(this));
          if (i == 2) mesin.addMediaItem(lagu.media(this));
          if (i == 3) pilihDaftar(lagu);
          if (i == 4 || i == 5) {
            kelompok(i == 4 ? lagu.artis() : lagu.album(), i == 5);
            return;
          }
          if (i == 6) Kartu.bagikan(this, lagu.judul(), lagu.artis(), new Sampul(lagu.album()));
          if (i == 7) {
            if (halaman == R.string.opsi && !kunci.isEmpty()) pustaka.balik(kunci, lagu.alamat());
            else if (halaman == R.string.koleksi && kategori == R.string.suka)
              pustaka.balik("suka", lagu.alamat());
            else {
              new AlertDialog.Builder(this)
                  .setMessage(s(R.string.hapus) + " · " + lagu.judul() + "?")
                  .setNegativeButton(R.string.batal, null)
                  .setPositiveButton(
                      R.string.hapus,
                      (d, x) -> {
                        pustaka.koleksi.remove(lagu.alamat());
                        pustaka.simpan();
                        for (int j = mesin.getMediaItemCount() - 1; j >= 0; j--)
                          if (mesin.getMediaItemAt(j).mediaId.equals(lagu.alamat()))
                            mesin.removeMediaItem(j);
                        pilihan.remove(lagu);
                        segarkan();
                      })
                  .show();
              return;
            }
          }
          if (i == 9 && daring) unduhan.hapus(lagu.alamat());
          if (i == 10 && daring) {
            pesan(unduhan.rincian(lagu.alamat()));
            return;
          }
          if (i == 8 && daring) unduhan.pilih(Collections.singletonList(lagu));
          else if (i == 8 && !daring && Build.VERSION.SDK_INT < 30) {
            hapusAsli = lagu.alamat();
            new AlertDialog.Builder(this)
                .setTitle(R.string.asli)
                .setMessage(lagu.judul())
                .setNegativeButton(R.string.batal, null)
                .setPositiveButton(R.string.hapus, (d, j) -> hapusLama())
                .show();
          } else if (i == 8 && Build.VERSION.SDK_INT >= 30) {
            try {
              hapusAsli = lagu.alamat();
              var konfirmasi =
                  android.provider.MediaStore.createDeleteRequest(
                      getContentResolver(), Collections.singletonList(Uri.parse(hapusAsli)));
              startIntentSenderForResult(konfirmasi.getIntentSender(), 56, null, 0, 0, 0);
            } catch (Exception gagal) {
              pesan(s(R.string.gagal));
            }
          }
          segarkan();
        });
  }

  private void hapusLama() {
    if (hapusAsli == null || !hapusAsli.startsWith("content://media/external/audio/media/")) return;
    if (Build.VERSION.SDK_INT <= 28
        && checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != 0) {
      requestPermissions(new String[] {"android.permission.WRITE_EXTERNAL_STORAGE"}, 72);
      return;
    }
    try {
      if (getContentResolver().delete(Uri.parse(hapusAsli), null, null) > 0)
        onActivityResult(56, RESULT_OK, null);
      else pesan(s(R.string.gagal));
    } catch (SecurityException gagal) {
      if (Build.VERSION.SDK_INT == 29 && gagal instanceof RecoverableSecurityException izin) {
        try {
          startIntentSenderForResult(
              izin.getUserAction().getActionIntent().getIntentSender(), 57, null, 0, 0, 0);
        } catch (IntentSender.SendIntentException salah) {
          pesan(s(R.string.gagal));
        }
      } else pesan(s(R.string.gagal));
    }
  }

  @Override
  public void onRequestPermissionsResult(int kode, String[] izin, int[] hasil) {
    super.onRequestPermissionsResult(kode, izin, hasil);
    if (kode == 72 && hasil.length > 0 && hasil[0] == 0) hapusLama();
  }

  @Override
  protected void onActivityResult(int kode, int status, Intent hasil) {
    if (kode == 89) {
      String kunci = tujuanKanvas;
      tujuanKanvas = null;
      if (status == RESULT_OK && hasil != null && hasil.getData() != null && kunci != null) {
        Uri uri = hasil.getData();
        try {
          getContentResolver()
              .takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
          pustaka.data.edit().putString(kunci, uri.toString()).apply();
          segarkan();
        } catch (SecurityException e) {
          pesan(s(R.string.gagal));
        }
      }
      return;
    }
    if (kode == 57) {
      if (status == RESULT_OK) hapusLama();
      return;
    }
    if (kode == Akun.IZIN || kode == Akun.PILIH_AKUN) {
      akun.hasil(kode, status == RESULT_OK ? hasil : null);
      return;
    }
    if (kode == 56) {
      if (status == RESULT_OK && hapusAsli != null) {
        pustaka.koleksi.remove(hapusAsli);
        pustaka.simpan();
        if (mesin != null) {
          for (int i = mesin.getMediaItemCount() - 1; i >= 0; i--)
            if (mesin.getMediaItemAt(i).mediaId.equals(hapusAsli)) mesin.removeMediaItem(i);
          pilihan.removeIf(l -> l.alamat().equals(hapusAsli));
          segarkan();
        }
      }
      return;
    }
    super.onActivityResult(kode, status, hasil);
  }

  private void pilihDaftar(Lagu lagu) {
    var daftar = pustaka.daftar("daftar");
    daftar.add(0, "＋ " + s(R.string.daftar));
    pilih(
        s(R.string.daftar),
        daftar.toArray(new String[0]),
        i -> {
          if (i == 0) buatDaftar(lagu);
          else {
            String id = "p:" + daftar.get(i);
            if (!pustaka.daftar(id).contains(lagu.alamat())) pustaka.balik(id, lagu.alamat());
            segarkan();
          }
        });
  }

  private void buatDaftar(Lagu lagu) {
    masukan(
        s(R.string.daftar),
        nama -> {
          if (!pustaka.daftar("daftar").contains(nama)) pustaka.balik("daftar", nama);
          if (lagu != null && !pustaka.daftar("p:" + nama).contains(lagu.alamat()))
            pustaka.balik("p:" + nama, lagu.alamat());
          segarkan();
        });
  }

  private void kelompok(String nama, boolean album) {
    kunci = "";
    detail = nama;
    pilihan =
        pustaka.koleksi.values().stream()
            .filter(l -> nama.equals(album ? l.album() : l.artis()))
            .collect(Collectors.toList());
    bukaHalaman(R.string.opsi);
  }

  private void detail() {
    if (kunci.isEmpty() && !pilihan.isEmpty()) {
      var ringkas = baris(isi);
      ringkas.addView(sampul(pilihan.get(0), 92), dp(92), dp(92));
      spasi(ringkas, 14);
      var data = grup(false);
      data.addView(
          label(
              pilihan.size()
                  + " "
                  + s(R.string.lagu)
                  + " · "
                  + pilihan.stream().mapToLong(Lagu::durasi).sum() / 60000
                  + " "
                  + s(R.string.menit),
              15,
              redup,
              false));
      data.addView(tombol(s(R.string.putar), true, () -> putar(pilihan, 0)));
      isi(ringkas, data);
      spasi(isi, 10);
    }
    if (kunci.isEmpty() && !pilihan.isEmpty() && detail.equals(pilihan.get(0).artis()))
      aksi(isi, s(R.string.rilis) + " · Apple Music", () -> daring(detail, "album", "id", true));
    if (!kunci.isEmpty()) {
      pilihan = pustaka.ambil(pustaka.daftar(kunci));
      var luar = pustaka.daftar("luar:" + kunci);
      String tujuan = kunci;
      String sumber = pref("asal:" + tujuan, "");
      String privat = pref("akun:" + tujuan, "");
      if (!privat.isEmpty()) aksi(isi, s(R.string.sinkron), () -> akun.segarkanAkun(privat));
      else if (!sumber.isEmpty())
        aksi(isi, s(R.string.sinkron), () -> akun.segarkanPublik(tujuan, sumber));
      if (!luar.isEmpty() && daftarYouTube(tujuan))
        aksi(isi, s(R.string.audiohavana), () -> audioDaftar(luar));
      if (!luar.isEmpty()) {
        aksi(isi, "YouTube Music · " + s(R.string.putar), () -> bukaDaftarDaring(tujuan, luar));
        aksi(
            isi,
            s(R.string.cocok) + " · " + pilihan.size() + "/" + luar.size(),
            () -> {
              pustaka.cocokkan(kunci);
              segarkan();
            });
        judul(isi, s(R.string.lagu) + " · " + luar.size());
        var entri = grup(false);
        isi.addView(entri);
        barisImpor(entri, luar, 0);
      }
      aksi(
          isi,
          s(R.string.hapus) + " · " + detail,
          () ->
              new AlertDialog.Builder(this)
                  .setMessage(detail + "?")
                  .setNegativeButton(R.string.batal, null)
                  .setPositiveButton(
                      R.string.hapus,
                      (d, i) -> {
                        pustaka.balik("daftar", detail);
                        pustaka
                            .data
                            .edit()
                            .remove(kunci)
                            .remove("luar:" + kunci)
                            .remove("hasil:" + kunci)
                            .remove("asal:" + kunci)
                            .remove("akun:" + kunci)
                            .apply();
                        kembali();
                      })
                  .show());
    }
    if (!kunci.isEmpty() && !pustaka.daftar("luar:" + kunci).isEmpty()) {
      if (pilihan.isEmpty()) return;
      judul(isi, s(R.string.lokal));
    }
    daftarLagu(pilihan);
  }

  private void barisImpor(LinearLayout induk, List<String> sumber, int mulai) {
    int akhir = Math.min(mulai + 25, sumber.size());
    for (int i = mulai; i < akhir; i++) {
      Penyedia.Entri lagu;
      try {
        lagu = Penyedia.Entri.baca(sumber.get(i));
      } catch (org.json.JSONException rusak) {
        continue;
      }
      var baris = baris(induk);
      jarak(baris, 0, 9);
      baris.addView(label(Integer.toString(i + 1), 13, aksen, true), dp(35), WRAP_CONTENT);
      var info = grup(false);
      info.addView(label(lagu.judul().isEmpty() ? lagu.url() : lagu.judul(), 16, teks, true));
      if (!lagu.artis().isEmpty()) info.addView(label(lagu.artis(), 13, redup, false));
      isi(baris, info);
      ikon(
          baris,
          R.drawable.opsi,
          R.string.pasangkan,
          44,
          aksen,
          () -> {
            if (VideoResmi.id(Uri.parse(lagu.url())) == null) kaitkan(lagu.url(), lagu.judul());
            else menuRekaman(new Katalog.Hasil(lagu.judul(), lagu.artis(), "", lagu.url(), ""));
          });
      klik(
          baris,
          () -> {
            if (!lagu.url().startsWith("https://open.spotify.com/track/")) {
              var videoId = VideoResmi.id(Uri.parse(lagu.url()));
              if (videoId == null) tautan(lagu.url());
              else {
                var h =
                    new Katalog.Hasil(
                        lagu.judul(),
                        lagu.artis(),
                        "https://i.ytimg.com/vi/" + videoId + "/hqdefault.jpg",
                        lagu.url(),
                        "");
                mainkan(Collections.singletonList(h), h);
              }
              return;
            }
            pilih(
                lagu.judul(),
                new String[] {"YouTube Music", s(R.string.tautan)},
                j -> {
                  if (j == 1) {
                    bukaDiLuar(lagu.url());
                    return;
                  }
                  var pasangan = pref("pasangan:" + lagu.url(), "");
                  if (!pasangan.isEmpty()) tautan(pasangan);
                  else youtube(lagu.judul() + " " + lagu.artis(), null);
                });
          });
    }
    if (akhir < sumber.size()) {
      var tombol =
          tombol(s(R.string.lanjut) + " · " + akhir + "/" + sumber.size(), false, () -> {});
      induk.addView(tombol, MATCH_PARENT, WRAP_CONTENT);
      klik(
          tombol,
          () -> {
            induk.removeView(tombol);
            barisImpor(induk, sumber, akhir);
          });
    }
  }

  private String jumlahDaftar(String nama) {
    int luar = pustaka.daftar("luar:p:" + nama).size();
    return nama + "   ·   " + (luar == 0 ? pustaka.daftar("p:" + nama).size() : luar);
  }

  private void koleksi(int jenis) {
    kategori = jenis;
    bukaHalaman(R.string.koleksi);
  }

  private void pintasan(LinearLayout r, int jenis, int ikon, int jumlah) {
    var kotak = grup(true);
    kotak.setBackground(bentuk(kategori == jenis ? panelAksen() : panel, 18));
    jarak(kotak, 12, 13);
    var gambar = new ImageView(this);
    gambar.setImageResource(ikon);
    gambar.setColorFilter(aksen);
    kotak.addView(gambar, dp(24), dp(24));
    spasi(kotak, 9);
    var kolom = grup(false);
    kolom.addView(label(s(jenis), 14, teks, true));
    kolom.addView(label(String.valueOf(jumlah), 13, redup, false));
    isi(kotak, kolom);
    klik(
        kotak,
        () -> {
          kategori = jenis;
          segarkan();
        });
    isi(r, kotak);
  }

  private void koleksi() {
    var atas = baris(isi);
    pintasan(atas, R.string.suka, R.drawable.suka, pustaka.daftar("suka").size());
    spasi(atas, 9);
    pintasan(
        atas,
        R.string.unduh,
        R.drawable.unduhan,
        (int) pustaka.koleksi.values().stream().filter(l -> unduhan.ada(l.alamat())).count());
    spasi(isi, 9);
    var bawah = baris(isi);
    pintasan(bawah, R.string.daftar, R.drawable.antre, pustaka.daftar("daftar").size());
    spasi(bawah, 9);
    pintasan(
        bawah,
        R.string.lokal,
        R.drawable.nada,
        (int)
            pustaka.koleksi.values().stream()
                .filter(l -> l.alamat().startsWith("content://"))
                .count());
    spasi(isi, 17);
    if (kategori == R.string.suka
        || kategori == R.string.daftar
        || kategori == R.string.unduh
        || kategori == R.string.lokal) {
      var judul = baris(isi);
      isi(judul, label(s(kategori), 21, teks, true));
      ikon(
          judul,
          R.drawable.tutup,
          R.string.kembali,
          44,
          redup,
          () -> {
            kategori = R.string.lagu;
            segarkan();
          });
    } else {
      var geser = new HorizontalScrollView(this);
      var tab = grup(true);
      geser.addView(tab);
      geser.setHorizontalScrollBarEnabled(false);
      isi.addView(geser);
      for (int jenis :
          new int[] {R.string.lagu, R.string.riwayat, R.string.album, R.string.artis}) {
        var t =
            cip(
                s(jenis),
                jenis == kategori,
                () -> {
                  kategori = jenis;
                  segarkan();
                });
        tab.addView(t);
        if (jenis == kategori) geser.post(() -> geser.scrollTo(t.getLeft() - dp(60), 0));
        spasi(tab, 6);
      }
    }
    spasi(isi, 10);
    if (kategori == R.string.unduh || kategori == R.string.lokal) {
      unduhan.perbarui();
      daftarLagu(
          pustaka.koleksi.values().stream()
              .filter(
                  l ->
                      kategori == R.string.unduh
                          ? unduhan.ada(l.alamat())
                          : l.alamat().startsWith("content://"))
              .collect(Collectors.toList()));
    } else if (kategori == R.string.daftar) {
      aksi(isi, "YouTube · " + s(R.string.koleksi), this::pustakaYouTube);
      aksi(isi, s(R.string.imporakun), akun::menu);
      aksi(isi, "＋ " + s(R.string.daftar), () -> buatDaftar(null));
      for (String nama : pustaka.daftar("daftar"))
        aksi(
            isi,
            jumlahDaftar(nama),
            () -> {
              detail = nama;
              kunci = "p:" + nama;
              bukaHalaman(R.string.opsi);
            });
    } else if (kategori == R.string.artis || kategori == R.string.album) {
      boolean album = kategori == R.string.album;
      var nama = new TreeSet<String>();
      for (Lagu lagu : pustaka.koleksi.values()) nama.add(album ? lagu.album() : lagu.artis());
      for (String item : nama) aksi(isi, item.isEmpty() ? "—" : item, () -> kelompok(item, album));
    } else
      daftarLagu(
          kategori == R.string.suka
              ? pustaka.ambil(pustaka.daftar("suka"))
              : kategori == R.string.riwayat
                  ? pustaka.ambil(new Ringkasan(pustaka, 0).terbaru)
                  : new ArrayList<>(pustaka.koleksi.values()));
  }

  private void panelUnduhan(List<Lagu> daftar) {
    var ukuran = label("", 14, redup, false);
    var progres = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    progres.setProgressTintList(android.content.res.ColorStateList.valueOf(aksen));
    var siap =
        tombol(
            "",
            false,
            () -> {
              var lagu = unduhan.ringkasan(daftar).siap();
              if (!lagu.isEmpty()) putar(lagu, 0);
            });
    var ulang = tombol("", false, () -> unduhan.pilih(unduhan.ringkasan(daftar).gagal()));
    isi.addView(ukuran);
    isi.addView(progres, MATCH_PARENT, dp(18));
    isi.addView(siap, MATCH_PARENT, WRAP_CONTENT);
    isi.addView(ulang, MATCH_PARENT, WRAP_CONTENT);
    spasi(isi, 10);
    pantauUnduhan =
        () -> {
          var hasil = unduhan.ringkasan(daftar);
          String jumlah = hasil.siap().size() + "/" + daftar.size();
          String nilai = android.text.format.Formatter.formatShortFileSize(this, hasil.diterima());
          if (hasil.total() > 0)
            nilai += " / " + android.text.format.Formatter.formatShortFileSize(this, hasil.total());
          ukuran.setText(s(R.string.siapluring) + " · " + jumlah + "    " + nilai);
          progres.setProgress(
              hasil.total() > 0
                  ? (int) (100.0 * hasil.diterima() / hasil.total())
                  : 100 * hasil.siap().size() / daftar.size());
          siap.setVisibility(hasil.siap().isEmpty() ? View.GONE : View.VISIBLE);
          siap.setText(s(R.string.putar) + " · " + s(R.string.siapluring));
          ulang.setVisibility(hasil.gagal().isEmpty() ? View.GONE : View.VISIBLE);
          ulang.setText(s(R.string.ulangunduh) + " · " + hasil.gagal().size());
        };
    pantauUnduhan.run();
  }

  private void daftarLagu(List<Lagu> daftar) {
    if (daftar.isEmpty()) {
      kosong(isi);
      return;
    }
    if (halaman == R.string.koleksi && kategori == R.string.unduh) panelUnduhan(daftar);
    else if (halaman != R.string.koleksi
        && daftar.stream().anyMatch(l -> l.alamat().startsWith("https://"))) {
      aksi(
          isi,
          s(R.string.unduh)
              + " · "
              + daftar.stream().filter(l -> l.alamat().startsWith("https://")).count(),
          () ->
              new AlertDialog.Builder(this)
                  .setMessage(s(R.string.unduh) + "?")
                  .setNegativeButton(R.string.batal, null)
                  .setPositiveButton(R.string.unduh, (d, i) -> unduhan.pilih(daftar))
                  .show());
      spasi(isi, 8);
    }
    if (halaman == R.string.koleksi && kategori == R.string.unduh) {
      deret(isi, daftar, Math.max(50, daftar.size()));
      return;
    }
    if (urutan == 1) daftar.sort(Comparator.comparing(Lagu::judul, String.CASE_INSENSITIVE_ORDER));
    if (urutan == 2) daftar.sort(Comparator.comparing(Lagu::artis, String.CASE_INSENSITIVE_ORDER));
    var kontrol = baris(isi);
    isi(
        kontrol,
        tombol(
            s(R.string.acak),
            true,
            () -> {
              var campur = new ArrayList<>(daftar);
              Collections.shuffle(campur);
              putar(campur, 0);
            }));
    spasi(kontrol, 8);
    isi(
        kontrol,
        tombol(
            s(R.string.urut),
            false,
            () ->
                pilih(
                    s(R.string.urut),
                    new String[] {s(R.string.baru), "A–Z", s(R.string.artis)},
                    i -> {
                      urutan = i;
                      segarkan();
                    })));
    spasi(isi, 10);
    var wadah = grup(false);
    var filter = new EditText(this);
    filter.setSingleLine();
    filter.setHint(s(R.string.cari) + " · " + daftar.size() + " " + s(R.string.lagu));
    filter.setHintTextColor(redup);
    filter.setTextColor(teks);
    filter.setBackground(bentuk(panel, 22));
    jarak(filter, 16, 10);
    isi.addView(filter, MATCH_PARENT, WRAP_CONTENT);
    spasi(isi, 10);
    filter.addTextChangedListener(
        new TextWatcher() {
          public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

          public void onTextChanged(CharSequence s, int a, int b, int c) {}

          public void afterTextChanged(Editable kata) {
            String cari = Aturan.normal(kata.toString());
            wadah.removeAllViews();
            var hasil =
                daftar.stream()
                    .filter(
                        l ->
                            Aturan.normal(l.judul() + " " + l.artis() + " " + l.album())
                                .contains(cari))
                    .collect(Collectors.toList());
            if (hasil.isEmpty()) judul(wadah, s(R.string.hasil));
            else deret(wadah, hasil, 50);
          }
        });
    isi.addView(wadah);
    deret(wadah, daftar, 50);
  }

  private void ingat(String kata) {
    if (kata.isEmpty()) return;
    var lalu = pustaka.daftar("cari");
    lalu.remove(kata);
    lalu.add(0, kata);
    pustaka.ubah("cari", lalu.subList(0, Math.min(lalu.size(), 12)));
  }

  private void bukaDaftarDaring(String tujuan, List<String> luar) {
    var nama = detail;
    var proses =
        new Runnable() {
          @Override
          public void run() {
            int giliran = ++permintaan;
            int asal = halaman;
            pesan("YouTube Music …");
            jalankan(
                () -> {
                  var hasil = new ArrayList<Katalog.Hasil>();
                  int nomor = 0;
                  for (var mentah : luar) {
                    if (Thread.currentThread().isInterrupted()
                        || giliran != permintaan
                        || halaman != asal
                        || !tujuan.equals(kunci)) return () -> {};
                    var item = Penyedia.Entri.baca(mentah);
                    nomor++;
                    if (VideoResmi.id(Uri.parse(item.url())) != null) {
                      hasil.add(new Katalog.Hasil(item.judul(), item.artis(), "", item.url(), ""));
                      continue;
                    }
                    String kunciCache = "pasangan:" + item.url();
                    String tautan = pref(kunciCache, "");
                    if (tautan.isEmpty()) {
                      int urut = nomor;
                      runOnUiThread(
                          () -> {
                            if (giliran == permintaan && halaman == asal && urut % 5 == 1)
                              pesan("YouTube Music · " + urut + "/" + luar.size());
                          });
                      try {
                        var calon = MusikPublik.cari(item.judul() + " " + item.artis(), 0);
                        var cocok = MusikPublik.pasangan(item, calon);
                        if (cocok != null) {
                          tautan = cocok.tautan();
                          pustaka.data.edit().putString(kunciCache, tautan).apply();
                        }
                      } catch (java.io.IOException gagal) {
                        if (gagal.getMessage() != null && gagal.getMessage().contains("429")) break;
                      }
                    }
                    if (!tautan.isEmpty())
                      hasil.add(new Katalog.Hasil(item.judul(), item.artis(), "", tautan, ""));
                  }
                  return () -> {
                    if (giliran != permintaan || halaman != asal || !tujuan.equals(kunci)) return;
                    if (hasil.isEmpty()) {
                      pesan(s(R.string.hasil));
                      return;
                    }
                    temuan = hasil;
                    jejakMusik.clear();
                    judulKatalog = nama + " · " + hasil.size() + "/" + luar.size();
                    bukaHalaman(KATALOG);
                  };
                });
          }
        };
    if (luar.stream().anyMatch(v -> v.contains("spotify.com")))
      new AlertDialog.Builder(this)
          .setTitle("YouTube Music · " + luar.size())
          .setMessage(R.string.izinkatalog)
          .setPositiveButton(android.R.string.ok, (d, i) -> proses.run())
          .setNegativeButton(R.string.batal, null)
          .show();
    else proses.run();
  }

  private void arsipTerbuka(String kata) {
    String kueriArsip = kata.isEmpty() ? "ambient" : kata;
    int giliran = ++permintaan;
    pesan("Internet Archive …");
    jalankan(
        () -> {
          var album = ArsipTerbuka.cari(kueriArsip);
          return () -> {
            if (giliran != permintaan || halaman != R.string.cari) return;
            if (album.isEmpty()) {
              pesan(s(R.string.hasil));
              return;
            }
            pilih(
                "Internet Archive · " + kueriArsip,
                album.stream().map(a -> a.nama() + " · " + a.artis()).toArray(String[]::new),
                i -> bukaArsip(album.get(i)));
          };
        });
  }

  private void bukaArsip(ArsipTerbuka.Album album) {
    pesan(album.nama() + " …");
    jalankan(
        () -> {
          var daftar = ArsipTerbuka.buka(album);
          return () -> {
            if (halaman != R.string.cari) return;
            if (daftar.isEmpty()) {
              pesan(s(R.string.hasil));
              return;
            }
            pilih(
                album.nama() + " · " + daftar.size() + " " + s(R.string.lagu),
                new String[] {
                  s(R.string.putar),
                  s(R.string.tambah) + " · " + s(R.string.daftar),
                  s(R.string.unduh),
                  s(R.string.tautan),
                  album.lisensi()
                },
                i -> {
                  if (i == 3) {
                    bukaDiLuar("https://archive.org/details/" + album.id());
                    return;
                  }
                  if (i == 4) {
                    bukaDiLuar(album.lisensi());
                    return;
                  }
                  for (var lagu : daftar) pustaka.koleksi.put(lagu.alamat(), lagu);
                  pustaka.simpan();
                  if (i == 0) {
                    putar(daftar, 0);
                    bukaHalaman(R.string.putar);
                  } else if (i == 1) {
                    String nama = "Internet Archive · " + album.nama();
                    if (!pustaka.daftar("daftar").contains(nama)) pustaka.balik("daftar", nama);
                    var isi = new LinkedHashSet<>(pustaka.daftar("p:" + nama));
                    for (var lagu : daftar) isi.add(lagu.alamat());
                    pustaka.ubah("p:" + nama, new ArrayList<>(isi));
                    kategori = R.string.daftar;
                    bukaHalaman(R.string.koleksi);
                  } else {
                    kategori = R.string.unduh;
                    bukaHalaman(R.string.koleksi);
                    unduhan.pilih(daftar);
                  }
                });
          };
        });
  }

  private void layanan() {
    pilih(
        s(R.string.lainnya),
        new String[] {
          "YouTube Music",
          "Apple Music",
          "Internet Archive",
          s(R.string.imporakun),
          s(R.string.tangga) + " · Apple Music"
        },
        i -> {
          if (i == 3) {
            akun.menu();
            return;
          }
          if (i == 4) {
            pilih(
                s(R.string.tangga),
                new String[] {
                  "Indonesia",
                  "日本",
                  "USA",
                  "France",
                  "España",
                  "中国",
                  "Brasil",
                  "India",
                  "한국",
                  "UK",
                  s(R.string.global)
                },
                j ->
                    daring(
                        "",
                        "chart",
                        new String[] {
                              "id", "jp", "us", "fr", "es", "cn", "br", "in", "kr", "gb", "global"
                            }
                            [j],
                        false));
            return;
          }
          if (i == 2) {
            arsipTerbuka(kueri);
            return;
          }
          if (kueri.isEmpty()) {
            pesan(s(R.string.cari));
            return;
          }
          ingat(kueri);
          if (i == 0) youtube(kueri, null);
          if (i == 1)
            pilih(
                "Apple Music",
                new String[] {s(R.string.lagu), s(R.string.album), s(R.string.artis)},
                j -> daring(kueri, new String[] {"song", "album", "musicArtist"}[j], "id", false));
        });
  }

  private List<Katalog.Hasil> cariMusik(String kata, int jenis) throws Exception {
    String id = VideoResmi.id(Uri.parse(kata));
    if (jenis != 0 || id == null) return MusikPublik.cari(kata, jenis);
    return Collections.singletonList(MusikPublik.tautan(id));
  }

  private void cari() {
    var wadah = baris(isi);
    wadah.setBackground(bentuk(panel, 28));
    spasi(wadah, 5);
    var input = new EditText(this);
    ikon(wadah, R.drawable.cari, R.string.cari, 45, redup, () -> input.requestFocus());
    input.setHint(s(R.string.lagu) + ", " + s(R.string.artis) + ", " + s(R.string.album));
    input.setHintTextColor(redup);
    input.setTextColor(teks);
    input.setTextSize(16);
    input.setSingleLine();
    input.setInputType(
        android.text.InputType.TYPE_CLASS_TEXT
            | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
    input.setBackground(null);
    input.setMinHeight(dp(55));
    input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
    isi(wadah, input);
    var hapus = ikon(wadah, R.drawable.tutup, R.string.hapus, 45, redup, () -> input.setText(""));
    spasi(isi, 9);
    var tab = rel(isi);
    String[] jenis = {
      s(R.string.lagu),
      "Video",
      s(R.string.album),
      s(R.string.artis),
      s(R.string.daftar),
      s(R.string.koleksi)
    };
    for (int i = 0; i < jenis.length; i++) {
      int nomor = i;
      var c =
          cip(
              jenis[i],
              i == filterCari,
              () -> {
                filterCari = nomor;
                segarkan();
              });
      tab.addView(c);
      spasi(tab, 7);
      if (i == filterCari)
        c.post(() -> ((HorizontalScrollView) tab.getParent()).scrollTo(c.getLeft() - dp(72), 0));
    }
    var hasil = grup(false);
    isi.addView(hasil);
    input.setOnEditorActionListener(
        (v, aksi, acara) -> {
          if (!kueri.isEmpty()) ingat(kueri);
          getSystemService(android.view.inputmethod.InputMethodManager.class)
              .hideSoftInputFromWindow(input.getWindowToken(), 0);
          return true;
        });
    input.addTextChangedListener(
        new TextWatcher() {
          public void beforeTextChanged(CharSequence t, int a, int b, int c) {}

          public void onTextChanged(CharSequence t, int a, int b, int c) {}

          public void afterTextChanged(Editable t) {
            kueri = t.toString().trim();
            hapus.setVisibility(kueri.isEmpty() ? View.INVISIBLE : View.VISIBLE);
            hasil.removeAllViews();
            int tiket = ++giliranCari;
            String kata = kueri;
            int jenis = filterCari;
            if (jenis == 5) {
              var k = Aturan.normal(kata);
              var cocok =
                  pustaka.koleksi.values().stream()
                      .filter(
                          l ->
                              Aturan.normal(l.judul() + " " + l.artis() + " " + l.album())
                                  .contains(k))
                      .collect(Collectors.toList());
              if (!k.isEmpty()) {
                for (String nama : pustaka.daftar("daftar"))
                  if (Aturan.normal(nama).contains(k))
                    aksi(
                        hasil,
                        nama,
                        () -> {
                          detail = nama;
                          kunci = "p:" + nama;
                          bukaHalaman(R.string.opsi);
                        });
                var nama = new HashSet<String>();
                for (var l : cocok)
                  for (String item : new String[] {l.artis(), l.album()})
                    if (nama.size() < 4 && Aturan.normal(item).contains(k) && nama.add(item))
                      aksi(hasil, item, () -> kelompok(item, item.equals(l.album())));
              }
              if (cocok.isEmpty()) judul(hasil, s(R.string.hasil));
              else deret(hasil, cocok, 50);
              return;
            }
            if (kata.isEmpty()) {
              var lama = pustaka.daftar("cari");
              if (!lama.isEmpty()) {
                bagian(hasil, s(R.string.terakhircari), null);
                for (String item : lama.subList(0, Math.min(4, lama.size()))) {
                  var r = baris(hasil);
                  ikon(r, R.drawable.waktu, R.string.riwayat, 42, redup, () -> input.setText(item));
                  isi(r, label(item, 16, teks, false));
                  klik(
                      r,
                      () -> {
                        input.setText(item);
                        input.setSelection(item.length());
                      });
                  ikon(
                      r,
                      R.drawable.tutup,
                      R.string.hapus,
                      42,
                      redup,
                      () -> {
                        pustaka.balik("cari", item);
                        hasil.removeView(r);
                      });
                }
              }
              bagian(hasil, s(R.string.suasana), null);
              String[] suasana = {
                "Pop Indonesia", "Indie", "R&B", "K-Pop", "Jazz", "Lo-fi", "Rock", "Dangdut"
              };
              int[] warna = {
                0xffad4c3e,
                0xff376654,
                0xff754a88,
                0xffa33a68,
                0xff395789,
                0xff8a5b24,
                0xff514777,
                0xff226973
              };
              for (int i = 0; i < suasana.length; i += 2) {
                var r = baris(hasil);
                for (int j = i; j < i + 2; j++) {
                  String judul = suasana[j];
                  var kotak = grup(true);
                  kotak.setMinimumHeight(dp(73));
                  jarak(kotak, 14, 6);
                  kotak.setBackground(bentuk(warna[j], 17));
                  isi(kotak, label(judul, 15, Color.WHITE, true));
                  var simbol = new ImageView(Utama.this);
                  simbol.setImageResource(R.drawable.gelombang);
                  simbol.setColorFilter(0x83ffffff);
                  kotak.addView(simbol, dp(24), dp(24));
                  klik(
                      kotak,
                      () -> {
                        input.setText(judul);
                        input.setSelection(judul.length());
                      });
                  isi(r, kotak);
                  if (j == i) spasi(r, 10);
                }
                spasi(hasil, 10);
              }
              if (!etalase.tangga().isEmpty()) {
                bagian(hasil, s(R.string.tangga), () -> tanggaMusik("ID"));
                for (int i = 0; i < Math.min(6, etalase.tangga().size()); i++)
                  barisMusik(hasil, etalase.tangga(), i, true);
              }
              return;
            }
            var p =
                new com.google.android.material.progressindicator.LinearProgressIndicator(
                    Utama.this);
            p.setIndicatorColor(aksen);
            p.setTrackColor(panel);
            p.setIndeterminate(true);
            hasil.addView(p, MATCH_PARENT, dp(4));
            jam.postDelayed(
                () -> {
                  if (halaman != R.string.cari || tiket != giliranCari) return;
                  katalogDaring.execute(
                      () -> {
                        try {
                          var daftar = cariMusik(kata, jenis);
                          runOnUiThread(
                              () -> {
                                if (isDestroyed()
                                    || halaman != R.string.cari
                                    || tiket != giliranCari) return;
                                hasil.removeAllViews();
                                if (daftar.isEmpty()) {
                                  judul(hasil, s(R.string.hasil));
                                  return;
                                }
                                bagian(
                                    hasil,
                                    "YouTube Music",
                                    () -> {
                                      ingat(kata);
                                      bukaHasil(kata, daftar);
                                    });
                                for (int i = 0; i < daftar.size(); i++) {
                                  var h = daftar.get(i);
                                  if (jenis == 0) barisMusik(hasil, daftar, i, false);
                                  else barisGrup(hasil, h, jenis == 1);
                                }
                              });
                        } catch (Exception gagal) {
                          runOnUiThread(
                              () -> {
                                if (isDestroyed()
                                    || halaman != R.string.cari
                                    || tiket != giliranCari) return;
                                hasil.removeAllViews();
                                judul(hasil, s(R.string.gagalmuat));
                                aksi(hasil, s(R.string.ulangunduh), () -> input.setText(kata));
                              });
                        }
                      });
                },
                370);
          }
        });
    input.setText(kueri);
    input.setSelection(input.length());
  }

  private void youtube(String kata, Lagu videoLagu) {
    if (videoLagu != null) {
      new AlertDialog.Builder(this)
          .setTitle("YouTube Music")
          .setMessage(R.string.izinkatalog)
          .setNegativeButton(R.string.batal, null)
          .setNeutralButton(R.string.hubungkan, (d, i) -> youtubeAkun(kata, videoLagu))
          .setPositiveButton(
              android.R.string.ok,
              (d, i) ->
                  muatMusik(
                      kata,
                      () -> {
                        var hasil = MusikPublik.cari(kata, 1);
                        hasil.removeIf(
                            h ->
                                !Aturan.cocok(
                                    videoLagu.judul(),
                                    videoLagu.artis(),
                                    h.nama(),
                                    h.artis().replaceAll("(?i)VEVO$", "")));
                        return hasil;
                      },
                      true))
          .show();
      return;
    }
    pilih(
        "YouTube Music · " + kata,
        new String[] {
          s(R.string.lagu),
          "Video",
          s(R.string.album),
          s(R.string.artis),
          s(R.string.daftar),
          s(R.string.hubungkan),
          s(R.string.tautan)
        },
        i -> {
          if (i == 5) youtubeAkun(kata, null);
          else if (i == 6) bukaDiLuar(MusikPublik.ASAL + "search?q=" + Uri.encode(kata));
          else muatMusik(kata, () -> MusikPublik.cari(kata, i), false);
        });
  }

  private record HasilLama(String nama, List<Katalog.Hasil> lagu) {}

  private final Deque<HasilLama> jejakMusik = new ArrayDeque<>();

  private void muatMusik(
      String nama, java.util.concurrent.Callable<List<Katalog.Hasil>> proses, boolean otomatis) {
    int asal = halaman, giliran = ++permintaan;
    pesan("YouTube Music …");
    jalankan(
        () -> {
          var hasil = proses.call();
          return () -> {
            if (asal != halaman || giliran != permintaan) return;
            if (hasil.isEmpty()) {
              pesan(s(R.string.hasil));
              return;
            }
            if (otomatis) {
              putarVideo(hasil, false);
              return;
            }
            if (asal == KATALOG) jejakMusik.push(new HasilLama(judulKatalog, temuan));
            else jejakMusik.clear();
            temuan = hasil;
            judulKatalog = nama;
            bukaHalaman(KATALOG);
          };
        });
  }

  private void putarVideo(List<Katalog.Hasil> lagu, boolean vertikal) {
    putarVideo(lagu, vertikal, false);
  }

  private void putarVideo(List<Katalog.Hasil> lagu, boolean vertikal, boolean radio) {
    var daftar = new ArrayList<String>();
    for (var item : lagu) {
      String id = VideoResmi.id(Uri.parse(item.tautan()));
      if (id != null) daftar.add(id);
    }
    if (daftar.isEmpty()) {
      pesan(s(R.string.hasil));
      return;
    }
    mesin.pause();
    try {
      dialogVideo = VideoResmi.putar(this, daftar, vertikal, radio);
    } catch (RuntimeException e) {
      pesan(s(R.string.gagal));
    }
  }

  private void tanggaMusik(String wilayah) {
    String nama =
        s(R.string.tangga) + " · " + (wilayah.equals("ZZ") ? s(R.string.global) : wilayah);
    muatMusik(nama, () -> MusikPublik.tangga(wilayah), false);
  }

  private void youtubeAkun(String kata, Lagu videoLagu) {
    new AlertDialog.Builder(this)
        .setTitle("YouTube Music")
        .setMessage(R.string.izinkatalog)
        .setNegativeButton(R.string.batal, null)
        .setNeutralButton(
            R.string.tautan,
            (d, i) -> tautan("https://music.youtube.com/search?q=" + Uri.encode(kata)))
        .setPositiveButton(
            R.string.hubungkan,
            (d, i) ->
                akun.google(
                    token ->
                        jalankan(
                            () -> {
                              var hasil = Penyedia.cari(kata, token, videoLagu != null);
                              if (videoLagu != null)
                                hasil.removeIf(
                                    h ->
                                        !Aturan.cocok(
                                                videoLagu.judul(),
                                                videoLagu.artis(),
                                                h.nama(),
                                                h.artis().replaceAll("(?i)VEVO$", ""))
                                            || !h.nama()
                                                .toLowerCase(Locale.ROOT)
                                                .matches(".*(official|music video|m/v| mv).*"));
                              return () -> {
                                if (hasil.isEmpty()) {
                                  pesan(s(R.string.hasil));
                                  return;
                                }
                                temuan = hasil;
                                judulKatalog = kata;
                                bukaHalaman(KATALOG);
                              };
                            })))
        .show();
  }

  private List<String> artisRadar = Collections.emptyList();
  private List<Katalog.Hasil> cacheRadar = Collections.emptyList();
  private long batasRadar;

  private void radar(boolean rekomendasi) {
    var artis = new LinkedHashSet<>(Ringkasan.peringkat(new Ringkasan(pustaka, 0).artis));
    for (Lagu lagu : pustaka.ambil(pustaka.daftar("suka"))) artis.add(lagu.artis());
    artis.removeIf(n -> Aturan.normal(n).isEmpty());
    if (artis.isEmpty()) {
      pesan(s(R.string.hasil));
      return;
    }
    var pilihan = new ArrayList<>(artis).subList(0, Math.min(rekomendasi ? 5 : 3, artis.size()));
    String judul = s(rekomendasi ? R.string.pilihan : R.string.rilis);
    if (!rekomendasi && pilihan.equals(artisRadar) && SystemClock.elapsedRealtime() < batasRadar) {
      temuan = cacheRadar;
      judulKatalog = judul;
      bukaHalaman(KATALOG);
      return;
    }
    var dikenal = new HashSet<String>();
    for (Lagu lagu : pustaka.koleksi.values())
      dikenal.add(Katalog.identitas(lagu.artis(), lagu.judul()));
    new AlertDialog.Builder(this)
        .setTitle("Apple Music · " + judul)
        .setMessage(s(R.string.jaringan) + "\n\n" + String.join(", ", pilihan))
        .setNegativeButton(R.string.batal, null)
        .setPositiveButton(
            android.R.string.ok,
            (d, i) -> {
              int giliran = ++permintaan;
              int asal = halaman;
              pesan(judul + " …");
              jalankan(
                  () -> {
                    var hasil = Katalog.pilihanArtis(pilihan, dikenal, rekomendasi);
                    if (!rekomendasi)
                      hasil.sort(Comparator.comparing(Katalog.Hasil::tanggal).reversed());
                    else
                      Collections.shuffle(
                          hasil, new Random(java.time.LocalDate.now().toEpochDay()));
                    return () -> {
                      if (giliran != permintaan || asal != halaman) return;
                      if (hasil.isEmpty()) {
                        pesan(s(R.string.hasil));
                        return;
                      }
                      temuan = hasil;
                      if (!rekomendasi) {
                        artisRadar = new ArrayList<>(pilihan);
                        cacheRadar = hasil;
                        batasRadar = SystemClock.elapsedRealtime() + 1800000;
                      }
                      judulKatalog = judul;
                      bukaHalaman(KATALOG);
                    };
                  });
            })
        .show();
  }

  private void daring(String kata, String jenis, String negara, boolean rilis) {
    Runnable mulai =
        () -> {
          int tugas = ++permintaan;
          int sumber = halaman;
          if (!kata.isEmpty()) ingat(kata);
          pesan("Apple Music …");
          jalankan(
              () -> {
                var hasil =
                    negara.equals("global")
                        ? Katalog.dunia()
                        : Katalog.temukan(kata, jenis, negara);
                if (rilis) hasil.sort(Comparator.comparing(Katalog.Hasil::tanggal).reversed());
                return () -> {
                  if (tugas != permintaan || halaman != sumber) return;
                  if (hasil.isEmpty()) {
                    pesan(s(R.string.hasil));
                    return;
                  }
                  temuan = hasil;
                  judulKatalog =
                      jenis.equals("chart")
                          ? s(R.string.tangga) + " · " + negara.toUpperCase(Locale.ROOT)
                          : kata;
                  bukaHalaman(KATALOG);
                };
              });
        };
    if (kata.isEmpty()) mulai.run();
    else
      new AlertDialog.Builder(this)
          .setMessage(R.string.jaringan)
          .setNegativeButton(R.string.batal, null)
          .setPositiveButton(android.R.string.ok, (d, i) -> mulai.run())
          .show();
  }

  private void putarVarian(Lagu lagu) {
    if (AudioYouTube.sumber(lagu.alamat()) && lagu.format().equals("[]")) {
      audioTautan(VideoResmi.id(Uri.parse(lagu.alamat())));
      return;
    }
    var pilihan = Unduhan.format(lagu, s(R.string.asalsumber));
    if (pilihan.isEmpty()) {
      putar(Collections.singletonList(lagu), 0);
      return;
    }
    pilih(
        s(R.string.format),
        pilihan.stream()
            .map(
                f ->
                    f.nama()
                        + (f.ukuran() > 0
                            ? " · " + android.text.format.Formatter.formatFileSize(this, f.ukuran())
                            : ""))
            .toArray(String[]::new),
        i -> {
          mesin.setMediaItem(lagu.mediaDari(pilihan.get(i).alamat()));
          mesin.prepare();
          mesin.play();
          bukaHalaman(R.string.putar);
        });
  }

  private void kaitkan(String url, String nama) {
    if (pustaka.koleksi.isEmpty()) {
      tambah();
      return;
    }
    var lagu = new ArrayList<>(pustaka.koleksi.values());
    var opsi = new ArrayList<String>();
    for (var l : lagu) opsi.add(l.judul() + " · " + l.artis() + " · " + l.album());
    if (!pref("rekaman:" + url, "").isEmpty()) opsi.add(s(R.string.lepas));
    pilih(
        nama,
        opsi.toArray(new String[0]),
        i -> {
          var editor = pustaka.data.edit();
          if (i == lagu.size()) editor.remove("rekaman:" + url);
          else editor.putString("rekaman:" + url, lagu.get(i).alamat());
          editor.apply();
          if (halaman == R.string.opsi && !kunci.isEmpty()) pustaka.cocokkan(kunci);
          segarkan();
        });
  }

  private void menuRekaman(Katalog.Hasil item) {
    pilih(
        item.nama(),
        new String[] {s(R.string.audiohavana), "YouTube · Video", s(R.string.pasangkan)},
        i -> {
          if (i == 0) audioHavana(Collections.singletonList(item));
          if (i == 1) putarVideo(Collections.singletonList(item), false);
          if (i == 2) kaitkan(item.tautan(), item.nama());
        });
  }

  private void bukaGrup(Katalog.Hasil h) {
    if (halaman == R.string.cari && !kueri.isEmpty()) ingat(kueri);
    String dasar = MusikPublik.ASAL + "browse/";
    if (!h.tautan().startsWith(dasar)) {
      tautan(h.tautan());
      return;
    }
    String kode = h.tautan().substring(dasar.length());
    muatMusik(h.nama(), () -> MusikPublik.buka(kode, kode.startsWith("VL")).lagu(), false);
  }

  private void barisGrup(LinearLayout wadah, Katalog.Hasil h, boolean video) {
    var r = baris(wadah);
    jarak(r, 0, 7);
    var lagu = new Lagu(h.tautan(), h.nama(), h.artis(), h.nama(), h.gambar(), 0);
    r.addView(sampul(lagu, 56), dp(56), dp(56));
    spasi(r, 12);
    var nama = grup(false);
    nama.addView(label(h.nama(), 16, teks, true));
    nama.addView(label(h.artis(), 14, redup, false));
    isi(r, nama);
    if (h.tautan().startsWith(MusikPublik.ASAL + "browse/VL"))
      ikon(
          r,
          R.drawable.tambah,
          R.string.imporakun,
          46,
          aksen,
          () ->
              akun.tautan(
                  MusikPublik.ASAL
                      + "playlist?list="
                      + h.tautan().substring((MusikPublik.ASAL + "browse/VL").length())));
    klik(
        r,
        () -> {
          if (video) putarVideo(Collections.singletonList(h), false);
          else bukaGrup(h);
        });
  }

  private void katalog() {
    if (temuan.isEmpty()) {
      judul(isi, s(R.string.hasil));
      return;
    }
    boolean audio = VideoResmi.id(Uri.parse(temuan.get(0).tautan())) != null;
    if (audio) {
      var r = baris(isi);
      isi(r, tombol(s(R.string.putar), true, () -> mainkan(temuan, temuan.get(0))));
      spasi(r, 8);
      isi(r, tombol(s(R.string.unduh), false, () -> audioHavana(temuan)));
      ikon(
          r,
          R.drawable.opsi,
          R.string.opsi,
          48,
          teks,
          () ->
              pilih(
                  "YouTube",
                  new String[] {"Video", s(R.string.jelajah), s(R.string.audiohavana)},
                  i -> {
                    if (i == 2) audioHavana(temuan);
                    else putarVideo(temuan, i == 1);
                  }));
    }
    bagian(
        isi,
        temuan.get(0).tautan().contains("youtube.com")
            ? "YouTube Music · " + temuan.size()
            : "Apple Music ↗",
        null);
    for (int i = 0; i < temuan.size(); i++) {
      if (audio) barisMusik(isi, temuan, i, true);
      else barisGrup(isi, temuan.get(i), false);
    }
  }

  private void masukanTautan(String teks) {
    var cocok = android.util.Patterns.WEB_URL.matcher(teks);
    if (!cocok.find()) return;
    String url = cocok.group();
    new AlertDialog.Builder(this)
        .setTitle(R.string.imporakun)
        .setMessage(url)
        .setNegativeButton(R.string.batal, null)
        .setPositiveButton(android.R.string.ok, (d, i) -> akun.tautan(url))
        .show();
  }

  private Dialog dialogVideo;

  @Override
  void terimaArsip(List<Penyedia.Daftar> hasil) {
    akun.terima(hasil);
    kategori = R.string.daftar;
    bukaHalaman(R.string.koleksi);
  }

  @Override
  protected void onStart() {
    super.onStart();
    kanvas.visibilitas(true, mesin != null && mesin.isPlaying());
  }

  @Override
  protected void onStop() {
    kanvas.visibilitas(false, false);
    if (dialogVideo != null) {
      dialogVideo.dismiss();
      dialogVideo = null;
    }
    super.onStop();
  }

  private boolean daftarYouTube(String tujuan) {
    String asal = pref("akun:" + tujuan, pref("asal:" + tujuan, ""));
    if (!asal.isEmpty()) return !Penyedia.daftarMusik(asal).isEmpty();
    for (var baris : pustaka.daftar("luar:" + tujuan)) {
      try {
        return VideoResmi.id(Uri.parse(Penyedia.Entri.baca(baris).url())) != null;
      } catch (org.json.JSONException rusak) {
        // Periksa entri berikutnya.
      }
    }
    return false;
  }

  void pustakaYouTube() {
    var nama = new ArrayList<String>();
    for (String item : pustaka.daftar("daftar")) if (daftarYouTube("p:" + item)) nama.add(item);
    var opsi = new ArrayList<String>();
    opsi.add(s(pref("akunGoogle", "").isEmpty() ? R.string.hubungkan : R.string.sinkron));
    opsi.addAll(nama);
    pilih(
        "YouTube · " + pref("profilGoogle", s(R.string.koleksi)),
        opsi.toArray(new String[0]),
        i -> {
          if (i == 0) akun.imporGoogle("");
          else {
            detail = nama.get(i - 1);
            kunci = "p:" + detail;
            bukaHalaman(R.string.opsi);
          }
        });
  }

  private void audioDaftar(List<String> luar) {
    var daftar = new ArrayList<Katalog.Hasil>();
    for (String teks : luar) {
      try {
        var item = Penyedia.Entri.baca(teks);
        if (VideoResmi.id(Uri.parse(item.url())) != null)
          daftar.add(new Katalog.Hasil(item.judul(), item.artis(), "", item.url(), ""));
      } catch (org.json.JSONException rusak) {
        // Abaikan satu entri yang tidak lengkap.
      }
    }
    audioHavana(daftar);
  }

  private void audioTautan(String id) {
    audioHavana(
        Collections.singletonList(new Katalog.Hasil("", "", "", AudioYouTube.alamat(id), "")));
  }

  private void audioHavana(List<Katalog.Hasil> daftar) {
    var kode = new ArrayList<String>();
    var lokal = new HashMap<String, Lagu>();
    for (var item : daftar) {
      String id = VideoResmi.id(Uri.parse(item.tautan()));
      if (id == null) continue;
      kode.add(id);
      String alamat = AudioYouTube.alamat(id);
      var lagu = pustaka.koleksi.get(alamat);
      if (lagu != null && unduhan.ada(alamat)) lokal.put(id, lagu);
    }
    if (kode.isEmpty()) {
      pesan(s(R.string.hasil));
      return;
    }
    int giliran = ++permintaan;
    int asal = halaman;
    var dialog =
        new AlertDialog.Builder(this)
            .setTitle(R.string.audiohavana)
            .setMessage("0 / " + kode.size())
            .setNegativeButton(R.string.batal, (d, i) -> permintaan++)
            .setOnCancelListener(d -> permintaan++)
            .show();
    jalankan(
        () -> {
          var hasil = new ArrayList<Lagu>();
          var temuan = new HashMap<String, Lagu>();
          int nomor = 0;
          for (String id : kode) {
            if (giliran != permintaan || isDestroyed() || asal != halaman) break;
            int urut = ++nomor;
            runOnUiThread(
                () -> {
                  if (dialog.isShowing()) dialog.setMessage(urut + " / " + kode.size());
                });
            if (!temuan.containsKey(id)) {
              Lagu lagu = lokal.get(id);
              if (lagu == null || Unduhan.lokal(this, lagu.alamat()) == null) {
                try {
                  lagu = AudioYouTube.lagu(id, AudioYouTube.baca(id));
                } catch (Exception tidakTersedia) {
                  lagu = null;
                }
              }
              temuan.put(id, lagu);
            }
            if (temuan.get(id) != null) hasil.add(temuan.get(id));
          }
          return () -> {
            dialog.dismiss();
            if (giliran != permintaan || asal != halaman || isFinishing()) return;
            if (hasil.isEmpty()) {
              new AlertDialog.Builder(this)
                  .setTitle(R.string.audiohavana)
                  .setMessage(R.string.tidakcocok)
                  .setNegativeButton(R.string.batal, null)
                  .setPositiveButton("YouTube · Video", (d, i) -> putarVideo(daftar, false))
                  .show();
              return;
            }
            aksiAudio(hasil, kode.size());
          };
        });
  }

  private void aksiAudio(List<Lagu> daftar, int jumlah) {
    if (daftar.isEmpty()) {
      pesan(s(R.string.tidakcocok));
      return;
    }
    var opsi = new ArrayList<String>();
    opsi.add(s(R.string.putar));
    if (daftar.stream().anyMatch(l -> l.alamat().startsWith("https://"))) {
      opsi.add(s(R.string.unduh));
      if (daftar.size() == 1) opsi.add(s(R.string.format));
    }
    pilih(
        s(R.string.audiohavana) + " · " + daftar.size() + "/" + jumlah,
        opsi.toArray(new String[0]),
        i -> {
          for (var lagu : daftar) pustaka.koleksi.put(lagu.alamat(), lagu);
          pustaka.simpan();
          if (halaman == R.string.opsi && !kunci.isEmpty()) pustaka.cocokkan(kunci);
          if (i == 0) {
            putar(daftar, 0);
            bukaHalaman(R.string.putar);
          }
          if (i == 1)
            unduhan.pilih(
                daftar,
                () -> {
                  kategori = R.string.unduh;
                  bukaHalaman(R.string.koleksi);
                });
          if (i == 2) putarVarian(daftar.get(0));
        });
  }

  void tautan(String alamat) {
    String id = VideoResmi.id(Uri.parse(alamat));
    if (id == null) {
      bukaDiLuar(alamat);
      return;
    }
    pilih(
        "YouTube",
        new String[] {
          s(R.string.audiohavana),
          "YouTube · Video",
          "Radio · YouTube Music",
          s(R.string.jelajah) + " ↓",
          s(R.string.tautan)
        },
        i -> {
          if (i == 0) {
            for (var item : temuan) {
              if (id.equals(VideoResmi.id(Uri.parse(item.tautan())))) {
                audioHavana(Collections.singletonList(item));
                return;
              }
            }
            audioTautan(id);
            return;
          }
          if (i == 2) {
            int asal = halaman, giliran = ++permintaan;
            pesan("Radio …");
            jalankan(
                () -> {
                  var hasil = MusikPublik.radio(id);
                  return () -> {
                    if (giliran == permintaan && asal == halaman) putarVideo(hasil, false, true);
                  };
                });
            return;
          }
          if (i == 3) {
            int giliran = ++permintaan;
            int asal = halaman;
            jalankan(
                () -> {
                  var hasil = MusikPublik.radio(id);
                  return () -> {
                    if (giliran == permintaan && asal == halaman) putarVideo(hasil, true);
                  };
                });
            return;
          }
          if (i == 4) {
            bukaDiLuar(alamat);
            return;
          }
          mesin.pause();
          try {
            dialogVideo = VideoResmi.tampil(this, id);
          } catch (RuntimeException gagal) {
            pesan(s(R.string.gagal));
          }
        });
  }

  void bukaDiLuar(String alamat) {
    if (!alamat.startsWith("https://")) return;
    try {
      startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(alamat)));
    } catch (ActivityNotFoundException gagal) {
      pesan(s(R.string.gagal));
    }
  }

  private void mini() {
    var lagu = aktif();
    var kotak = grup(true);
    var batas = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
    batas.setMargins(dp(12), dp(4), dp(12), dp(2));
    miniatur = kotak;
    akar.addView(kotak, utama() ? akar.getChildCount() - 1 : akar.getChildCount(), batas);
    kotak.setBackground(bentuk(panelAksen(), 22));
    jarak(kotak, 10, 9);
    kotak.addView(sampul(lagu, 44), dp(44), dp(44));
    spasi(kotak, 10);
    var nama = grup(false);
    nama.addView(label(lagu.judul(), 15, teks, true));
    nama.addView(label(lagu.artis(), 13, redup, false));
    isi(kotak, nama);
    klik(kotak, () -> bukaHalaman(R.string.putar));
    kontrol = ikon(kotak, R.drawable.putar, R.string.putar, 46, kontras, this::jeda);
    kontrol.setBackground(bentuk(aksen, 24));
    perbaruiKontrol();
    ikon(kotak, R.drawable.lanjut, R.string.lanjut, 46, teks, mesin::seekToNext);
  }

  private int panelAksen() {
    return androidx.core.graphics.ColorUtils.blendARGB(panel, aksen, .10f);
  }

  private void penuh() {
    var lagu = aktif();
    boolean mobil = halaman == R.string.mobil;
    if (mobil)
      spasi(isi, Math.max(0, (getResources().getConfiguration().screenHeightDp - 485) / 2));
    var konfigurasi = getResources().getConfiguration();
    boolean lebar =
        !mobil
            && (konfigurasi.screenWidthDp >= 600
                || konfigurasi.screenWidthDp > konfigurasi.screenHeightDp);
    var wadah = lebar ? baris(isi) : isi;
    if (!mobil) {
      int ukuran =
          Math.min(
              350,
              Math.min(
                  getResources().getConfiguration().screenWidthDp - 62,
                  getResources().getConfiguration().screenHeightDp - 380));
      ukuran =
          lebar
              ? Math.max(
                  96,
                  Math.min(
                      320,
                      Math.min(konfigurasi.screenWidthDp / 3, konfigurasi.screenHeightDp - 100)))
              : Math.max(155, ukuran);
      var kotak = grup(false);
      kotak.setGravity(Gravity.CENTER);
      var gambar = sampul(lagu, ukuran);
      if (tampilVideo && mesin.getVideoSize().width > 0) {
        video = new TextureView(this);
        int tinggi =
            Math.max(
                1,
                Math.min(
                    ukuran, ukuran * mesin.getVideoSize().height / mesin.getVideoSize().width));
        kotak.addView(video, dp(ukuran), dp(tinggi));
        mesin.setVideoTextureView(video);
      } else {
        var bingkai = new FrameLayout(this);
        kotak.addView(bingkai, dp(ukuran), dp(ukuran));
        bingkai.addView(gambar, MATCH_PARENT, MATCH_PARENT);
        String klip = pref("kanvas:" + lagu.alamat(), "");
        if (!klip.isEmpty()) kanvas.tampil(bingkai, klip, mesin.isPlaying());
        else if (pustaka.data.getBoolean("gerak", false)
            && android.animation.ValueAnimator.areAnimatorsEnabled()) {
          gerak = android.animation.ValueAnimator.ofFloat(1f, 1.045f);
          gerak.setDuration(10000);
          gerak.setRepeatMode(android.animation.ValueAnimator.REVERSE);
          gerak.setRepeatCount(android.animation.ValueAnimator.INFINITE);
          gerak.addUpdateListener(
              a -> {
                float faktor = (float) a.getAnimatedValue();
                gambar.setScaleX(faktor);
                gambar.setScaleY(faktor);
                gambar.setTranslationX(dp(4) * (faktor - 1f) / .045f);
              });
          gerak.start();
        }
      }
      wadah.addView(kotak, lebar ? dp(ukuran) : MATCH_PARENT, WRAP_CONTENT);
      spasi(wadah, 18);
      klik(gambar, () -> bukaHalaman(R.string.lirik));
    }
    var bawah = grup(false);
    if (lebar) isi(wadah, bawah);
    else wadah.addView(bawah, MATCH_PARENT, WRAP_CONTENT);
    var info = baris(bawah);
    var nama = grup(false);
    var judul = label(lagu.judul(), mobil ? 36 : 27, teks, true);
    judul.setMaxLines(2);
    nama.addView(judul);
    nama.addView(label(lagu.artis(), 18, redup, false));
    isi(info, nama);
    boolean suka = pustaka.daftar("suka").contains(lagu.alamat());
    var hati =
        ikon(
            info,
            R.drawable.suka,
            R.string.suka,
            52,
            suka ? kontras : aksen,
            () -> {
              pustaka.balik("suka", lagu.alamat());
              segarkan();
            });
    if (suka) hati.setBackground(bentuk(aksen, 26));
    spasi(bawah, 16);
    posisi = new SeekBar(this);
    posisi.setProgressTintList(android.content.res.ColorStateList.valueOf(aksen));
    posisi.setThumbTintList(android.content.res.ColorStateList.valueOf(aksen));
    posisi.setOnSeekBarChangeListener(
        new SeekBar.OnSeekBarChangeListener() {
          public void onProgressChanged(SeekBar v, int nilai, boolean pengguna) {
            if (pengguna) mesin.seekTo(nilai);
          }

          public void onStartTrackingTouch(SeekBar v) {}

          public void onStopTrackingTouch(SeekBar v) {}
        });
    bawah.addView(posisi, MATCH_PARENT, dp(40));
    durasi = label("", 13, redup, false);
    durasi.setGravity(Gravity.CENTER);
    bawah.addView(durasi, MATCH_PARENT, WRAP_CONTENT);
    spasi(bawah, 12);
    var utama = baris(bawah);
    utama.setGravity(Gravity.CENTER);
    int ukuran =
        mobil
            ? Math.min(100, (getResources().getConfiguration().screenWidthDp - 64) / 3)
            : Math.min(64, (getResources().getConfiguration().screenWidthDp - 140) / 3);
    if (!mobil)
      ikon(
          utama,
          R.drawable.acak,
          R.string.acak,
          44,
          mesin.getShuffleModeEnabled() ? aksen : redup,
          () -> {
            mesin.setShuffleModeEnabled(!mesin.getShuffleModeEnabled());
            segarkan();
          });
    ikon(utama, R.drawable.lalu, R.string.lalu, ukuran, teks, mesin::seekToPrevious);
    kontrol = ikon(utama, R.drawable.putar, R.string.putar, ukuran + 18, kontras, this::jeda);
    kontrol.setBackground(bentuk(aksen, 32));
    perbaruiKontrol();
    ikon(utama, R.drawable.lanjut, R.string.lanjut, ukuran, teks, mesin::seekToNext);
    if (!mobil) {
      var ulang =
          ikon(
              utama,
              R.drawable.ulang,
              R.string.ulang,
              44,
              mesin.getRepeatMode() == 0 ? redup : aksen,
              () -> {
                mesin.setRepeatMode((mesin.getRepeatMode() + 1) % 3);
                segarkan();
              });
      if (mesin.getRepeatMode() == 1) ulang.setBackground(bentuk(panel, 22));
    }
    spasi(bawah, 14);
    var lompat = baris(bawah);
    for (int detik : new int[] {-10, -5, 5, 10}) {
      isi(
          lompat,
          tombol(
              (detik > 0 ? "+" : "") + detik + " s",
              false,
              () -> mesin.seekTo(Math.max(0, mesin.getCurrentPosition() + detik * 1000L))));
      spasi(lompat, 4);
    }
    if (!mobil) {
      spasi(bawah, 12);
      if (mesin.getVideoSize().width > 0) {
        aksi(
            bawah,
            tampilVideo ? s(R.string.sampul) : "Video",
            () -> {
              tampilVideo = !tampilVideo;
              segarkan();
            });
        spasi(bawah, 8);
      }
      var opsi = baris(bawah);
      isi(opsi, tombol(s(R.string.lirik), false, () -> bukaHalaman(R.string.lirik)));
      spasi(opsi, 8);
      isi(opsi, tombol(s(R.string.antre), false, () -> bukaHalaman(R.string.antre)));
    }
  }

  private void alat() {
    pilih(
        aktif().judul(),
        new String[] {
          s(R.string.mobil),
          s(R.string.waktu),
          s(R.string.kecepatan),
          "Equalizer",
          s(R.string.opsi),
          "Video · YouTube Music",
          "Canvas"
        },
        i -> {
          if (i == 0) bukaHalaman(R.string.mobil);
          if (i == 1)
            pilih(
                s(R.string.waktu),
                new String[] {
                  s(R.string.mati), s(R.string.akhir), "15 min", "30 min", "60 min", "90 min"
                },
                j -> {
                  int menit = new int[] {0, -1, 15, 30, 60, 90}[j];
                  pustaka
                      .data
                      .edit()
                      .putLong(
                          "tidur", menit <= 0 ? menit : System.currentTimeMillis() + menit * 60000L)
                      .apply();
                });
          if (i == 2)
            pilih(
                s(R.string.kecepatan),
                new String[] {"0.5×", "0.75×", "1×", "1.25×", "1.5×", "2×"},
                j -> mesin.setPlaybackSpeed(new float[] {.5f, .75f, 1f, 1.25f, 1.5f, 2f}[j]));
          if (i == 3) equalizer();
          if (i == 4) opsi(aktif());
          if (i == 6) pilihKanvas(aktif());
          if (i == 5 && aktif() != null) youtube(aktif().judul() + " " + aktif().artis(), aktif());
        });
  }

  private void equalizer() {
    var efek = Pemutar.efek;
    if (efek == null) {
      pesan(s(R.string.gagal));
      return;
    }
    var grup = grup(false);
    jarak(grup, 18, 12);
    try {
      short[] rentang = efek.getBandLevelRange();
      var aktifkan = new android.widget.Switch(this);
      aktifkan.setText("Equalizer");
      aktifkan.setChecked(efek.getEnabled());
      aktifkan.setOnCheckedChangeListener(
          (t, aktif) -> {
            if (efek != Pemutar.efek) return;
            try {
              efek.setEnabled(aktif);
              pustaka.data.edit().putBoolean("equalizer", aktif).apply();
            } catch (RuntimeException gagal) {
              pesan(s(R.string.gagal));
            }
          });
      grup.addView(aktifkan);
      var preset = new Button(this);
      preset.setText("Preset");
      grup.addView(preset);
      var bilahSemua = new ArrayList<SeekBar>();
      preset.setOnClickListener(
          v -> {
            String[] nama = new String[efek.getNumberOfPresets() + 1];
            nama[0] = "Flat";
            for (short i = 1; i < nama.length; i++) nama[i] = efek.getPresetName((short) (i - 1));
            pilih(
                "Equalizer",
                nama,
                i -> {
                  if (efek != Pemutar.efek) return;
                  try {
                    if (i > 0) efek.usePreset((short) (i - 1));
                    for (short j = 0; j < bilahSemua.size(); j++) {
                      if (i == 0) efek.setBandLevel(j, (short) 0);
                      bilahSemua.get(j).setProgress(efek.getBandLevel(j) - rentang[0]);
                    }
                    preset.setText(nama[i]);
                  } catch (RuntimeException gagal) {
                    pesan(s(R.string.gagal));
                  }
                });
          });
      for (short i = 0; i < efek.getNumberOfBands(); i++) {
        short pita = i;
        var judul = new TextView(this);
        judul.setText(efek.getCenterFreq(i) / 1000 + " Hz");
        grup.addView(judul);
        var bilah = new SeekBar(this);
        bilah.setMax(rentang[1] - rentang[0]);
        bilah.setProgress(efek.getBandLevel(i) - rentang[0]);
        bilah.setOnSeekBarChangeListener(
            new SeekBar.OnSeekBarChangeListener() {
              public void onProgressChanged(SeekBar v, int p, boolean pengguna) {
                if (efek != Pemutar.efek) return;
                try {
                  efek.setBandLevel(pita, (short) (p + rentang[0]));
                  pustaka.data.edit().putInt("eq" + pita, p + rentang[0]).apply();
                } catch (RuntimeException gagal) {
                  pesan(s(R.string.gagal));
                }
              }

              public void onStartTrackingTouch(SeekBar v) {}

              public void onStopTrackingTouch(SeekBar v) {}
            });
        bilahSemua.add(bilah);
        grup.addView(bilah, MATCH_PARENT, dp(44));
      }
      if (Pemutar.penguat != null) Pemutar.penguat.kontrol(this, grup);
      var bungkus = new ScrollView(this);
      bungkus.addView(grup);
      new AlertDialog.Builder(this).setTitle("Equalizer").setView(bungkus).show();
    } catch (RuntimeException gagal) {
      pesan(s(R.string.gagal));
    }
  }

  private void antrean() {
    for (int i = 0; i < mesin.getMediaItemCount(); i++) {
      int indeks = i;
      var item = mesin.getMediaItemAt(i);
      var baris = baris(isi);
      var gagang = label("☰  ", 18, redup, false);
      gagang.setContentDescription(s(R.string.urut));
      gagang.setMinHeight(dp(48));
      baris.addView(gagang);
      gagang.setOnLongClickListener(
          v ->
              v.startDragAndDrop(
                  ClipData.newPlainText("Havana", ""),
                  new View.DragShadowBuilder(baris),
                  indeks,
                  0));
      baris.setOnDragListener(
          (v, e) -> {
            if (!(e.getLocalState() instanceof Integer)) return false;
            switch (e.getAction()) {
              case DragEvent.ACTION_DRAG_ENTERED:
                v.setBackgroundColor(panelAksen());
                break;
              case DragEvent.ACTION_DRAG_EXITED:
              case DragEvent.ACTION_DRAG_ENDED:
                v.setBackgroundColor(0);
                break;
              case DragEvent.ACTION_DRAG_LOCATION:
                int[] titik = new int[2];
                v.getLocationInWindow(titik);
                float y = titik[1] + e.getY();
                if (y < dp(140)) gulir.scrollBy(0, -dp(12));
                if (y > akar.getHeight() - dp(100)) gulir.scrollBy(0, dp(12));
                break;
              case DragEvent.ACTION_DROP:
                int asal = (Integer) e.getLocalState();
                if (asal != indeks && Math.max(asal, indeks) < mesin.getMediaItemCount()) {
                  mesin.moveMediaItem(asal, indeks);
                  jam.post(this::segarkan);
                }
            }
            return true;
          });
      var nama =
          label(
              (i + 1) + "   " + item.mediaMetadata.title,
              16,
              i == mesin.getCurrentMediaItemIndex() ? aksen : teks,
              true);
      isi(baris, nama);
      klik(
          baris,
          () -> {
            mesin.seekToDefaultPosition(indeks);
            mesin.prepare();
            mesin.play();
          });
      ikon(
          baris,
          R.drawable.opsi,
          R.string.opsi,
          48,
          teks,
          () ->
              pilih(
                  "" + item.mediaMetadata.title,
                  new String[] {s(R.string.naik), s(R.string.turun), s(R.string.hapus)},
                  j -> {
                    if (j == 0 && indeks > 0) mesin.moveMediaItem(indeks, indeks - 1);
                    if (j == 1 && indeks + 1 < mesin.getMediaItemCount())
                      mesin.moveMediaItem(indeks, indeks + 1);
                    if (j == 2) mesin.removeMediaItem(indeks);
                    segarkan();
                  }));
    }
  }

  private void pilihLirik() {
    tujuanLirik = aktif().alamat();
    buka(LIRIK);
  }

  private void lirik() {
    judul(isi, aktif().judul());
    String isiBerkas = pref("lrc:" + aktif().alamat(), "");
    mini();
    aksi(isi, s(R.string.cari) + " · LRCLIB", () -> PencariLirik.tampil(this, aktif()));
    if (isiBerkas.isEmpty()) {
      aksi(isi, s(R.string.berkas) + " · LRC / TXT", this::pilihLirik);
      return;
    }
    aksi(
        isi,
        gayaLirik == 0 ? "Aa · Classic" : "Aa · Fokus",
        () -> {
          gayaLirik = 1 - gayaLirik;
          pustaka.data.edit().putInt("gaya", gayaLirik).apply();
          segarkan();
        });
    var baris = Lirik.baca(isiBerkas);
    if (baris.isEmpty()) {
      var teksBiasa = label(isiBerkas, 20, teks, false);
      teksBiasa.setMaxLines(Integer.MAX_VALUE);
      teksBiasa.setTextIsSelectable(true);
      isi.addView(teksBiasa);
    }
    if (!baris.isEmpty()) {
      var barisTeks = baris.values().stream().filter(t -> !t.isEmpty()).toArray(String[]::new);
      aksi(
          isi,
          s(R.string.pilihbaris),
          () -> {
            boolean[] dipilih = new boolean[barisTeks.length];
            var lagu = aktif();
            new AlertDialog.Builder(this)
                .setTitle(lagu.judul())
                .setMultiChoiceItems(barisTeks, dipilih, (d, i, b) -> dipilih[i] = b)
                .setPositiveButton(
                    R.string.bagikan,
                    (d, i) -> {
                      var teks = new StringJoiner("\n");
                      for (int j = 0; j < dipilih.length; j++)
                        if (dipilih[j]) teks.add(barisTeks[j]);
                      if (teks.length() > 0)
                        Kartu.bagikan(
                            this, teks.toString(), lagu.judul() + " · " + lagu.artis(), null);
                    })
                .show();
          });
    }
    for (var entri : baris.entrySet()) {
      var t = label(entri.getValue(), gayaLirik == 0 ? 23 : 17, redup, gayaLirik == 0);
      t.setMaxLines(6);
      t.setGravity(gayaLirik == 0 ? Gravity.START : Gravity.CENTER);
      if (gayaLirik == 0) t.setAlpha(.6f);
      jarak(t, 0, 10);
      klik(t, () -> mesin.seekTo(entri.getKey()));
      t.setOnLongClickListener(
          v -> {
            Kartu.bagikan(
                this, t.getText().toString(), aktif().judul() + " · " + aktif().artis(), null);
            return true;
          });
      teksLirik.put(entri.getKey(), t);
      isi.addView(t);
    }
    spasi(isi, 180);
  }

  private void statistik() {
    var data = new Ringkasan(pustaka, 0);
    var angka = label(data.total / 60000 + " " + s(R.string.menit), 40, aksen, true);
    isi.addView(angka);
    isi.addView(
        label(
            data.lagu.size()
                + " "
                + s(R.string.lagu)
                + "   ·   "
                + data.artis.size()
                + " "
                + s(R.string.artis),
            16,
            redup,
            false));
    var grafik = baris(isi);
    grafik.setGravity(Gravity.BOTTOM);
    jarak(grafik, 0, 18);
    long maks = Math.max(1, Arrays.stream(data.hari).max().orElse(1));
    for (int i = 0; i < 7; i++) {
      var kolom = grup(false);
      kolom.setGravity(Gravity.CENTER);
      var batang = new View(this);
      batang.setBackground(bentuk(i == 6 ? aksen : panelAksen(), 10));
      kolom.addView(batang, dp(24), dp(6 + (int) (110 * data.hari[i] / maks)));
      spasi(kolom, 6);
      kolom.addView(
          label("" + java.time.LocalDate.now().minusDays(6 - i).getDayOfMonth(), 13, redup, false));
      isi(grafik, kolom);
    }
    if (data.sesi == 0) return;
    judul(isi, s(R.string.jam) + " · " + data.puncak() + ":00");
    var grafikJam = baris(isi);
    grafikJam.setGravity(Gravity.BOTTOM);
    long puncak = Math.max(1, data.jam[data.puncak()]);
    for (int h = 0; h < 24; h++) {
      int jam = h;
      var kolom = grup(false);
      kolom.setGravity(Gravity.CENTER);
      var batang = new View(this);
      batang.setBackground(bentuk(h == data.puncak() ? aksen : panelAksen(), 5));
      kolom.addView(batang, dp(9), dp(4 + (int) (data.jam[h] * 80 / puncak)));
      klik(kolom, () -> pesan(jam + ":00 · " + waktu(data.jam[jam])));
      isi(grafikJam, kolom);
    }
    var angkaJam = baris(isi);
    for (String label : new String[] {"00", "06", "12", "18"})
      isi(angkaJam, label(label, 12, redup, false));
    if (!data.genre.isEmpty()) {
      judul(isi, s(R.string.genre));
      for (String nama :
          Ringkasan.peringkat(data.genre).stream().limit(5).collect(Collectors.toList())) {
        var baris = baris(isi);
        isi(baris, label(nama, 16, teks, true));
        baris.addView(label(waktu(data.genre.get(nama)), 14, redup, false));
      }
    }
    aksi(
        isi,
        s(R.string.rekap),
        () -> {
          var tahun = new ArrayList<>(data.tahun);
          pilih(
              s(R.string.rekap),
              tahun.stream().map(String::valueOf).toArray(String[]::new),
              i -> arsip(tahun.get(i)));
        });
    judul(isi, s(R.string.artis));
    for (String nama :
        Ringkasan.peringkat(data.artis).stream().limit(5).collect(Collectors.toList())) {
      var baris = baris(isi);
      jarak(baris, 0, 6);
      isi(baris, label(nama, 16, teks, true));
      baris.addView(label(waktu(data.artis.get(nama)), 14, redup, false));
      klik(baris, () -> kelompok(nama, false));
    }
    judul(isi, s(R.string.sering));
    deret(isi, pustaka.ambil(Ringkasan.peringkat(data.lagu)), 10);
  }

  private void arsip(int tahun) {
    var data = new Ringkasan(pustaka, tahun);
    if (data.sesi == 0) {
      pesan(s(R.string.kosong));
      return;
    }
    String nama = "Havana · " + tahun;
    pilih(
        nama,
        new String[] {
          s(R.string.rekap), s(R.string.putar), s(R.string.simpan) + " · " + s(R.string.daftar)
        },
        i -> {
          var peringkat = Ringkasan.peringkat(data.lagu);
          if (i == 0) rekap(tahun, 0);
          if (i == 1) putar(pustaka.ambil(peringkat), 0);
          if (i == 2) {
            if (!pustaka.daftar("daftar").contains(nama)) pustaka.balik("daftar", nama);
            pustaka.ubah("p:" + nama, peringkat);
            pesan(nama + " ✓");
          }
        });
  }

  private void rekap(int tahun, int nomor) {
    var data = new Ringkasan(pustaka, tahun);
    if (data.sesi == 0) return;
    var teratas = pustaka.ambil(Ringkasan.peringkat(data.lagu));
    String[] cerita = {
      data.total / 60000 + " " + s(R.string.menit),
      data.sesi + " ×",
      data.lagu.size() + " " + s(R.string.lagu),
      data.artis.size() + " " + s(R.string.artis),
      data.puncak() + ":00",
      s(R.string.artis) + " #1\n" + Ringkasan.peringkat(data.artis).get(0),
      s(R.string.lagu) + " #1\n" + teratas.get(0).judul(),
      teratas.stream().limit(5).map(Lagu::judul).collect(Collectors.joining("\n"))
    };
    String nama = "Havana · " + tahun + "   " + (nomor + 1) + "/8";
    var kartu = label(cerita[nomor], 28, kontras, true);
    kartu.setMaxLines(8);
    kartu.setOnTouchListener(
        new View.OnTouchListener() {
          float awal;

          public boolean onTouch(View v, MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) awal = e.getX();
            if (e.getAction() == MotionEvent.ACTION_UP) {
              int tujuan = nomor + (e.getX() - awal > dp(30) ? -1 : 1);
              if (tujuan >= 0 && tujuan < 8) {
                if (v.getTag() instanceof AlertDialog dialog) dialog.dismiss();
                rekap(tahun, tujuan);
              }
            }
            return true;
          }
        });
    kartu.setBackgroundColor(aksen);
    jarak(kartu, 22, 60);
    var ceritaDialog =
        new AlertDialog.Builder(this)
            .setTitle(nama)
            .setView(kartu)
            .setNeutralButton(
                R.string.bagikan, (d, i) -> Kartu.bagikan(this, cerita[nomor], nama, null))
            .setPositiveButton(
                nomor == 7 ? R.string.putar : R.string.lanjut,
                (d, i) -> {
                  if (nomor < 7) rekap(tahun, nomor + 1);
                  else putar(teratas, 0);
                })
            .show();
    kartu.setTag(ceritaDialog);
  }

  @Override
  void hentikan() {
    if (mesin != null) {
      mesin.stop();
      mesin.clearMediaItems();
    }
  }

  private void atur(String nama, String nilai) {
    pustaka.data.edit().putString(nama, nilai).apply();
    getIntent().setAction(Intent.ACTION_MAIN);
    recreate();
  }

  private void bahasa() {
    pilih(s(R.string.bahasa), BAHASA, i -> atur("bahasa", KODE[i]));
  }

  private int warnaSampul(Lagu lagu) {
    if (!lagu.gambar().isEmpty()) {
      var sumber =
          com.bumptech.glide.Glide.with(getApplicationContext())
              .asBitmap()
              .load(lagu.gambar())
              .disallowHardwareConfig()
              .submit(24, 24);
      try {
        Bitmap piksel = sumber.get(5, java.util.concurrent.TimeUnit.SECONDS);
        float[] hsv = new float[3];
        int terbaik = piksel.getPixel(0, 0);
        float nilai = -1;
        for (int x = 0; x < piksel.getWidth(); x++)
          for (int y = 0; y < piksel.getHeight(); y++) {
            int rgb = piksel.getPixel(x, y);
            Color.colorToHSV(rgb, hsv);
            if (hsv[1] * hsv[2] > nilai) {
              terbaik = rgb;
              nilai = hsv[1] * hsv[2];
            }
          }
        return terbaik;
      } catch (Exception gagal) {
        // Bila sampul tidak tersedia, ambil warna dari ilustrasi yang dipakai pemutar.
      } finally {
        com.bumptech.glide.Glide.with(getApplicationContext()).clear(sumber);
      }
    }
    Bitmap bitmap = Bitmap.createBitmap(20, 20, Bitmap.Config.ARGB_8888);
    var seni = new Sampul(lagu.album().isEmpty() ? lagu.judul() : lagu.album());
    seni.setBounds(0, 0, 20, 20);
    seni.draw(new Canvas(bitmap));
    return bitmap.getPixel(9, 7);
  }

  private void setelan() {
    judul(isi, s(R.string.tema));
    for (int i = 0; i < TEMA.length; i += 3) {
      var baris = baris(isi);
      for (int j = i; j < i + 3; j++) {
        String nama = TEMA[j];
        var t = tombol(nama, false, () -> atur("tema", nama));
        t.setTextSize(13);
        jarak(t, 2, 8);
        t.setTextColor(WARNA[j]);
        var latarTema = bentuk(DASAR[j], 14);
        latarTema.setStroke(dp(1), pref("tema", "Havana").equals(nama) ? WARNA[j] : panel);
        t.setBackground(latarTema);
        isi(baris, t);
        spasi(baris, 4);
      }
      spasi(isi, 4);
    }
    if (Build.VERSION.SDK_INT >= 31)
      aksi(isi, s(R.string.tema) + " · " + s(R.string.sistem), () -> atur("tema", "system"));
    aksi(
        isi,
        s(R.string.tema) + " · " + s(R.string.sampul),
        () -> {
          if (aktif() == null) {
            pesan(s(R.string.kosong));
            return;
          }
          Lagu lagu = aktif();
          jalankan(
              () -> {
                int warna = warnaSampul(lagu);
                return () -> {
                  pustaka.data.edit().putInt("warna", warna).apply();
                  atur("tema", "cover");
                };
              });
        });
    aksi(
        isi,
        s(R.string.mode),
        () ->
            pilih(
                s(R.string.mode),
                new String[] {s(R.string.gelap), s(R.string.terang), "AMOLED", s(R.string.sistem)},
                i -> atur("mode", new String[] {"gelap", "terang", "oled", "sistem"}[i])));
    aksi(isi, s(R.string.bahasa), this::bahasa);
    for (int kode : new int[] {R.string.radio, R.string.gerak}) {
      String kunci = kode == R.string.radio ? "radio" : "gerak";
      boolean nilai = pustaka.data.getBoolean(kunci, false);
      aksi(
          isi,
          s(kode) + (nilai ? "  ✓" : "  ○"),
          () -> {
            pustaka.data.edit().putBoolean(kunci, !nilai).apply();
            segarkan();
          });
    }
    aksi(
        isi,
        "Crossfade · " + pustaka.data.getInt("transisi", 0) + " s",
        () ->
            pilih(
                "Crossfade",
                new String[] {s(R.string.mati), "2 s", "4 s", "6 s", "8 s", "12 s"},
                i -> {
                  pustaka.data.edit().putInt("transisi", new int[] {0, 2, 4, 6, 8, 12}[i]).apply();
                  segarkan();
                }));
    String[] modeData = {"otomatis", "instan", "hemat"};
    String[] modeNama = {s(R.string.wifi), s(R.string.instan), s(R.string.hemat)};
    aksi(
        isi,
        s(R.string.data)
            + " · "
            + modeNama[Math.max(0, Arrays.asList(modeData).indexOf(pref("jaringan", "otomatis")))],
        () ->
            pilih(
                s(R.string.data),
                modeNama,
                i -> {
                  pustaka.data.edit().putString("jaringan", modeData[i]).apply();
                  segarkan();
                }));
    boolean hening = pustaka.data.getBoolean("hening", false);
    aksi(
        isi,
        s(R.string.hening) + (hening ? "  ✓" : "  ○"),
        () -> {
          pustaka.data.edit().putBoolean("hening", !hening).apply();
          segarkan();
        });
    judul(isi, s(R.string.koleksi));
    aksi(
        isi,
        s(R.string.cadang),
        () ->
            new AlertDialog.Builder(this)
                .setMessage(R.string.privasi)
                .setNegativeButton(R.string.batal, null)
                .setPositiveButton(R.string.simpan, (d, i) -> buka(CADANGAN))
                .show());
    aksi(isi, s(R.string.pulih), () -> buka(PULIHKAN));
    aksi(
        isi,
        s(R.string.bersih),
        () ->
            new AlertDialog.Builder(this)
                .setMessage(s(R.string.bersih) + "?")
                .setNegativeButton(R.string.batal, null)
                .setPositiveButton(
                    R.string.hapus,
                    (d, i) -> pustaka.data.edit().remove("riwayat").remove("cari").apply())
                .show());
    judul(isi, "Havana " + BuildConfig.VERSION_NAME + " · GPLv3");
    boolean periksa = pustaka.data.getBoolean("cekVersi", true);
    aksi(
        isi,
        s(R.string.otomatis) + (periksa ? " ✓" : " ○"),
        () -> {
          pustaka.data.edit().putBoolean("cekVersi", !periksa).apply();
          Pembaruan.jadwal(this, !periksa);
          if (!periksa && Build.VERSION.SDK_INT >= 33)
            requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 96);
          segarkan();
        });
    aksi(isi, s(R.string.sekarang), () -> Pembaruan.tampil(this));
    aksi(isi, s(R.string.pembaruan), () -> tautan("https://github.com/hairift/Havana/releases"));
  }
}
