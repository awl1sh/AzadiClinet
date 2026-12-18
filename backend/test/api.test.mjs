import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { createServer } from '../src/server.mjs';
import { hashPassword } from '../src/db.mjs';

test('REST API /api/v1/ returns only approved configs, supports filtering/pagination, and queues sync', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'azadi-api-test-'));
  const dbPath = path.join(tmpDir, 'test.sqlite');
  const { server, db } = createServer({ dbPath });

  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const addr = server.address();
  const baseUrl = `http://127.0.0.1:${addr.port}`;

  try {
    db.prepare("INSERT INTO admin_users (username, password_hash) VALUES (?, ?)")
      .run('admin', hashPassword('TestPass#1234'));
    const sourceInfo = db.prepare(
      "INSERT INTO config_sources (name, source_type, identifier) VALUES ('@TestChannel', 'telegram', 'TestChannel')"
    ).run();
    const chInfo = db.prepare(
      "INSERT INTO telegram_channels (username, invite_link, title, messages_scanned, extracted_count, last_synced_at) VALUES ('TestChannel', 'https://t.me/TestChannel', 'Test', 12, 2, datetime('now'))"
    ).run();
    db.prepare("INSERT INTO channel_sync_state (channel_id, last_message_id, last_status) VALUES (?, 55, 'ok')")
      .run(chInfo.lastInsertRowid);

    // Insert 1 approved and 1 pending config
    db.prepare(`
      INSERT INTO configs (normalized_hash, raw_config, protocol, name, country, host, port, source_id, channel_id, message_id, status, is_valid, approved_at)
      VALUES ('hash1', 'vless://11111111-1111-1111-1111-111111111111@de.example.com:443?type=ws#DE-Server', 'vless', 'DE-Server', 'DE', 'de.example.com', 443, ?, ?, 55, 'approved', 1, datetime('now'))
    `).run(sourceInfo.lastInsertRowid, chInfo.lastInsertRowid);

    db.prepare(`
      INSERT INTO configs (normalized_hash, raw_config, protocol, name, country, host, port, source_id, channel_id, message_id, status, is_valid)
      VALUES ('hash2', 'trojan://secret@us.example.com:443#US-Pending', 'trojan', 'US-Pending', 'US', 'us.example.com', 443, ?, ?, 54, 'pending', 1)
    `).run(sourceInfo.lastInsertRowid, chInfo.lastInsertRowid);

    // 1. GET /api/v1/configs must return ONLY approved config
    const resList = await fetch(`${baseUrl}/api/v1/configs?page=1&limit=10`);
    assert.equal(resList.status, 200);
    const listData = await resList.json();
    assert.equal(listData.total, 1);
    assert.equal(listData.items.length, 1);
    assert.equal(listData.items[0].name, 'DE-Server');
    assert.equal(listData.items[0].country, 'DE');

    // 2. GET /api/v1/configs/{id}
    const approvedId = listData.items[0].id;
    const resOne = await fetch(`${baseUrl}/api/v1/configs/${approvedId}`);
    assert.equal(resOne.status, 200);
    const oneData = await resOne.json();
    assert.equal(oneData.item.protocol, 'vless');

    // Pending config ID must NOT be exposed publicly
    const resPending = await fetch(`${baseUrl}/api/v1/configs/${approvedId + 1}`);
    assert.equal(resPending.status, 404);

    // 3. GET /api/v1/sources & /api/v1/categories & /api/v1/sync/status
    const resSources = await fetch(`${baseUrl}/api/v1/sources`);
    assert.equal(resSources.status, 200);
    const srcJson = await resSources.json();
    assert.equal(srcJson.items[0].approved_count, 1);

    const resCats = await fetch(`${baseUrl}/api/v1/categories`);
    assert.equal(resCats.status, 200);
    const catsJson = await resCats.json();
    assert.equal(catsJson.protocols[0].protocol, 'vless');

    const resStatus = await fetch(`${baseUrl}/api/v1/sync/status`);
    assert.equal(resStatus.status, 200);
    const statusJson = await resStatus.json();
    assert.equal(statusJson.stats.approved_configs, 1);

    // 4. POST /api/v1/sync/refresh queues job
    const resRefresh = await fetch(`${baseUrl}/api/v1/sync/refresh`, { method: 'POST' });
    assert.equal(resRefresh.status, 202);
    const refreshJson = await resRefresh.json();
    assert.equal(refreshJson.queued, true);
  } finally {
    await new Promise((resolve) => server.close(resolve));
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('TokenBucketRateLimiter enforces burst limits, returns X-RateLimit headers and 429, and refills over time', async () => {
  const { TokenBucketRateLimiter } = await import('../src/rateLimiter.mjs');
  let clock = 1_000_000;
  const limiter = new TokenBucketRateLimiter({
    windowMs: 10_000,
    defaultCapacity: 3,
    cleanupIntervalMs: 0,
    nowFn: () => clock
  });

  assert.equal(limiter.consume('k1').allowed, true);
  assert.equal(limiter.consume('k1').allowed, true);
  assert.equal(limiter.consume('k1').allowed, true);
  const blocked = limiter.consume('k1');
  assert.equal(blocked.allowed, false);
  assert.ok(blocked.retryAfterSeconds >= 1);

  // Advance clock by 4 seconds -> 4 * (3 / 10) = 1.2 tokens refilled
  clock += 4_000;
  assert.equal(limiter.consume('k1').allowed, true);
  assert.equal(limiter.consume('k1').allowed, false);

  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'azadi-ratelimit-test-'));
  const dbPath = path.join(tmpDir, 'rl.sqlite');
  const { server } = createServer({ dbPath, rateLimitWindowMs: 60_000, rateLimitCapacity: 2 });
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const baseUrl = `http://127.0.0.1:${server.address().port}`;
  try {
    const r1 = await fetch(`${baseUrl}/api/v1/categories`);
    assert.equal(r1.status, 200);
    assert.equal(r1.headers.get('x-ratelimit-limit'), '2');
    assert.equal(r1.headers.get('x-ratelimit-remaining'), '1');

    const r2 = await fetch(`${baseUrl}/api/v1/categories`);
    assert.equal(r2.status, 200);
    assert.equal(r2.headers.get('x-ratelimit-remaining'), '0');

    const r3 = await fetch(`${baseUrl}/api/v1/categories`);
    assert.equal(r3.status, 429);
    assert.ok(Number(r3.headers.get('retry-after')) >= 1);
  } finally {
    await new Promise((resolve) => server.close(resolve));
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});
