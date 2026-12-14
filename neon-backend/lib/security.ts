import type { VercelRequest } from '@vercel/node';
import { getSql } from './db.js';
import { resolveAuthSession } from './neonClients.js';

export type AppRole = 'farmer' | 'agricultural_expert' | 'content_editor' | 'administrator';

const ROLE_PRIORITY: Record<AppRole, number> = {
  farmer: 1,
  agricultural_expert: 2,
  content_editor: 3,
  administrator: 4,
};

export interface AuthContext {
  userId: string;
  email: string;
  role: AppRole;
  expertVerified: boolean;
  emailVerified: boolean;
}

export function clampString(input: unknown, maxLen = 500, fallback = ''): string {
  if (typeof input !== 'string') return fallback;
  return input.trim().slice(0, maxLen);
}

export function sanitizeEmail(input: unknown): string {
  if (typeof input !== 'string') return '';
  return input.trim().toLowerCase().slice(0, 180);
}

export function isValidEmail(email: string): boolean {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);
}

export function toPositiveNumber(input: unknown, fallback = 0, max = 1_000_000_000): number {
  const num = Number(input);
  if (!Number.isFinite(num) || num < 0) return fallback;
  return Math.min(num, max);
}

export function getClientIp(req: VercelRequest): string {
  const fwd = req.headers['x-forwarded-for'];
  if (typeof fwd === 'string') return fwd.split(',')[0].trim().slice(0, 64);
  if (Array.isArray(fwd) && fwd[0]) return fwd[0].trim().slice(0, 64);
  return 'unknown';
}

export async function resolveAuthContext(req: VercelRequest): Promise<AuthContext | null> {
  const session = await resolveAuthSession(req.headers.authorization);
  if (!session) return null;

  const sql = getSql();
  const rows = await sql`
    SELECT user_id, email, role, expert_verified, email_verified, account_status
    FROM users_rbac
    WHERE user_id = ${session.userId}
    LIMIT 1
  `.catch(() => []);

  if (rows.length > 0) {
    const r = rows[0] as Record<string, unknown>;
    if (String(r.account_status || 'active') === 'suspended') {
      return null;
    }
    const rawRole = String(r.role || 'farmer') as AppRole;
    const role: AppRole = ROLE_PRIORITY[rawRole] ? rawRole : 'farmer';
    return {
      userId: session.userId,
      email: String(r.email || session.email || ''),
      role,
      expertVerified: Boolean(r.expert_verified),
      emailVerified: Boolean(r.email_verified),
    };
  }

  // First-time user always enters strictly as least-privilege 'farmer'
  await sql`
    INSERT INTO users_rbac (user_id, email, full_name, role)
    VALUES (${session.userId}, ${session.email || ''}, 'Farmer', 'farmer')
    ON CONFLICT (user_id) DO NOTHING
  `.catch(() => undefined);

  return {
    userId: session.userId,
    email: session.email || '',
    role: 'farmer',
    expertVerified: false,
    emailVerified: false,
  };
}

export function hasRole(ctx: AuthContext, allowed: AppRole[]): boolean {
  return allowed.includes(ctx.role);
}

/**
 * Serverless PostgreSQL sliding-window rate limiter.
 */
export async function checkRateLimit(
  rateKey: string,
  maxRequests: number,
  windowSeconds = 60
): Promise<{ allowed: boolean; remaining: number }> {
  try {
    const sql = getSql();
    const bucket = Math.floor(Date.now() / (windowSeconds * 1000));
    const scopedKey = `${rateKey}:${bucket}`;
    const rows = await sql`
      INSERT INTO rate_limits (rate_key, window_start, request_count)
      VALUES (${scopedKey}, NOW(), 1)
      ON CONFLICT (rate_key) DO UPDATE
        SET request_count = rate_limits.request_count + 1
      RETURNING request_count
    `;
    const count = Number((rows[0] as Record<string, unknown>)?.request_count || 1);
    return {
      allowed: count <= maxRequests,
      remaining: Math.max(0, maxRequests - count),
    };
  } catch {
    return { allowed: true, remaining: maxRequests };
  }
}

export async function recordAuditLog(params: {
  actorUserId: string;
  actorRole: string;
  action: string;
  resourceTable: string;
  resourceId?: string;
  ipAddress?: string;
  metadata?: Record<string, unknown>;
}) {
  try {
    const sql = getSql();
    await sql`
      INSERT INTO audit_logs (
        actor_user_id, actor_role, action, resource_table, resource_id, ip_address, metadata_json
      ) VALUES (
        ${params.actorUserId},
        ${params.actorRole},
        ${params.action},
        ${params.resourceTable},
        ${params.resourceId || ''},
        ${params.ipAddress || ''},
        ${JSON.stringify(params.metadata || {})}::jsonb
      )
    `;
  } catch {
    // Non-blocking audit insert
  }
}

export async function assertFarmMembership(
  userId: string,
  farmId: string | null | undefined,
  allowedRoles: Array<'owner' | 'manager' | 'worker' | 'viewer'> = ['owner', 'manager', 'worker', 'viewer']
): Promise<boolean> {
  if (!farmId) return true; // Personal records without shared farmId belong to userId directly
  const sql = getSql();
  const owned = await sql`
    SELECT id FROM farms WHERE id = ${farmId}::uuid AND owner_id = ${userId} LIMIT 1
  `.catch(() => []);
  if (owned.length > 0) return true;

  const member = await sql`
    SELECT member_role FROM farm_members
    WHERE farm_id = ${farmId}::uuid AND member_user_id = ${userId}
    LIMIT 1
  `.catch(() => []);
  if (member.length === 0) return false;
  const role = String((member[0] as Record<string, unknown>)?.member_role || 'viewer') as 'owner' | 'manager' | 'worker' | 'viewer';
  return allowedRoles.includes(role);
}
