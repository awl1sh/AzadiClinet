/**
 * Robust Token-Bucket Rate Limiter and HTTP middleware for REST API endpoints.
 */
export class TokenBucketRateLimiter {
  constructor({
    windowMs = 60_000,
    defaultCapacity = 120,
    cleanupIntervalMs = 300_000,
    maxBuckets = 50_000,
    nowFn = () => Date.now()
  } = {}) {
    this.windowMs = Math.max(1000, windowMs);
    this.defaultCapacity = Math.max(1, defaultCapacity);
    this.maxBuckets = Math.max(100, maxBuckets);
    this.nowFn = nowFn;
    this.buckets = new Map();

    if (cleanupIntervalMs > 0) {
      this._cleanupTimer = setInterval(() => this.prune(), cleanupIntervalMs);
      if (typeof this._cleanupTimer.unref === 'function') {
        this._cleanupTimer.unref();
      }
    }
  }

  consume(key, capacityOverride = this.defaultCapacity, cost = 1) {
    const now = this.nowFn();
    const capacity = Math.max(1, Number(capacityOverride) || this.defaultCapacity);
    const refillRatePerMs = capacity / this.windowMs;
    const safeCost = Math.max(1, cost);

    let bucket = this.buckets.get(key);
    if (!bucket) {
      if (this.buckets.size >= this.maxBuckets) {
        const oldestKey = this.buckets.keys().next().value;
        if (oldestKey !== undefined) this.buckets.delete(oldestKey);
      }
      bucket = {
        tokens: capacity,
        capacity,
        lastRefillMs: now,
        lastSeenMs: now
      };
    } else {
      const elapsedMs = Math.max(0, now - bucket.lastRefillMs);
      const refilled = elapsedMs * refillRatePerMs;
      bucket.capacity = capacity;
      bucket.tokens = Math.min(capacity, bucket.tokens + refilled);
      bucket.lastRefillMs = now;
      bucket.lastSeenMs = now;
    }

    const allowed = bucket.tokens >= safeCost;
    if (allowed) {
      bucket.tokens -= safeCost;
    }
    this.buckets.set(key, bucket);

    const remaining = Math.max(0, Math.floor(bucket.tokens));
    const missingForFull = Math.max(0, capacity - bucket.tokens);
    const resetSeconds = Math.ceil(missingForFull / (refillRatePerMs * 1000));
    const retryAfterSeconds = allowed
      ? 0
      : Math.max(1, Math.ceil((safeCost - bucket.tokens) / (refillRatePerMs * 1000)));

    return {
      allowed,
      limit: capacity,
      remaining,
      resetSeconds,
      retryAfterSeconds
    };
  }

  // Compatibility alias for callers expecting allow(key, maxRequests)
  allow(key, maxRequests = this.defaultCapacity) {
    return this.consume(key, maxRequests, 1);
  }

  prune(maxIdleMs = this.windowMs * 2) {
    const cutoff = this.nowFn() - maxIdleMs;
    for (const [key, bucket] of this.buckets.entries()) {
      if (bucket.lastSeenMs < cutoff) {
        this.buckets.delete(key);
      }
    }
  }

  dispose() {
    if (this._cleanupTimer) {
      clearInterval(this._cleanupTimer);
      this._cleanupTimer = null;
    }
    this.buckets.clear();
  }
}

export function extractClientIp(req) {
  const trustProxy = String(process.env.TRUST_PROXY || 'false').toLowerCase() === 'true';
  if (trustProxy) {
    const forwarded = req.headers['x-forwarded-for'];
    if (typeof forwarded === 'string' && forwarded.trim()) {
      return forwarded.split(',')[0].trim();
    }
  }
  return req.socket?.remoteAddress || 'unknown';
}

export function createRateLimitMiddleware(limiter) {
  return function applyRateLimit(req, res, { clientId = 'anon', limitOverride } = {}) {
    const ip = extractClientIp(req);
    const bucketKey = `api:${ip}:${clientId}`;
    const result = limiter.consume(bucketKey, limitOverride);

    res.setHeader('X-RateLimit-Limit', String(result.limit));
    res.setHeader('X-RateLimit-Remaining', String(result.remaining));
    res.setHeader('X-RateLimit-Reset', String(result.resetSeconds));

    if (!result.allowed) {
      res.setHeader('Retry-After', String(result.retryAfterSeconds));
      res.writeHead(429, {
        'Content-Type': 'application/json; charset=utf-8',
        'Cache-Control': 'no-store',
        'X-Content-Type-Options': 'nosniff'
      });
      res.end(JSON.stringify({
        error: 'rate_limit_exceeded',
        retryAfterSeconds: result.retryAfterSeconds
      }));
      return false;
    }
    return true;
  };
}
