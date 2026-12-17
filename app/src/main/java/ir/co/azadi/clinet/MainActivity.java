package ir.co.azadi.clinet;

import android.app.*;
import android.content.Intent;
import android.net.*;
import android.os.*;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.net.*;

public class MainActivity extends Activity {
  static final String SITE = "https://hajirobot.ir/azadiclinet", UPDATE = SITE + "/v", VERSION = "0.1.1";
  private EditText config;
  private LinearLayout root;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    root.setFitsSystemWindows(true);
    root.setPadding(40, 40, 40, 40);
    config = new EditText(this);
    config.setHint("لینک vless / vmess / trojan / ss ، یا JSON ، یا tor ، aether ، یا psiphon {JSON}");
    config.setMaxLines(8);
    config.setText(getPreferences(0).getString("config", ""));
    root.addView(config);
    button("اتصال", v -> {
      Intent p = VpnService.prepare(this);
      if (p != null) startActivityForResult(p, 1); else connect();
    });
    button("قطع اتصال", v -> startService(new Intent(this, AzadiVpn.class).setAction("stop")));
    button("بررسی به‌روزرسانی", v -> checkUpdate());
    button("درباره", v -> new AlertDialog.Builder(this).setTitle("آزادی کلاینت " + VERSION)
        .setMessage("برنامه‌نویس: علی احمدی\n" + SITE)
        .setPositiveButton("وب‌سایت", (d, w) -> open()).setNegativeButton("بستن", null).show());
    setContentView(root);
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2);
  }

  private void button(String text, View.OnClickListener l) {
    Button x = new Button(this);
    x.setText(text); x.setOnClickListener(l); root.addView(x);
  }
  private void open() { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(SITE))); }

  @Override protected void onActivityResult(int request, int result, Intent data) {
    if (request == 1 && result == RESULT_OK) connect();
  }
  private void connect() {
    String c = config.getText().toString();
    getPreferences(0).edit().putString("config", c).apply();
    Intent i = new Intent(this, AzadiVpn.class).putExtra("config", c);
    if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
  }

  private void checkUpdate() {
    new Thread(() -> {
      String msg; boolean newer = false;
      try {
        HttpURLConnection h = (HttpURLConnection) new URL(UPDATE).openConnection();
        h.setConnectTimeout(10000); h.setReadTimeout(10000);
        try (BufferedReader r = new BufferedReader(new InputStreamReader(h.getInputStream()))) {
          String v = r.readLine().trim();
          if (!v.matches("\\d+(\\.\\d+)*")) throw new IOException("پاسخ نامعتبر");
          String[] x = v.split("\\."), y = VERSION.split("\\.");
          for (int k = 0; k < Math.max(x.length, y.length); k++) {
            int d = (k < x.length ? Integer.parseInt(x[k]) : 0) - (k < y.length ? Integer.parseInt(y[k]) : 0);
            if (d != 0) { newer = d > 0; break; }
          }
          msg = newer ? "نسخه جدید " + v : "برنامه به‌روز است";
        }
      } catch (Exception e) { msg = "بررسی ناموفق بود"; }
      String m = msg; boolean n = newer;
      runOnUiThread(() -> { Toast.makeText(this, m, Toast.LENGTH_LONG).show(); if (n) open(); });
    }).start();
  }
}
