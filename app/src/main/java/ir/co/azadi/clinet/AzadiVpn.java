package ir.co.azadi.clinet;

import android.app.*;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.VpnService;
import android.os.*;
import android.widget.Toast;
import ir.co.azadi.clinet.vpn.AetherConfig;
import java.io.File;
import java.io.FileWriter;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import libv2ray.*;
import org.torproject.jni.TorService;

public class AzadiVpn extends VpnService implements CoreCallbackHandler {
  private java.lang.Process aether;
  public static volatile boolean running;
  public static volatile long startedAtMillis;
  public static volatile String activeConfig = "";
  public static volatile String lastError;
  private ParcelFileDescriptor tun;
  private CoreController core;

  @Override public int onStartCommand(Intent i, int flags, int startId) {
    if (i == null || "stop".equals(i.getAction())) { stopAll(); return START_NOT_STICKY; }
    if (running) return START_NOT_STICKY;
    NotificationManager nm = getSystemService(NotificationManager.class);
    Notification.Builder b = new Notification.Builder(this);
    if (Build.VERSION.SDK_INT >= 26) {
      nm.createNotificationChannel(new NotificationChannel("vpn", "AzadiVPN", NotificationManager.IMPORTANCE_LOW));
      b.setChannelId("vpn");
    }
    startForeground(1, b.setSmallIcon(android.R.drawable.ic_lock_lock)
        .setContentTitle("AzadiVPN · آزادی وی‌پی‌ان").build());
    try {
      String input = i.getStringExtra("config");
      if (input == null) input = "";
      SharedPreferences vpnPrefs = getSharedPreferences("azadi_vpn_prefs", MODE_PRIVATE);
      String primaryDns = vpnPrefs.getString("primary_dns", "1.1.1.1");
      String secondaryDns = vpnPrefs.getString("secondary_dns", "");
      Set<String> bypassDomains = vpnPrefs.getStringSet("bypass_domains", new HashSet<>());
      Set<String> proxyDomains = vpnPrefs.getStringSet("proxy_domains", new HashSet<>());
      boolean blockIpv6 = vpnPrefs.getBoolean("block_ipv6_leaks", true);
      boolean blockingLeakGuard = vpnPrefs.getBoolean("kill_switch_blocking", true);
      boolean iranRouting = vpnPrefs.getBoolean("iran_routing_enabled", false);
      boolean iranDatAvailable = new File(getFilesDir(), "iran.dat").exists();
      String splitMode = vpnPrefs.getString("split_tunnel_mode", "all");
      Set<String> splitPackages = vpnPrefs.getStringSet("split_tunnel_packages", new HashSet<>());

      Config.BuildOptions opts = new Config.BuildOptions();
      opts.primaryDns = primaryDns;
      opts.secondaryDns = secondaryDns;
      opts.bypassDomains = bypassDomains;
      opts.proxyDomains = proxyDomains;
      opts.blockIpv6 = blockIpv6;
      opts.iranRoutingEnabled = iranRouting;
      opts.iranDatAvailable = iranDatAvailable;
      opts.defaultFingerprint = vpnPrefs.getString("default_tls_fp", "chrome");
      opts.cipherSuites = vpnPrefs.getString("tls_cipher_suites", "");
      opts.allowUnencryptedPublic = vpnPrefs.getBoolean("allow_unencrypted_public_links", true);
      opts.echEnabled = vpnPrefs.getBoolean("aether_ech_enabled", true);
      opts.aetherCarrierOutput = vpnPrefs.getString("aether_carrier_output", "direct");
      opts.carrierExitHost = vpnPrefs.getString("aether_carrier_host", "");
      opts.carrierExitPort = vpnPrefs.getInt("aether_carrier_port", 1080);
      opts.carrierExitUser = vpnPrefs.getString("aether_carrier_user", "");
      opts.carrierExitPass = vpnPrefs.getString("aether_carrier_pass", "");
      opts.universalTorChain = vpnPrefs.getBoolean("universal_tor_psiphon_chain", false);

      String config = Config.buildWithAdvancedOptions(input, opts);

      boolean needsTor = input.trim().equalsIgnoreCase("tor") || opts.universalTorChain;
      boolean needsAether = input.trim().equalsIgnoreCase("aether")
          || input.trim().equalsIgnoreCase("psiphon")
          || input.trim().toLowerCase(Locale.ROOT).startsWith("aether://")
          || input.trim().toLowerCase(Locale.ROOT).startsWith("masque://");

      if (Config.isChainConfig(input)) {
        List<String> hops = Config.parseChainHops(input);
        for (String hop : hops) {
          String h = hop.trim().toLowerCase(Locale.ROOT);
          if (h.equals("tor") || h.startsWith("tor://")) needsTor = true;
          if (h.equals("aether") || h.equals("psiphon") || h.startsWith("aether://") || h.startsWith("masque://")) {
            needsAether = true;
          }
        }
      }

      if (needsTor) {
        try (FileWriter w = new FileWriter(TorService.getTorrc(this))) { w.write("SocksPort 9050\n"); }
        startService(new Intent(this, TorService.class).setAction(TorService.ACTION_START));
      }
      if (needsAether) startAether(vpnPrefs);

      Builder builder = new Builder().setSession("AzadiVPN · AzadiClinet").setMtu(1500)
          .addAddress("10.10.0.2", 30).addRoute("0.0.0.0", 0)
          .addAddress("fd00::2", 126).addRoute("::", 0);
      String safeDns = (primaryDns != null && !primaryDns.trim().isEmpty()) ? primaryDns.trim() : "1.1.1.1";
      try {
        builder.addDnsServer(safeDns);
        if (secondaryDns != null && !secondaryDns.trim().isEmpty()) {
          builder.addDnsServer(secondaryDns.trim());
        }
      } catch (Exception ignored) {
        builder.addDnsServer("1.1.1.1");
      }
      if (blockingLeakGuard) {
        builder.setBlocking(true);
      }

      applyPerAppRouting(builder, splitMode, splitPackages);

      tun = builder.establish();
      Libv2ray.initCoreEnv(getFilesDir().getAbsolutePath(), "");
      core = Libv2ray.newCoreController(this);
      core.startLoop(config, tun.getFd());
      lastError = null;
      activeConfig = input;
      startedAtMillis = System.currentTimeMillis();
      running = true;
    } catch (Exception e) {
      lastError = e.getMessage();
      Toast.makeText(this, "خطا: " + e.getMessage(), Toast.LENGTH_LONG).show();
      stopAll();
    }
    return START_NOT_STICKY;
  }

  private void applyPerAppRouting(Builder builder, String splitMode, Set<String> splitPackages) {
    PackageManager pm = getPackageManager();
    if ("include".equals(splitMode) && splitPackages != null && !splitPackages.isEmpty()) {
      int allowedCount = 0;
      for (String pkg : splitPackages) {
        if (pkg == null || pkg.equals(getPackageName())) continue;
        if (!isPackageInstalled(pm, pkg)) continue;
        try {
          builder.addAllowedApplication(pkg);
          allowedCount++;
        } catch (Exception ignored) { }
      }
      if (allowedCount == 0) {
        try { builder.addDisallowedApplication(getPackageName()); } catch (Exception ignored) { }
      }
      return;
    }

    try { builder.addDisallowedApplication(getPackageName()); } catch (Exception ignored) { }
    if ("exclude".equals(splitMode) && splitPackages != null) {
      for (String pkg : splitPackages) {
        if (pkg == null || pkg.equals(getPackageName())) continue;
        if (!isPackageInstalled(pm, pkg)) continue;
        try { builder.addDisallowedApplication(pkg); } catch (Exception ignored) { }
      }
    }
  }

  private static boolean isPackageInstalled(PackageManager pm, String packageName) {
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L));
      } else {
        pm.getPackageInfo(packageName, 0);
      }
      return true;
    } catch (Exception ignored) {
      return false;
    }
  }

  private void startAether(SharedPreferences vpnPrefs) throws Exception {
    if (Build.VERSION.SDK_INT < 29) throw new Exception("Aether به اندروید 10 به بالا نیاز دارد");
    File updated = new File(getFilesDir(), "engines/aether/libaether.so");
    String executable = updated.exists() ? updated.getAbsolutePath()
        : getApplicationInfo().nativeLibraryDir + "/libaether.so";

    String protocol = vpnPrefs.getString("aether_protocol", "masque");
    String transport = vpnPrefs.getString("aether_transport", "http3");
    String rawSni = vpnPrefs.getString("aether_sni", AetherConfig.DEFAULT_MASQUE_SNI);
    String sni = AetherConfig.Companion.migrateSni(rawSni);
    if (!sni.equals(rawSni)) {
      vpnPrefs.edit().putString("aether_sni", sni).putString("warp_default_sni", sni).apply();
    }
    String opener = vpnPrefs.getString("aether_opener", "stun");
    String dialMode = vpnPrefs.getString("aether_dial_mode", "balanced");
    String fp = vpnPrefs.getString("aether_fp", "chrome");
    boolean echEnabled = vpnPrefs.getBoolean("aether_ech_enabled", true);
    String echDoh = vpnPrefs.getString("aether_ech_doh", "https://1.1.1.1/dns-query");
    boolean psiphon = vpnPrefs.getBoolean("aether_psiphon_chaining", false);
    String cipherSuites = vpnPrefs.getString("tls_cipher_suites", "");

    ProcessBuilder p = new ProcessBuilder(executable);
    p.environment().put("HOME", getFilesDir().getPath());
    p.environment().put("AETHER_SOCKS", "127.0.0.1:1819");
    p.environment().put("AETHER_PROTOCOL", protocol);
    p.environment().put("AETHER_TRANSPORT", transport);
    p.environment().put("AETHER_SNI", sni);
    p.environment().put("AETHER_OPENER", opener);
    p.environment().put("AETHER_DIAL_MODE", dialMode);
    p.environment().put("AETHER_SCAN", dialMode);
    p.environment().put("AETHER_FP", fp);
    p.environment().put("AETHER_ECH", echEnabled ? "1" : "0");
    p.environment().put("AETHER_ECH_DOH", echDoh);
    p.environment().put("AETHER_PSIPHON", psiphon ? "1" : "0");
    if (cipherSuites != null && !cipherSuites.trim().isEmpty()) {
      p.environment().put("AETHER_CIPHER_SUITES", cipherSuites.trim());
    }
    p.environment().put("AETHER_IP", "4");
    p.directory(getFilesDir()).redirectErrorStream(true).redirectOutput(new File(getFilesDir(), "aether.log"));
    aether = p.start();
    aether.getOutputStream().close();
  }

  private void stopAll() {
    if (aether != null) aether.destroy();
    aether = null;
    running = false;
    startedAtMillis = 0L;
    activeConfig = "";
    try { if (core != null) core.stopLoop(); } catch (Exception ignored) { }
    try { if (tun != null) tun.close(); } catch (Exception ignored) { }
    core = null; tun = null;
    stopService(new Intent(this, TorService.class));
    stopForeground(true);
    stopSelf();
  }

  @Override public void onRevoke() { stopAll(); }
  @Override public void onDestroy() { if (running) stopAll(); super.onDestroy(); }
  @Override public long startup() { return 0; }
  @Override public long shutdown() { return 0; }
  @Override public long onEmitStatus(long code, String msg) { return 0; }
}
