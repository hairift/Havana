package id.hairift.havana;

import static android.view.ViewGroup.LayoutParams.*;

import android.app.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import androidx.core.graphics.ColorUtils;
import com.bumptech.glide.Glide;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.navigation.NavigationBarView;
import java.util.*;

abstract class Layar extends androidx.activity.ComponentActivity {
  Pustaka pustaka;
  int latar, panel, teks, redup, aksen, kontras;
  static final String[] TEMA = {
    "Havana",
    "Karang",
    "Laguna",
    "Mawar",
    "Lavender",
    "Mangga",
    "Kopi",
    "Safir",
    "Mint",
    "Senja",
    "Spider-Man",
    "Batman",
    "Hulk",
    "Iron Man",
    "Black Panther",
    "Aang",
    "Sakura",
    "Aurora"
  };
  static final int[] WARNA = {
    0xffcef583,
    0xffff8268,
    0xff59ced9,
    0xffff95be,
    0xffbea2ff,
    0xffffbe49,
    0xffd9ad89,
    0xff8db3ff,
    0xff6befbb,
    0xffff985b,
    0xffff424f,
    0xffffd644,
    0xff95db44,
    0xffffbc41,
    0xffba8aff,
    0xff7edfff,
    0xffe797ae,
    0xff69f2de
  };
  static final int[] DASAR = {
    0xff16171b,
    0xff251715,
    0xff0b2227,
    0xff281725,
    0xff201a2b,
    0xff241e14,
    0xff241b17,
    0xff101b32,
    0xff10231f,
    0xff2f1927,
    0xff0b2253,
    0xff131416,
    0xff281937,
    0xff580f18,
    0xff110f1d,
    0xff1a3044,
    0xff352531,
    0xff161635
  };
  static final String[] BAHASA = {
    "Bahasa Indonesia", "English", "中文", "日本語", "Español", "Français"
  };
  static final String[] KODE = {"id", "en", "zh", "ja", "es", "fr"};

  @Override
  protected void attachBaseContext(android.content.Context asal) {
    String bahasa = asal.getSharedPreferences("pustaka", 0).getString("bahasa", "");
    if (!bahasa.isEmpty()) {
      var aturan = new android.content.res.Configuration(asal.getResources().getConfiguration());
      aturan.setLocale(Locale.forLanguageTag(bahasa));
      asal = asal.createConfigurationContext(aturan);
    }
    super.attachBaseContext(asal);
  }

  @Override
  protected void onCreate(Bundle keadaan) {
    super.onCreate(keadaan);
    pustaka = new Pustaka(this);
    terapkanPalet();
  }

  void terapkanPalet() {
    int i = Math.max(0, Arrays.asList(TEMA).indexOf(pref("tema", "Havana")));
    String mode = pref("mode", "gelap");
    boolean terang =
        mode.equals("terang")
            || mode.equals("sistem") && (getResources().getConfiguration().uiMode & 48) == 16;
    aksen = WARNA[i];
    if (Build.VERSION.SDK_INT >= 31 && pref("tema", "").equals("system"))
      aksen = getColor(android.R.color.system_accent1_200);
    if (pref("tema", "").equals("cover")) aksen = pustaka.data.getInt("warna", aksen);
    latar =
        terang
            ? ColorUtils.blendARGB(Color.WHITE, aksen, .09f)
            : mode.equals("oled") ? Color.BLACK : DASAR[i];
    teks = terang ? 0xff18181c : 0xfff8f7f2;
    panel = ColorUtils.blendARGB(latar, teks, terang ? .065f : .078f);
    redup = ColorUtils.blendARGB(teks, latar, .32f);
    aksen |= 0xff000000;
    while (ColorUtils.calculateContrast(aksen, latar) < 4.5)
      aksen = ColorUtils.blendARGB(aksen, teks, .12f);
    kontras =
        ColorUtils.calculateContrast(0xff14151a, aksen)
                > ColorUtils.calculateContrast(Color.WHITE, aksen)
            ? 0xff14151a
            : Color.WHITE;
    pustaka.data.edit().putInt("aksenWidget", aksen).apply();
    getWindow().setBackgroundDrawable(new ColorDrawable(latar));
    androidx.core.view.WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
    var bilah =
        androidx.core.view.WindowCompat.getInsetsController(
            getWindow(), getWindow().getDecorView());
    bilah.setAppearanceLightStatusBars(terang);
    bilah.setAppearanceLightNavigationBars(terang);
  }

  String pref(String kunci, String nilai) {
    return pustaka.data.getString(kunci, nilai);
  }

  String s(int id) {
    return getString(id);
  }

  int dp(int nilai) {
    return Math.round(nilai * getResources().getDisplayMetrics().density);
  }

  void jarak(View v, int x, int y) {
    v.setPadding(dp(x), dp(y), dp(x), dp(y));
  }

  void klik(View v, Runnable aksi) {
    v.setOnClickListener(
        t -> {
          t.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
          aksi.run();
        });
  }

  GradientDrawable bentuk(int warna, int radius) {
    var latarBaru = new GradientDrawable();
    latarBaru.setColor(warna);
    latarBaru.setCornerRadius(dp(radius));
    return latarBaru;
  }

  LinearLayout grup(boolean baris) {
    var grup = new LinearLayout(this);
    grup.setOrientation(baris ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
    grup.setGravity(Gravity.CENTER_VERTICAL);
    return grup;
  }

  LinearLayout baris(LinearLayout induk) {
    var isi = grup(true);
    induk.addView(isi, MATCH_PARENT, WRAP_CONTENT);
    return isi;
  }

  void isi(LinearLayout induk, View anak) {
    boolean baris = induk.getOrientation() == LinearLayout.HORIZONTAL;
    induk.addView(
        anak, new LinearLayout.LayoutParams(baris ? 0 : MATCH_PARENT, baris ? WRAP_CONTENT : 0, 1));
  }

  void spasi(LinearLayout induk, int nilai) {
    induk.addView(new Space(this), dp(nilai), dp(nilai));
  }

  TextView label(String nama, int ukuran, int warna, boolean tebal) {
    var t = new TextView(this);
    t.setText(nama);
    t.setTextSize(ukuran);
    t.setTextColor(warna);
    t.setTypeface(Typeface.create(tebal ? "sans-serif-medium" : "sans-serif", 0));
    t.setLetterSpacing(ukuran >= 24 ? -.035f : 0);
    t.setGravity(Gravity.CENTER_VERTICAL);
    t.setMaxLines(1);
    t.setEllipsize(TextUtils.TruncateAt.END);
    return t;
  }

  void judul(LinearLayout induk, String nama) {
    var t = label(nama, 21, teks, true);
    t.setPadding(0, dp(22), 0, dp(10));
    induk.addView(t);
  }

  MaterialButton tombol(String nama, boolean utama, Runnable aksi) {
    var t = new MaterialButton(this);
    t.setText(nama);
    t.setAllCaps(false);
    t.setMaxLines(1);
    t.setEllipsize(TextUtils.TruncateAt.END);
    t.setLetterSpacing(0);
    t.setTextSize(14);
    t.setInsetTop(0);
    t.setInsetBottom(0);
    t.setMinHeight(dp(48));
    t.setMinimumWidth(0);
    t.setMinWidth(0);
    t.setCornerRadius(dp(23));
    t.setElevation(0);
    t.setStateListAnimator(null);
    t.setBackgroundTintList(ColorStateList.valueOf(utama ? aksen : panel));
    t.setTextColor(utama ? kontras : teks);
    jarak(t, 14, 8);
    klik(t, aksi);
    return t;
  }

  Chip cip(String nama, boolean dipilih, Runnable aksi) {
    var c = new Chip(this);
    c.setText(nama);
    c.setTextSize(14);
    c.setTextColor(dipilih ? kontras : teks);
    c.setChipBackgroundColor(ColorStateList.valueOf(dipilih ? aksen : panel));
    c.setChipStrokeWidth(0);
    c.setChipMinHeight(dp(36));
    c.setEnsureMinTouchTargetSize(true);
    c.setCheckable(true);
    c.setCheckedIconVisible(false);
    c.setChecked(dipilih);
    klik(c, aksi);
    return c;
  }

  LinearLayout rel(LinearLayout induk) {
    var geser = new HorizontalScrollView(this);
    geser.setHorizontalScrollBarEnabled(false);
    var jalur = grup(true);
    jalur.setGravity(Gravity.TOP);
    geser.addView(jalur);
    induk.addView(geser, MATCH_PARENT, WRAP_CONTENT);
    return jalur;
  }

  void bilah(
      LinearLayout induk,
      int[] menu,
      int[] simbol,
      int aktif,
      java.util.function.IntConsumer pindah) {
    var nav = new BottomNavigationView(this);
    nav.setLabelVisibilityMode(NavigationBarView.LABEL_VISIBILITY_LABELED);
    nav.setItemHorizontalTranslationEnabled(false);
    nav.setBackgroundColor(latar);
    nav.setElevation(0);
    nav.setItemIconSize(dp(24));
    nav.setItemActiveIndicatorEnabled(true);
    nav.setItemActiveIndicatorWidth(dp(60));
    nav.setItemActiveIndicatorHeight(dp(32));
    nav.setItemActiveIndicatorColor(ColorStateList.valueOf(aksen));
    int[][] status = {{android.R.attr.state_checked}, {}};
    nav.setItemIconTintList(new ColorStateList(status, new int[] {kontras, redup}));
    nav.setItemTextColor(new ColorStateList(status, new int[] {teks, redup}));
    for (int i = 0; i < menu.length; i++)
      nav.getMenu()
          .add(0, menu[i], i, menu[i] == R.string.jelajah ? "Vibes" : s(menu[i]))
          .setIcon(simbol[i]);
    nav.setSelectedItemId(aktif);
    nav.setOnItemSelectedListener(
        item -> {
          if (item.getItemId() != aktif) pindah.accept(item.getItemId());
          return true;
        });
    androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(nav, (v, inset) -> inset);
    induk.addView(nav, MATCH_PARENT, WRAP_CONTENT);
  }

  void bagian(LinearLayout induk, String nama, Runnable semua) {
    spasi(induk, 15);
    var r = baris(induk);
    r.setMinimumHeight(dp(44));
    isi(r, label(nama, 21, teks, true));
    if (semua != null) ikon(r, R.drawable.maju, R.string.semua, 44, aksen, semua);
    spasi(induk, 5);
  }

  void aksi(LinearLayout grup, String nama, Runnable aksi) {
    spasi(grup, 8);
    grup.addView(tombol(nama, false, aksi), MATCH_PARENT, WRAP_CONTENT);
  }

  ImageButton ikon(LinearLayout induk, int gambar, int nama, int ukuran, int warna, Runnable aksi) {
    var v = new ImageButton(this);
    v.setImageResource(gambar);
    v.setContentDescription(s(nama));
    v.setScaleType(ImageView.ScaleType.FIT_CENTER);
    v.setColorFilter(warna);
    v.setBackground(bentuk(Color.TRANSPARENT, ukuran));
    jarak(v, ukuran / 4, ukuran / 4);
    klik(v, aksi);
    induk.addView(v, dp(ukuran), dp(ukuran));
    return v;
  }

  ImageView sampul(Lagu lagu, int ukuran) {
    var gambar = new ImageView(this);
    gambar.setBackground(bentuk(panel, ukuran > 100 ? 18 : 10));
    gambar.setClipToOutline(true);
    gambar.setScaleType(ImageView.ScaleType.CENTER_CROP);
    var ilustrasi = new Sampul(lagu.album().isEmpty() ? lagu.judul() : lagu.album());
    if (lagu.gambar().isEmpty()) gambar.setImageDrawable(ilustrasi);
    else {
      String sumber = lagu.gambar();
      var glide = Glide.with(this);
      var asli = glide.load(sumber).centerCrop().error(ilustrasi);
      if (ukuran > 100
          && sumber.matches(
              "https://[a-z0-9.-]+[.](googleusercontent[.]com|ggpht[.]com)/.*=w[0-9]+-h[0-9]+.*")) {
        var besar = sumber.replaceFirst("=w[0-9]+-h[0-9]+", "=w640-h640");
        glide
            .load(besar)
            .placeholder(ilustrasi)
            .thumbnail(asli.clone())
            .error(asli)
            .centerCrop()
            .into(gambar);
      } else asli.placeholder(ilustrasi).into(gambar);
    }
    return gambar;
  }

  void pesan(String isi) {
    Toast.makeText(this, isi, Toast.LENGTH_SHORT).show();
  }

  void pilih(String nama, String[] opsi, java.util.function.IntConsumer hasil) {
    new AlertDialog.Builder(this).setTitle(nama).setItems(opsi, (d, i) -> hasil.accept(i)).show();
  }

  void masukan(String nama, java.util.function.Consumer<String> hasil) {
    var input = new EditText(this);
    input.setSingleLine();
    new AlertDialog.Builder(this)
        .setTitle(nama)
        .setView(input)
        .setNegativeButton(R.string.batal, null)
        .setPositiveButton(
            android.R.string.ok,
            (d, i) -> {
              String nilai = input.getText().toString().trim();
              if (!nilai.isEmpty()) hasil.accept(nilai);
            })
        .show();
  }

  static String waktu(long ms) {
    long detik = Math.max(0, ms) / 1000;
    return String.format(Locale.ROOT, "%d:%02d", detik / 60, detik % 60);
  }
}
