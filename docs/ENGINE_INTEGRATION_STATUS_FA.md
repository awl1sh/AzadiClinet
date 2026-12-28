# وضعیت ادغام هسته‌ها و FilterNet در Azadi Client

## تغییرات این شاخه

- FilterNet از ماژول Go رسمی `github.com/v7lthronyx1/filternet/pkg/filternet` استفاده می‌کند؛ کد تشخیصی جعلی یا صرفاً UI نیست.
- GitHub Actions با Go و gomobile، فایل `app/libs/filternet.aar` را برای Android arm64 می‌سازد.
- صفحه `FilterNetDiagnosticsActivity` اجرای عیب‌یابی کامل و ساخت گزارش HTML آفلاین را ارائه می‌کند.
- برای جلوگیری از تشخیص اشتباه مسیر، اجرای تست هنگام روشن بودن VPN مسدود می‌شود. کاربر باید ابتدا VPN را قطع کند تا آزمایش‌ها روی مسیر خام اپراتور انجام شوند.
- گزارش‌ها با گزینه RedactIP تولید می‌شوند تا IP منبع در گزارش خروجی ماسک شود.
- وابستگی Tor Android به `0.4.9.18.2` ارتقا داده شده است؛ این بسته، Tor core نسخه 0.4.9.18 را ارائه می‌کند.

## مواردی که هنوز در این شاخه ادغام نشده‌اند

| موتور/قابلیت | وضعیت |
|---|---|
| Xray / VLESS / VMess / Trojan / Shadowsocks | موتور فعلی پروژه حفظ شده |
| Tor 0.4.9.18 | وابستگی ارتقا یافته؛ نیازمند بیلد و تست دستگاه |
| FilterNet 2.6.x | bridge و صفحه اجرا اضافه شده؛ نیازمند تأیید CI و تست روی سیم‌کارت |
| Mihomo 1.19.35 | باینری رسمی Android arm64 موجود است، اما هنوز به VpnService/TUN و مدیریت پروفایل Azadi متصل نشده؛ فعال اعلام نمی‌شود |
| AmneziaWG | هنوز موتور اندرویدی در مسیر اتصال Azadi ادغام نشده |
| PattN / NekoRay | PattN پروژه دسکتاپ است؛ کد دسکتاپ را نمی‌توان به‌عنوان موتور Android وارد کرد |
| Aether / Psiphon | وضعیت موجود پروژه حفظ شده؛ این تغییر نسخه یا رفتار آن‌ها را ادعا نمی‌کند |

## چرا Mihomo و AmneziaWG صرفاً با دانلود یک فایل فعال نمی‌شوند؟

برای یک موتور VPN واقعی در اندروید، برنامه باید فایل پیکربندی معتبر را به هسته بدهد، descriptor تونل را به روش پشتیبانی‌شده متصل کند، سوکت‌های خروجی را از VPN محافظت کند، چرخه عمر سرویس را مدیریت کند و توقف/خطا/بازیابی را درست انجام دهد. صرف قراردادن باینری در APK یا نمایش نسخه در صفحه مدیریت، پشتیبانی واقعی محسوب نمی‌شود.

## Build

GitHub Actions ابتدا FilterNet را با gomobile به AAR تبدیل می‌کند و سپس APK را می‌سازد. اگر مرحله ساخت AAR یا resolve کردن ماژول Go شکست بخورد، build باید fail شود؛ اپ نباید با یک دکمه تشخیصی بدون موتور منتشر شود.

برای بررسی نتیجه:
- Actions: workflow با نام Build APK
- Artifact: AzadiClinet-apk
- گزارش HTML: داخل برنامه، ابزارها، مدیریت هسته‌ها، عیب‌یاب FilterNet

## منابع و مجوزها

- FilterNet: MIT — https://github.com/v7lthronyx1/filternet
- Mihomo: GPL-3.0 — https://github.com/MetaCubeX/mihomo
- Tor Android: Guardian Project — https://github.com/guardianproject/tor-android
- AmneziaWG Android: https://github.com/amnezia-vpn/amneziawg-android
- PattNG (Android v2rayNG fork): https://github.com/patterniha/PattNG
- PattN (desktop client): https://github.com/patterniha/PattN

پیش از انتشار عمومی، تعهدات مجوز GPL و NOTICE/متن مجوز وابستگی‌ها باید در بسته انتشار رعایت شود.
