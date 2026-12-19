<?php
declare(strict_types=1);
/** Telegram admin bot for the shared AzadiClient database. PHP 7.4. */
$c = require __DIR__ . '/config.php';
$secret = (string)($c['telegram_webhook_secret'] ?? '');
if ($secret === '' || !hash_equals($secret, (string)($_SERVER['HTTP_X_TELEGRAM_BOT_API_SECRET_TOKEN'] ?? ''))) {
    http_response_code(403); exit;
}
$token = (string)($c['telegram_bot_token'] ?? '');
$admins = array_map('strval', $c['telegram_admin_ids'] ?? []);
if ($token === '') { http_response_code(503); exit; }

function tgSend(string $token, $chat, string $message): void {
    $ch = curl_init('https://api.telegram.org/bot' . $token . '/sendMessage');
    curl_setopt_array($ch, [
        CURLOPT_POST => true,
        CURLOPT_POSTFIELDS => ['chat_id' => $chat, 'text' => $message, 'disable_web_page_preview' => 'true'],
        CURLOPT_RETURNTRANSFER => true, CURLOPT_CONNECTTIMEOUT => 5, CURLOPT_TIMEOUT => 12
    ]);
    curl_exec($ch); curl_close($ch);
}
function tgSetting(PDO $db, string $key, string $value): void {
    $q = $db->prepare('INSERT INTO settings(setting_key,setting_value) VALUES(?,?) ON DUPLICATE KEY UPDATE setting_value=VALUES(setting_value)');
    $q->execute([$key, $value]);
}
try {
    $db = new PDO($c['db']['dsn'], $c['db']['user'], $c['db']['pass'], [
        PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
        PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC
    ]);
} catch (Throwable $e) { http_response_code(500); exit; }

$update = json_decode((string)file_get_contents('php://input'), true);
$message = $update['message'] ?? [];
$uid = (string)($message['from']['id'] ?? '');
$chat = $message['chat']['id'] ?? null;
$command = trim((string)($message['text'] ?? ''));
if (!$chat || !in_array($uid, $admins, true)) { http_response_code(200); exit('ok'); }

$reply = 'دستور ناشناخته است. /help';
try {
    if ($command === '/start' || $command === '/help') {
        $reply = "مدیریت AzadiClient\n/stats آمار کلی\n/repos فهرست مخزن‌ها\n/refresh بروزرسانی همه مخزن‌ها\n/repo ID بروزرسانی یک مخزن\n/approve ID تأیید کانفیگ\n/reject ID رد کانفیگ\n/maintenance on|off حالت تعمیرات\n/pending کانفیگ‌های منتظر تأیید\n/repo ID pause|resume توقف/فعال‌سازی مخزن\n/config ID نمایش جزئیات کانفیگ\n/broadcast متن انتشار پیام در اپ";
    } elseif ($command === '/stats') {
        $configs = (int)$db->query("SELECT COUNT(*) FROM configs WHERE status='approved' AND is_active=1")->fetchColumn();
        $pending = (int)$db->query("SELECT COUNT(*) FROM configs WHERE status='pending'")->fetchColumn();
        $repos = (int)$db->query("SELECT COUNT(*) FROM repositories WHERE is_active=1")->fetchColumn();
        $failed = (int)$db->query("SELECT COUNT(*) FROM repositories WHERE last_status='error'")->fetchColumn();
        $reply = "کانفیگ فعال: $configs\nدر انتظار بررسی: $pending\nمخزن فعال: $repos\nمخزن خطادار: $failed";
    } elseif ($command === '/repos') {
        $rows = $db->query('SELECT id,name,is_active,last_status,imported_count FROM repositories ORDER BY id DESC LIMIT 25')->fetchAll();
        $reply = $rows ? implode("\n", array_map(static function ($r) {
            return '#' . $r['id'] . ' ' . $r['name'] . ' | ' . ($r['is_active'] ? 'فعال' : 'خاموش') . ' | ' . $r['last_status'] . ' | ' . $r['imported_count'];
        }, $rows)) : 'مخزنی ثبت نشده است.';
    } elseif ($command === '/pending') {
        $rows = $db->query("SELECT id,name,protocol,server_host,server_port FROM configs WHERE status='pending' AND is_active=1 ORDER BY id DESC LIMIT 20")->fetchAll();
        $reply = $rows ? "کانفیگ‌های منتظر تأیید (حداکثر ۲۰ مورد):\\n" . implode("\\n", array_map(static function ($r) {
            return '#' . $r['id'] . ' ' . $r['name'] . ' · ' . strtoupper($r['protocol']) . ' · ' . $r['server_host'] . ':' . $r['server_port'];
        }, $rows)) : 'کانفیگ منتظر تأییدی وجود ندارد.';
    } elseif (preg_match('/^\\/config\\s+(\\d+)$/i', $command, $m)) {
        $q = $db->prepare('SELECT id,name,protocol,server_host,server_port,status,config_uri FROM configs WHERE id=? LIMIT 1');
        $q->execute([(int)$m[1]]);
        $item = $q->fetch();
        $reply = $item ? '#' . $item['id'] . ' ' . $item['name'] . "\\n" . strtoupper($item['protocol']) . ' · ' . $item['server_host'] . ':' . $item['server_port'] . "\\nوضعیت: " . $item['status'] . "\\n" . $item['config_uri'] : 'کانفیگ پیدا نشد.';
    } elseif (preg_match('/^\\/repo\\s+(\\d+)\\s+(pause|resume)$/i', $command, $m)) {
        $active = strtolower($m[2]) === 'resume' ? 1 : 0;
        $q = $db->prepare('UPDATE repositories SET is_active=? WHERE id=?');
        $q->execute([$active, (int)$m[1]]);
        $reply = $q->rowCount() ? ($active ? 'مخزن فعال شد.' : 'مخزن متوقف شد.') : 'مخزن پیدا نشد یا تغییری نداشت.';
    } elseif ($command === '/refresh') {
        $n = $db->exec("UPDATE repositories SET last_status='queued',last_error='درخواست از ربات تلگرام' WHERE is_active=1");
        $reply = "درخواست بروزرسانی $n مخزن ثبت شد. اجرای کار به Cron Worker وابسته است.";
    } elseif (preg_match('/^\/repo\s+(\d+)\s+refresh$/i', $command, $m)) {
        $q = $db->prepare("UPDATE repositories SET last_status='queued',last_error='درخواست از ربات تلگرام' WHERE id=? AND is_active=1");
        $q->execute([(int)$m[1]]);
        $reply = $q->rowCount() ? 'مخزن در صف بروزرسانی قرار گرفت.' : 'مخزن فعال پیدا نشد.';
    } elseif (preg_match('/^\/(approve|reject)\s+(\d+)$/i', $command, $m)) {
        $status = strtolower($m[1]) === 'approve' ? 'approved' : 'rejected';
        $q = $db->prepare('UPDATE configs SET status=? WHERE id=?');
        $q->execute([$status, (int)$m[2]]);
        $reply = $q->rowCount() ? "وضعیت کانفیگ #{$m[2]} به $status تغییر کرد." : 'کانفیگ پیدا نشد یا تغییری نداشت.';
    } elseif (preg_match('/^\/maintenance\s+(on|off)$/i', $command, $m)) {
        tgSetting($db, 'maintenance_mode', strtolower($m[1]) === 'on' ? '1' : '0');
        $reply = strtolower($m[1]) === 'on' ? 'حالت تعمیرات فعال شد.' : 'حالت تعمیرات غیرفعال شد.';
    } elseif (strpos($command, '/broadcast ') === 0) {
        $body = trim(substr($command, 11));
        if ($body === '') throw new RuntimeException('متن پیام خالی است.');
        $q = $db->prepare("INSERT INTO app_messages(title,body,kind,target) VALUES(?,?,'notice','all')");
        $q->execute(['پیام مدیر تلگرام', $body]);
        $reply = 'پیام در دیتابیس مشترک ثبت شد و اپ در همگام‌سازی بعدی آن را دریافت می‌کند.';
    }
    $audit = $db->prepare('INSERT INTO audit_logs(admin_id,action,details,ip) VALUES(NULL,?,?,?)');
    $audit->execute(['telegram:' . $uid, substr($command, 0, 500), 'telegram']);
    tgSend($token, $chat, $reply);
} catch (Throwable $e) {
    tgSend($token, $chat, 'خطا در اجرای دستور. لاگ سرور را بررسی کنید.');
}
http_response_code(200); echo 'ok';
