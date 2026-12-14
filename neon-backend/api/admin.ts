import type { VercelRequest, VercelResponse } from '@vercel/node';
import { getSql } from '../lib/db.js';
import { executeScheduledJob } from './cron.js';
import {
  type AppRole,
  clampString,
  getClientIp,
  hasRole,
  recordAuditLog,
  resolveAuthContext,
} from '../lib/security.js';

const VALID_ROLES = new Set<AppRole>([
  'farmer',
  'agricultural_expert',
  'content_editor',
  'administrator',
]);

export default async function handler(req: VercelRequest, res: VercelResponse) {
  const auth = await resolveAuthContext(req);
  if (!auth) {
    return res.status(401).json({ error: 'Authentication required' });
  }
  if (!hasRole(auth, ['administrator', 'content_editor', 'agricultural_expert'])) {
    return res.status(403).json({
      error: 'Forbidden: administrator, content_editor, or agricultural_expert role required.',
    });
  }

  const sql = getSql();
  const ip = getClientIp(req);

  if (req.method === 'GET') {
    const [countsRows, users, cronRuns, auditLogs, providers, countryCoverage, notificationDeliveries] = await Promise.all([
      sql`
        SELECT
          (SELECT COUNT(*)::int FROM users_rbac) AS total_users,
          (SELECT COUNT(*)::int FROM users_rbac WHERE account_status = 'active') AS active_farmers,
          (SELECT COUNT(*)::int FROM farms) AS total_farms,
          (SELECT COUNT(*)::int FROM farm_crops WHERE status = 'Active') AS active_crops,
          (SELECT COUNT(*)::int FROM farm_livestock) AS livestock_groups,
          (SELECT COALESCE(SUM(head_count), 0)::int FROM farm_livestock) AS livestock_heads,
          (SELECT COUNT(*)::int FROM knowledge_articles) AS knowledge_articles,
          (SELECT COUNT(*)::int FROM knowledge_articles WHERE last_reviewed_date < TO_CHAR(NOW() - INTERVAL '180 days', 'YYYY-MM-DD')) AS stale_articles,
          (SELECT COUNT(*)::int FROM audit_logs WHERE action LIKE 'ai_%' AND created_at >= NOW() - INTERVAL '30 days') AS ai_requests_30d,
          (SELECT COUNT(*)::int FROM cron_job_runs WHERE status = 'failed' AND started_at >= NOW() - INTERVAL '24 hours') AS failed_ops_24h,
          (SELECT COALESCE(SUM(size_bytes), 0)::bigint FROM stored_files WHERE deleted_at IS NULL) AS storage_bytes,
          (SELECT COUNT(*)::int FROM stored_files WHERE deleted_at IS NULL) AS stored_files_count,
          (SELECT COUNT(*)::int FROM community_posts) AS community_posts,
          (SELECT COUNT(*)::int FROM market_prices) AS market_entries,
          (SELECT COUNT(*)::int FROM weather_alerts WHERE is_active = TRUE) AS active_weather_alerts
      `,
      sql`
        SELECT user_id, email, full_name, role, email_verified, expert_verified, account_status, created_at
        FROM users_rbac
        ORDER BY created_at DESC
        LIMIT 50
      `,
      sql`
        SELECT id, job_name, period_key, status, attempts, summary_json, error_message, started_at, finished_at
        FROM cron_job_runs
        ORDER BY started_at DESC
        LIMIT 20
      `,
      sql`
        SELECT id, actor_user_id, actor_role, action, resource_table, resource_id, created_at
        FROM audit_logs
        ORDER BY created_at DESC
        LIMIT 30
      `,
      sql`
        SELECT provider_key, display_name, category, enabled, requires_secret, env_key, last_sync_at, last_status, freshness_minutes
        FROM data_providers
        ORDER BY category ASC, provider_key ASC
      `.catch(() => []),
      sql`
        SELECT COALESCE(NULLIF(country, ''), 'Unspecified') AS country, COUNT(*)::int AS farms_count
        FROM farms
        GROUP BY 1
        ORDER BY 2 DESC
        LIMIT 30
      `.catch(() => []),
      sql`
        SELECT delivery_status, COUNT(*)::int AS total
        FROM notifications
        WHERE sent_at >= NOW() - INTERVAL '30 days'
        GROUP BY 1
      `.catch(() => []),
    ]);

    const missingCredentials: Array<{ key: string; purpose: string }> = [];
    if (!process.env.DATABASE_URL) missingCredentials.push({ key: 'DATABASE_URL', purpose: 'Neon Postgres pooled query connection' });
    if (!process.env.GEMINI_API_KEY && !process.env.NEON_AI_GATEWAY_TOKEN) {
      missingCredentials.push({ key: 'GEMINI_API_KEY', purpose: 'Google Gemini AI intelligence & risk synthesis' });
    }
    if (!process.env.CRON_SECRET) missingCredentials.push({ key: 'CRON_SECRET', purpose: 'Vercel Cron job authorization' });
    if (!process.env.RESEND_API_KEY) missingCredentials.push({ key: 'RESEND_API_KEY', purpose: 'Optional email alert delivery' });
    if (!process.env.BETTER_AUTH_SECRET && !process.env.NEON_AUTH_COOKIE_SECRET) {
      missingCredentials.push({ key: 'BETTER_AUTH_SECRET', purpose: 'Stable session token signing' });
    }
    if (!process.env.AWS_ACCESS_KEY_ID || !process.env.AWS_SECRET_ACCESS_KEY) {
      missingCredentials.push({ key: 'AWS_ACCESS_KEY_ID / AWS_SECRET_ACCESS_KEY', purpose: 'Object storage for crop photos & reports' });
    }

    return res.status(200).json({
      metrics: countsRows[0] || {},
      users,
      cronRuns,
      auditLogs,
      providers,
      countryCoverage,
      notificationDeliveries,
      missingCredentials,
      viewerRole: auth.role,
    });
  }

  if (req.method === 'POST' || req.method === 'PATCH') {
    const d = (req.body || {}) as Record<string, unknown>;
    const action = clampString(d.action, 50);

    if (action === 'update_user_role') {
      if (!hasRole(auth, ['administrator'])) {
        return res.status(403).json({ error: 'Only administrators may update user roles.' });
      }
      const targetUserId = clampString(d.userId, 120);
      const nextRole = clampString(d.role, 40) as AppRole;
      const expertVerified = Boolean(d.expertVerified ?? false);
      const accountStatus = clampString(d.accountStatus, 30, 'active');

      if (!targetUserId || !VALID_ROLES.has(nextRole)) {
        return res.status(400).json({ error: 'Valid userId and role are required.' });
      }

      await sql`
        UPDATE users_rbac
        SET role = ${nextRole},
            expert_verified = ${expertVerified},
            account_status = ${accountStatus === 'suspended' ? 'suspended' : 'active'},
            updated_at = NOW()
        WHERE user_id = ${targetUserId}
      `;
      await recordAuditLog({
        actorUserId: auth.userId,
        actorRole: auth.role,
        action: 'admin_update_role',
        resourceTable: 'users_rbac',
        resourceId: targetUserId,
        ipAddress: ip,
        metadata: { nextRole, expertVerified, accountStatus },
      });
      return res.status(200).json({ ok: true });
    }

    if (action === 'toggle_provider') {
      if (!hasRole(auth, ['administrator'])) {
        return res.status(403).json({ error: 'Only administrators may toggle data providers.' });
      }
      const providerKey = clampString(d.providerKey, 60);
      const enabled = Boolean(d.enabled);
      if (!providerKey) return res.status(400).json({ error: 'providerKey is required.' });
      await sql`
        UPDATE data_providers
        SET enabled = ${enabled}, updated_at = NOW()
        WHERE provider_key = ${providerKey}
      `;
      await recordAuditLog({
        actorUserId: auth.userId,
        actorRole: auth.role,
        action: 'admin_toggle_provider',
        resourceTable: 'data_providers',
        resourceId: providerKey,
        ipAddress: ip,
        metadata: { enabled },
      });
      return res.status(200).json({ ok: true, providerKey, enabled });
    }

    if (action === 'verify_market') {
      const id = clampString(d.id, 64);
      const status = clampString(d.verificationStatus, 40, 'verified');
      if (!id) return res.status(400).json({ error: 'Market entry id is required.' });
      await sql`
        UPDATE market_prices
        SET verification_status = ${status}
        WHERE id = ${id}::uuid
      `;
      await recordAuditLog({
        actorUserId: auth.userId,
        actorRole: auth.role,
        action: 'admin_verify_market',
        resourceTable: 'market_prices',
        resourceId: id,
        ipAddress: ip,
      });
      return res.status(200).json({ ok: true });
    }

    if (action === 'trigger_cron') {
      if (!hasRole(auth, ['administrator'])) {
        return res.status(403).json({ error: 'Only administrators may trigger scheduled jobs.' });
      }
      const rawJob = clampString(d.job, 20, 'daily');
      const job: 'daily' | 'weekly' | 'monthly' | 'weather' =
        rawJob === 'weekly' || rawJob === 'monthly' || rawJob === 'weather' ? rawJob : 'daily';
      const result = await executeScheduledJob(job, true);
      await recordAuditLog({
        actorUserId: auth.userId,
        actorRole: auth.role,
        action: 'admin_trigger_cron',
        resourceTable: 'cron_job_runs',
        resourceId: job,
        ipAddress: ip,
      });
      return res.status(200).json({ ok: true, result });
    }

    return res.status(400).json({ error: `Unsupported admin action: ${action}` });
  }

  return res.status(405).json({ error: 'Method not allowed' });
}
