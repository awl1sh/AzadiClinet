import { getAdminSession, signSessionToken } from './auth.mjs';
import { getSetting, setSetting, verifyPassword } from './db.mjs';

function esc(value) {
  return String(value ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}

function sendHtml(res, status, html) {
  res.writeHead(status, {
    'Content-Type': 'text/html; charset=utf-8',
    'Cache-Control': 'no-store',
    'X-Content-Type-Options': 'nosniff',
    'X-Frame-Options': 'DENY'
  });
  res.end(html);
}

function redirect(res, location) {
  res.writeHead(303, { Location: location });
  res.end();
}

function parseChannelUsername(raw) {
  let clean = String(raw || '').trim();
  clean = clean.replace(/^https?:\/\/(t\.me|telegram\.me)\//i, '');
  clean = clean.replace(/^@/, '').split(/[/?#]/)[0].trim();
  if (!/^[a-zA-Z][a-zA-Z0-9_]{3,31}$/.test(clean)) {
    throw new Error('نام کاربری یا لینک کانال عمومی معتبر نیست');
  }
  return clean;
}

function layout(title, body, adminUser) {
  return `<!DOCTYPE html>
<html lang="fa" dir="rtl">
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width,initial-scale=1"/>
<title>${esc(title)} · AzadiClinet Admin</title>
<style>
  :root { --bg:#f3f7ff; --card:rgba(255,255,255,.82); --border:#dce4f4; --text:#0f172a; --muted:#475569; --blue:#2563eb; --purple:#7c3aed; --green:#059669; --red:#e11d48; }
  * { box-sizing:border-box; }
  body { margin:0; font-family:Tahoma,system-ui,sans-serif; background:linear-gradient(155deg,#eef4ff,#f6f3ff); color:var(--text); min-height:100vh; }
  .wrap { max-width:1180px; margin:0 auto; padding:20px 16px 40px; }
  .top { display:flex; flex-wrap:wrap; gap:12px; justify-content:space-between; align-items:center; margin-bottom:18px; }
  .nav { display:flex; flex-wrap:wrap; gap:8px; }
  .btn, button { background:var(--blue); color:#fff; border:0; border-radius:12px; padding:9px 14px; font-size:13px; cursor:pointer; text-decoration:none; display:inline-block; }
  .btn.alt, button.alt { background:#fff; color:var(--text); border:1px solid var(--border); }
  .btn.green, button.green { background:var(--green); }
  .btn.red, button.red { background:var(--red); }
  .grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(200px,1fr)); gap:12px; margin-bottom:18px; }
  .card { background:var(--card); backdrop-filter:blur(12px); border:1px solid var(--border); border-radius:18px; padding:16px; margin-bottom:16px; box-shadow:0 8px 24px rgba(37,99,235,.06); }
  .stat-val { font-size:24px; font-weight:700; color:var(--blue); margin-top:6px; }
  input, select { width:100%; padding:9px 11px; border-radius:10px; border:1px solid var(--border); background:#fff; font-size:13px; }
  table { width:100%; border-collapse:collapse; font-size:13px; }
  th, td { text-align:right; padding:10px 8px; border-bottom:1px solid #e6ecf8; vertical-align:top; }
  .pill { display:inline-block; padding:3px 9px; border-radius:99px; font-size:11px; font-weight:700; background:#dbeafe; color:#1e40af; }
  .pill.approved { background:#d1fae5; color:#065f46; }
  .pill.rejected { background:#ffe4e6; color:#9f1239; }
  .row { display:flex; flex-wrap:wrap; gap:10px; align-items:end; }
  .col { flex:1 1 180px; }
  code { background:#eef2ff; padding:2px 6px; border-radius:6px; font-size:12px; }
</style>
</head>
<body>
<div class="wrap">
  <div class="top">
    <div>
      <h2 style="margin:0">سامانه مدیریت کانفیگ‌های تلگرام AzadiClinet</h2>
      <div style="color:var(--muted);font-size:13px">${adminUser ? `مدیر واردشده: ${esc(adminUser.username)}` : 'ورود به پنل مدیریت'}</div>
    </div>
    ${adminUser ? `<div class="nav">
      <a class="btn alt" href="/admin/">داشبورد</a>
      <a class="btn alt" href="/admin/channels">کانال‌های تلگرام</a>
      <a class="btn alt" href="/admin/configs">مدیریت کانفیگ‌ها</a>
      <a class="btn alt" href="/admin/worker">وضعیت Worker و لاگ‌ها</a>
      <a class="btn alt" href="/admin/repositories">مخزن‌ها و ساب‌لینک‌ها</a>
      <a class="btn alt" href="/admin/categories">دسته‌بندی کانفیگ</a>
      <a class="btn alt" href="/admin/messages">پیام‌ها و تبلیغات اپ</a>
      <form method="post" action="/admin/logout" style="display:inline"><button class="red" type="submit">خروج</button></form>
    </div>` : ''}
  </div>
  ${body}
</div>
</body>
</html>`;
}

export async function handleAdminRoutes(req, res, url, db, readFormBody) {
  const path = url.pathname;
  const session = getAdminSession(req);

  if (path === '/admin/login' && req.method === 'GET') {
    const err = url.searchParams.get('error') ? '<p style="color:#e11d48">نام کاربری یا رمز عبور نادرست است.</p>' : '';
    return sendHtml(res, 200, layout('ورود مدیر', `
      <div class="card" style="max-width:420px;margin:40px auto">
        <h3>ورود امن به پنل مدیریت</h3>
        ${err}
        <form method="post" action="/admin/login">
          <p><label>نام کاربری</label><input name="username" required/></p>
          <p><label>رمز عبور</label><input name="password" type="password" required/></p>
          <button type="submit" style="width:100%">ورود به پنل</button>
        </form>
      </div>
    `, null));
  }

  if (path === '/admin/login' && req.method === 'POST') {
    const form = await readFormBody(req);
    const username = (form.username || '').trim();
    const password = form.password || '';
    const admin = db.prepare(
      'SELECT id, username, password_hash, role FROM admin_users WHERE username = ? AND is_active = 1'
    ).get(username);
    if (!admin || !verifyPassword(password, admin.password_hash)) {
      return redirect(res, '/admin/login?error=1');
    }
    db.prepare("UPDATE admin_users SET last_login_at = datetime('now') WHERE id = ?").run(admin.id);
    const token = signSessionToken({ id: admin.id, username: admin.username, role: admin.role, exp: Date.now() + 12 * 3600 * 1000 });
    res.writeHead(303, {
      Location: '/admin/',
      'Set-Cookie': `azadi_session=${encodeURIComponent(token)}; HttpOnly; Path=/; SameSite=Strict`
    });
    return res.end();
  }

  if (!session) {
    return redirect(res, '/admin/login');
  }

  if (path === '/admin/logout' && req.method === 'POST') {
    res.writeHead(303, {
      Location: '/admin/login',
      'Set-Cookie': 'azadi_session=; HttpOnly; Path=/; Max-Age=0; SameSite=Strict'
    });
    return res.end();
  }

  if ((path === '/admin' || path === '/admin/') && req.method === 'GET') {
    const stats = db.prepare(`
      SELECT
        (SELECT COUNT(*) FROM telegram_channels) AS total_channels,
        (SELECT COUNT(*) FROM telegram_channels WHERE is_enabled = 1) AS active_channels,
        (SELECT COALESCE(SUM(messages_scanned),0) FROM telegram_channels) AS messages_scanned,
        (SELECT COUNT(*) FROM configs WHERE status = 'approved' AND is_valid = 1) AS approved_configs,
        (SELECT COUNT(*) FROM configs WHERE status = 'pending') AS pending_configs,
        (SELECT COUNT(*) FROM configs WHERE status = 'rejected') AS rejected_configs,
        (SELECT MAX(last_synced_at) FROM telegram_channels) AS last_synced
    `).get();
    const workerEnabled = getSetting(db, 'worker_enabled', 'true') === 'true';

    return sendHtml(res, 200, layout('داشبورد آماری', `
      <div class="grid">
        <div class="card"><div>کانال‌های فعال / کل</div><div class="stat-val">${stats.active_channels} / ${stats.total_channels}</div></div>
        <div class="card"><div>کانفیگ‌های تأییدشده</div><div class="stat-val">${stats.approved_configs}</div></div>
        <div class="card"><div>در انتظار تأیید</div><div class="stat-val">${stats.pending_configs}</div></div>
        <div class="card"><div>پیام‌های بررسی‌شده</div><div class="stat-val">${stats.messages_scanned}</div></div>
      </div>
      <div class="card">
        <h3>وضعیت کلی سامانه</h3>
        <p>وضعیت Worker: <span class="pill ${workerEnabled ? 'approved' : 'rejected'}">${workerEnabled ? 'فعال' : 'متوقف'}</span></p>
        <p>آخرین زمان همگام‌سازی: <code>${esc(stats.last_synced || 'هنوز همگام‌سازی نشده')}</code></p>
        <p>انتشار خودکار کانفیگ‌های معتبر: <code>${esc(getSetting(db, 'auto_publish', 'false'))}</code></p>
      </div>
    `, session));
  }

  if (path === '/admin/channels' && req.method === 'GET') {
    const channels = db.prepare(`
      SELECT tc.*, css.last_status, css.last_error, css.history_completed
      FROM telegram_channels tc
      LEFT JOIN channel_sync_state css ON css.channel_id = tc.id
      ORDER BY tc.priority DESC, tc.id DESC
    `).all();
    const rows = channels.map((ch) => `
      <tr>
        <td><b>@${esc(ch.username)}</b><br/><small>${esc(ch.title || ch.invite_link)}</small></td>
        <td>${ch.priority}</td>
        <td><span class="pill ${ch.is_enabled ? 'approved' : 'rejected'}">${ch.is_enabled ? 'فعال' : 'غیرفعال'}</span></td>
        <td>${ch.messages_scanned}</td>
        <td>${ch.extracted_count}</td>
        <td><code>${esc(ch.last_synced_at || '—')}</code><br/><small>${esc(ch.last_status || '')} ${esc(ch.last_error || '')}</small></td>
        <td>
          <form method="post" action="/admin/channels/toggle" style="display:inline">
            <input type="hidden" name="id" value="${ch.id}"/>
            <button class="alt" type="submit">${ch.is_enabled ? 'غیرفعال' : 'فعال'}</button>
          </form>
          <form method="post" action="/admin/channels/delete" style="display:inline">
            <input type="hidden" name="id" value="${ch.id}"/>
            <button class="red" type="submit">حذف</button>
          </form>
        </td>
      </tr>
    `).join('');

    return sendHtml(res, 200, layout('کانال‌های تلگرام', `
      <div class="card">
        <h3>ثبت کانال عمومی تلگرام</h3>
        <form method="post" action="/admin/channels/add" class="row">
          <div class="col"><label>لینک یا یوزرنیم (@channel یا https://t.me/...)</label><input name="channel" required placeholder="@FreeV2ray"/></div>
          <div class="col" style="max-width:140px"><label>اولویت</label><input name="priority" type="number" value="10"/></div>
          <div><button type="submit">ثبت کانال</button></div>
        </form>
      </div>
      <div class="card" style="overflow:auto">
        <table>
          <thead><tr><th>کانال</th><th>اولویت</th><th>وضعیت</th><th>پیام‌ها</th><th>کانفیگ‌ها</th><th>آخرین همگام‌سازی</th><th>عملیات</th></tr></thead>
          <tbody>${rows || '<tr><td colspan="7">هنوز کانالی ثبت نشده است.</td></tr>'}</tbody>
        </table>
      </div>
    `, session));
  }

  if (path === '/admin/channels/add' && req.method === 'POST') {
    const form = await readFormBody(req);
    try {
      const username = parseChannelUsername(form.channel);
      const priority = Number.parseInt(form.priority || '10', 10) || 10;
      const inviteLink = `https://t.me/${username}`;
      const resInsert = db.prepare(`
        INSERT INTO telegram_channels (username, invite_link, priority)
        VALUES (?, ?, ?)
        ON CONFLICT(username) DO UPDATE SET priority = excluded.priority, updated_at = datetime('now')
      `).run(username, inviteLink, priority);
      const ch = db.prepare('SELECT id FROM telegram_channels WHERE username = ?').get(username);
      db.prepare('INSERT OR IGNORE INTO channel_sync_state (channel_id) VALUES (?)').run(ch.id);
      db.prepare(`
        INSERT OR IGNORE INTO config_sources (name, source_type, identifier)
        VALUES (?, 'telegram', ?)
      `).run(`@${username}`, username);
      void resInsert;
    } catch (e) {
      return sendHtml(res, 400, layout('خطا', `<div class="card"><p>${esc(e.message)}</p><a class="btn" href="/admin/channels">بازگشت</a></div>`, session));
    }
    return redirect(res, '/admin/channels');
  }

  if (path === '/admin/channels/toggle' && req.method === 'POST') {
    const form = await readFormBody(req);
    db.prepare("UPDATE telegram_channels SET is_enabled = 1 - is_enabled, updated_at = datetime('now') WHERE id = ?")
      .run(Number(form.id));
    return redirect(res, '/admin/channels');
  }

  if (path === '/admin/channels/delete' && req.method === 'POST') {
    const form = await readFormBody(req);
    db.prepare('DELETE FROM telegram_channels WHERE id = ?').run(Number(form.id));
    return redirect(res, '/admin/channels');
  }

  if (path === '/admin/configs' && req.method === 'GET') {
    const status = (url.searchParams.get('status') || '').trim();
    const protocol = (url.searchParams.get('protocol') || '').trim();
    const country = (url.searchParams.get('country') || '').trim();
    const where = [];
    const params = [];
    if (status) { where.push('c.status = ?'); params.push(status); }
    if (protocol) { where.push('c.protocol = ?'); params.push(protocol); }
    if (country) { where.push('c.country = ?'); params.push(country); }
    const sqlWhere = where.length ? `WHERE ${where.join(' AND ')}` : '';
    const configs = db.prepare(`
      SELECT c.*, COALESCE(cs.name, '') AS source_name
      FROM configs c
      LEFT JOIN config_sources cs ON cs.id = c.source_id
      ${sqlWhere}
      ORDER BY c.updated_at DESC, c.id DESC
      LIMIT 100
    `).all(...params);

    const rows = configs.map((c) => `
      <tr>
        <td><b>${esc(c.name || c.host)}</b><br/><small>${esc(c.host)}:${c.port}</small></td>
        <td><span class="pill">${esc(c.protocol)}</span></td>
        <td>${esc(c.country)}</td>
        <td>${esc(c.source_name)}</td>
        <td><span class="pill ${esc(c.status)}">${esc(c.status)}</span></td>
        <td>
          <form method="post" action="/admin/configs/status" style="display:inline">
            <input type="hidden" name="id" value="${c.id}"/>
            <input type="hidden" name="status" value="approved"/>
            <button class="green" type="submit">تأیید</button>
          </form>
          <form method="post" action="/admin/configs/status" style="display:inline">
            <input type="hidden" name="id" value="${c.id}"/>
            <input type="hidden" name="status" value="rejected"/>
            <button class="red" type="submit">رد</button>
          </form>
        </td>
      </tr>
    `).join('');

    return sendHtml(res, 200, layout('مدیریت کانفیگ‌ها', `
      <div class="card">
        <form method="get" action="/admin/configs" class="row">
          <div class="col"><label>وضعیت</label><select name="status"><option value="">همه</option><option value="pending">pending</option><option value="approved">approved</option><option value="rejected">rejected</option></select></div>
          <div class="col"><label>پروتکل</label><input name="protocol" value="${esc(protocol)}" placeholder="vless / vmess / trojan"/></div>
          <div class="col"><label>کشور</label><input name="country" value="${esc(country)}" placeholder="DE / NL / US"/></div>
          <div><button type="submit">فیلتر</button></div>
        </form>
      </div>
      <div class="card" style="overflow:auto">
        <table>
          <thead><tr><th>نام و سرور</th><th>پروتکل</th><th>کشور</th><th>منبع</th><th>وضعیت</th><th>تصمیم مدیر</th></tr></thead>
          <tbody>${rows || '<tr><td colspan="6">کانفیگی یافت نشد.</td></tr>'}</tbody>
        </table>
      </div>
    `, session));
  }

  if (path === '/admin/configs/status' && req.method === 'POST') {
    const form = await readFormBody(req);
    const nextStatus = form.status === 'approved' ? 'approved' : 'rejected';
    db.prepare(`
      UPDATE configs
      SET status = ?,
          approved_at = CASE WHEN ? = 'approved' THEN datetime('now') ELSE approved_at END,
          updated_at = datetime('now')
      WHERE id = ?
    `).run(nextStatus, nextStatus, Number(form.id));
    return redirect(res, '/admin/configs');
  }

  if (path === '/admin/worker' && req.method === 'GET') {
    const logs = db.prepare('SELECT * FROM worker_logs ORDER BY id DESC LIMIT 50').all();
    const enabled = getSetting(db, 'worker_enabled', 'true') === 'true';
    const batch = getSetting(db, 'messages_per_batch', '40');
    const interval = getSetting(db, 'poll_interval_seconds', '120');
    const autoPub = getSetting(db, 'auto_publish', 'false') === 'true';

    const logRows = logs.map((l) => `
      <tr>
        <td><span class="pill ${l.level === 'ERROR' ? 'rejected' : 'approved'}">${esc(l.level)}</span></td>
        <td>${esc(l.channel_username)}</td>
        <td>${esc(l.message)}</td>
        <td><code>${esc(l.created_at)}</code></td>
      </tr>
    `).join('');

    return sendHtml(res, 200, layout('تنظیمات و گزارش Worker', `
      <div class="card">
        <h3>کنترل Worker تلگرام</h3>
        <form method="post" action="/admin/worker/settings" class="row">
          <div class="col"><label>وضعیت Worker</label><select name="worker_enabled"><option value="true" ${enabled ? 'selected' : ''}>فعال</option><option value="false" ${!enabled ? 'selected' : ''}>متوقف</option></select></div>
          <div class="col"><label>تعداد پیام هر مرحله</label><input type="number" name="messages_per_batch" value="${esc(batch)}"/></div>
          <div class="col"><label>فاصله بررسی (ثانیه)</label><input type="number" name="poll_interval_seconds" value="${esc(interval)}"/></div>
          <div class="col"><label>انتشار خودکار</label><select name="auto_publish"><option value="false" ${!autoPub ? 'selected' : ''}>خیر (نیازمند تأیید)</option><option value="true" ${autoPub ? 'selected' : ''}>بله</option></select></div>
          <div><button type="submit">ذخیره تنظیمات</button></div>
        </form>
        <form method="post" action="/admin/worker/sync-now" style="margin-top:12px">
          <button class="green" type="submit">اجرای فوری همگام‌سازی</button>
        </form>
      </div>
      <div class="card" style="overflow:auto">
        <h3>گزارش‌های اخیر Worker</h3>
        <table>
          <thead><tr><th>سطح</th><th>کانال</th><th>پیام</th><th>زمان</th></tr></thead>
          <tbody>${logRows || '<tr><td colspan="4">گزارشی ثبت نشده است.</td></tr>'}</tbody>
        </table>
      </div>
    `, session));
  }

  if (path === '/admin/worker/settings' && req.method === 'POST') {
    const form = await readFormBody(req);
    setSetting(db, 'worker_enabled', form.worker_enabled === 'true' ? 'true' : 'false');
    setSetting(db, 'messages_per_batch', Math.max(5, Math.min(200, Number(form.messages_per_batch) || 40)));
    setSetting(db, 'poll_interval_seconds', Math.max(15, Math.min(3600, Number(form.poll_interval_seconds) || 120)));
    setSetting(db, 'auto_publish', form.auto_publish === 'true' ? 'true' : 'false');
    return redirect(res, '/admin/worker');
  }

  if (path === '/admin/worker/sync-now' && req.method === 'POST') {
    db.prepare("INSERT INTO worker_jobs (job_type, status, requested_by) VALUES ('sync_all', 'queued', ?)")
      .run(session.username);
    return redirect(res, '/admin/worker');
  }

  return sendHtml(res, 404, layout('یافت نشد', '<div class="card"><p>صفحه مورد نظر یافت نشد.</p></div>', session));
}
