package ir.co.azadi.clinet;

import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.net.VpnService;
import android.os.*;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.*;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
  static final String ACTIONS = "https://github.com/awl1sh/AzadiClinet/actions";
  static final String DONATE = "https://hanista.r1s.ir/donate";
  static final String SUPPORT = "https://hajirobot.ir/ahmadiapps/ticket/";
  static final String ADMIN_PANEL = "https://hajirobot.ir/azadiclinet-admin/";
  static final String ADMIN_CONTENT_API = ADMIN_PANEL + "api/mobile-content.php";
  static final String VERSION = "0.1.4";
  private static final int NAVY = 0xff0b1020;
  private static final int CARD = 0xff141d32;
  private static final int CYAN = 0xff00d9ff;
  private static final int GREEN = 0xff19e68c;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private final ExecutorService executor = Executors.newFixedThreadPool(3);
  private final List<ConfigCatalog.Entry> entries = new ArrayList<>();
  private LinearLayout root, page, catalog;
  private EditText config;
  private TextView status;
  private boolean refreshing;
  private boolean fetchingAdminContent;
  private boolean lightTheme;

  private final Runnable refreshTimer = new Runnable() {
    @Override public void run() {
      refreshConfigs();
      refreshAdminContent();
      maybeShowDonation();
      handler.postDelayed(this, 60_000);
    }
  };

  @Override protected void attachBaseContext(Context base) {
    String selected = base.getSharedPreferences("azadi_settings", MODE_PRIVATE).getString("language", "system");
    if (!selected.equals("system")) {
      Locale locale = Locale.forLanguageTag(selected);
      Configuration configuration = new Configuration(base.getResources().getConfiguration());
      configuration.setLocale(locale);
      super.attachBaseContext(base.createConfigurationContext(configuration));
    } else {
      super.attachBaseContext(base);
    }
  }

  @Override protected void onCreate(Bundle state) {
    super.onCreate(state);
    lightTheme = settings().getBoolean("light", false);
    buildScreen();
    if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
        != android.content.pm.PackageManager.PERMISSION_GRANTED)
      requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2);
    recordUsage();
  }

  @Override protected void onResume() {
    super.onResume();
    refreshConfigs();
    refreshAdminContent();
    maybeShowDonation();
    handler.removeCallbacks(refreshTimer);
    handler.postDelayed(refreshTimer, 60_000);
  }

  @Override protected void onPause() {
    handler.removeCallbacks(refreshTimer);
    super.onPause();
  }

  @Override protected void onDestroy() {
    executor.shutdownNow();
    super.onDestroy();
  }

  private void buildScreen() {
    int text = 0xfff3f7ff;
    root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    String language = settings().getString("language", "system");
    if (language.equals("system")) language = Locale.getDefault().getLanguage();
    root.setLayoutDirection(language.equals("fa") || language.equals("ar")
        ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
    root.setPadding(dp(18), dp(12), dp(18), dp(16));
    root.setBackgroundColor(lightTheme ? 0xfff1f5fb : NAVY);

    ScrollView scroll = new ScrollView(this);
    page = new LinearLayout(this);
    page.setOrientation(LinearLayout.VERTICAL);
    scroll.addView(page);
    root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

    LinearLayout top = new LinearLayout(this);
    top.setGravity(Gravity.CENTER_VERTICAL);
    LogoView logo = new LogoView(this);
    top.addView(logo, new LinearLayout.LayoutParams(dp(54), dp(54)));
    LinearLayout titles = new LinearLayout(this);
    titles.setOrientation(LinearLayout.VERTICAL);
    TextView title = label(getString(R.string.app_name), 21, CYAN, true);
    TextView tagline = label("Fast. Private. Free.", 12, 0xffa8bad2, false);
    titles.addView(title);
    titles.addView(tagline);
    LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, -2, 1);
    titleParams.setMargins(dp(12), 0, 0, 0);
    top.addView(titles, titleParams);
    Button menu = button("منو  ⋮", CYAN, NAVY);
    top.addView(menu);
    menu.setOnClickListener(v -> showMenu(menu));
    page.addView(top);

    LinearLayout connectionCard = card();
    TextView connTitle = label(getString(R.string.connection), 18, text, true);
    connectionCard.addView(connTitle);
    TextView help = label("لینک کانفیگ، JSON کامل Xray یا اشتراک خود را وارد کنید.", 13, 0xffa8bad2, false);
    marginTop(help, 6);
    connectionCard.addView(help);
    config = new EditText(this);
    config.setTextColor(text);
    config.setHintTextColor(0xff90a0b7);
    config.setHint("vless://، vmess://، trojan://، ss:// یا JSON");
    config.setMinLines(2);
    config.setMaxLines(5);
    config.setText(getPreferences(0).getString("config", ""));
    config.setPadding(dp(12), dp(10), dp(12), dp(10));
    config.setBackground(shape(0xff0e1628, 12, 0xff263650));
    marginTop(config, 12);
    connectionCard.addView(config, new LinearLayout.LayoutParams(-1, -2));

    LinearLayout actions = new LinearLayout(this);
    Button connect = button(getString(R.string.connect), GREEN, NAVY);
    Button add = button("ذخیره", CYAN, NAVY);
    Button disconnect = button(getString(R.string.disconnect), 0xff27344d, text);
    actions.addView(connect, new LinearLayout.LayoutParams(0, dp(48), 1));
    actions.addView(add, new LinearLayout.LayoutParams(0, dp(48), 1));
    actions.addView(disconnect, new LinearLayout.LayoutParams(0, dp(48), 1));
    marginTop(actions, 12);
    connectionCard.addView(actions);
    connect.setOnClickListener(v -> connect(config.getText().toString()));
    add.setOnClickListener(v -> saveConfig());
    disconnect.setOnClickListener(v -> {
      startService(new Intent(this, AzadiVpn.class).setAction("stop"));
      setStatus("درخواست قطع اتصال ارسال شد");
    });
    page.addView(connectionCard);

    LinearLayout catalogCard = card();
    LinearLayout catalogHead = new LinearLayout(this);
    catalogHead.setGravity(Gravity.CENTER_VERTICAL);
    TextView catalogTitle = label("کانفیگ‌های آنلاین", 18, text, true);
    catalogHead.addView(catalogTitle, new LinearLayout.LayoutParams(0, -2, 1));
    Button reload = button("تازه‌سازی", CYAN, NAVY);
    catalogHead.addView(reload);
    reload.setOnClickListener(v -> refreshConfigs());
    catalogCard.addView(catalogHead);
    TextView sourceNote = label("سه منبع پیش‌فرض + اشتراک‌های شما؛ هنگام بازبودن برنامه هر دقیقه بررسی می‌شود.", 12, 0xffa8bad2, false);
    marginTop(sourceNote, 6);
    catalogCard.addView(sourceNote);
    Button manage = button("مدیریت اشتراک‌ها و افزودن لینک", 0xff263650, text);
    marginTop(manage, 10);
    catalogCard.addView(manage);
    manage.setOnClickListener(v -> manageSources());
    status = label("در انتظار دریافت کانفیگ‌ها…", 13, CYAN, false);
    marginTop(status, 10);
    catalogCard.addView(status);
    catalog = new LinearLayout(this);
    catalog.setOrientation(LinearLayout.VERTICAL);
    marginTop(catalog, 8);
    catalogCard.addView(catalog);
    page.addView(catalogCard);

    LinearLayout footer = new LinearLayout(this);
    footer.setOrientation(LinearLayout.HORIZONTAL);
    Button update = button("بررسی به‌روزرسانی", 0xff263650, text);
    Button support = button("پشتیبانی آنلاین", 0xff263650, text);
    footer.addView(update, new LinearLayout.LayoutParams(0, dp(46), 1));
    footer.addView(support, new LinearLayout.LayoutParams(0, dp(46), 1));
    marginTop(footer, 10);
    page.addView(footer);
    update.setOnClickListener(v -> showUpdate());
    support.setOnClickListener(v -> openSupport());
    Button adminPanel = button("پنل مدیریت پیام‌ها و تبلیغات", 0xff172844, CYAN);
    marginTop(adminPanel, 9);
    page.addView(adminPanel);
    adminPanel.setOnClickListener(v -> openExternal(ADMIN_PANEL));
    setContentView(root);
  }

  private void connect(String value) {
    String selected = value == null ? "" : value.trim();
    if (selected.isEmpty()) {
      Toast.makeText(this, "ابتدا یک کانفیگ وارد یا انتخاب کنید", Toast.LENGTH_SHORT).show();
      return;
    }
    try {
      Config.build(selected);
    } catch (Exception e) {
      Toast.makeText(this, "کانفیگ نامعتبر است: " + e.getMessage(), Toast.LENGTH_LONG).show();
      return;
    }
    getPreferences(0).edit().putString("config", selected).apply();
    Intent vpnPermission = VpnService.prepare(this);
    if (vpnPermission != null) {
      pendingConfig = selected;
      startActivityForResult(vpnPermission, 1);
    } else {
      startVpn(selected);
    }
  }

  private String pendingConfig;

  private void startVpn(String value) {
    Intent service = new Intent(this, AzadiVpn.class).putExtra("config", value);
    if (Build.VERSION.SDK_INT >= 26) startForegroundService(service); else startService(service);
    setStatus("درخواست اتصال ارسال شد");
  }

  @Override protected void onActivityResult(int request, int result, Intent data) {
    super.onActivityResult(request, result, data);
    if (request == 1 && result == RESULT_OK && pendingConfig != null) startVpn(pendingConfig);
    pendingConfig = null;
  }

  private void saveConfig() {
    String value = config.getText().toString().trim();
    if (value.isEmpty()) {
      Toast.makeText(this, "لینک یا کانفیگ را وارد کنید", Toast.LENGTH_SHORT).show();
      return;
    }
    if (value.startsWith("https://")) {
      addSubscription(value);
      return;
    }
    try {
      ConfigCatalog.addConfig(this, "", value);
      Toast.makeText(this, "کانفیگ ذخیره شد", Toast.LENGTH_SHORT).show();
      refreshConfigs();
    } catch (Exception e) {
      Toast.makeText(this, "ذخیره کانفیگ ناموفق بود: " + e.getMessage(), Toast.LENGTH_LONG).show();
    }
  }

  private void refreshConfigs() {
    if (refreshing || isFinishing()) return;
    refreshing = true;
    setStatus("در حال دریافت کانفیگ‌ها…");
    executor.execute(() -> {
      try {
        List<ConfigCatalog.Entry> loaded = ConfigCatalog.fetch(getApplicationContext());
        runOnUiThread(() -> {
          if (isFinishing()) {
            refreshing = false;
            return;
          }
          entries.clear();
          entries.addAll(loaded);
          renderCatalog();
          String failures = ConfigCatalog.unavailableSources == 0 ? ""
              : " · " + ConfigCatalog.unavailableSources + " منبع در دسترس نبود";
          setStatus("به‌روزرسانی شد · " + loaded.size() + " کانفیگ" + failures + " · "
              + android.text.format.DateFormat.format("HH:mm", System.currentTimeMillis()));
          refreshing = false;
        });
      } catch (Exception e) {
        runOnUiThread(() -> {
          if (isFinishing()) {
            refreshing = false;
            return;
          }
          setStatus("دریافت ناموفق بود؛ اتصال اینترنت یا نشانی اشتراک‌ها را بررسی کنید.");
          refreshing = false;
        });
      }
    });
  }

  private void renderCatalog() {
    catalog.removeAllViews();
    int shown = Math.min(entries.size(), 120);
    for (int i = 0; i < shown; i++) {
      ConfigCatalog.Entry entry = entries.get(i);
      LinearLayout row = new LinearLayout(this);
      row.setGravity(Gravity.CENTER_VERTICAL);
      row.setPadding(dp(10), dp(9), dp(10), dp(9));
      row.setBackground(shape(lightTheme ? 0xffe8eef7 : 0xff10192b, 12, 0xff263650));
      LinearLayout info = new LinearLayout(this);
      info.setOrientation(LinearLayout.VERTICAL);
      info.addView(label(entry.name, 14, 0xfff3f7ff, true));
      info.addView(label(entry.source.equals("کاربر") ? "کانفیگ ذخیره‌شده" : Config.endpointLabel(entry.config), 11, 0xffa8bad2, false));
      row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
      TextView ping = label("TCP", 11, CYAN, false);
      ping.setGravity(Gravity.CENTER);
      row.addView(ping, new LinearLayout.LayoutParams(dp(55), -2));
      Button use = button("اتصال", GREEN, NAVY);
      row.addView(use);
      use.setOnClickListener(v -> {
        config.setText(entry.config);
        connect(entry.config);
      });
      ping.setOnClickListener(v -> measurePing(entry, ping));
      row.setOnClickListener(v -> {
        config.setText(entry.config);
        measurePing(entry, ping);
      });
      LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
      params.setMargins(0, 0, 0, dp(7));
      catalog.addView(row, params);
    }
    if (entries.isEmpty()) catalog.addView(label("هنوز کانفیگی دریافت نشده است.", 13, 0xffa8bad2, false));
    if (entries.size() > shown) catalog.addView(label("برای سرعت رابط، " + shown + " مورد از " + entries.size() + " مورد نمایش داده شد.", 12, 0xffa8bad2, false));
  }

  private void measurePing(ConfigCatalog.Entry entry, TextView target) {
    target.setText("…");
    executor.execute(() -> {
      String result;
      try {
        result = ConfigCatalog.pingMillis(entry.config) + " ms";
      } catch (Exception e) {
        result = "قطع";
      }
      String label = result;
      runOnUiThread(() -> {
        if (!isFinishing()) target.setText(label);
      });
    });
  }

  private void manageSources() {
    LinearLayout body = new LinearLayout(this);
    body.setOrientation(LinearLayout.VERTICAL);
    body.setPadding(dp(18), dp(10), dp(18), dp(6));
    body.addView(label("منابع پیش‌فرض هر بار هنگام تازه‌سازی خوانده می‌شوند. لینک‌های HTTPS خودتان را اضافه یا حذف کنید.", 14, 0xfff3f7ff, false));
    for (String source : ConfigCatalog.userSources(this)) {
      TextView item = label("−  " + source, 12, CYAN, false);
      item.setPadding(0, dp(8), 0, dp(8));
      item.setOnClickListener(v -> new AlertDialog.Builder(this).setMessage("این اشتراک حذف شود؟")
          .setNegativeButton("لغو", null).setPositiveButton("حذف", (d, w) -> {
            ConfigCatalog.removeSource(this, source);
            refreshConfigs();
            manageSources();
          }).show());
      body.addView(item);
    }
    new AlertDialog.Builder(this).setTitle("مدیریت اشتراک‌ها").setView(body)
        .setNeutralButton("افزودن لینک", (d, w) -> promptForSource())
        .setPositiveButton("بستن", null).show();
  }

  private void promptForSource() {
    EditText input = new EditText(this);
    input.setSingleLine(true);
    input.setHint("https://…");
    new AlertDialog.Builder(this).setTitle("افزودن اشتراک HTTPS").setView(input)
        .setNegativeButton("لغو", null).setPositiveButton("ذخیره", (d, w) -> {
          String address = input.getText().toString().trim();
          if (!address.startsWith("https://")) {
            Toast.makeText(this, "فقط نشانی HTTPS پذیرفته می‌شود", Toast.LENGTH_SHORT).show();
            return;
          }
          ConfigCatalog.addSource(this, address);
          refreshConfigs();
        }).show();
  }

  private void addSubscription(String address) {
    if (!address.startsWith("https://")) {
      Toast.makeText(this, "فقط اشتراک HTTPS پذیرفته می‌شود", Toast.LENGTH_SHORT).show();
      return;
    }
    ConfigCatalog.addSource(this, address);
    config.setText("");
    refreshConfigs();
  }

  private void showMenu(View anchor) {
    PopupMenu popup = new PopupMenu(this, anchor);
    String[] items = {"مدیریت اشتراک‌ها", "تنظیمات", "پشتیبانی آنلاین", "ژنراتور اشتراک",
        "مدیریت هسته‌ها", "بررسی به‌روزرسانی", "دونیت شو", "درباره ما", "پنل مدیریت"};
    for (int i = 0; i < items.length; i++) popup.getMenu().add(0, i, i, items[i]);
    popup.setOnMenuItemClickListener(item -> {
      switch (item.getItemId()) {
        case 0: manageSources(); return true;
        case 1: showSettings(); return true;
        case 2: openSupport(); return true;
        case 3: openWeb("ژنراتور اشتراک", "https://r1s.ir/myconfigs"); return true;
        case 4: startActivity(new Intent(this, EngineManagerActivity.class)); return true;
        case 5: showUpdate(); return true;
        case 6: showDonation(); return true;
        case 7: showAbout(); return true;
        case 8: openExternal(ADMIN_PANEL); return true;
        default: return false;
      }
    });
    popup.show();
  }

  private void showSettings() {
    String[] items = {"زبان فعلی: سیستم",
        "فارسی", "English", "العربية", "中文", "Русский", "Español", "Français", "Deutsch",
        "Türkçe", "Português", "Italiano", "हिन्दी", "বাংলা", "اردو", "日本語", "한국어",
        "Indonesia", "ไทย", "Tiếng Việt", "Kiswahili", "Українська", "Polski",
        "Nederlands", "Svenska", "Ελληνικά",
        "تغییر پوسته روشن/تیره",
        "بازهٔ یادآوری دونیت: " + donationInterval() + " دقیقه",
        "تنظیم اعلان‌ها"};
    new AlertDialog.Builder(this).setTitle("تنظیمات").setItems(items, (dialog, which) -> {
      if (which == 0) setLanguage("system");
      else if (which == 1) setLanguage("fa");
      else if (which == 2) setLanguage("en");
      else if (which >= 3 && which <= 25) setLanguage(languageCode(which));
      else if (which == 26) {
        boolean light = settings().getBoolean("light", false);
        settings().edit().putBoolean("light", !light).apply();
        recreate();
      } else if (which == 27) promptDonationInterval();
      else openNotificationSettings();
    }).setNegativeButton("بستن", null).show();
  }

  private void setLanguage(String value) {
    settings().edit().putString("language", value).apply();
    recreate();
  }

  private String languageCode(int which) {
    String[] codes = {"ar", "zh", "ru", "es", "fr", "de", "tr", "pt", "it", "hi", "bn",
        "ur", "ja", "ko", "id", "th", "vi", "sw", "uk", "pl", "nl", "sv", "el"};
    int index = which - 3;
    return index >= 0 && index < codes.length ? codes[index] : "system";
  }

  private void recordUsage() {
    int uses = settings().getInt("usage_count", 0) + 1;
    settings().edit().putInt("usage_count", uses).apply();
    if (uses >= 3 && uses % 3 == 0) {
      handler.postDelayed(this::showChannelReminder, 900);
    }
  }

  private void showChannelReminder() {
    new AlertDialog.Builder(this).setTitle("پشتیبانی و عضویت کانال‌ها")
        .setMessage("برای دریافت اخبار رسمی، یکی از کانال‌های تلگرام را باز کنید:\n"
            + "تلگرام علی احمدی، VelaBox و TytanNG")
        .setNegativeButton("بعداً", null)
        .setNeutralButton("همه کانال‌ها", (d, w) -> openExternal("https://t.me/al1ahmadi"))
        .setPositiveButton("VelaBox", (d, w) -> openExternal("https://t.me/VelaBox"))
        .show();
  }

  private void openNotificationSettings() {
    Intent intent = new Intent();
    if (Build.VERSION.SDK_INT >= 26) {
      intent.setAction("android.settings.APP_NOTIFICATION_SETTINGS");
      intent.putExtra("android.provider.extra.APP_PACKAGE", getPackageName());
    } else {
      intent.setAction("android.settings.APPLICATION_DETAILS_SETTINGS");
      intent.setData(Uri.parse("package:" + getPackageName()));
    }
    startActivity(intent);
  }

  private void refreshAdminContent() {
    if (fetchingAdminContent || isFinishing()) return;
    fetchingAdminContent = true;
    executor.execute(() -> {
      HttpURLConnection connection = null;
      try {
        connection = (HttpURLConnection) new URL(ADMIN_CONTENT_API).openConnection();
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(7000);
        connection.setRequestMethod("GET");
        connection.setRequestProperty("Accept", "application/json");
        int response = connection.getResponseCode();
        if (response < 200 || response >= 300) throw new java.io.IOException("HTTP " + response);
        JSONObject content;
        try (java.io.InputStream input = connection.getInputStream();
             java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream()) {
          byte[] buffer = new byte[4096];
          int count;
          while ((count = input.read(buffer)) != -1) {
            if (output.size() + count > 64 * 1024) throw new java.io.IOException("پاسخ پنل بیش از حد بزرگ است");
            output.write(buffer, 0, count);
          }
          content = new JSONObject(output.toString("UTF-8"));
        }
        JSONObject notification = content.optJSONObject("notification");
        JSONObject popup = content.optJSONObject("popup");
        runOnUiThread(() -> {
          if (!isFinishing()) {
            if (notification != null) displayAdminNotification(notification);
            if (popup != null) displayAdminPopup(popup);
          }
          fetchingAdminContent = false;
        });
      } catch (Exception error) {
        android.util.Log.w("AzadiAdmin", "Unable to refresh admin content", error);
        runOnUiThread(() -> fetchingAdminContent = false);
      } finally {
        if (connection != null) connection.disconnect();
      }
    });
  }

  private void displayAdminNotification(JSONObject item) {
    if (!item.optBoolean("enabled", false)) {
      NotificationManager manager = getSystemService(NotificationManager.class);
      if (manager != null) manager.cancel(2101);
      return;
    }
    String id = item.optString("id", "");
    String title = item.optString("title", "").trim();
    String message = item.optString("message", "").trim();
    if (id.isEmpty() || title.isEmpty() || message.isEmpty()
        || id.equals(settings().getString("admin_notification_id", ""))) return;
    if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
      requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2);
      return;
    }

    String channelId = "admin_messages";
    NotificationManager manager = getSystemService(NotificationManager.class);
    if (Build.VERSION.SDK_INT >= 26 && manager != null) {
      manager.createNotificationChannel(new NotificationChannel(
          channelId, "اعلان‌های برنامه", NotificationManager.IMPORTANCE_DEFAULT));
    }
    Notification.Builder builder = Build.VERSION.SDK_INT >= 26
        ? new Notification.Builder(this, channelId) : new Notification.Builder(this);
    builder.setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle(title)
        .setContentText(message)
        .setStyle(new Notification.BigTextStyle().bigText(message))
        .setAutoCancel(true)
        .setPriority(Notification.PRIORITY_DEFAULT);

    String link = item.optString("link", "");
    Intent openIntent = link.startsWith("https://")
        ? new Intent(Intent.ACTION_VIEW, Uri.parse(link))
        : new Intent(this, MainActivity.class);
    int pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT;
    if (Build.VERSION.SDK_INT >= 23) pendingFlags |= PendingIntent.FLAG_IMMUTABLE;
    PendingIntent pending = PendingIntent.getActivity(this, 2101, openIntent, pendingFlags);
    builder.setContentIntent(pending);
    if (manager != null) {
      manager.notify(2101, builder.build());
      settings().edit().putString("admin_notification_id", id).apply();
    }
  }

  private void displayAdminPopup(JSONObject item) {
    if (!item.optBoolean("enabled", false) || isFinishing()) return;
    String id = item.optString("id", "");
    String title = item.optString("title", "").trim();
    String message = item.optString("message", "").trim();
    if (id.isEmpty() || title.isEmpty() || message.isEmpty()) return;
    long now = System.currentTimeMillis();
    String previousId = settings().getString("admin_popup_id", "");
    long previousTime = settings().getLong("admin_popup_time", 0);
    int interval = Math.max(1, Math.min(500, item.optInt("intervalMinutes", 120)));
    if (id.equals(previousId) && now - previousTime < interval * 60_000L) return;

    AlertDialog.Builder dialog = new AlertDialog.Builder(this)
        .setTitle(title)
        .setMessage(message)
        .setNegativeButton("بستن", null);
    String link = item.optString("link", "");
    if (link.startsWith("https://")) {
      dialog.setPositiveButton("بیشتر بدانید", (d, which) -> openExternal(link));
    } else {
      dialog.setPositiveButton("متوجه شدم", null);
    }
    AlertDialog shown = dialog.create();
    shown.setOnDismissListener(ignored -> settings().edit()
        .putString("admin_popup_id", id)
        .putLong("admin_popup_time", System.currentTimeMillis())
        .apply());
    shown.show();
  }

  private void promptDonationInterval() {
    EditText input = new EditText(this);
    input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
    input.setText(Integer.toString(donationInterval()));
    new AlertDialog.Builder(this).setTitle("بازهٔ یادآوری دونیت (۱ تا ۵۰۰ دقیقه)")
        .setView(input).setNegativeButton("لغو", null).setPositiveButton("ذخیره", (d, w) -> {
          try {
            int minutes = Integer.parseInt(input.getText().toString());
            if (minutes < 1 || minutes > 500) throw new NumberFormatException();
            settings().edit().putInt("donation_minutes", minutes).apply();
          } catch (NumberFormatException e) {
            Toast.makeText(this, "عدد باید بین ۱ تا ۵۰۰ باشد", Toast.LENGTH_SHORT).show();
          }
        }).show();
  }

  private int donationInterval() {
    return settings().getInt("donation_minutes", 120);
  }

  private void maybeShowDonation() {
    long last = settings().getLong("donation_last", 0);
    if (last == 0) {
      settings().edit().putLong("donation_last", System.currentTimeMillis()).apply();
      return;
    }
    if (System.currentTimeMillis() - last >= donationInterval() * 60_000L) showDonation();
  }

  private void showDonation() {
    settings().edit().putLong("donation_last", System.currentTimeMillis()).apply();
    new AlertDialog.Builder(this).setTitle("دونیت شو")
        .setMessage("اگر این برنامه برایتان مفید است، با حمایت اختیاری به ادامهٔ توسعه و نگهداری آن کمک کنید.")
        .setNegativeButton("بعداً", null)
        .setPositiveButton("رفتن به صفحهٔ دونیت", (d, w) -> openExternal(DONATE))
        .show();
  }

  private void showUpdate() {
    Toast.makeText(this, "در حال بررسی آخرین انتشار GitHub…", Toast.LENGTH_SHORT).show();
    executor.execute(() -> {
      String latest = null;
      String releaseUrl = "https://github.com/awl1sh/AzadiClinet/releases/latest";
      try {
        HttpURLConnection connection = (HttpURLConnection) new URL(
            "https://api.github.com/repos/awl1sh/AzadiClinet/releases/latest").openConnection();
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(10000);
        connection.setRequestProperty("Accept", "application/vnd.github+json");
        try (java.io.BufferedReader reader = new java.io.BufferedReader(
            new java.io.InputStreamReader(connection.getInputStream()))) {
          StringBuilder response = new StringBuilder();
          String line;
          while ((line = reader.readLine()) != null) response.append(line);
          JSONObject release = new JSONObject(response.toString());
          latest = release.optString("tag_name", "").replaceFirst("^v", "");
          releaseUrl = release.optString("html_url", releaseUrl);
        } finally {
          connection.disconnect();
        }
      } catch (Exception ignored) {
        // Open the GitHub release page below if API access is unavailable.
      }
      String remote = latest;
      String page = releaseUrl;
      runOnUiThread(() -> {
        boolean newer = remote != null && compareVersions(remote, VERSION) > 0;
        new AlertDialog.Builder(this).setTitle("بررسی به‌روزرسانی")
            .setMessage("نسخهٔ نصب‌شده: " + VERSION
                + (remote == null ? "\nاطلاعات انتشار از GitHub دریافت نشد." : "\nآخرین انتشار: " + remote)
                + (newer ? "\nنسخهٔ جدیدتر آمادهٔ دانلود است." : "\nشما آخرین نسخهٔ شناخته‌شده را دارید."))
            .setNegativeButton("بستن", null)
            .setPositiveButton(newer ? "دانلود از GitHub" : "صفحهٔ GitHub",
                (d, w) -> openExternal(page))
            .setNeutralButton("مخزن برنامه", (d, w) -> openExternal("https://github.com/awl1sh/AzadiClinet"))
            .show();
      });
    });
  }

  private int compareVersions(String left, String right) {
    try {
      String[] a = left.split("\\.");
      String[] b = right.split("\\.");
      for (int i = 0; i < Math.max(a.length, b.length); i++) {
        int av = i < a.length ? Integer.parseInt(a[i]) : 0;
        int bv = i < b.length ? Integer.parseInt(b[i]) : 0;
        if (av != bv) return Integer.compare(av, bv);
      }
    } catch (Exception ignored) {}
    return left.compareTo(right);
  }

  private void openSupport() {
    Intent intent = new Intent(this, OnlineSupportActivity.class);
    startActivity(intent);
  }

  private void openWeb(String title, String address) {
    LinearLayout layout = new LinearLayout(this);
    layout.setOrientation(LinearLayout.VERTICAL);
    TextView note = label("برای ساخت اشتراک، لینک خروجی را کپی کرده و از بخش مدیریت اشتراک‌ها اضافه کنید.", 13, 0xffa8bad2, false);
    note.setPadding(dp(14), dp(10), dp(14), dp(10));
    layout.addView(note);
    WebView web = new WebView(this);
    WebSettings settings = web.getSettings();
    settings.setJavaScriptEnabled(true);
    settings.setDomStorageEnabled(true);
    web.setWebViewClient(new android.webkit.WebViewClient());
    web.loadUrl(address);
    layout.addView(web, new LinearLayout.LayoutParams(-1, dp(480)));
    new AlertDialog.Builder(this).setTitle(title).setView(layout)
        .setPositiveButton("بستن", (d, w) -> web.destroy()).show();
  }

  private void showAbout() {
    LinearLayout body = new LinearLayout(this);
    body.setOrientation(LinearLayout.VERTICAL);
    body.setPadding(dp(18), dp(8), dp(18), dp(8));
    TextView name = label("علی احمدی  ✓", 19, CYAN, true);
    name.setGravity(Gravity.CENTER);
    body.addView(name);
    TextView subtitle = label("ایده‌پرداز، برنامه‌نویس و طراح UI/UX", 14, 0xfff3f7ff, false);
    subtitle.setGravity(Gravity.CENTER);
    marginTop(subtitle, 8);
    body.addView(subtitle);
    body.addView(label("علاقه‌مند به ساخت محصولات ساده، سریع و کاربردی با تمرکز بر تجربهٔ کاربری.", 14, 0xffc2cce0, false));
    body.addView(label("+۵ سال تجربه · تلاش و تعهد به کاربران", 13, CYAN, false));
    addAboutLink(body, "ارسال گزارش با ایمیل", this::composeReport);
    addAboutLink(body, "پشتیبانی آنلاین", this::openSupport);
    addAboutLink(body, "hajirobot.ir", () -> openExternal("https://hajirobot.ir"));
    addAboutLink(body, "r1s.ir", () -> openExternal("https://r1s.ir"));
    addAboutLink(body, "تلگرام al1ahmadi", () -> openExternal("https://t.me/al1ahmadi"));
    new AlertDialog.Builder(this).setTitle("درباره ما").setView(body)
        .setPositiveButton("سپاس از همراهی شما ✨", null).show();
  }

  private void addAboutLink(LinearLayout parent, String title, Runnable action) {
    TextView link = label("›  " + title, 15, CYAN, false);
    link.setPadding(0, dp(9), 0, dp(9));
    link.setOnClickListener(v -> action.run());
    parent.addView(link);
  }

  private void composeReport() {
    String diagnostics = "لطفاً توضیحات مشکل را بنویسید:\n\n\n\n--- اطلاعات دستگاه ---\n"
        + "نسخهٔ برنامه: " + VERSION + "\n"
        + "دستگاه: " + Build.MANUFACTURER + " " + Build.MODEL + "\n"
        + "اندروید: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
        + "زبان: " + Locale.getDefault().toLanguageTag();
    Intent email = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:ahmadiapps@outlook.com"));
    email.putExtra(Intent.EXTRA_SUBJECT, "گزارش مشکل Azadi Client");
    email.putExtra(Intent.EXTRA_TEXT, diagnostics);
    try {
      startActivity(email);
    } catch (android.content.ActivityNotFoundException e) {
      Toast.makeText(this, "برنامهٔ ایمیل روی دستگاه پیدا نشد", Toast.LENGTH_LONG).show();
    }
  }

  private void openExternal(String address) {
    try {
      startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(address)));
    } catch (android.content.ActivityNotFoundException e) {
      Toast.makeText(this, "برنامه‌ای برای بازکردن لینک پیدا نشد", Toast.LENGTH_SHORT).show();
    }
  }

  private void setStatus(String message) {
    if (status != null) status.setText(message);
  }

  private SharedPreferences settings() {
    return getSharedPreferences("azadi_settings", MODE_PRIVATE);
  }

  private LinearLayout card() {
    LinearLayout result = new LinearLayout(this);
    result.setOrientation(LinearLayout.VERTICAL);
    result.setPadding(dp(16), dp(16), dp(16), dp(16));
    result.setBackground(shape(lightTheme ? 0xffffffff : CARD, 20, lightTheme ? 0xffd5deeb : 0xff263650));
    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
    params.setMargins(0, dp(16), 0, 0);
    rootCardAdd(result, params);
    return result;
  }

  private void rootCardAdd(LinearLayout card, LinearLayout.LayoutParams params) {
    page.addView(card, params);
  }

  private TextView label(String value, int sp, int color, boolean bold) {
    TextView view = new TextView(this);
    view.setText(value);
    if (lightTheme && color == 0xfff3f7ff) color = 0xff152036;
    else if (lightTheme && color == 0xffc2cce0) color = 0xff35445d;
    else if (lightTheme && color == 0xffa8bad2) color = 0xff56657c;
    view.setTextColor(color);
    view.setTextSize(sp);
    if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
    return view;
  }

  private Button button(String value, int background, int foreground) {
    Button view = new Button(this);
    view.setText(value);
    view.setTextSize(13);
    view.setTextColor(foreground);
    view.setAllCaps(false);
    view.setMinHeight(dp(42));
    view.setPadding(dp(10), 0, dp(10), 0);
    view.setBackground(shape(background, 14, background == CYAN ? CYAN : 0xff344762));
    view.setOnTouchListener((v, event) -> {
      if (event.getAction() == android.view.MotionEvent.ACTION_UP)
        v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
      return false;
    });
    return view;
  }

  private GradientDrawable shape(int color, int radius, int stroke) {
    GradientDrawable drawable = new GradientDrawable();
    drawable.setColor(color);
    drawable.setCornerRadius(dp(radius));
    drawable.setStroke(dp(1), stroke);
    return drawable;
  }

  private void marginTop(View view, int value) {
    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
    params.setMargins(0, dp(value), 0, 0);
    view.setLayoutParams(params);
  }

  private int dp(int value) {
    return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
  }

  private static final class LogoView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    LogoView(Context context) {
      super(context);
    }

    @Override protected void onDraw(Canvas canvas) {
      super.onDraw(canvas);
      float size = Math.min(getWidth(), getHeight());
      float cx = getWidth() / 2f, cy = getHeight() / 2f;
      paint.setColor(CYAN);
      paint.setStyle(Paint.Style.STROKE);
      paint.setStrokeWidth(size * 0.055f);
      Path shield = new Path();
      shield.moveTo(cx, size * 0.08f);
      shield.lineTo(size * 0.85f, size * 0.22f);
      shield.lineTo(size * 0.82f, size * 0.58f);
      shield.quadTo(cx, size * 0.95f, size * 0.18f, size * 0.58f);
      shield.lineTo(size * 0.15f, size * 0.22f);
      shield.close();
      canvas.drawPath(shield, paint);
      paint.setStyle(Paint.Style.FILL);
      paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
      paint.setTextSize(size * 0.48f);
      paint.setTextAlign(Paint.Align.CENTER);
      canvas.drawText("T", cx, cy + size * 0.17f, paint);
    }
  }
}
