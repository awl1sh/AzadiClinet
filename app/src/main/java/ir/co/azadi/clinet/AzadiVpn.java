package ir.co.azadi.clinet;

import android.app.*;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.VpnService;
import android.os.*;
import android.widget.Toast;
import java.io.File;
import java.io.FileWriter;
import java.util.HashSet;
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
      nm.createNotificationChannel(new NotificationChannel("vpn", "VPN", NotificationManager.IMPORTANCE_LOW));
      b.setChannelId("vpn");
    }
    startForeground(1, b.setSmallIcon(android.R.drawable.ic_lock_lock).setContentTitle("آزادی کلاینت").build());
    try {
      String input = i.getStringExtra("config");
      SharedPreferences vpnPrefs = getSharedPreferences("azadi_vpn_prefs", MODE_PRIVATE);
      String primaryDns = vpnPrefs.getString("primary_dns", "1.1.1.1");
      String secondaryDns = vpnPrefs.getString("secondary_dns", "");
      Set<String> bypassDomains = vpnPrefs.getStringSet("bypass_domains", new HashSet<>());
      Set<String> proxyDomains = vpnPrefs.getStringSet("proxy_domains", new HashSet<>());
      boolean blockIpv6 = vpnPrefs.getBoolean("block_ipv6_leaks", true);
      boolean blockingLeakGuard = vpnPrefs.getBoolean("kill_switch_blocking", true);
      String splitMode = vpnPrefs.getString("split_tunnel_mode", "all");
      Set<String> splitPackages = vpnPrefs.getStringSet("split_tunnel_packages", new HashSet<>());

      String config = Config.buildWithOptions(
          input, primaryDns, secondaryDns, bypassDomains, proxyDomains, blockIpv6);
      if (input.trim().equalsIgnoreCase("tor")) {
        try (FileWriter w = new FileWriter(TorService.getTorrc(this))) { w.write("SocksPort 9050\n"); }
        startService(new Intent(this, TorService.class).setAction(TorService.ACTION_START));
      }
      String mode = input.trim();
      if (mode.equalsIgnoreCase("aether")) startAether();

      Builder builder = new Builder().setSession("Azadi Clinet").setMtu(1500)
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

      // Apply Split Tunneling while always excluding our own app so core sockets never loop back.
      if ("include".equals(splitMode) && splitPackages != null && !splitPackages.isEmpty()) {
        for (String pkg : splitPackages) {
          if (pkg != null && !pkg.equals(getPackageName())) {
            try { builder.addAllowedApplication(pkg); } catch (Exception ignored) { }
          }
        }
      } else {
        builder.addDisallowedApplication(getPackageName());
        if ("exclude".equals(splitMode) && splitPackages != null) {
          for (String pkg : splitPackages) {
            if (pkg != null && !pkg.equals(getPackageName())) {
              try { builder.addDisallowedApplication(pkg); } catch (Exception ignored) { }
            }
          }
        }
      }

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

  private void startAether() throws Exception {
    if (Build.VERSION.SDK_INT < 29) throw new Exception("Aether به اندروید 10 به بالا نیاز دارد");
    File updated = new File(getFilesDir(), "engines/aether/libaether.so");
    String executable = updated.exists() ? updated.getAbsolutePath()
        : getApplicationInfo().nativeLibraryDir + "/libaether.so";
    ProcessBuilder p = new ProcessBuilder(executable);
    p.environment().put("HOME", getFilesDir().getPath());
    p.environment().put("AETHER_SOCKS", "127.0.0.1:1819");
    p.environment().put("AETHER_PROTOCOL", "masque");
    p.environment().put("AETHER_SCAN", "balanced");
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
