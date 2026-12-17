# Azadi Clinet 0.1.2

برای ساخت APK آزمایشی، در GitHub به Actions > Build APK > Run workflow بروید و پس از موفقیت، APK را از بخش Artifacts دانلود کنید.

آدرس /v باید فقط شماره نسخه را برگرداند، مثل 0.1.2

- پروتکل‌های پشتیبانی‌شده: VLESS، VMess، Trojan، Shadowsocks، Tor و Aether.
- Aether: عبارت `aether` (اندروید 10 به بالا).
- فقط گوشی‌های arm64 پشتیبانی می‌شوند.
- Psiphon در این نسخه غیرفعال است؛ کتابخانه‌اش با موتور Xray ناسازگاری باینری دارد.
- پل‌های Tor هنوز اضافه نشده‌اند.

اشتراک‌ها از سه منبع پیش‌فرض خوانده می‌شوند و تا ۲۰ لینک HTTPS دیگر را می‌توانید از منو اضافه کنید. هنگام بازبودن برنامه، فهرست هر دقیقه به‌روزرسانی می‌شود؛ Android اجرای پس‌زمینه را به همین فاصله تضمین نمی‌کند. برای سنجش، دکمهٔ TCP کنار هر سرور زمان اتصال TCP را نشان می‌دهد، نه ICMP ping.

برای نصب APK آزمایشی از GitHub، از منوی «بررسی به‌روزرسانی» به Actions بروید و Artifact آخرین اجرای موفق را دانلود کنید. برای انتشار APK امضاشده، ابتدا این Secrets را در Settings > Secrets and variables > Actions مخزن ثبت کنید و سپس tag نسخه را push کنید:

- `ANDROID_KEYSTORE_BASE64`: فایل keystore به‌شکل Base64
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

در Linux، مقدار Base64 را با `base64 -w 0 upload-key.jks` بسازید؛ در macOS از `base64 -i upload-key.jks | tr -d '\n'` استفاده کنید. مقدارها را فقط در فرم Secrets وارد کنید؛ کلید خصوصی یا گذرواژه‌ها را در چت یا مخزن قرار ندهید. به‌روزرسانی نصب قبلی فقط با همان کلید امضا ممکن است.
