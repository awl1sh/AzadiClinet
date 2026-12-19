import { authenticateApiClient, getAdminSession } from './auth.mjs';
import { getSetting } from './db.mjs';

function sendJson(res, status, data) {
  const body = JSON.stringify(data);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'no-store',
    'X-Content-Type-Options': 'nosniff'
  });
  res.end(body);
}

export function handleApiV1(req, res, url, db, rateLimitMiddleware) {
  const requireKey = String(process.env.REQUIRE_API_KEY || 'false').toLowerCase() === 'true';
  const auth = authenticateApiClient(db, req, requireKey);
  if (!auth.ok) {
    return sendJson(res, auth.status, { error: auth.error });
  }

  const envDefaultLimit = process.env.API_DEFAULT_RATE_LIMIT
    ? Number(process.env.API_DEFAULT_RATE_LIMIT)
    : undefined;
  const maxLimit = auth.client?.rate_limit_per_min || envDefaultLimit;
  const allowed = typeof rateLimitMiddleware === 'function'
    ? rateLimitMiddleware(req, res, { clientId: auth.client?.id || 'anon', limitOverride: maxLimit })
    : rateLimitMiddleware.allow(`api:${req.socket?.remoteAddress || 'unknown'}:${auth.client?.id || 'anon'}`, maxLimit).allowed;
  if (!allowed) {
    return;
  }

  const path = url.pathname;

  if (req.method === 'GET' && path === '/api/v1/configs') {
    const page = Math.max(1, Number.parseInt(url.searchParams.get('page') || '1', 10) || 1);
    const limit = Math.min(100, Math.max(1, Number.parseInt(url.searchParams.get('limit') || '30', 10) || 30));
    const offset = (page - 1) * limit;

    const protocol = (url.searchParams.get('protocol') || '').trim().toLowerCase();
    const country = (url.searchParams.get('country') || '').trim().toUpperCase();
    const source = (url.searchParams.get('source') || '').trim();
    const q = (url.searchParams.get('q') || '').trim();

    const where = [
      "c.status = 'approved'",
      'c.is_valid = 1',
      "(c.expires_at IS NULL OR c.expires_at = '' OR datetime(c.expires_at) > datetime('now'))"
    ];
    const params = [];

    if (protocol) {
      where.push('LOWER(c.protocol) = ?');
      params.push(protocol);
    }
    if (country) {
      where.push('UPPER(c.country) = ?');
      params.push(country);
    }
    if (source) {
      where.push('cs.identifier = ?');
      params.push(source);
    }
    if (q) {
      where.push('(c.name LIKE ? OR c.host LIKE ? OR c.protocol LIKE ?)');
      const like = `%${q}%`;
      params.push(like, like, like);
    }

    const whereClause = where.join(' AND ');
    const countRow = db.prepare(`
      SELECT COUNT(*) AS total
      FROM configs c
      LEFT JOIN config_sources cs ON cs.id = c.source_id
      WHERE ${whereClause}
    `).get(...params);

    const rows = db.prepare(`
      SELECT c.id, c.raw_config, c.protocol, c.name, c.country, c.host, c.port, c.category_id,
             COALESCE(cc.name, '') AS category_name,
             c.updated_at, c.approved_at, c.expires_at,
             COALESCE(cs.name, '') AS source_name,
             COALESCE(cs.identifier, '') AS source_identifier
      FROM configs c
      LEFT JOIN config_categories cc ON cc.id = c.category_id
      LEFT JOIN config_sources cs ON cs.id = c.source_id
      WHERE ${whereClause}
      ORDER BY COALESCE(c.approved_at, c.updated_at) DESC, c.id DESC
      LIMIT ? OFFSET ?
    `).all(...params, limit, offset);

    return sendJson(res, 200, {
      page,
      limit,
      total: countRow.total,
      totalPages: Math.ceil(countRow.total / limit),
      items: rows
    });
  }

  const singleMatch = path.match(/^\/api\/v1\/configs\/(\d+)$/);
  if (req.method === 'GET' && singleMatch) {
    const id = Number.parseInt(singleMatch[1], 10);
    const row = db.prepare(`
      SELECT c.id, c.raw_config, c.protocol, c.name, c.country, c.host, c.port, c.category_id,
             COALESCE(cc.name, '') AS category_name,
             c.updated_at, c.approved_at, c.expires_at,
             COALESCE(cs.name, '') AS source_name,
             COALESCE(cs.identifier, '') AS source_identifier
      FROM configs c
      LEFT JOIN config_categories cc ON cc.id = c.category_id
      LEFT JOIN config_sources cs ON cs.id = c.source_id
      WHERE c.id = ? AND c.status = 'approved' AND c.is_valid = 1
    `).get(id);
    if (!row) return sendJson(res, 404, { error: 'config_not_found' });
    return sendJson(res, 200, { item: row });
  }

  if (req.method === 'GET' && path === '/api/v1/sources') {
    const items = db.prepare(`
      SELECT cs.id, cs.name, cs.source_type, cs.identifier, cs.is_active,
             COUNT(CASE WHEN c.status = 'approved' AND c.is_valid = 1 THEN 1 END) AS approved_count
      FROM config_sources cs
      LEFT JOIN configs c ON c.source_id = cs.id
      WHERE cs.is_active = 1
      GROUP BY cs.id
      ORDER BY approved_count DESC, cs.id ASC
    `).all();
    return sendJson(res, 200, { items });
  }

  if (req.method === 'GET' && path === '/api/v1/categories') {
    const protocols = db.prepare(`
      SELECT protocol, COUNT(*) AS count
      FROM configs
      WHERE status = 'approved' AND is_valid = 1
      GROUP BY protocol
      ORDER BY count DESC
    `).all();
    const countries = db.prepare(`
      SELECT country, COUNT(*) AS count
      FROM configs
      WHERE status = 'approved' AND is_valid = 1
      GROUP BY country
      ORDER BY count DESC
    `).all();
    const configCategories = db.prepare('SELECT id, name, slug, sort_order FROM config_categories WHERE is_active = 1 ORDER BY sort_order, id').all();
    return sendJson(res, 200, { protocols, countries, configCategories });
  }

  if (req.method === 'GET' && path === '/api/v1/sync/status') {
    const stats = db.prepare(`
      SELECT
        (SELECT COUNT(*) FROM telegram_channels WHERE is_enabled = 1) AS active_channels,
        (SELECT COUNT(*) FROM configs WHERE status = 'approved' AND is_valid = 1) AS approved_configs,
        (SELECT COUNT(*) FROM configs WHERE status = 'pending') AS pending_configs,
        (SELECT MAX(last_synced_at) FROM telegram_channels) AS last_synced_at
    `).get();
    const channels = db.prepare(`
      SELECT tc.username, tc.title, tc.is_enabled, tc.messages_scanned, tc.extracted_count,
             tc.last_synced_at, css.last_status, css.last_error
      FROM telegram_channels tc
      LEFT JOIN channel_sync_state css ON css.channel_id = tc.id
      ORDER BY tc.priority DESC, tc.id ASC
    `).all();
    return sendJson(res, 200, {
      workerEnabled: getSetting(db, 'worker_enabled', 'true') === 'true',
      pollIntervalSeconds: Number(getSetting(db, 'poll_interval_seconds', '120')),
      messagesPerBatch: Number(getSetting(db, 'messages_per_batch', '40')),
      stats,
      channels
    });
  }

  if (req.method === 'POST' && path === '/api/v1/sync/refresh') {
    const admin = getAdminSession(req);
    if (!auth.client && !admin && requireKey) {
      return sendJson(res, 401, { error: 'authentication_required' });
    }
    const existing = db.prepare(
      "SELECT id FROM worker_jobs WHERE job_type = 'sync_all' AND status IN ('queued', 'running')"
    ).get();
    if (existing) {
      return sendJson(res, 200, { queued: false, jobId: existing.id, message: 'sync_already_queued' });
    }
    const requester = admin?.username || auth.client?.client_name || 'api_request';
    const info = db.prepare(
      "INSERT INTO worker_jobs (job_type, status, requested_by) VALUES ('sync_all', 'queued', ?)"
    ).run(requester);
    return sendJson(res, 202, { queued: true, jobId: Number(info.lastInsertRowid) });
  }

  return sendJson(res, 404, { error: 'endpoint_not_found' });
}
