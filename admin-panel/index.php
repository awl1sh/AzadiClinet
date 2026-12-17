<?php
declare(strict_types=1);

require_once __DIR__ . '/lib.php';
$configuration = admin_config();
start_admin_session();
if (empty($_SESSION['csrf'])) {
    $_SESSION['csrf'] = bin2hex(random_bytes(32));
}
header('X-Frame-Options: DENY');
header('X-Content-Type-Options: nosniff');
header('Referrer-Policy: no-referrer');
header('Cache-Control: no-store');
header("Content-Security-Policy: default-src 'self'; style-src 'unsafe-inline'; form-action 'self'; frame-ancestors 'none'; base-uri 'none'");

$error = '';
$saved = isset($_GET['saved']);

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $action = (string) ($_POST['action'] ?? '');
    if ($action === 'login') {
        if (!hash_equals(csrf_token(), (string) ($_POST['csrf'] ?? ''))) {
            http_response_code(403);
            exit('Invalid request token.');
        }
        $username = (string) ($_POST['username'] ?? '');
        $password = (string) ($_POST['password'] ?? '');
        if (hash_equals((string) $configuration['username'], $username)
            && password_verify($password, (string) $configuration['password_hash'])) {
            session_regenerate_id(true);
            $_SESSION['admin_authenticated'] = true;
            $_SESSION['login_time'] = time();
            $_SESSION['csrf'] = bin2hex(random_bytes(32));
            header('Location: ./');
            exit;
        }
        usleep(400000);
        $error = 'نام کاربری یا گذرواژه درست نیست.';
    } elseif ($action === 'logout') {
        require_admin();
        if (!hash_equals(csrf_token(), (string) ($_POST['csrf'] ?? ''))) {
            http_response_code(403);
            exit('Invalid request token.');
        }
        $_SESSION = [];
        session_destroy();
        header('Location: ./');
        exit;
    } elseif ($action === 'save') {
        require_admin();
        if (!hash_equals(csrf_token(), (string) ($_POST['csrf'] ?? ''))) {
            http_response_code(403);
            exit('Invalid request token.');
        }
        try {
            $current = read_content();
            $notification = [
                'enabled' => isset($_POST['notification_enabled']),
                'title' => clean_text((string) ($_POST['notification_title'] ?? ''), 120),
                'message' => clean_text((string) ($_POST['notification_message'] ?? ''), 1000),
                'link' => clean_https_url((string) ($_POST['notification_link'] ?? '')),
                'id' => (string) $current['notification']['id'],
            ];
            $popup = [
                'enabled' => isset($_POST['popup_enabled']),
                'title' => clean_text((string) ($_POST['popup_title'] ?? ''), 120),
                'message' => clean_text((string) ($_POST['popup_message'] ?? ''), 1500),
                'link' => clean_https_url((string) ($_POST['popup_link'] ?? '')),
                'intervalMinutes' => max(1, min(500, (int) ($_POST['popup_interval'] ?? 120))),
                'id' => (string) $current['popup']['id'],
            ];
            $notificationChanged = $notification['enabled'] !== $current['notification']['enabled']
                || $notification['title'] !== $current['notification']['title']
                || $notification['message'] !== $current['notification']['message']
                || $notification['link'] !== $current['notification']['link'];
            $popupChanged = $popup['enabled'] !== $current['popup']['enabled']
                || $popup['title'] !== $current['popup']['title']
                || $popup['message'] !== $current['popup']['message']
                || $popup['link'] !== $current['popup']['link']
                || $popup['intervalMinutes'] !== (int) $current['popup']['intervalMinutes'];
            if ($notificationChanged) {
                $notification['id'] = bin2hex(random_bytes(8));
            }
            if ($popupChanged) {
                $popup['id'] = bin2hex(random_bytes(8));
            }
            $newContent = [
                'notification' => $notification,
                'popup' => $popup,
                'updatedAt' => gmdate(DATE_ATOM),
            ];
            write_content($newContent);
            header('Location: ./?saved=1');
            exit;
        } catch (Throwable $exception) {
            $error = $exception instanceof InvalidArgumentException
                ? $exception->getMessage()
                : 'ذخیره انجام نشد. دسترسی نوشتن پوشهٔ data را بررسی کنید.';
        }
    }
}

$authenticated = !empty($_SESSION['admin_authenticated']);
$content = $authenticated ? read_content() : default_content();
$csrf = $authenticated ? csrf_token() : '';
?>
<!doctype html>
<html lang="fa" dir="rtl">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="color-scheme" content="dark">
  <title>پنل مدیریت AZADI VPN</title>
  <style>
    :root{color-scheme:dark;--bg:#0b1020;--card:#141d32;--line:#283752;--text:#f3f7ff;--muted:#9cabc3;--cyan:#00d9ff;--green:#19e68c;--red:#ff667a}
    *{box-sizing:border-box}body{margin:0;background:radial-gradient(ellipse at 85% 0,#152746 0,transparent 42%),var(--bg);color:var(--text);font:15px/1.7 system-ui,-apple-system,"Segoe UI",sans-serif;min-height:100vh}
    .wrap{width:min(920px,100%);margin:auto;padding:28px 18px 56px}.bar{display:flex;align-items:center;gap:14px;margin-bottom:24px}.logo{width:48px;height:48px;display:grid;place-items:center;border:1px solid var(--cyan);border-radius:16px;color:var(--green);font-size:23px;font-weight:800;box-shadow:0 0 24px #00d9ff22}.title{font-size:22px;font-weight:800}.tagline{color:var(--muted);font-size:13px}.spacer{flex:1}
    .card{background:linear-gradient(145deg,#17233a,#111a2b);border:1px solid var(--line);border-radius:22px;padding:22px;margin:16px 0;box-shadow:0 16px 45px #0003}.grid{display:grid;grid-template-columns:1fr 1fr;gap:16px}.heading{margin:0 0 6px;font-size:18px}.sub{color:var(--muted);margin:0 0 18px;font-size:13px}.field{display:block;margin:14px 0}.field span{display:block;margin-bottom:6px;color:#c5d3e8;font-size:13px}.field input,.field textarea{width:100%;border:1px solid var(--line);border-radius:12px;background:#0d1525;color:var(--text);padding:12px;font:inherit;outline:none}.field input:focus,.field textarea:focus{border-color:var(--cyan);box-shadow:0 0 0 3px #00d9ff1a}.field textarea{min-height:105px;resize:vertical}.toggle{display:flex;align-items:center;gap:10px;font-weight:700}.toggle input{accent-color:var(--green);width:18px;height:18px}
    .btn{border:0;border-radius:12px;padding:11px 18px;background:var(--cyan);color:#07101e;font:inherit;font-weight:800;cursor:pointer}.btn:hover{filter:brightness(1.08)}.btn.secondary{background:#263650;color:var(--text)}.error,.success,.note{border-radius:12px;padding:12px 14px;margin:14px 0}.error{background:#ff667a1a;color:#ff9baa;border:1px solid #ff667a55}.success{background:#19e68c16;color:#84ffc1;border:1px solid #19e68c55}.note{background:#00d9ff12;color:#b9eefa;border:1px solid #00d9ff33;font-size:13px}.actions{display:flex;gap:10px;justify-content:flex-start;align-items:center}.login{max-width:460px;margin:9vh auto}.footer{color:var(--muted);font-size:12px;text-align:center;margin-top:24px}
    @media(max-width:650px){.grid{grid-template-columns:1fr}.card{padding:17px}.wrap{padding:20px 14px 40px}.title{font-size:19px}}
  </style>
</head>
<body>
<main class="wrap">
  <header class="bar">
    <div class="logo">T</div>
    <div><div class="title">AZADI VPN · پنل مدیریت</div><div class="tagline">Fast. Private. Free.</div></div>
    <?php if ($authenticated): ?>
    <div class="spacer"></div>
    <form method="post"><input type="hidden" name="action" value="logout"><input type="hidden" name="csrf" value="<?= escape_html($csrf) ?>"><button class="btn secondary" type="submit">خروج</button></form>
    <?php endif; ?>
  </header>

  <?php if ($error !== ''): ?><div class="error"><?= escape_html($error) ?></div><?php endif; ?>

  <?php if (!$authenticated): ?>
  <section class="card login">
    <h1 class="heading">ورود مدیر</h1>
    <p class="sub">برای ویرایش پیام‌ها و تبلیغات برنامه وارد شوید.</p>
    <form method="post" autocomplete="on">
      <input type="hidden" name="action" value="login">
      <input type="hidden" name="csrf" value="<?= escape_html(csrf_token()) ?>">
      <label class="field"><span>نام کاربری</span><input name="username" autocomplete="username" required maxlength="64"></label>
      <label class="field"><span>گذرواژه</span><input type="password" name="password" autocomplete="current-password" required></label>
      <button class="btn" type="submit">ورود امن</button>
    </form>
  </section>
  <?php else: ?>
  <div class="note">تنظیمات ذخیره‌شده برای اپ‌ها در بازبینی بعدی دریافت می‌شود. اپ در حالت باز هر ۶۰ ثانیه سرور را بررسی می‌کند؛ اعلان پس‌زمینه به FCM نیاز دارد.</div>
  <?php if ($saved): ?><div class="success">تنظیمات با موفقیت ذخیره شد.</div><?php endif; ?>
  <form method="post">
    <input type="hidden" name="action" value="save">
    <input type="hidden" name="csrf" value="<?= escape_html($csrf) ?>">
    <div class="grid">
      <section class="card">
        <h2 class="heading">اعلان برنامه</h2>
        <p class="sub">در نسخهٔ بعدی که اپ باز شود، اعلان جدید نمایش داده می‌شود.</p>
        <label class="toggle"><input type="checkbox" name="notification_enabled" <?= $content['notification']['enabled'] ? 'checked' : '' ?>>فعال‌سازی اعلان</label>
        <label class="field"><span>عنوان</span><input name="notification_title" maxlength="120" value="<?= escape_html($content['notification']['title']) ?>"></label>
        <label class="field"><span>متن اعلان</span><textarea name="notification_message" maxlength="1000"><?= escape_html($content['notification']['message']) ?></textarea></label>
        <label class="field"><span>لینک اختیاری HTTPS</span><input type="url" name="notification_link" placeholder="https://…" value="<?= escape_html($content['notification']['link']) ?>"></label>
      </section>
      <section class="card">
        <h2 class="heading">پاپ‌آپ / تبلیغ</h2>
        <p class="sub">پاپ‌آپ فقط هنگام بازبودن اپ نمایش داده می‌شود و فاصلهٔ نمایش قابل تنظیم است.</p>
        <label class="toggle"><input type="checkbox" name="popup_enabled" <?= $content['popup']['enabled'] ? 'checked' : '' ?>>فعال‌سازی پاپ‌آپ</label>
        <label class="field"><span>عنوان</span><input name="popup_title" maxlength="120" value="<?= escape_html($content['popup']['title']) ?>"></label>
        <label class="field"><span>متن پاپ‌آپ</span><textarea name="popup_message" maxlength="1500"><?= escape_html($content['popup']['message']) ?></textarea></label>
        <label class="field"><span>لینک اختیاری HTTPS</span><input type="url" name="popup_link" placeholder="https://…" value="<?= escape_html($content['popup']['link']) ?>"></label>
        <label class="field"><span>فاصلهٔ نمایش (۱ تا ۵۰۰ دقیقه)</span><input type="number" name="popup_interval" min="1" max="500" value="<?= (int) $content['popup']['intervalMinutes'] ?>"></label>
      </section>
    </div>
    <section class="card actions">
      <button class="btn" type="submit">ذخیره و انتشار</button>
      <span class="tagline">آخرین تغییر: <?= escape_html((string) $content['updatedAt']) ?></span>
    </section>
  </form>
  <?php endif; ?>
  <footer class="footer">AZADI VPN · پنل فقط با رمز مدیر قابل ویرایش است.</footer>
</main>
</body>
</html>
