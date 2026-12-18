package ir.co.azadi.clinet;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.util.Base64;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class ConfigCatalog {
  public static final String[] DEFAULT_SOURCES = {
      "https://raw.githubusercontent.com/patterniha/Free-Configs/refs/heads/main/configs.txt#%D9%BE%D8%AA%D8%B1%D9%86%DB%8C%D9%87%D8%A7",
      "https://raw.githubusercontent.com/hiddify/hiddify-app/refs/heads/main/test.configs/aether#%D8%A7%D8%AA%D8%B1",
      "https://raw.githubusercontent.com/hiddify/hiddify-app/refs/heads/main/test.configs/mahsa#%D9%85%D9%87%D8%B3%D8%A7",
      "https://raw.githubusercontent.com/mahsanet/MahsaFreeConfig/refs/heads/main/mci/sub_1.txt",
      "https://gist.githubusercontent.com/iampedii/625e3c091ee8110d87818764688e3d38/raw/whitevpn-private",
      "https://raw.githubusercontent.com/ThomasJasperthecat/sub/main/sublist1.txt",
      "https://raw.githubusercontent.com/igareck/vpn-configs-for-russia/refs/heads/main/BLACK_VLESS_RUS_mobile.txt",
      "https://raw.githubusercontent.com/igareck/vpn-configs-for-russia/refs/heads/main/Vless-Reality-White-Lists-Rus-Mobile.txt",
      "https://mifa.world/vless",
      "https://raw.githubusercontent.com/pytimusprime/FreeV2ray/refs/heads/main/all_servers.txt",
      "https://raw.githubusercontent.com/masir-sefid/Sub/main/@Masir_Sefid.txt",
      "https://sub.iampedi5.live/sub/base64.txt",
      "https://sub.whitedns.one/sub/mihomo.yaml",
      "https://raw.githubusercontent.com/masir-sefid/Sub/main/Telegram-Channel-@Masir_Sefid.txt"
  };
  private static final String PREFS = "azadi_catalog";
  public static volatile int unavailableSources;

  public static final class Entry {
    public final String name;
    public final String config;
    public final String source;

    public Entry(String name, String config, String source) {
      this.name = name;
      this.config = config;
      this.source = source;
    }
  }

  private ConfigCatalog() {}

  public static List<Entry> fetch(Context context) throws Exception {
    LinkedHashMap<String, Entry> entries = new LinkedHashMap<>();
    for (Entry entry : loadSavedConfigs(context)) entries.put(entry.config, entry);

    List<String> sources = allSources(context);
    ExecutorService pool = Executors.newFixedThreadPool(4);
    List<Callable<SourceResult>> tasks = new ArrayList<>();
    for (String source : sources) {
      tasks.add(() -> {
        try {
          return new SourceResult(source, download(source), null);
        } catch (Exception e) {
          return new SourceResult(source, null, e);
        }
      });
    }

    Exception lastError = null;
    int failures = 0;
    try {
      List<Future<SourceResult>> futures = pool.invokeAll(tasks);
      for (Future<SourceResult> future : futures) {
        SourceResult res = future.get();
        if (res.error != null || res.body == null) {
          lastError = res.error;
          failures++;
          continue;
        }
        for (String value : parseFeed(res.body)) {
          try {
            Config.build(value);
            String name = displayName(value);
            entries.putIfAbsent(value, new Entry(name, value, res.source));
          } catch (Exception ignored) {
            // Feeds often include unsupported protocols; keep valid entries and skip the rest.
          }
        }
      }
    } finally {
      pool.shutdownNow();
    }

    unavailableSources = failures;
    if (entries.isEmpty() && lastError != null) throw lastError;
    return new ArrayList<>(entries.values());
  }

  private static final class SourceResult {
    final String source;
    final String body;
    final Exception error;

    SourceResult(String source, String body, Exception error) {
      this.source = source;
      this.body = body;
      this.error = error;
    }
  }

  public static void addSource(Context context, String source) {
    if (source == null || !source.trim().startsWith("https://"))
      throw new IllegalArgumentException("فقط اشتراک HTTPS پذیرفته می‌شود");
    Set<String> sources = new HashSet<>(userSources(context));
    if (!sources.contains(source.trim()) && sources.size() >= 20)
      throw new IllegalArgumentException("حداکثر ۲۰ اشتراک سفارشی می‌توانید اضافه کنید");
    sources.add(source.trim());
    preferences(context).edit().putStringSet("user_sources", sources).apply();
  }

  public static void removeSource(Context context, String source) {
    Set<String> sources = new HashSet<>(userSources(context));
    sources.remove(source);
    preferences(context).edit().putStringSet("user_sources", sources).apply();
  }

  public static Set<String> userSources(Context context) {
    return new HashSet<>(preferences(context).getStringSet("user_sources", new HashSet<>()));
  }

  public static void addConfig(Context context, String name, String value) throws Exception {
    String config = value.trim();
    Config.build(config);
    JSONArray saved = new JSONArray(preferences(context).getString("user_configs", "[]"));
    for (int i = 0; i < saved.length(); i++) {
      if (config.equals(saved.getJSONObject(i).optString("config"))) return;
    }
    saved.put(new JSONObject().put("name", name.trim().isEmpty() ? displayName(config) : name.trim())
        .put("config", config));
    preferences(context).edit().putString("user_configs", saved.toString()).apply();
  }

  public static void removeConfig(Context context, String config) throws Exception {
    JSONArray saved = new JSONArray(preferences(context).getString("user_configs", "[]"));
    JSONArray next = new JSONArray();
    for (int i = 0; i < saved.length(); i++) {
      JSONObject item = saved.getJSONObject(i);
      if (!config.equals(item.optString("config"))) next.put(item);
    }
    preferences(context).edit().putString("user_configs", next.toString()).apply();
  }

  public static List<Entry> loadSavedConfigs(Context context) throws Exception {
    List<Entry> result = new ArrayList<>();
    JSONArray saved = new JSONArray(preferences(context).getString("user_configs", "[]"));
    for (int i = 0; i < saved.length(); i++) {
      JSONObject item = saved.getJSONObject(i);
      result.add(new Entry(item.optString("name", "کانفیگ کاربر"), item.getString("config"), "کاربر"));
    }
    return result;
  }

  static String download(String address) throws Exception {
    HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
    connection.setConnectTimeout(8000);
    connection.setReadTimeout(10000);
    connection.setInstanceFollowRedirects(true);
    connection.setRequestProperty("User-Agent", "AzadiClient/0.1.6 Android");
    try {
      int status = connection.getResponseCode();
      if (status < 200 || status >= 300) throw new java.io.IOException("HTTP " + status);
      if (!"https".equalsIgnoreCase(connection.getURL().getProtocol()))
        throw new java.io.IOException("اشتراک به اتصال HTTPS امن هدایت نشد");
      try (InputStream input = connection.getInputStream();
           ByteArrayOutputStream output = new ByteArrayOutputStream()) {
        byte[] buffer = new byte[8192];
        int total = 0;
        int count;
        while ((count = input.read(buffer)) != -1) {
          total += count;
          if (total > 2 * 1024 * 1024) throw new java.io.IOException("فایل اشتراک بزرگ‌تر از ۲ مگابایت است");
          output.write(buffer, 0, count);
        }
        return output.toString(StandardCharsets.UTF_8.name());
      }
    } finally {
      connection.disconnect();
    }
  }

  static List<String> parseFeed(String response) {
    String body = response.trim();
    if (body.isEmpty()) return new ArrayList<>();
    if (!containsLink(body) && body.matches("[A-Za-z0-9_+/=\\r\\n-]+")) {
      try {
        String encoded = body.replace('-', '+').replace('_', '/').replaceAll("\\s", "");
        while (encoded.length() % 4 != 0) encoded += "=";
        body = new String(Base64.decode(encoded, Base64.DEFAULT), StandardCharsets.UTF_8).trim();
      } catch (IllegalArgumentException ignored) {
        return new ArrayList<>();
      }
    }
    List<String> configs = new ArrayList<>();
    try {
      JSONObject json = new JSONObject(body);
      JSONArray outbounds = json.optJSONArray("outbounds");
      if (outbounds != null && outbounds.length() > 0) configs.add(body);
      return configs;
    } catch (Exception ignored) {
      // Plain-text subscriptions are line-oriented.
    }
    for (String line : body.split("\\r?\\n")) {
      String value = line.trim();
      if (value.startsWith("vmess://") || value.startsWith("vless://")
          || value.startsWith("trojan://") || value.startsWith("ss://")
          || value.startsWith("socks://") || value.startsWith("socks5://")) configs.add(value);
      if (configs.size() >= 500) break;
    }
    return configs;
  }

  public static long pingMillis(String value) throws Exception {
    String[] endpoint = Config.endpoint(value);
    long started = System.nanoTime();
    try (Socket socket = new Socket()) {
      socket.connect(new java.net.InetSocketAddress(endpoint[0], Integer.parseInt(endpoint[1])), 3500);
      return (System.nanoTime() - started) / 1_000_000;
    }
  }

  public static String displayName(String value) {
    if (value.startsWith("{")) return "کانفیگ Xray";
    int hash = value.indexOf('#');
    if (hash >= 0 && hash + 1 < value.length()) {
      String name = Uri.decode(value.substring(hash + 1));
      if (!name.trim().isEmpty()) return name;
    }
    return value.substring(0, Math.min(value.indexOf("://") > 0 ? value.indexOf("://") : value.length(), 12))
        + " • " + Config.endpointLabel(value);
  }

  private static boolean containsLink(String text) {
    return text.contains("://") || text.startsWith("{");
  }

  private static List<String> allSources(Context context) {
    List<String> sources = new ArrayList<>();
    for (String source : DEFAULT_SOURCES) sources.add(source);
    sources.addAll(userSources(context));
    return sources;
  }

  private static SharedPreferences preferences(Context context) {
    return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
  }
}
