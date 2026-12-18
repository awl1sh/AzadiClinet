import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { createServer } from './src/server.mjs';
import { TokenBucketRateLimiter, createRateLimitMiddleware } from './src/rateLimiter.mjs';

export { createServer, TokenBucketRateLimiter, createRateLimitMiddleware };

if (process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  const port = Number(process.env.PORT || 8080);
  const host = process.env.HOST || '127.0.0.1';
  const { server } = createServer();
  server.listen(port, host, () => {
    console.log(`AzadiClinet backend listening on http://${host}:${port}`);
  });
}
