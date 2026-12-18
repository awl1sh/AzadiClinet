import crypto from 'node:crypto';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { runMigrations } from '../../database/migrate.mjs';

const __dirname = path.dirname(fileURLToPath(import.meta.url));

export function defaultDbPath() {
  return process.env.DATABASE_PATH || path.join(__dirname, '..', 'data', 'azadiclinet.sqlite');
}

export function hashPassword(password, salt = crypto.randomBytes(16).toString('hex')) {
  const derived = crypto.pbkdf2Sync(password, salt, 120000, 32, 'sha256').toString('hex');
  return `pbkdf2_sha256$120000$${salt}$${derived}`;
}

export function verifyPassword(password, storedHash) {
  const parts = String(storedHash || '').split('$');
  if (parts.length !== 4 || parts[0] !== 'pbkdf2_sha256') return false;
  const iterations = Number(parts[1]);
  const salt = parts[2];
  const expected = Buffer.from(parts[3], 'hex');
  const actual = crypto.pbkdf2Sync(password, salt, iterations, expected.length, 'sha256');
  return expected.length === actual.length && crypto.timingSafeEqual(expected, actual);
}

export function hashApiKey(rawKey) {
  return crypto.createHash('sha256').update(String(rawKey)).digest('hex');
}

export function openDatabase(dbPath = defaultDbPath()) {
  const db = runMigrations(dbPath);
  seedDefaults(db);
  return db;
}

function seedDefaults(db) {
  const defaultSettings = [
    ['worker_enabled', 'true'],
    ['messages_per_batch', '40'],
    ['poll_interval_seconds', '120'],
    ['auto_publish', 'false']
  ];
  const stmt = db.prepare('INSERT OR IGNORE INTO app_settings (key, value) VALUES (?, ?)');
  for (const [k, v] of defaultSettings) {
    stmt.run(k, v);
  }

  const adminUser = process.env.ADMIN_USERNAME?.trim();
  const adminPass = process.env.ADMIN_PASSWORD;
  if (adminUser && adminPass) {
    const existing = db.prepare('SELECT id FROM admin_users WHERE username = ?').get(adminUser);
    if (!existing) {
      db.prepare('INSERT INTO admin_users (username, password_hash) VALUES (?, ?)')
        .run(adminUser, hashPassword(adminPass));
    }
  }
}

export function getSetting(db, key, fallback = '') {
  const row = db.prepare('SELECT value FROM app_settings WHERE key = ?').get(key);
  return row ? row.value : fallback;
}

export function setSetting(db, key, value) {
  db.prepare(`
    INSERT INTO app_settings (key, value, updated_at)
    VALUES (?, ?, datetime('now'))
    ON CONFLICT(key) DO UPDATE SET value = excluded.value, updated_at = datetime('now')
  `).run(key, String(value));
}
