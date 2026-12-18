# راهنمای نصب و راه‌اندازی سامانه مرکزی AzadiClinet

این سامانه از چهار بخش مستقل تشکیل شده است تا بدون تغییر در ساختار برنامه اندروید (`ir.co.azadi.clinet`) روی سرور/VPS لینوکس اجرا شود:

- `database/`: ساختار جداول و Migrationهای SQLite و اسکیمای PostgreSQL
- `backend/`: پنل مدیریت وب (فارسی و RTL) و REST API نسخه‌دار (`/api/v1/`)
- `worker/`: سرویس دریافت خودکار کانفیگ از کانال‌های عمومی تلگرام با Telegram MTProto API (`Telethon`)
- `app/`: اپلیکیشن اندروید (دارای بخش «کانفیگ‌های آنلاین» با کش آفلاین)

---

## ۱. پیش‌نیازهای سرور (Ubuntu / Debian VPS)

- Node.js 22+
- Python 3.11+
- Nginx (به‌عنوان Reverse Proxy همراه با گواهی HTTPS از Certbot)

---

## ۲. راه‌اندازی پایگاه داده و Backend

```bash
cd backend
cp .env.example .env
# مقادیر SESSION_SECRET، ADMIN_USERNAME و ADMIN_PASSWORD را در .env تنظیم کنید
npm run migrate
node --env-file=.env src/server.mjs
```

پنل مدیریت وب در مسیر `https://your-domain.example/admin/` و API در مسیر `https://your-domain.example/api/v1/` در دسترس خواهد بود.

---

## ۳. ایجاد نشست مجاز تلگرام (MTProto Session)

1. به [my.telegram.org](https://my.telegram.org) بروید و `api_id` و `api_hash` خود را دریافت کنید.
2. روی VPS خصوصی (هرگز داخل مخزن گیت یا APK قرار ندهید):

```bash
cd worker
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
cp .env.example .env
python3 create_session.py
```

3. رشته `TG_SESSION_STRING` خروجی را همراه با `TG_API_ID` و `TG_API_HASH` در `worker/.env` قرار دهید و سرویس Worker را اجرا کنید:

```bash
python3 telegram_worker.py
```

---

## ۴. اجرای خودکار با systemd و Nginx HTTPS

- با Nginx مسیرهای `/api/v1/` و `/admin/` را با HTTPS (`proxy_pass http://127.0.0.1:8080;`) منتشر کنید.
- در برنامه اندروید وارد بخش **کانفیگ‌های آنلاین** یا **تنظیمات** شوید و آدرس پایه HTTPS سرور (مانند `https://api.yourdomain.ir`) را ثبت کنید.

---

## ۵. تست‌های خودکار سامانه

```bash
# تست پایگاه داده و REST API
cd backend && npm test

# تست استخراج‌کننده و Worker تلگرام
cd ../worker && python3 -m unittest test_worker.py
```
