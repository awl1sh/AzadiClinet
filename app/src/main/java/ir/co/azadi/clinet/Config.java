package ir.co.azadi.clinet;

import android.net.Uri;
import android.util.Base64;
import org.json.*;

/** Turns a share link, Xray JSON or the word "tor" into an Xray TUN config. */
final class Config {
  static JSONObject o(Object... kv) throws JSONException {
    JSONObject j = new JSONObject();
    for (int i = 0; i < kv.length; i += 2) j.put((String) kv[i], kv[i + 1]);
    return j;
  }
  static JSONArray a(Object... v) { JSONArray r = new JSONArray(); for (Object x : v) r.put(x); return r; }
  static String b64(String s) {
    return new String(Base64.decode(s.replace('-', '+').replace('_', '/'), Base64.DEFAULT));
  }
  static String q(Uri u, String k, String d) { String v = u.getQueryParameter(k); return v == null ? d : v; }

  static int socksPort(String in) {
    String m = in.trim().toLowerCase();
    return m.equals("tor") ? 9050 : m.equals("aether") ? 1819 : 0;
  }

  static String build(String in) throws Exception {
    in = in.trim();
    if (in.regionMatches(true, 0, "psiphon", 0, 7))
      throw new IllegalArgumentException("پشتیبانی از Psiphon در این نسخه فعال نیست");
    JSONObject inbound = o("tag", "tun", "protocol", "tun", "settings", o("name", "xray0", "MTU", 1500),
        "sniffing", o("enabled", true, "destOverride", a("http", "tls", "quic")));
    if (in.startsWith("{")) return new JSONObject(in).put("inbounds", a(inbound)).toString();
    JSONObject c = o("log", o("loglevel", "warning"), "inbounds", a(inbound));
    if (socksPort(in) > 0) {
      c.put("outbounds", a(
          o("tag", "proxy", "protocol", "socks", "settings", o("servers", a(o("address", "127.0.0.1", "port", socksPort(in))))),
          o("tag", "dns-out", "protocol", "dns"), o("tag", "block", "protocol", "blackhole")));
      c.put("dns", o("servers", a("tcp://1.1.1.1")));
      c.put("routing", o("rules", a(
          o("type", "field", "inboundTag", a("tun"), "port", "53", "outboundTag", "dns-out"),
          o("type", "field", "network", "udp", "outboundTag", "block"))));
      return c.toString();
    }
    return c.put("outbounds", a(outbound(in).put("tag", "proxy"))).toString();
  }

  static JSONObject outbound(String link) throws Exception {
    if (link.startsWith("vmess://")) {
      JSONObject v = new JSONObject(b64(link.substring(8)));
      JSONObject user = o("id", v.getString("id"), "alterId", v.optInt("aid"), "security", v.optString("scy", "auto"));
      return o("protocol", "vmess",
          "settings", o("vnext", a(o("address", v.getString("add"), "port", v.getInt("port"), "users", a(user)))),
          "streamSettings", stream(v.optString("net", "tcp"), v.optString("tls"), v.optString("sni"),
              v.optString("host"), v.optString("path"), "", "", ""));
    }
    if (link.startsWith("ss://") && !link.contains("@")) link = "ss://" + b64(link.substring(5).split("#")[0]);
    Uri u = Uri.parse(link);
    String p = u.getScheme(), host = u.getHost(), id = u.getUserInfo();
    int port = u.getPort();
    if (p.equals("ss")) {
      if (!id.contains(":")) id = b64(id);
      String[] m = id.split(":", 2);
      return o("protocol", "shadowsocks", "settings",
          o("servers", a(o("address", host, "port", port, "method", m[0], "password", m[1]))));
    }
    JSONObject s;
    if (p.equals("vless")) s = o("vnext", a(o("address", host, "port", port,
        "users", a(o("id", id, "encryption", q(u, "encryption", "none"), "flow", q(u, "flow", ""))))));
    else if (p.equals("trojan")) s = o("servers", a(o("address", host, "port", port, "password", id)));
    else throw new IllegalArgumentException("لینک پشتیبانی نمی‌شود: " + p);
    String type = q(u, "type", "tcp");
    return o("protocol", p, "settings", s, "streamSettings", stream(type,
        q(u, "security", p.equals("trojan") ? "tls" : "none"), q(u, "sni", host), q(u, "host", ""),
        q(u, type.equals("grpc") ? "serviceName" : "path", ""), q(u, "fp", "chrome"), q(u, "pbk", ""), q(u, "sid", "")));
  }

  static JSONObject stream(String net, String sec, String sni, String host, String path,
                           String fp, String pbk, String sid) throws JSONException {
    JSONObject s = o("network", net, "security", sec.isEmpty() ? "none" : sec);
    if (net.equals("ws")) s.put("wsSettings", o("path", path, "host", host));
    if (net.equals("grpc")) s.put("grpcSettings", o("serviceName", path));
    if (net.equals("xhttp")) s.put("xhttpSettings", o("path", path, "host", host));
    if (net.equals("httpupgrade")) s.put("httpupgradeSettings", o("path", path, "host", host));
    JSONObject t = o("serverName", sni.isEmpty() ? host : sni, "fingerprint", fp.isEmpty() ? "chrome" : fp);
    if (sec.equals("tls")) s.put("tlsSettings", t);
    if (sec.equals("reality")) s.put("realitySettings", t.put("publicKey", pbk).put("shortId", sid));
    return s;
  }
}
