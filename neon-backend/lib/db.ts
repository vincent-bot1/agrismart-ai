import { neon, Pool } from '@neondatabase/serverless';
import { drizzle } from 'drizzle-orm/neon-http';
import * as schema from './schema.js';

export type NeonEnvStage = 'development' | 'preview' | 'production';

export function getRuntimeEnvironment(): NeonEnvStage {
  const v = (process.env.VERCEL_ENV || process.env.NODE_ENV || 'development').toLowerCase();
  if (v === 'production') return 'production';
  if (v === 'preview') return 'preview';
  return 'development';
}

function resolvePooledUrl(): string {
  const url = process.env.DATABASE_URL || process.env.POSTGRES_URL;
  if (!url) {
    throw new Error('DATABASE_URL is not configured in environment variables.');
  }
  return url;
}

function resolveUnpooledUrl(): string {
  return process.env.DATABASE_URL_UNPOOLED || process.env.POSTGRES_URL_NON_POOLING || resolvePooledUrl();
}

/**
 * Pooled serverless HTTP SQL client for low-latency Vercel API routes.
 */
export function getSql() {
  return neon(resolvePooledUrl());
}

/**
 * Typed Drizzle ORM instance bound to pooled Neon HTTP driver.
 */
export function getDb() {
  const client = neon(resolvePooledUrl());
  return drizzle(client, { schema });
}

/**
 * Unpooled direct SQL client for DDL migrations and maintenance tasks.
 */
export function getUnpooledSql() {
  return neon(resolveUnpooledUrl());
}

/**
 * Transactional Pool helper (uses Neon WebSocket Pool for multi-statement ACID transactions).
 */
export async function withTransaction<T>(fn: (pool: Pool) => Promise<T>): Promise<T> {
  const pool = new Pool({ connectionString: resolvePooledUrl() });
  try {
    return await fn(pool);
  } finally {
    await pool.end().catch(() => undefined);
  }
}

export async function checkDatabaseHealth(): Promise<{
  connected: boolean;
  latencyMs: number;
  environment: NeonEnvStage;
  pooledConfigured: boolean;
  unpooledConfigured: boolean;
  serverTime?: unknown;
  error?: string;
}> {
  const started = Date.now();
  const pooledConfigured = Boolean(process.env.DATABASE_URL || process.env.POSTGRES_URL);
  const unpooledConfigured = Boolean(process.env.DATABASE_URL_UNPOOLED || process.env.POSTGRES_URL_NON_POOLING);
  try {
    const sql = getSql();
    const rows = await sql`SELECT NOW() AS server_time`;
    return {
      connected: true,
      latencyMs: Date.now() - started,
      environment: getRuntimeEnvironment(),
      pooledConfigured,
      unpooledConfigured,
      serverTime: rows[0]?.server_time,
    };
  } catch (err) {
    // Sanitize error message so credentials are never echoed
    const msg = err instanceof Error ? err.message.replace(/postgres(?:ql)?:\/\/[^\s]+/gi, '[redacted-url]') : 'Connection failed';
    return {
      connected: false,
      latencyMs: Date.now() - started,
      environment: getRuntimeEnvironment(),
      pooledConfigured,
      unpooledConfigured,
      error: msg,
    };
  }
}
