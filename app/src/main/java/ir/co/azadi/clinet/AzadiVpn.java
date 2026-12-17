package ir.co.azadi.clinet;

import android.app.*;
import android.content.Intent;
import android.net.VpnService;
import android.os.*;
import android.widget.Toast;
import java.io.FileWriter;
import libv2ray.*;
import ca.psiphon.PsiphonTunnel;
import android.content.Context;
import java.io.File;
import org.json.JSONObject;
import org.torproject.jni.TorService;

public class AzadiVpn extends VpnService implements CoreCallbackHandler, PsiphonTunnel.HostService {
  private java.lang.Process aether;
  private PsiphonTunnel psiphon;
  private String psiphonConfig;
  static volatile boolean running;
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
      String config = Config.build(input);
      if (input.trim().equalsIgnoreCase("tor")) {
        try (FileWriter w = new FileWriter(TorService.getTorrc(this))) { w.write("SocksPort 9050\n"); }
        startService(new Intent(this, TorService.class).setAction(TorService.ACTION_START));
      }
      String mode = input.trim();
      if (mode.equalsIgnoreCase("aether")) startAether();
      if (mode.toLowerCase().startsWith("psiphon")) {
        psiphonConfig = new JSONObject(mode.substring(7).trim()).put("LocalSocksProxyPort", 1080).toString();
        psiphon = PsiphonTunnel.newPsiphonTunnel(this);
        psiphon.startTunneling("");
      }
      // The app is excluded from the VPN so core sockets do not loop back.
      tun = new Builder().setSession("Azadi Clinet").setMtu(1500)
          .addAddress("10.10.0.2", 30).addRoute("0.0.0.0", 0)
          .addAddress("fd00::2", 126).addRoute("::", 0)
          .addDnsServer("1.1.1.1").addDisallowedApplication(getPackageName()).establish();
      Libv2ray.initCoreEnv(getFilesDir().getAbsolutePath(), "");
      core = Libv2ray.newCoreController(this);
      core.startLoop(config, tun.getFd());
      running = true;
    } catch (Exception e) {
      Toast.makeText(this, "خطا: " + e.getMessage(), Toast.LENGTH_LONG).show();
      stopAll();
    }
    return START_NOT_STICKY;
  }

  private void startAether() throws Exception {
    if (Build.VERSION.SDK_INT < 29) throw new Exception("Aether به اندروید 10 به بالا نیاز دارد");
    ProcessBuilder p = new ProcessBuilder(getApplicationInfo().nativeLibraryDir + "/libaether.so");
    p.environment().put("HOME", getFilesDir().getPath());
    p.environment().put("AETHER_SOCKS", "127.0.0.1:1819");
    p.environment().put("AETHER_PROTOCOL", "masque");
    p.environment().put("AETHER_SCAN", "balanced");
    p.environment().put("AETHER_IP", "4");
    p.directory(getFilesDir()).redirectErrorStream(true).redirectOutput(new File(getFilesDir(), "aether.log"));
    aether = p.start();
    aether.getOutputStream().close();
  }

  @Override public Context getContext() { return this; }
  @Override public String getPsiphonConfig() { return psiphonConfig; }

  private void stopAll() {
    if (aether != null) aether.destroy();
    if (psiphon != null) psiphon.stop();
    aether = null; psiphon = null;
    running = false;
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
