package ir.co.azadi.clinet;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.core.content.FileProvider;
import java.io.File;
import java.lang.reflect.Method;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Runs the embedded FilterNet Go engine and opens its offline HTML report. */
public final class FilterNetDiagnosticsActivity extends Activity {
  private final ExecutorService executor = Executors.newSingleThreadExecutor();
  private TextView status;
  private ProgressBar progress;
  @Override protected void onCreate(Bundle state) {
    super.onCreate(state);
    LinearLayout page = new LinearLayout(this);
    page.setOrientation(LinearLayout.VERTICAL);
    page.setPadding(dp(20), dp(24), dp(20), dp(24));
    page.setGravity(Gravity.CENTER_HORIZONTAL);
    page.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
    page.setBackgroundColor(0xfff7f5fb);
    setContentView(page);
    TextView title = new TextView(this); title.setText("عیب‌یاب هوشمند FilterNet"); title.setTextSize(23); title.setTextColor(0xff17233d); title.setGravity(Gravity.CENTER); page.addView(title);
    TextView description = new TextView(this);
    description.setText("آزمایش واقعی DNS، TLS، QUIC و سرعت مسیر داخلی و بین‌الملل و تولید گزارش HTML آفلاین. برای سنجش مسیر خام اپراتور، VPN باید خاموش باشد.");
    description.setTextSize(15); description.setTextColor(0xff4c5870); description.setPadding(0, dp(16), 0, dp(16)); page.addView(description);
    status = new TextView(this); status.setText("آماده اجرای بررسی شبکه"); status.setTextSize(15); status.setTextColor(0xff17233d); page.addView(status);
    progress = new ProgressBar(this); progress.setVisibility(android.view.View.GONE); page.addView(progress);
    Button run = new Button(this); run.setText("شروع عیب‌یابی کامل و ساخت گزارش"); run.setOnClickListener(v -> runDiagnostics(run)); page.addView(run);
    Button open = new Button(this); open.setText("باز کردن آخرین گزارش"); open.setOnClickListener(v -> openReport()); page.addView(open);
  }
  private void runDiagnostics(Button button) {
    if (AzadiVpn.running) { status.setText("برای تشخیص دقیق اینترنت اپراتور، ابتدا اتصال VPN را قطع کنید."); return; }
    button.setEnabled(false); progress.setVisibility(android.view.View.VISIBLE); status.setText("در حال اجرای آزمایش‌های واقعی FilterNet؛ ممکن است تا ۹۰ ثانیه طول بکشد…");
    executor.execute(() -> {
      String message;
      try {
        Class<?> bridge = Class.forName("com.azadi.filternetbridge.Filternetbridge");
        Method method = bridge.getMethod("runDiagnostics", String.class, String.class, String.class, String.class);
        Object result = method.invoke(null, getFilesDir().getAbsolutePath(), "ir", "fa", "");
        message = String.valueOf(result);
      } catch (Throwable error) {
        Throwable cause = error.getCause() == null ? error : error.getCause();
        message = "اجرای موتور FilterNet ناموفق بود: " + cause.getMessage();
      }
      final String result = message;
      runOnUiThread(() -> { button.setEnabled(true); progress.setVisibility(android.view.View.GONE);
        if (result.endsWith(".html") && new File(result).isFile()) { status.setText("گزارش آماده شد."); openReport(); } else status.setText(result);
      });
    });
  }
  private void openReport() {
    File report = new File(getFilesDir(), "filternet-report.html");
    if (!report.isFile()) { status.setText("هنوز گزارشی ساخته نشده است."); return; }
    try {
      Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", report);
      Intent intent = new Intent(Intent.ACTION_VIEW); intent.setDataAndType(uri, "text/html"); intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); startActivity(intent);
    } catch (Exception e) { status.setText("باز کردن گزارش ممکن نشد: " + e.getMessage()); }
  }
  private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }
  @Override protected void onDestroy() { executor.shutdownNow(); super.onDestroy(); }
}