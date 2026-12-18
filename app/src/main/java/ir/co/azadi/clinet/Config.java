package ir.co.azadi.clinet;

import android.net.Uri;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.json.*;

/** Converts supported share links, Aether MASQUE profiles, and multi-hop Chains into Xray TUN configurations. */
public final class Config {
  public static final class BuildOptions {
    public String primaryDns = "1.1.1.1";
    public String secondaryDns = "";
    public Set<String> bypassDomains;
    public Set<String> proxyDomains;
    public boolean blockIpv6 = true;
    public boolean iranRoutingEnabled = false;
    public boolean iranDatAvailable = false;
    public String defaultFingerprint = "chrome";
    public String cipherSuites = "";
    public boolean allowUnencryptedPublic = true;
    public boolean echEnabled = false;
    public String aetherCarrierOutput = "direct"; // direct, windscribe, proton
    public String carrierExitHost = "";
    public int carrierExitPort = 1080;
    public String carrierExitUser = "";
    public String carrierExitPass = "";
    public boolean universalTorChain = false;
  }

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
    String value = input.replace('-', '+').replace('_', '/').trim();
    while (value.length() % 4 != 0) value += "=";
    return new String(Base64.decode(value, Base64.DEFAULT), StandardCharsets.UTF_8);
  }

  static String q(Uri uri, String key, String fallback) {
    String value = uri.getQueryParameter(key);
    return value == null ? fallback : value;
  }

  static int socksPort(String input) {
    String mode = input.trim().toLowerCase(Locale.ROOT);
    if (mode.equals("tor") || mode.startsWith("tor://")) return 9050;
    if (mode.equals("aether") || mode.startsWith("aether://") || mode.startsWith("masque://")) return 1819;
    return 0;
  }

  public static boolean isChainConfig(String input) {
    if (input == null) return false;
    String trimmed = input.trim().toLowerCase(Locale.ROOT);
    return trimmed.startsWith("chain://");
  }

  public static List<String> parseChainHops(String input) throws Exception {
    String trimmed = input == null ? "" : input.trim();
    if (!isChainConfig(trimmed)) return List.of(trimmed);
    String body = trimmed.substring("chain://".length()).split("#", 2)[0].trim();
    if (body.isEmpty()) throw new IllegalArgumentException("زنجیره اتصال خالی است");
    String decoded = body.startsWith("[") ? body : b64(body);
    JSONArray arr = new JSONArray(decoded);
    List<String> hops = new ArrayList<>();
    for (int i = 0; i < arr.length(); i++) {
      String hop = arr.optString(i, "").trim();
      if (!hop.isEmpty()) hops.add(hop);
    }
    if (hops.size() < 2) throw new IllegalArgumentException("زنجیر اتصال باید حداقل ۲ گره داشته باشد");
    return hops;
  }

  public static String encodeChainUri(List<String> hops, String name) {
    JSONArray arr = new JSONArray();
    for (String hop : hops) {
      if (hop != null && !hop.trim().isEmpty()) arr.put(hop.trim());
    }
    String b64Payload = Base64.encodeToString(
        arr.toString().getBytes(StandardCharsets.UTF_8),
        Base64.NO_WRAP | Base64.URL_SAFE | Base64.NO_PADDING
    );
    String safeName = (name == null || name.trim().isEmpty()) ? "AzadiVPN • Chain" : name.trim();
    return "chain://" + b64Payload + "#" + Uri.encode(safeName);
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
    return buildWithOptions(input, primaryDns, secondaryDns, bypassDomains, proxyDomains, blockIpv6, false, false);
  }

  public static String buildWithOptions(
      String input,
      String primaryDns,
      String secondaryDns,
      Set<String> bypassDomains,
      Set<String> proxyDomains,
      boolean blockIpv6,
      boolean iranRoutingEnabled,
      boolean iranDatAvailable) throws Exception {
    BuildOptions opts = new BuildOptions();
    opts.primaryDns = primaryDns;
    opts.secondaryDns = secondaryDns;
    opts.bypassDomains = bypassDomains;
    opts.proxyDomains = proxyDomains;
    opts.blockIpv6 = blockIpv6;
    opts.iranRoutingEnabled = iranRoutingEnabled;
    opts.iranDatAvailable = iranDatAvailable;
    return buildWithAdvancedOptions(input, opts);
  }

  public static String buildWithAdvancedOptions(String input, BuildOptions opts) throws Exception {
    String value = input == null ? "" : input.trim();
    if (value.isEmpty()) throw new IllegalArgumentException("کانفیگ خالی است");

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
    String safePrimary = (opts.primaryDns != null && !opts.primaryDns.trim().isEmpty())
        ? opts.primaryDns.trim() : "1.1.1.1";

    // Handle multi-hop Chain link: chain://<base64-json-array>#name
    if (isChainConfig(value)) {
      List<String> hops = parseChainHops(value);
      return buildChainedConfig(config, hops, opts, safePrimary);
    }

    // Handle Psiphon bridge mode (routes over local Aether/Psiphon carrier bridge)
    if (value.regionMatches(true, 0, "psiphon", 0, 7)) {
      value = "aether";
    }

    int socks = socksPort(value);
    if (socks > 0) {
      JSONArray outbounds = new JSONArray();
      boolean aetherWithCarrierExit = (socks == 1819)
          && ("windscribe".equalsIgnoreCase(opts.aetherCarrierOutput)
              || "proton".equalsIgnoreCase(opts.aetherCarrierOutput))
          && opts.carrierExitHost != null
          && !opts.carrierExitHost.trim().isEmpty();

      if (aetherWithCarrierExit) {
        // Carrier outbound: Aether MASQUE (127.0.0.1:1819) -> Windscribe / Proton Exit
        JSONObject carrier = o("tag", "aether_carrier", "protocol", "socks",
            "settings", o("servers", a(o("address", "127.0.0.1", "port", 1819))));
        JSONObject exitServer = o("address", opts.carrierExitHost.trim(), "port", opts.carrierExitPort);
        if (opts.carrierExitUser != null && !opts.carrierExitUser.trim().isEmpty()) {
          exitServer.put("users", a(o("user", opts.carrierExitUser.trim(), "pass", opts.carrierExitPass == null ? "" : opts.carrierExitPass)));
        }
        JSONObject exitOutbound = o("tag", "proxy", "protocol", "socks",
            "settings", o("servers", a(exitServer)),
            "streamSettings", o("sockopt", o("dialerProxy", "aether_carrier")));
        outbounds.put(exitOutbound);
        outbounds.put(carrier);
      } else {
        outbounds.put(o("tag", "proxy", "protocol", "socks",
            "settings", o("servers", a(o("address", "127.0.0.1", "port", socks)))));
      }
      outbounds.put(o("tag", "direct", "protocol", "freedom"));
      outbounds.put(o("tag", "dns-out", "protocol", "dns"));
      outbounds.put(o("tag", "block", "protocol", "blackhole"));
      config.put("outbounds", outbounds);
      config.put("dns", o("servers", a(safePrimary.startsWith("https://") ? "1.1.1.1" : "tcp://" + safePrimary)));

      JSONArray rules = a(
          o("type", "field", "inboundTag", a("tun"), "port", "53", "outboundTag", "dns-out"),
          o("type", "field", "network", "udp", "outboundTag", "block")
      );
      appendCommonRules(rules, opts);
      config.put("routing", o("domainStrategy", "IPIfNonMatch", "rules", rules));
      return config.toString();
    }

    // Standard single outbound (possibly chained over universal Tor/Psiphon if enabled)
    JSONObject mainOutbound = outbound(value, opts);
    if (opts.universalTorChain) {
      mainOutbound.put("tag", "proxy");
      JSONObject streamSettings = mainOutbound.optJSONObject("streamSettings");
      if (streamSettings == null) streamSettings = new JSONObject();
      JSONObject sockopt = streamSettings.optJSONObject("sockopt");
      if (sockopt == null) sockopt = new JSONObject();
      sockopt.put("dialerProxy", "universal_tor");
      streamSettings.put("sockopt", sockopt);
      mainOutbound.put("streamSettings", streamSettings);

      JSONObject torHop = o("tag", "universal_tor", "protocol", "socks",
          "settings", o("servers", a(o("address", "127.0.0.1", "port", 9050))));
      config.put("outbounds", a(
          mainOutbound,
          torHop,
          o("tag", "direct", "protocol", "freedom"),
          o("tag", "block", "protocol", "blackhole")
      ));
    } else {
      mainOutbound.put("tag", "proxy");
      config.put("outbounds", a(
          mainOutbound,
          o("tag", "direct", "protocol", "freedom"),
          o("tag", "block", "protocol", "blackhole")
      ));
    }

    JSONArray dnsServers = new JSONArray();
    dnsServers.put(safePrimary);
    if (opts.secondaryDns != null && !opts.secondaryDns.trim().isEmpty()) {
      dnsServers.put(opts.secondaryDns.trim());
    }
    config.put("dns", o("servers", dnsServers));

    JSONArray rules = new JSONArray();
    appendCommonRules(rules, opts);
    if (rules.length() > 0) {
      config.put("routing", o("domainStrategy", "IPIfNonMatch", "rules", rules));
    }
    return config.toString();
  }

  private static String buildChainedConfig(
      JSONObject config,
      List<String> hops,
      BuildOptions opts,
      String safePrimary) throws Exception {
    JSONArray outbounds = new JSONArray();
    // Build hops so each subsequent hop dials via the previous hop's tag using Xray dialerProxy
    List<JSONObject> builtHops = new ArrayList<>();
    for (int i = 0; i < hops.size(); i++) {
      String hop = hops.get(i).trim();
      int localSocks = socksPort(hop);
      JSONObject ob;
      if (localSocks > 0 || hop.equalsIgnoreCase("psiphon")) {
        int port = hop.equalsIgnoreCase("psiphon") ? 1819 : localSocks;
        ob = o("protocol", "socks",
            "settings", o("servers", a(o("address", "127.0.0.1", "port", port))));
      } else if (hop.startsWith("{")) {
        JSONObject hopJson = new JSONObject(hop);
        JSONArray hopOuts = hopJson.optJSONArray("outbounds");
        if (hopOuts == null || hopOuts.length() == 0) {
          throw new IllegalArgumentException("JSON یکی از گره‌های زنجیر فاقد outbound است");
        }
        ob = new JSONObject(hopOuts.getJSONObject(0).toString());
      } else {
        ob = outbound(hop, opts);
      }

      boolean isFinalExit = (i == hops.size() - 1);
      String tag = isFinalExit ? "proxy" : "chain_hop_" + i;
      ob.put("tag", tag);

      if (i > 0) {
        String prevTag = "chain_hop_" + (i - 1);
        JSONObject stream = ob.optJSONObject("streamSettings");
        if (stream == null) stream = new JSONObject();
        JSONObject sockopt = stream.optJSONObject("sockopt");
        if (sockopt == null) sockopt = new JSONObject();
        sockopt.put("dialerProxy", prevTag);
        stream.put("sockopt", sockopt);
        ob.put("streamSettings", stream);
      }
      builtHops.add(ob);
    }

    // Xray expects final proxy outbound first, followed by intermediate chain hops, then direct/block
    outbounds.put(builtHops.get(builtHops.size() - 1));
    for (int i = builtHops.size() - 2; i >= 0; i--) {
      outbounds.put(builtHops.get(i));
    }
    outbounds.put(o("tag", "direct", "protocol", "freedom"));
    outbounds.put(o("tag", "block", "protocol", "blackhole"));
    config.put("outbounds", outbounds);

    JSONArray dnsServers = new JSONArray();
    dnsServers.put(safePrimary);
    if (opts.secondaryDns != null && !opts.secondaryDns.trim().isEmpty()) {
      dnsServers.put(opts.secondaryDns.trim());
    }
    config.put("dns", o("servers", dnsServers));

    JSONArray rules = new JSONArray();
    appendCommonRules(rules, opts);
    if (rules.length() > 0) {
      config.put("routing", o("domainStrategy", "IPIfNonMatch", "rules", rules));
    }
    return config.toString();
  }

  private static void appendCommonRules(JSONArray rules, BuildOptions opts) throws JSONException {
    if (opts.blockIpv6) {
      rules.put(o("type", "field", "ip", a("::/0"), "outboundTag", "block"));
    }
    if (opts.iranRoutingEnabled) {
      if (opts.iranDatAvailable) {
        rules.put(o("type", "field", "domain", a("ext:iran.dat:ads"), "outboundTag", "block"));
        rules.put(o("type", "field", "domain", a("ext:iran.dat:ir", "regexp:.*\\.ir$"), "outboundTag", "direct"));
      } else {
        rules.put(o("type", "field", "domain", a("regexp:.*\\.ir$"), "outboundTag", "direct"));
      }
    }
    if (opts.bypassDomains != null && !opts.bypassDomains.isEmpty()) {
      JSONArray domains = new JSONArray();
      for (String d : opts.bypassDomains) {
        if (d != null && !d.trim().isEmpty()) domains.put(d.trim());
      }
      if (domains.length() > 0) {
        rules.put(o("type", "field", "domain", domains, "outboundTag", "direct"));
      }
    }
    if (opts.proxyDomains != null && !opts.proxyDomains.isEmpty()) {
      JSONArray domains = new JSONArray();
      for (String d : opts.proxyDomains) {
        if (d != null && !d.trim().isEmpty()) domains.put(d.trim());
      }
      if (domains.length() > 0) {
        rules.put(o("type", "field", "domain", domains, "outboundTag", "proxy"));
      }
    }
  }

  static JSONObject outbound(String link, BuildOptions opts) throws Exception {
    String fallbackFp = (opts.defaultFingerprint == null || opts.defaultFingerprint.trim().isEmpty())
        ? "chrome" : opts.defaultFingerprint.trim();
    String fallbackCipherSuites = opts.cipherSuites == null ? "" : opts.cipherSuites.trim();

    if (link.startsWith("vmess://")) {
      JSONObject vmess = new JSONObject(b64(link.substring(8).split("#", 2)[0]));
      String network = vmess.optString("net", "tcp");
      String security = vmess.optString("tls", "");
      String fp = vmess.optString("fp", fallbackFp);
      String cs = vmess.optString("cipherSuites", fallbackCipherSuites);
      String ech = vmess.optString("ech", "");
      JSONObject user = o("id", vmess.getString("id"), "alterId", vmess.optInt("aid"),
          "security", vmess.optString("scy", "auto"));
      return o("protocol", "vmess",
          "settings", o("vnext", a(o("address", vmess.getString("add"), "port", vmess.getInt("port"),
              "users", a(user)))),
          "streamSettings", stream(network, security, vmess.optString("sni"),
              vmess.optString("host"), vmess.optString("path"), fp, "", "", "", cs, ech));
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
    // Allow explicit unencrypted ("none") for public addresses in both VLESS and Trojan
    String defaultSecurity = protocol.equals("trojan") ? "tls" : "none";
    String security = q(uri, "security", defaultSecurity);
    if ("none".equalsIgnoreCase(security) && !opts.allowUnencryptedPublic && !isPrivateOrLocalHost(host)) {
      throw new IllegalArgumentException("اتصال غیررمزنگاری‌شده برای آدرس عمومی در تنظیمات غیرفعال است");
    }

    String fp = q(uri, "fp", fallbackFp);
    String cipherSuites = q(uri, "cipherSuites", q(uri, "cipher", fallbackCipherSuites));
    String ech = q(uri, "ech", opts.echEnabled ? "auto" : "");
    return o("protocol", protocol, "settings", settings,
        "streamSettings", stream(network, security, q(uri, "sni", host), q(uri, "host", ""),
            q(uri, network.equals("grpc") ? "serviceName" : "path", ""),
            fp, q(uri, "pbk", ""), q(uri, "sid", ""), q(uri, "spx", ""),
            cipherSuites, ech));
  }

  public static boolean isPrivateOrLocalHost(String host) {
    if (host == null) return false;
    String h = host.trim().toLowerCase(Locale.ROOT);
    return h.equals("localhost")
        || h.equals("127.0.0.1")
        || h.equals("::1")
        || h.startsWith("10.")
        || h.startsWith("192.168.")
        || h.matches("^172\\.(1[6-9]|2[0-9]|3[0-1])\\..*");
  }

  public static String[] endpoint(String input) throws Exception {
    String value = input.trim();
    if (value.equalsIgnoreCase("tor")) return new String[]{"127.0.0.1", "9050"};
    if (value.equalsIgnoreCase("aether") || value.equalsIgnoreCase("psiphon")) {
      return new String[]{"127.0.0.1", "1819"};
    }
    if (isChainConfig(value)) {
      List<String> hops = parseChainHops(value);
      return endpoint(hops.get(0));
    }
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
                           String fingerprint, String publicKey, String shortId, String spiderX,
                           String cipherSuites, String echConfigList) throws JSONException {
    JSONObject result = o("network", network, "security", security.isEmpty() ? "none" : security);
    if (network.equals("ws")) result.put("wsSettings", o("path", path, "headers", o("Host", host)));
    if (network.equals("grpc")) result.put("grpcSettings", o("serviceName", path));
    if (network.equals("xhttp")) result.put("xhttpSettings", o("path", path, "host", host));
    if (network.equals("httpupgrade")) result.put("httpupgradeSettings", o("path", path, "host", host));

    String safeFp = (fingerprint == null || fingerprint.isEmpty()) ? "chrome" : fingerprint;
    JSONObject tls = o("serverName", sni.isEmpty() ? host : sni,
        "fingerprint", safeFp);
    if (cipherSuites != null && !cipherSuites.trim().isEmpty()) {
      tls.put("cipherSuites", cipherSuites.trim());
    }
    if (echConfigList != null && !echConfigList.trim().isEmpty() && !echConfigList.equalsIgnoreCase("false")) {
      tls.put("echConfigList", echConfigList.trim());
    }
    if ("unsafe".equalsIgnoreCase(safeFp)) {
      tls.put("allowInsecure", true);
    }

    if (security.equals("tls")) result.put("tlsSettings", tls);
    if (security.equals("reality")) {
      tls.put("publicKey", publicKey).put("shortId", shortId);
      if (!spiderX.isEmpty()) tls.put("spiderX", spiderX);
      result.put("realitySettings", tls);
    }
    return result;
  }
}
