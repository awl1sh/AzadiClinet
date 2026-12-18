package ir.co.azadi.clinet.ui.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

@Immutable
data class AppStrings(
    val routeHome: String,
    val routeServers: String,
    val routeOnlineConfigs: String,
    val routeFirefoxVpn: String,
    val routeAddConfig: String,
    val routeStats: String,
    val routeDiagnostics: String,
    val routeUpdate: String,
    val routeSettings: String,
    val routeAbout: String,
    val drawerEngines: String,
    val drawerSupport: String,
    val drawerShareApp: String,
    val deviceIdLabel: String,
    val connectedBadge: String,
    val readyBadge: String,
    val connectBtn: String,
    val disconnectBtn: String,
    val tapToConnect: String,
    val tapToDisconnect: String,
    val smartConnectBtn: String,
    val smartConnecting: String,
    val scanIpDnsBtn: String,
    val downloadSpeed: String,
    val uploadSpeed: String,
    val trafficUsed: String,
    val selectedServer: String,
    val selectServerBtn: String,
    val quickAccess: String,
    val shareInviteTitle: String,
    val shareInviteMessage: String,
    val termsTitle: String,
    val termsSubtitle: String,
    val termsAcceptBtn: String,
    val themeTitle: String,
    val languageTitle: String,
    val saveBtn: String,
    val cancelBtn: String,
    val refreshBtn: String,
    val allCountries: String,
    val iranOptimized: String,
    val diagnosticsTitle: String,
    val whyShownTitle: String,
    val whyShownBody: String,
    val firefoxTitle: String,
    val manualBuilderTitle: String,
    val routeManualConfig: String,
    val routeAetherChain: String,
    val aetherEditorTitle: String,
    val chainBuilderTitle: String,
    val tvModeTitle: String,
    val robinHoodPingBtn: String
)

val LocalAppStrings = staticCompositionLocalOf { persianStrings() }

fun layoutDirectionForLanguage(code: String): LayoutDirection {
    val resolved = resolveLanguageCode(code)
    return if (resolved in setOf("fa", "ar", "ur", "he", "ps")) LayoutDirection.Rtl else LayoutDirection.Ltr
}

fun resolveLanguageCode(code: String): String {
    if (code != "system" && code.isNotBlank()) return code.lowercase(Locale.ROOT)
    val sysLocale = Locale.getDefault()
    val tag = sysLocale.toLanguageTag().lowercase(Locale.ROOT)
    if (tag == "pt-pt") return "pt-pt"
    val sys = sysLocale.language.lowercase(Locale.ROOT)
    return if (sys.isBlank()) "fa" else sys
}

fun stringsForLanguage(code: String): AppStrings {
    return when (resolveLanguageCode(code)) {
        "fa" -> persianStrings()
        "ar" -> arabicStrings()
        "tr" -> turkishStrings()
        "ru" -> russianStrings()
        "es" -> spanishStrings()
        "fr" -> frenchStrings()
        "de" -> germanStrings()
        "zh" -> chineseStrings()
        "ur" -> urduStrings()
        "hi" -> hindiStrings()
        "pt" -> portugueseStrings()
        "it" -> italianStrings()
        "ja" -> japaneseStrings()
        "ko" -> koreanStrings()
        "id" -> indonesianStrings()
        "uk" -> ukrainianStrings()
        "pl" -> polishStrings()
        "nl" -> dutchStrings()
        "sv" -> swedishStrings()
        "el" -> greekStrings()
        "bn" -> bengaliStrings()
        "th" -> thaiStrings()
        "vi" -> vietnameseStrings()
        "sw" -> swahiliStrings()
        "ps" -> pashtoStrings()
        "pt-pt" -> portuguesePortugalStrings()
        else -> englishStrings()
    }
}

private fun persianStrings() = AppStrings(
    routeHome = "خانه · داشبورد VPN",
    routeServers = "انتخاب سرور",
    routeOnlineConfigs = "کانفیگ‌های آنلاین",
    routeFirefoxVpn = "هسته فایرفاکس و پروکسی محلی",
    routeAddConfig = "افزودن و ساخت دستی سرور",
    routeStats = "وضعیت اتصال و مصرف",
    routeDiagnostics = "اسکن IP، DNS و مشخصات دستگاه",
    routeUpdate = "به‌روزرسانی AzadiClinet",
    routeSettings = "تنظیمات و پوسته‌ها",
    routeAbout = "درباره ما",
    drawerEngines = "مدیریت هسته‌ها (Xray/Tor/Aether)",
    drawerSupport = "پشتیبانی آنلاین",
    drawerShareApp = "اشتراک‌گذاری برنامه و دعوت دوستان",
    deviceIdLabel = "شناسه دستگاه",
    connectedBadge = "متصل به شبکه امن",
    readyBadge = "آماده اتصال",
    connectBtn = "اتصال",
    disconnectBtn = "قطع اتصال",
    tapToConnect = "برای اتصال امن لمس کنید",
    tapToDisconnect = "برای قطع اتصال لمس کنید",
    smartConnectBtn = "اتصال هوشمند به سریع‌ترین سرور",
    smartConnecting = "در حال یافتن سریع‌ترین سرور…",
    scanIpDnsBtn = "اسکن زنده IP واقعی، DNS و مشخصات دستگاه",
    downloadSpeed = "سرعت دانلود",
    uploadSpeed = "سرعت آپلود",
    trafficUsed = "حجم مصرفی",
    selectedServer = "سرور انتخاب‌شده",
    selectServerBtn = "انتخاب سرور",
    quickAccess = "دسترسی سریع",
    shareInviteTitle = "دعوت به AzadiClinet",
    shareInviteMessage = "برای دسترسی آزاد، امن و سریع، برنامه AzadiClinet را دریافت کنید:\nhttps://hajirobot.ir/azadiclinet",
    termsTitle = "قوانین استفاده و سیاست حریم خصوصی",
    termsSubtitle = "خوش آمدید به AzadiClinet. لطفاً پیش از اولین استفاده موارد زیر را مطالعه و تأیید کنید:",
    termsAcceptBtn = "پذیرش قوانین و ورود به برنامه",
    themeTitle = "انتخاب پوسته و ظاهر برنامه",
    languageTitle = "زبان برنامه (۲۷ زبان زنده دنیا)",
    saveBtn = "ذخیره",
    cancelBtn = "لغو",
    refreshBtn = "تازه‌سازی",
    allCountries = "همه کشورها",
    iranOptimized = "بهینه اینترنت ایران",
    diagnosticsTitle = "اسکن زنده شبکه، IP واقعی، DNS و دستگاه",
    whyShownTitle = "چرا این مشخصات نمایش داده می‌شوند؟",
    whyShownBody = "مدل دستگاه، نوع اتصال اینترنت، DNS فعال سیستم، IP عمومی (فقط هنگام اسکن توسط شما) و شناسه اختصاصی درون‌برنامه‌ای صرفاً برای اطمینان از عدم نشت IP/DNS، بررسی سازگاری هسته با پردازنده و عیب‌یابی شبکه به شما نمایش داده می‌شوند. هیچ داده‌ای بدون درخواست شما ارسال یا فروخته نمی‌شود.",
    firefoxTitle = "هسته موزیلا Firefox VPN (AzadiVPN Core)",
    manualBuilderTitle = "ساخت دستی کانفیگ سرور",
    routeManualConfig = "ورود دستی کانفیگ",
    routeAetherChain = "Aether MASQUE و زنجیر",
    aetherEditorTitle = "ویرایشگر Aether v2.5.2 (MASQUE HTTP/3)",
    chainBuilderTitle = "سازنده زنجیر اتصال (Chain)",
    tvModeTitle = "حالت تلویزیون (Android TV)",
    robinHoodPingBtn = "تست رعد ۵تایی همزمان (RobinHood)"
)

private fun englishStrings() = AppStrings(
    routeHome = "Home · VPN Dashboard",
    routeServers = "Servers",
    routeOnlineConfigs = "Online Configs",
    routeFirefoxVpn = "Firefox VPN & Local Proxy",
    routeAddConfig = "Add & Build Server",
    routeStats = "Traffic & Status",
    routeDiagnostics = "Live IP, DNS & Device Info",
    routeUpdate = "App Updates",
    routeSettings = "Settings & Themes",
    routeAbout = "About Us",
    drawerEngines = "Engine Manager (Xray/Tor/Aether)",
    drawerSupport = "Online Support",
    drawerShareApp = "Share App & Invite Friends",
    deviceIdLabel = "Device ID",
    connectedBadge = "Secured & Connected",
    readyBadge = "Ready to Connect",
    connectBtn = "Connect",
    disconnectBtn = "Disconnect",
    tapToConnect = "Tap to connect securely",
    tapToDisconnect = "Tap to disconnect",
    smartConnectBtn = "Smart Connect to Fastest Server",
    smartConnecting = "Finding fastest server…",
    scanIpDnsBtn = "Scan Live IP, DNS & Device Specs",
    downloadSpeed = "Download",
    uploadSpeed = "Upload",
    trafficUsed = "Data Used",
    selectedServer = "Selected Server",
    selectServerBtn = "Choose Server",
    quickAccess = "Quick Access",
    shareInviteTitle = "Invite to AzadiClinet",
    shareInviteMessage = "Download AzadiClinet for fast, private & secure access:\nhttps://hajirobot.ir/azadiclinet",
    termsTitle = "Terms of Use & Privacy Policy",
    termsSubtitle = "Welcome to AzadiClinet. Please review and accept our policy before your first launch:",
    termsAcceptBtn = "Accept Policy & Enter App",
    themeTitle = "App Theme & Appearance",
    languageTitle = "App Language (27 Languages)",
    saveBtn = "Save",
    cancelBtn = "Cancel",
    refreshBtn = "Refresh",
    allCountries = "All Countries",
    iranOptimized = "Iran Optimized",
    diagnosticsTitle = "Live IP, Real DNS & Device Diagnostics",
    whyShownTitle = "Why is this information shown?",
    whyShownBody = "Your device model, network transport, active system DNS, public IP (fetched only when you tap Scan), and app-scoped diagnostic ID are displayed strictly to help you verify VPN leak protection, DNS encryption, and CPU ABI compatibility. Nothing is sold or uploaded without your action.",
    firefoxTitle = "Mozilla Firefox VPN (AzadiVPN Core)",
    manualBuilderTitle = "Manual Configuration Entry",
    routeManualConfig = "Manual Config Entry",
    routeAetherChain = "Aether MASQUE & Chain",
    aetherEditorTitle = "Aether v2.5.2 Editor (MASQUE HTTP/3)",
    chainBuilderTitle = "Connection Chain Builder",
    tvModeTitle = "Android TV Mode",
    robinHoodPingBtn = "RobinHood 5x Auto Ping"
)

private fun arabicStrings() = englishStrings().copy(
    routeHome = "الرئيسية · لوحة VPN",
    routeServers = "اختيار الخادم",
    routeOnlineConfigs = "إعدادات أونلاين",
    routeFirefoxVpn = "نواة فايرفوكس والبروكسي المحلي",
    routeAddConfig = "إضافة وإنشاء خادم يدوياً",
    routeStats = "حالة الاتصال والاستهلاك",
    routeDiagnostics = "فحص IP و DNS ومعلومات الجهاز",
    routeUpdate = "تحديث AzadiClinet",
    routeSettings = "الإعدادات والمظاهر",
    routeAbout = "من نحن",
    drawerEngines = "إدارة المحركات (Xray/Tor/Aether)",
    drawerSupport = "الدعم الفني",
    drawerShareApp = "مشاركة التطبيق ودعوة الأصدقاء",
    deviceIdLabel = "معرّف الجهاز",
    connectedBadge = "متصل بشكل آمن",
    readyBadge = "جاهز للاتصال",
    connectBtn = "اتصال",
    disconnectBtn = "قطع الاتصال",
    tapToConnect = "اضغط للاتصال الآمن",
    tapToDisconnect = "اضغط لقطع الاتصال",
    smartConnectBtn = "اتصال ذكي بأسرع خادم",
    smartConnecting = "جارٍ البحث عن أسرع خادم…",
    scanIpDnsBtn = "فحص IP الحقيقي و DNS ومواصفات الجهاز",
    downloadSpeed = "التنزيل",
    uploadSpeed = "الرفع",
    trafficUsed = "البيانات",
    selectedServer = "الخادم المحدد",
    selectServerBtn = "اختر خادماً",
    quickAccess = "وصول سريع",
    shareInviteTitle = "دعوة إلى AzadiClinet",
    shareInviteMessage = "حمّل تطبيق AzadiClinet للاتصال السريع والآمن:\nhttps://hajirobot.ir/azadiclinet",
    termsTitle = "شروط الاستخدام وسياسة الخصوصية",
    termsSubtitle = "مرحباً بك في AzadiClinet. يرجى قراءة السياسة والموافقة عليها قبل الدخول الأول:",
    termsAcceptBtn = "موافقة ودخول التطبيق",
    themeTitle = "مظهر التطبيق والألوان",
    languageTitle = "لغة التطبيق (25 لغة)",
    saveBtn = "حفظ",
    cancelBtn = "إلغاء",
    refreshBtn = "تحديث",
    allCountries = "كل الدول",
    iranOptimized = "محسّن لإيران",
    diagnosticsTitle = "فحص IP الحقيقي و DNS ومعلومات الجهاز",
    whyShownTitle = "لماذا تُعرض هذه المعلومات؟",
    whyShownBody = "تُعرض هذه التفاصيل لمساعدتك في التحقق من عدم تسرب IP أو DNS وتوافق المعالج مع النواة، ولا يتم إرسال أي بيانات دون طلبك.",
    firefoxTitle = "نواة موزيلا Firefox VPN (AzadiVPN Core)",
    manualBuilderTitle = "منشئ الخادم اليدوي"
)

private fun turkishStrings() = englishStrings().copy(
    routeHome = "Ana Sayfa · VPN Paneli",
    routeServers = "Sunucu Seç",
    routeOnlineConfigs = "Çevrimiçi Yapılandırmalar",
    routeFirefoxVpn = "Firefox VPN ve Yerel Proxy",
    routeAddConfig = "Sunucu Ekle ve Oluştur",
    routeStats = "Bağlantı ve Trafik",
    routeDiagnostics = "Canlı IP, DNS ve Cihaz Bilgisi",
    routeUpdate = "Uygulama Güncelleme",
    routeSettings = "Ayarlar ve Temalar",
    routeAbout = "Hakkımızda",
    drawerShareApp = "Uygulamayı Paylaş ve Davet Et",
    deviceIdLabel = "Cihaz Kimliği",
    connectedBadge = "Güvenli Bağlantı Aktif",
    readyBadge = "Bağlanmaya Hazır",
    connectBtn = "Bağlan",
    disconnectBtn = "Bağlantıyı Kes",
    smartConnectBtn = "En Hızlı Sunucuya Akıllı Bağlan",
    scanIpDnsBtn = "Gerçek IP, DNS ve Cihazı Tara",
    termsTitle = "Kullanım Şartları ve Gizlilik Politikası",
    termsAcceptBtn = "Kabul Et ve Devam Et",
    themeTitle = "Uygulama Teması",
    languageTitle = "Uygulama Dili (25 Dil)",
    saveBtn = "Kaydet",
    cancelBtn = "İptal",
    refreshBtn = "Yenile"
)

private fun russianStrings() = englishStrings().copy(
    routeHome = "Главная · VPN Панель",
    routeServers = "Выбор сервера",
    routeOnlineConfigs = "Онлайн-конфигурации",
    routeFirefoxVpn = "Firefox VPN и Локальный прокси",
    routeAddConfig = "Добавить и создать сервер",
    routeStats = "Статистика и трафик",
    routeDiagnostics = "Проверка IP, DNS и устройства",
    routeUpdate = "Обновление приложения",
    routeSettings = "Настройки и темы",
    routeAbout = "О нас",
    drawerShareApp = "Поделиться и пригласить",
    deviceIdLabel = "ID устройства",
    connectedBadge = "Защищённое подключение",
    readyBadge = "Готово к подключению",
    connectBtn = "Подключить",
    disconnectBtn = "Отключить",
    smartConnectBtn = "Умное подключение к лучшему серверу",
    scanIpDnsBtn = "Проверить реальный IP, DNS и устройство",
    termsTitle = "Условия использования и политика конфиденциальности",
    termsAcceptBtn = "Принять и войти",
    themeTitle = "Тема оформления",
    languageTitle = "Язык приложения (25 языков)",
    saveBtn = "Сохранить",
    cancelBtn = "Отмена",
    refreshBtn = "Обновить"
)

private fun spanishStrings() = englishStrings().copy(
    routeHome = "Inicio · Panel VPN",
    routeServers = "Servidores",
    routeOnlineConfigs = "Configuraciones Online",
    routeFirefoxVpn = "Firefox VPN y Proxy Local",
    routeAddConfig = "Añadir y Crear Servidor",
    routeStats = "Estado y Consumo",
    routeDiagnostics = "IP Real, DNS y Dispositivo",
    routeUpdate = "Actualizaciones",
    routeSettings = "Ajustes y Temas",
    routeAbout = "Sobre Nosotros",
    drawerShareApp = "Compartir App e Invitar",
    connectBtn = "Conectar",
    disconnectBtn = "Desconectar",
    smartConnectBtn = "Conexión Inteligente al Más Rápido",
    scanIpDnsBtn = "Escanear IP Real, DNS y Dispositivo",
    termsTitle = "Términos de Uso y Privacidad",
    termsAcceptBtn = "Aceptar y Continuar",
    saveBtn = "Guardar",
    cancelBtn = "Cancelar"
)

private fun frenchStrings() = englishStrings().copy(
    routeHome = "Accueil · Tableau VPN",
    routeServers = "Serveurs",
    routeOnlineConfigs = "Configurations en Ligne",
    routeFirefoxVpn = "Firefox VPN & Proxy Local",
    routeAddConfig = "Ajouter & Créer un Serveur",
    routeStats = "Statistiques & Trafic",
    routeDiagnostics = "IP Réelle, DNS & Appareil",
    routeUpdate = "Mises à jour",
    routeSettings = "Paramètres & Thèmes",
    routeAbout = "À Propos",
    drawerShareApp = "Partager l'Application",
    connectBtn = "Connecter",
    disconnectBtn = "Déconnecter",
    smartConnectBtn = "Connexion Intelligente (Plus Rapide)",
    scanIpDnsBtn = "Scanner IP, DNS & Appareil",
    termsTitle = "Conditions d'utilisation et Confidentialité",
    termsAcceptBtn = "Accepter et Entrer",
    saveBtn = "Enregistrer",
    cancelBtn = "Annuler"
)

private fun germanStrings() = englishStrings().copy(
    routeHome = "Startseite · VPN Dashboard",
    routeServers = "Server",
    routeOnlineConfigs = "Online-Konfigurationen",
    routeFirefoxVpn = "Firefox VPN & Lokaler Proxy",
    routeAddConfig = "Server Hinzufügen & Erstellen",
    routeStats = "Status & Datenverbrauch",
    routeDiagnostics = "Echte IP, DNS & Gerät",
    routeUpdate = "App-Updates",
    routeSettings = "Einstellungen & Designs",
    routeAbout = "Über Uns",
    drawerShareApp = "App Teilen & Einladen",
    connectBtn = "Verbinden",
    disconnectBtn = "Trennen",
    smartConnectBtn = "Smart-Verbindung (Schnellster Server)",
    scanIpDnsBtn = "IP, DNS & Geräteinformationen scannen",
    termsTitle = "Nutzungsbedingungen & Datenschutz",
    termsAcceptBtn = "Akzeptieren & Starten",
    saveBtn = "Speichern",
    cancelBtn = "Abbrechen"
)

private fun chineseStrings() = englishStrings().copy(
    routeHome = "首页 · VPN 控制台",
    routeServers = "选择服务器",
    routeOnlineConfigs = "在线配置库",
    routeFirefoxVpn = "Firefox VPN 与本地代理",
    routeAddConfig = "添加与手动生成节点",
    routeStats = "连接状态与流量",
    routeDiagnostics = "真实 IP、DNS 与设备检测",
    routeUpdate = "应用更新",
    routeSettings = "设置与主题",
    routeAbout = "关于我们",
    drawerShareApp = "分享应用与邀请好友",
    connectBtn = "连接",
    disconnectBtn = "断开",
    smartConnectBtn = "智能连接最快服务器",
    scanIpDnsBtn = "扫描真实 IP、DNS 与设备信息",
    termsTitle = "使用条款与隐私政策",
    termsAcceptBtn = "同意并进入应用",
    saveBtn = "保存",
    cancelBtn = "取消"
)

private fun urduStrings() = arabicStrings().copy(
    routeHome = "ہوم · وی پی این ڈیش بورڈ",
    routeServers = "سرور منتخب کریں",
    routeOnlineConfigs = "آن لائن کنفگز",
    routeSettings = "ترتیبات اور تھیمز",
    routeAbout = "ہمارے بارے میں",
    connectBtn = "کنیکٹ کریں",
    disconnectBtn = "منقطع کریں",
    smartConnectBtn = "تیز ترین سرور سے اسمارٹ کنیکٹ"
)

private fun hindiStrings() = englishStrings().copy(
    routeHome = "होम · VPN डैशबोर्ड",
    routeServers = "सर्वर चुनें",
    routeOnlineConfigs = "ऑनलाइन कॉन्फ़िग",
    routeSettings = "सेटिंग्स और थीम",
    routeAbout = "हमारे बारे में",
    connectBtn = "कनेक्ट करें",
    disconnectBtn = "डिस्कनेक्ट करें",
    smartConnectBtn = "सबसे तेज़ सर्वर से स्मार्ट कनेक्ट"
)

private fun portugueseStrings() = englishStrings().copy(
    routeHome = "Início · Painel VPN",
    routeServers = "Servidores",
    routeOnlineConfigs = "Configs Online",
    routeSettings = "Configurações e Temas",
    routeAbout = "Sobre Nós",
    connectBtn = "Conectar",
    disconnectBtn = "Desconectar",
    smartConnectBtn = "Conexão Inteligente ao Mais Rápido"
)

private fun italianStrings() = englishStrings().copy(
    routeHome = "Home · Pannello VPN",
    routeServers = "Server",
    routeSettings = "Impostazioni e Temi",
    routeAbout = "Chi Siamo",
    connectBtn = "Connetti",
    disconnectBtn = "Disconnetti"
)

private fun japaneseStrings() = englishStrings().copy(
    routeHome = "ホーム · VPN",
    routeServers = "サーバー選択",
    routeOnlineConfigs = "オンライン設定",
    routeSettings = "設定とテーマ",
    routeAbout = "アプリについて",
    connectBtn = "接続",
    disconnectBtn = "切断",
    smartConnectBtn = "最速サーバーへ自動接続"
)

private fun koreanStrings() = englishStrings().copy(
    routeHome = "홈 · VPN 대시보드",
    routeServers = "서버 선택",
    routeOnlineConfigs = "온라인 설정",
    routeSettings = "설정 및 테마",
    routeAbout = "정보",
    connectBtn = "연결",
    disconnectBtn = "연결 해제",
    smartConnectBtn = "가장 빠른 서버 스마트 연결"
)

private fun indonesianStrings() = englishStrings().copy(
    routeHome = "Beranda · Dasbor VPN",
    routeServers = "Pilih Server",
    routeSettings = "Pengaturan & Tema",
    routeAbout = "Tentang Kami",
    connectBtn = "Hubungkan",
    disconnectBtn = "Putuskan"
)

private fun ukrainianStrings() = englishStrings().copy(
    routeHome = "Головна · Панель VPN",
    routeServers = "Вибір сервера",
    routeSettings = "Налаштування та теми",
    routeAbout = "Про нас",
    connectBtn = "Підключити",
    disconnectBtn = "Відключити"
)

private fun polishStrings() = englishStrings().copy(
    routeHome = "Start · Panel VPN",
    routeServers = "Serwery",
    routeSettings = "Ustawienia i Motywy",
    routeAbout = "O nas",
    connectBtn = "Połącz",
    disconnectBtn = "Rozłącz"
)

private fun dutchStrings() = englishStrings().copy(
    routeHome = "Home · VPN-dashboard",
    routeServers = "Servers",
    routeSettings = "Instellingen & Thema's",
    routeAbout = "Over ons",
    connectBtn = "Verbinden",
    disconnectBtn = "Verbreken"
)

private fun swedishStrings() = englishStrings().copy(
    routeHome = "Hem · VPN-panel",
    routeServers = "Servrar",
    routeSettings = "Inställningar & Teman",
    routeAbout = "Om oss",
    connectBtn = "Anslut",
    disconnectBtn = "Koppla från"
)

private fun greekStrings() = englishStrings().copy(
    routeHome = "Αρχική · Πίνακας VPN",
    routeServers = "Διακομιστές",
    routeSettings = "Ρυθμίσεις & Θέματα",
    routeAbout = "Σχετικά",
    connectBtn = "Σύνδεση",
    disconnectBtn = "Αποσύνδεση"
)

private fun bengaliStrings() = englishStrings().copy(
    routeHome = "হোম · ভিপিএন ড্যাশবোর্ড",
    routeServers = "সার্ভার নির্বাচন",
    routeSettings = "সেটিংস ও থিম",
    connectBtn = "সংযুক্ত করুন",
    disconnectBtn = "বিচ্ছিন্ন করুন"
)

private fun thaiStrings() = englishStrings().copy(
    routeHome = "หน้าหลัก · แผงควบคุม VPN",
    routeServers = "เลือกเซิร์ฟเวอร์",
    routeSettings = "การตั้งค่าและธีม",
    connectBtn = "เชื่อมต่อ",
    disconnectBtn = "ตัดการเชื่อมต่อ"
)

private fun vietnameseStrings() = englishStrings().copy(
    routeHome = "Trang chủ · Bảng điều khiển VPN",
    routeServers = "Chọn máy chủ",
    routeSettings = "Cài đặt & Giao diện",
    connectBtn = "Kết nối",
    disconnectBtn = "Ngắt kết nối"
)

private fun swahiliStrings() = englishStrings().copy(
    routeHome = "Nyumbani · Dashibodi ya VPN",
    routeServers = "Chagua Seva",
    routeSettings = "Mipangilio na Mandhari",
    connectBtn = "Unganisha",
    disconnectBtn = "Kata Muunganisho"
)

private fun pashtoStrings() = persianStrings().copy(
    routeHome = "کور · د VPN ډشبورډ",
    routeServers = "سرور غوره کړئ",
    routeOnlineConfigs = "آنلاین کانفیګونه",
    routeFirefoxVpn = "Firefox VPN او محلي پروکسي",
    routeAddConfig = "کانفیګ اضافه او جوړول",
    routeStats = "حالت او مصرف",
    routeDiagnostics = "ژوندی IP، DNS او د وسیلې معلومات",
    routeUpdate = "د AzadiVPN تازه کول",
    routeSettings = "تنظیمات او بڼې",
    routeAbout = "زموږ په اړه",
    drawerEngines = "د هستو مدیریت (Xray/Tor/Aether)",
    drawerSupport = "آنلاین ملاتړ",
    drawerShareApp = "اپ شریک کړئ او ملګرو ته بلنه ورکړئ",
    deviceIdLabel = "د وسیلې پېژند",
    connectedBadge = "خوندي نښلول شوی",
    readyBadge = "نښلولو ته چمتو",
    connectBtn = "نښلول",
    disconnectBtn = "پرې کول",
    tapToConnect = "د خوندي نښلولو لپاره کیکاږئ",
    tapToDisconnect = "د پرې کولو لپاره کیکاږئ",
    smartConnectBtn = "ترټولو ګړندي سرور سره هوښیار اتصال",
    smartConnecting = "ګړندی سرور لټول کیږي…",
    scanIpDnsBtn = "ریښتینی IP، DNS او وسیله وڅېړئ",
    downloadSpeed = "ډاونلوډ",
    uploadSpeed = "اپلوډ",
    trafficUsed = "مصرف شوې ډاټا",
    selectedServer = "غوره شوی سرور",
    selectServerBtn = "سرور غوره کړئ",
    quickAccess = "چټک لاسرسی",
    shareInviteTitle = "AzadiVPN ته بلنه",
    termsTitle = "د کارونې شرایط او د محرمیت تګلاره",
    termsAcceptBtn = "تایید او اپ ته ننوتل",
    themeTitle = "د اپ بڼه او رنګونه",
    languageTitle = "د اپ ژبه (۲۷ ژبې)",
    saveBtn = "خوندي کول",
    cancelBtn = "لغوه",
    refreshBtn = "تازه کول",
    allCountries = "ټول هیوادونه",
    iranOptimized = "د ایران انټرنټ لپاره غوره شوی",
    manualBuilderTitle = "د سرور لاسي تنظیمات",
    routeManualConfig = "لاسي کانفیګ",
    routeAetherChain = "Aether MASQUE او زنځیر",
    aetherEditorTitle = "Aether v2.5.2 تنظیموونکی",
    chainBuilderTitle = "د اتصال زنځیر جوړوونکی",
    tvModeTitle = "د تلویزیون حالت (Android TV)",
    robinHoodPingBtn = "چټک ۵-ګونی پینګ (RobinHood)"
)

private fun portuguesePortugalStrings() = englishStrings().copy(
    routeHome = "Início · Painel VPN",
    routeServers = "Servidores",
    routeOnlineConfigs = "Configurações Online",
    routeFirefoxVpn = "Firefox VPN e Proxy Local",
    routeAddConfig = "Adicionar e Criar Servidor",
    routeStats = "Estado e Tráfego",
    routeDiagnostics = "IP Real, DNS e Dispositivo",
    routeUpdate = "Atualizações do AzadiVPN",
    routeSettings = "Definições e Temas",
    routeAbout = "Sobre Nós",
    drawerEngines = "Gestor de Motores (Xray/Tor/Aether)",
    drawerSupport = "Apoio Online",
    drawerShareApp = "Partilhar Aplicação e Convidar",
    deviceIdLabel = "ID do Dispositivo",
    connectedBadge = "Ligação Segura Ativa",
    readyBadge = "Pronto a Ligar",
    connectBtn = "Ligar",
    disconnectBtn = "Desligar",
    tapToConnect = "Toque para ligar em segurança",
    tapToDisconnect = "Toque para desligar",
    smartConnectBtn = "Ligação Inteligente ao Mais Rápido",
    smartConnecting = "A procurar o servidor mais rápido…",
    scanIpDnsBtn = "Verificar IP Real, DNS e Dispositivo",
    downloadSpeed = "Transferência",
    uploadSpeed = "Envio",
    trafficUsed = "Dados Utilizados",
    selectedServer = "Servidor Selecionado",
    selectServerBtn = "Escolher Servidor",
    quickAccess = "Acesso Rápido",
    shareInviteTitle = "Convidar para o AzadiVPN",
    termsTitle = "Termos de Utilização e Privacidade",
    termsAcceptBtn = "Aceitar e Entrar na Aplicação",
    themeTitle = "Tema e Aspeto",
    languageTitle = "Idioma da Aplicação (27 Idiomas)",
    saveBtn = "Guardar",
    cancelBtn = "Cancelar",
    refreshBtn = "Atualizar",
    allCountries = "Todos os Países",
    iranOptimized = "Otimizado para o Irão",
    manualBuilderTitle = "Configuração Manual de Servidor",
    routeManualConfig = "Configuração Manual",
    routeAetherChain = "Aether MASQUE e Cadeia",
    aetherEditorTitle = "Editor Aether v2.5.2 (MASQUE HTTP/3)",
    chainBuilderTitle = "Construtor de Ligação em Cadeia",
    tvModeTitle = "Modo Android TV",
    robinHoodPingBtn = "Teste Rápido 5x (RobinHood)"
)
