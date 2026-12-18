package ir.co.azadi.clinet;

import android.net.Uri;
import android.util.Base64;
import java.util.Set;
import org.json.*;

/** Converts supported share links into Xray TUN configurations. */
public final class Config {
  static JSONObject o(Object... kv) throws JSONException {
    JSONObject j = new JSONObject();
    for (int i = 0; i < kv.length; i += 2) j.put((String) kv[i], kv[i + 1]);
    return j;
  }

  static JSONArray a(Object... values) {
    JSONArray result = new JSONArray();
    for (Object value : values) result.put(value);
    return result;
  }

  static String b64(String input) {
    String value = input.replace('-', '+').replace('_', '/');
    while (value.length() % 4 != 0) value += "=";
    return new String(Base64.decode(value, Base64.DEFAULT), java.nio.charset.StandardCharsets.UTF_8);
  }

  static String q(Uri uri, String key, String fallback) {
    String value = uri.getQueryParameter(key);
    return value == null ? fallback : value;
  }

  static int socksPort(String input) {
    String mode = input.trim().toLowerCase(java.util.Locale.ROOT);
    return mode.equals("tor") ? 9050 : mode.equals("aether") ? 1819 : 0;
  }

  public static String build(String input) throws Exception {
    return buildWithOptions(input, "1.1.1.1", "", null, null, false);
  }

  public static String buildWithOptions(
      String input,
      String primaryDns,
      String secondaryDns,
      Set<String> bypassDomains,
      Set<String> proxyDomains,
      boolean blockIpv6) throws Exception {
    String value = input.trim();
    if (value.isEmpty()) throw new IllegalArgumentException("کانفیگ خالی است");
    if (value.regionMatches(true, 0, "psiphon", 0, 7))
      throw new IllegalArgumentException("پشتیبانی از Psiphon در این نسخه فعال نیست");

    JSONObject inbound = o("tag", "tun", "protocol", "tun",
        "settings", o("name", "xray0", "MTU", 1500),
        "sniffing", o("enabled", true, "destOverride", a("http", "tls", "quic")));
    if (value.startsWith("{")) {
      JSONObject json = new JSONObject(value);
      if (json.optJSONArray("outbounds") == null || json.getJSONArray("outbounds").length() == 0)
        throw new IllegalArgumentException("در JSON هیچ outbound معتبری پیدا نشد");
      return json.put("inbounds", a(inbound)).toString();
    }

    JSONObject config = o("log", o("loglevel", "warning"), "inbounds", a(inbound));
    String safePrimary = (primaryDns != null && !primaryDns.trim().isEmpty()) ? primaryDns.trim() : "1.1.1.1";
    int socks = socksPort(value);
    if (socks > 0) {
      config.put("outbounds", a(
          o("tag", "proxy", "protocol", "socks", "settings",
              o("servers", a(o("address", "127.0.0.1", "port", socks)))),
          o("tag", "dns-out", "protocol", "dns"),
          o("tag", "block", "protocol", "blackhole")));
      config.put("dns", o("servers", a("tcp://" + safePrimary)));
      config.put("routing", o("rules", a(
          o("type", "field", "inboundTag", a("tun"), "port", "53", "outboundTag", "dns-out"),
          o("type", "field", "network", "udp", "outboundTag", "block"))));
      return config.toString();
    }

    JSONArray outbounds = a(
        outbound(value).put("tag", "proxy"),
        o("tag", "direct", "protocol", "freedom"),
        o("tag", "block", "protocol", "blackhole")
    );
    config.put("outbounds", outbounds);

    JSONArray dnsServers = new JSONArray();
    dnsServers.put(safePrimary);
    if (secondaryDns != null && !secondaryDns.trim().isEmpty()) dnsServers.put(secondaryDns.trim());
    config.put("dns", o("servers", dnsServers));

    JSONArray rules = new JSONArray();
    if (blockIpv6) {
      rules.put(o("type", "field", "ip", a("::/0"), "outboundTag", "block"));
    }
    if (bypassDomains != null && !bypassDomains.isEmpty()) {
      JSONArray domains = new JSONArray();
      for (String d : bypassDomains) {
        if (d != null && !d.trim().isEmpty()) domains.put(d.trim());
      }
      if (domains.length() > 0) {
        rules.put(o("type", "field", "domain", domains, "outboundTag", "direct"));
      }
    }
    if (proxyDomains != null && !proxyDomains.isEmpty()) {
      JSONArray domains = new JSONArray();
      for (String d : proxyDomains) {
        if (d != null && !d.trim().isEmpty()) domains.put(d.trim());
      }
      if (domains.length() > 0) {
        rules.put(o("type", "field", "domain", domains, "outboundTag", "proxy"));
      }
    }
    if (rules.length() > 0) {
      config.put("routing", o("domainStrategy", "IPIfNonMatch", "rules", rules));
    }
    return config.toString();
  }

  static JSONObject outbound(String link) throws Exception {
    if (link.startsWith("vmess://")) {
      JSONObject vmess = new JSONObject(b64(link.substring(8).split("#", 2)[0]));
      String network = vmess.optString("net", "tcp");
      String security = vmess.optString("tls", "");
      JSONObject user = o("id", vmess.getString("id"), "alterId", vmess.optInt("aid"),
          "security", vmess.optString("scy", "auto"));
      return o("protocol", "vmess",
          "settings", o("vnext", a(o("address", vmess.getString("add"), "port", vmess.getInt("port"),
              "users", a(user)))),
          "streamSettings", stream(network, security, vmess.optString("sni"),
              vmess.optString("host"), vmess.optString("path"), "", "", "", ""));
    }
    String value = link;
    if (value.startsWith("ss://") && !value.substring(5).contains("@"))
      value = "ss://" + b64(value.substring(5).split("#", 2)[0]);
    Uri uri = Uri.parse(value);
    String protocol = uri.getScheme();
    String host = uri.getHost();
    String userInfo = uri.getUserInfo();
    int port = uri.getPort();
    if (protocol == null || host == null || host.isEmpty() || port < 1)
      throw new IllegalArgumentException("فرمت لینک سرور یا شمارهٔ درگاه نامعتبر است");

    if (protocol.equals("ss")) {
      if (userInfo == null) throw new IllegalArgumentException("اطلاعات Shadowsocks ناقص است");
      if (!userInfo.contains(":")) userInfo = b64(userInfo);
      String[] credentials = userInfo.split(":", 2);
      if (credentials.length != 2) throw new IllegalArgumentException("روش رمزنگاری یا گذرواژهٔ Shadowsocks ناقص است");
      return o("protocol", "shadowsocks", "settings", o("servers",
          a(o("address", host, "port", port, "method", credentials[0], "password", credentials[1]))));
    }

    if (protocol.equals("socks") || protocol.equals("socks5")) {
      JSONObject server = o("address", host, "port", port);
      if (userInfo != null && userInfo.contains(":")) {
        String[] creds = userInfo.split(":", 2);
        server.put("users", a(o("user", creds[0], "pass", creds[1])));
      }
      return o("protocol", "socks", "settings", o("servers", a(server)));
    }

    JSONObject settings;
    if (protocol.equals("vless")) {
      String id = uri.getUserInfo();
      if (id == null || id.isEmpty()) throw new IllegalArgumentException("شناسهٔ VLESS پیدا نشد");
      settings = o("vnext", a(o("address", host, "port", port,
          "users", a(o("id", id, "encryption", q(uri, "encryption", "none"),
              "flow", q(uri, "flow", ""))))));
    } else if (protocol.equals("trojan")) {
      String password = uri.getUserInfo();
      if (password == null || password.isEmpty()) throw new IllegalArgumentException("گذرواژهٔ Trojan پیدا نشد");
      settings = o("servers", a(o("address", host, "port", port, "password", password)));
    } else {
      throw new IllegalArgumentException("این نوع لینک پشتیبانی نمی‌شود: " + protocol);
    }
    String network = q(uri, "type", "tcp");
    String security = q(uri, "security", protocol.equals("trojan") ? "tls" : "none");
    return o("protocol", protocol, "settings", settings,
        "streamSettings", stream(network, security, q(uri, "sni", host), q(uri, "host", ""),
            q(uri, network.equals("grpc") ? "serviceName" : "path", ""),
            q(uri, "fp", "chrome"), q(uri, "pbk", ""), q(uri, "sid", ""), q(uri, "spx", "")));
  }

  public static String[] endpoint(String input) throws Exception {
    String value = input.trim();
    if (value.startsWith("vmess://")) {
      JSONObject vmess = new JSONObject(b64(value.substring(8).split("#", 2)[0]));
      return new String[]{vmess.getString("add"), Integer.toString(vmess.getInt("port"))};
    }
    if (value.startsWith("{")) {
      JSONArray outbounds = new JSONObject(value).optJSONArray("outbounds");
      if (outbounds == null || outbounds.length() == 0) throw new IllegalArgumentException("سرور در JSON پیدا نشد");
      JSONObject settings = outbounds.getJSONObject(0).optJSONObject("settings");
      if (settings == null) throw new IllegalArgumentException("نشانی سرور پیدا نشد");
      JSONArray servers = settings.optJSONArray("servers");
      if (servers != null && servers.length() > 0) {
        JSONObject server = servers.getJSONObject(0);
        return new String[]{server.getString("address"), Integer.toString(server.getInt("port"))};
      }
      JSONArray vnext = settings.optJSONArray("vnext");
      if (vnext != null && vnext.length() > 0) {
        JSONObject server = vnext.getJSONObject(0);
        return new String[]{server.getString("address"), Integer.toString(server.getInt("port"))};
      }
      throw new IllegalArgumentException("سرور در JSON پیدا نشد");
    }
    Uri uri = Uri.parse(value);
    if (uri.getHost() == null || uri.getPort() < 1)
      throw new IllegalArgumentException("نشانی سرور یا درگاه پیدا نشد");
    return new String[]{uri.getHost(), Integer.toString(uri.getPort())};
  }

  public static String endpointLabel(String input) {
    try {
      String[] endpoint = endpoint(input);
      return endpoint[0] + ":" + endpoint[1];
    } catch (Exception e) {
      return "سرور";
    }
  }

  static JSONObject stream(String network, String security, String sni, String host, String path,
                           String fingerprint, String publicKey, String shortId, String spiderX) throws JSONException {
    JSONObject result = o("network", network, "security", security.isEmpty() ? "none" : security);
    if (network.equals("ws")) result.put("wsSettings", o("path", path, "headers", o("Host", host)));
    if (network.equals("grpc")) result.put("grpcSettings", o("serviceName", path));
    if (network.equals("xhttp")) result.put("xhttpSettings", o("path", path, "host", host));
    if (network.equals("httpupgrade")) result.put("httpupgradeSettings", o("path", path, "host", host));
    JSONObject tls = o("serverName", sni.isEmpty() ? host : sni,
        "fingerprint", fingerprint.isEmpty() ? "chrome" : fingerprint);
    if (security.equals("tls")) result.put("tlsSettings", tls);
    if (security.equals("reality")) {
      tls.put("publicKey", publicKey).put("shortId", shortId);
      if (!spiderX.isEmpty()) tls.put("spiderX", spiderX);
      result.put("realitySettings", tls);
    }
    return result;
  }
}
