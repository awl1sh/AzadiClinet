# اتصال ربات تلگرام، پنل PHP و Android

## معماری
Telegram Bot -> telegram-webhook.php -> MySQL <- index.php (Admin)
Android -> mobile-api.php -> همان MySQL
Repository Cron -> همان MySQL

توکن ربات فقط روی سرور در config.php نگهداری شود؛ هرگز داخل APK قرار نگیرد.

## نصب
1. فایل‌های پوشه admin-panel-php74 را روی هاست PHP 7.4 با PDO MySQL و cURL قرار دهید.
2. schema.sql را در phpMyAdmin اجرا کنید.
3. config.example.php را به config.php کپی کنید و DB، app_key تصادفی حداقل ۳۲ کاراکتر، telegram_bot_token، telegram_webhook_secret و telegram_admin_ids را تنظیم کنید.
4. وب‌هوک را روی آدرس HTTPS زیر تنظیم کنید و secret_token را برابر telegram_webhook_secret بگذارید:
   https://YOUR-DOMAIN/admin-panel-php74/telegram-webhook.php
5. worker را با Cron هر ۵ دقیقه اجرا کنید:
   php /home/ACCOUNT/path/admin-panel-php74/cron/repository-worker.php
6. Android از HTTPS و هدر X-App-Key استفاده کند:
   GET /admin-panel-php74/mobile-api.php?type=messages
   GET /admin-panel-php74/mobile-api.php?type=repositories
   GET /admin-panel-php74/mobile-api.php?type=configs&limit=100

## امنیت و محدودیت
- app_key تعبیه‌شده در APK راز امنی نیست؛ APK قابل مهندسی معکوس است. برای اپ عمومی، داده‌های حساس را پشت احراز هویت کاربر، محدودیت نرخ و امضای درخواست قرار دهید.
- worker باید فقط از URLهای HTTPS عمومی داده بگیرد؛ DNS rebinding و محدودیت‌های هاست را در محیط عملیاتی تست کنید.
- فقط شناسه‌های telegram_admin_ids اجازه اجرای دستورات ربات را دارند.
- این API پولینگ/خواندن داده است و Push Notification پس‌زمینه نیست؛ برای Push واقعی باید FCM و کلیدهای سرور اضافه شود.
- قبل از استفاده عمومی در staging تست کنید.