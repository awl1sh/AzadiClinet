import http from 'node:http';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { openDatabase } from './db.mjs';
import { TokenBucketRateLimiter, createRateLimitMiddleware } from './rateLimiter.mjs';
import { handleApiV1 } from './apiV1.mjs';
import { handleAdminRoutes } from './adminRoutes.mjs';
import { handleManagementRoutes } from './managementRoutes.mjs';
import { enqueueDueRepositories, refreshRepository } from './repositoryManager.mjs';

function readFormBody(req) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let total = 0;
    req.on('data', (chunk) => {
      total += chunk.length;
      if (total > 64 * 1024) {
        reject(new Error('Body too large'));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => {
      const raw = Buffer.concat(chunks).toString('utf8');
      const params = new URLSearchParams(raw);
      resolve(Object.fromEntries(params.entries()));
    });
    req.on('error', reject);
  });
}

export function createServer({ dbPath, rateLimitWindowMs, rateLimitCapacity } = {}) {
  const db = openDatabase(dbPath);
  const rateLimiter = new TokenBucketRateLimiter({
    windowMs: rateLimitWindowMs ?? Number(process.env.API_RATE_LIMIT_WINDOW_MS || 60_000),
    defaultCapacity: rateLimitCapacity ?? Number(process.env.API_DEFAULT_RATE_LIMIT || 120)
  });
  const rateLimitMiddleware = createRateLimitMiddleware(rateLimiter);

  let repositoryRefreshRunning = false;
  const repositoryTimer = setInterval(async () => {
    if (repositoryRefreshRunning) return;
    repositoryRefreshRunning = true;
    try {
      for (const id of enqueueDueRepositories(db)) {
        try { await refreshRepository(db, id); }
        catch (error) {
          db.prepare("UPDATE config_repositories SET last_status='error', last_error=? WHERE id=?")
            .run(String(error?.message || error).slice(0, 400), id);
        }
      }
    } finally { repositoryRefreshRunning = false; }
  }, 60_000);
  repositoryTimer.unref?.();

  const server = http.createServer(async (req, res) => {
    try {
      const url = new URL(req.url || '/', `http://${req.headers.host || 'localhost'}`);
      const managed = await handleManagementRoutes(req, res, url, db, readFormBody);
      if (managed !== false) return;
      if (url.pathname.startsWith('/api/v1/')) {
        handleApiV1(req, res, url, db, rateLimitMiddleware);
        return;
      }
      if (url.pathname === '/' || url.pathname.startsWith('/admin')) {
        if (url.pathname === '/') {
          res.writeHead(302, { Location: '/admin/' });
          res.end();
          return;
        }
        await handleAdminRoutes(req, res, url, db, readFormBody);
        return;
      }
      res.writeHead(404, { 'Content-Type': 'application/json; charset=utf-8' });
      res.end(JSON.stringify({ error: 'not_found' }));
    } catch (err) {
      res.writeHead(500, { 'Content-Type': 'application/json; charset=utf-8' });
      res.end(JSON.stringify({ error: 'internal_server_error' }));
    }
  });

  server.on('close', () => {
    clearInterval(repositoryTimer);
    rateLimiter.dispose();
    try { db.close(); } catch {}
  });

  return { server, db, rateLimiter };
}

if (process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  const port = Number(process.env.PORT || 8080);
  const host = process.env.HOST || '127.0.0.1';
  const { server } = createServer();
  server.listen(port, host, () => {
    console.log(`AzadiClinet backend listening on http://${host}:${port}`);
  });
}
