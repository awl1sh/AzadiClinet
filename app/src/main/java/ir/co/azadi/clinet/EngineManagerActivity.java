package ir.co.azadi.clinet;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.Executors;

public final class EngineManagerActivity extends Activity {
  private static final String XRAY_RELEASE =
      "https://github.com/2dust/AndroidLibXrayLite/releases/latest";
  private static final String AETHER_RELEASE =
      "https://github.com/CluvexStudio/Aether/releases/latest";
  private static final String TOR_RELEASE =
      "https://github.com/guardianproject/tor-android/releases/latest";

  @Override protected void onCreate(Bundle state) {
    super.onCreate(state);
    ScrollView scroll = new ScrollView(this);
    LinearLayout page = new LinearLayout(this);
    page.setOrientation(LinearLayout.VERTICAL);
    page.setPadding(dp(18), dp(18), dp(18), dp(18));
    page.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
    scroll.addView(page);
    setContentView(scroll);

    TextView title = text("مدیریت هسته‌ها و موتورهای AzadiVPN", 21, true);
    title.setGravity(Gravity.CENTER);
    page.addView(title);
    page.addView(text("Xray v26.12.15، Aether v2.5.2، hev-socks5-tunnel v2.20.0 و Tor همراه AzadiVPN (آزادی کلاینت) هستند. هسته‌های Xray و Tor داخل بسته امضاشده قرار دارند و Aether قابل به‌روزرسانی درون‌برنامه‌ای است.", 14, false));

    page.addView(engineCard("Xray Core (AndroidLibXrayLite v26.12.15)", "VLESS · VMess · Trojan · Shadowsocks · Unencrypted Public · cipherSuites · Chain", XRAY_RELEASE,
        "آخرین هستهٔ Xray", "https://github.com/2dust/AndroidLibXrayLite"));
    page.addView(engineCard("Tor Android (Guardian Project Maven 0.4.8.16)", "Socks 9050 · زنجیره جهانی Tor · Android 24+", TOR_RELEASE,
        "آخرین هستهٔ Tor", "https://github.com/guardianproject/tor-android"));
    page.addView(engineCard("Aether v2.5.2 + hev-socks5-tunnel 2.20.0", "MASQUE · HTTP/3 · STUN Opener · SNI www.aparat.ir · ECH · Psiphon · Android 10+", AETHER_RELEASE,
        "به‌روزرسانی Aether درون‌برنامه‌ای", null));

    LinearLayout filterNet = card();
    filterNet.addView(text("FilterNet 2.6 · عیب‌یاب واقعی شبکه", 17, true));
    filterNet.addView(text("بررسی DNS، TLS/SNI، QUIC، مسیر داخلی و بین‌الملل و ساخت گزارش HTML آفلاین. این ابزار موتور VPN نیست.", 13, false));
    Button diagnose = new Button(this);
    diagnose.setText("اجرای عیب‌یاب FilterNet");
    diagnose.setOnClickListener(v -> startActivity(new Intent(this, FilterNetDiagnosticsActivity.class)));
    filterNet.addView(diagnose);
    page.addView(filterNet);

    LinearLayout custom = card();
    custom.addView(text("افزودن منبع موتور سفارشی", 17, true));
    EditText url = new EditText(this);
    url.setHint("https://…");
    url.setSingleLine(true);
    custom.addView(url);
    Button save = new Button(this);
    save.setText("ذخیرهٔ منبع HTTPS");
    save.setOnClickListener(v -> {
      String value = url.getText().toString().trim();
      if (!value.startsWith("https://")) {
        Toast.makeText(this, "فقط HTTPS پذیرفته می‌شود", Toast.LENGTH_SHORT).show();
        return;
      }
      getSharedPreferences("azadi_engines", MODE_PRIVATE).edit()
          .putString("custom_engine_url", value).apply();
      Toast.makeText(this, "منبع موتور ذخیره شد", Toast.LENGTH_SHORT).show();
    });
    custom.addView(save);
    page.addView(custom);
  }

  private LinearLayout engineCard(String name, String description, String updateUrl,
                                  String actionTitle, String secondaryUrl) {
    LinearLayout card = card();
    card.addView(text(name, 17, true));
    card.addView(text(description, 13, false));
    Button open = new Button(this);
    open.setText(actionTitle);
    open.setOnClickListener(v -> {
      if (secondaryUrl == null) updateAether(open);
      else openUrl(updateUrl);
    });
    card.addView(open);
    if (secondaryUrl != null) {
      Button source = new Button(this);
      source.setText("صفحهٔ منبع");
      source.setOnClickListener(v -> openUrl(secondaryUrl));
      card.addView(source);
    }
    return card;
  }

  private void updateAether(Button button) {
    button.setEnabled(false);
    button.setText("در حال دانلود…");
    Executors.newSingleThreadExecutor().execute(() -> {
      File target = new File(getFilesDir(), "engines/aether/libaether.so");
      String message;
      try {
        downloadAndExtractAether(target);
        message = "Aether به‌روز شد";
      } catch (Exception e) {
        message = "به‌روزرسانی ناموفق: " + e.getMessage();
      }
      String result = message;
      runOnUiThread(() -> {
        button.setEnabled(true);
        button.setText("به‌روزرسانی دوباره");
        Toast.makeText(this, result, Toast.LENGTH_LONG).show();
      });
    });
  }

  private void downloadAndExtractAether(File target) throws Exception {
    target.getParentFile().mkdirs();
    String archiveUrl = "https://github.com/CluvexStudio/Aether/releases/latest/download/aether-android-arm64.tar.gz";
    HttpURLConnection connection = (HttpURLConnection) new URL(archiveUrl).openConnection();
    connection.setConnectTimeout(15000);
    connection.setReadTimeout(30000);
    connection.setInstanceFollowRedirects(true);
    if (connection.getResponseCode() < 200 || connection.getResponseCode() >= 300)
      throw new IOException("HTTP " + connection.getResponseCode());

    File temp = new File(getCacheDir(), "aether-update.tar.gz");
    try (InputStream input = connection.getInputStream();
         FileOutputStream output = new FileOutputStream(temp)) {
      byte[] buffer = new byte[8192];
      int read;
      while ((read = input.read(buffer)) != -1) output.write(buffer, 0, read);
    } finally {
      connection.disconnect();
    }
    extractTarGzip(temp, "aether", target);
    temp.delete();
  }

  private void extractTarGzip(File gzipFile, String memberName, File output) throws Exception {
    try (java.util.zip.GZIPInputStream gzip = new java.util.zip.GZIPInputStream(new FileInputStream(gzipFile));
         FileOutputStream destination = new FileOutputStream(output)) {
      byte[] block = new byte[512];
      boolean found = false;
      while (true) {
        int read = 0;
        while (read < 512) {
          int count = gzip.read(block, read, 512 - read);
          if (count < 0) break;
          read += count;
        }
        if (read == 0) break;
        if (read < 512) throw new IOException("فایل آرشیو ناقص است");
        String name = new String(block, 0, 100, java.nio.charset.StandardCharsets.UTF_8).trim();
        long size = parseOctal(block, 124, 12);
        if (name.equals(memberName) || name.endsWith("/" + memberName)) {
          found = true;
          long remaining = size;
          byte[] buffer = new byte[8192];
          while (remaining > 0) {
            int count = gzip.read(buffer, 0, (int) Math.min(buffer.length, remaining));
            if (count < 0) throw new IOException("فایل هسته ناقص است");
            destination.write(buffer, 0, count);
            remaining -= count;
          }
          break;
        }
        long skip = (size + 511) / 512 * 512;
        while (skip > 0) skip -= gzip.skip(skip);
      }
      if (!found) throw new IOException("فایل Aether در آرشیو پیدا نشد");
    }
    output.setExecutable(true, false);
  }

  private long parseOctal(byte[] block, int offset, int length) {
    long value = 0;
    for (int i = offset; i < offset + length; i++) {
      byte b = block[i];
      if (b == 0 || b == ' ') continue;
      value = (value << 3) + (b - '0');
    }
    return value;
  }

  private LinearLayout card() {
    LinearLayout card = new LinearLayout(this);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setPadding(dp(16), dp(16), dp(16), dp(16));
    card.setBackgroundColor(0xff141d32);
    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
    params.setMargins(0, dp(12), 0, dp(4));
    card.setLayoutParams(params);
    return card;
  }

  private TextView text(String value, int size, boolean bold) {
    TextView view = new TextView(this);
    view.setText(value);
    view.setTextColor(0xfff3f7ff);
    view.setTextSize(size);
    if (bold) view.setTypeface(view.getTypeface(), android.graphics.Typeface.BOLD);
    view.setPadding(0, dp(4), 0, dp(4));
    return view;
  }

  private int dp(int value) {
    return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
  }

  private void openUrl(String address) {
    try {
      startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(address)));
    } catch (Exception e) {
      Toast.makeText(this, "مرورگر پیدا نشد", Toast.LENGTH_SHORT).show();
    }
  }
}
