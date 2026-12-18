import crypto from 'node:crypto';
import { hashApiKey } from './db.mjs';

export class RateLimiter {
  constructor(windowMs = 60_000, defaultMax = 120) {
    this.windowMs = windowMs;
    this.defaultMax = defaultMax;
    this.buckets = new Map();
  }

  allow(key, maxRequests = this.defaultMax) {
    const now = Date.now();
    const cutoff = now - this.windowMs;
    const list = (this.buckets.get(key) || []).filter((ts) => ts > cutoff);
    if (list.length >= maxRequests) {
      this.buckets.set(key, list);
      return { allowed: false, remaining: 0 };
    }
    list.push(now);
    this.buckets.set(key, list);
    return { allowed: true, remaining: Math.max(0, maxRequests - list.length) };
  }
}

export function getSessionSecret() {
  if (!globalThis.__azadiSessionSecret) {
    globalThis.__azadiSessionSecret =
      process.env.SESSION_SECRET || crypto.randomBytes(32).toString('hex');
  }
  return globalThis.__azadiSessionSecret;
}

export function signSessionToken(payloadObj) {
  const payload = Buffer.from(JSON.stringify(payloadObj), 'utf8').toString('base64url');
  const sig = crypto
    .createHmac('sha256', getSessionSecret())
    .update(payload)
    .digest('base64url');
  return `${payload}.${sig}`;
}

export function verifySessionToken(token) {
  if (!token || !token.includes('.')) return null;
  const [payload, sig] = token.split('.', 2);
  const expected = crypto
    .createHmac('sha256', getSessionSecret())
    .update(payload)
    .digest('base64url');
  const a = Buffer.from(sig);
  const b = Buffer.from(expected);
  if (a.length !== b.length || !crypto.timingSafeEqual(a, b)) return null;
  try {
    const parsed = JSON.parse(Buffer.from(payload, 'base64url').toString('utf8'));
    if (!parsed.exp || Date.now() > parsed.exp) return null;
    return parsed;
  } catch {
    return null;
  }
}

export function parseCookies(req) {
  const header = req.headers.cookie || '';
  const out = {};
  for (const part of header.split(';')) {
    const idx = part.indexOf('=');
    if (idx > 0) {
      const k = part.slice(0, idx).trim();
      const v = part.slice(idx + 1).trim();
      out[k] = decodeURIComponent(v);
    }
  }
  return out;
}

export function getAdminSession(req) {
  const cookies = parseCookies(req);
  return verifySessionToken(cookies.azadi_session);
}

export function authenticateApiClient(db, req, requireKey) {
  const rawKey = req.headers['x-api-key'] ||
    (req.headers.authorization?.startsWith('Bearer ')
      ? req.headers.authorization.slice(7).trim()
      : '');
  if (!rawKey) {
    return requireKey ? { ok: false, status: 401, error: 'api_key_required' } : { ok: true, client: null };
  }
  const client = db.prepare(
    'SELECT id, client_name, rate_limit_per_min FROM api_clients WHERE api_key_hash = ? AND is_active = 1'
  ).get(hashApiKey(rawKey));
  if (!client) {
    return { ok: false, status: 403, error: 'invalid_api_key' };
  }
  db.prepare("UPDATE api_clients SET last_used_at = datetime('now') WHERE id = ?").run(client.id);
  return { ok: true, client };
}
