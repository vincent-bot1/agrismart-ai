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
    const [
      countsRows,
      users,
      cronRuns,
      auditLogs,
      providers,
      countryCoverage,
      notificationDeliveries,
      cropHealthReports,
      livestockHealthReports,
      pendingDiseaseKnowledge,
      pendingPestKnowledge,
      expertReviews,
      healthFeedback,
      repeatedAiFailures,
      mktListingsQueue,
      mktSupplierApps,
      mktReports,
      mktPendingPrices,
      mktStatsRows,
      academyStatsRows,
    ] = await Promise.all([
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
          (SELECT COUNT(*)::int FROM weather_alerts WHERE is_active = TRUE) AS active_weather_alerts,
          (SELECT COUNT(*)::int FROM crop_health_reports) AS crop_health_reports_count,
          (SELECT COUNT(*)::int FROM livestock_health_reports) AS livestock_health_reports_count,
          (SELECT COUNT(*)::int FROM agricultural_expert_reviews WHERE status = 'pending') AS pending_expert_reviews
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
      sql`
        SELECT id, user_id, crop_name, growth_stage, possible_causes_json, assessment_source, status, expert_review_notes, created_at
        FROM crop_health_reports
        ORDER BY created_at DESC
        LIMIT 30
      `.catch(() => []),
      sql`
        SELECT id, user_id, species, animal_or_group_label, urgency_category, assessment_source, status, expert_review_notes, created_at
        FROM livestock_health_reports
        ORDER BY created_at DESC
        LIMIT 30
      `.catch(() => []),
      sql`
        SELECT id, slug, problem_name AS title, category, reference_sources, verification_status, last_reviewed_date, 'disease' AS kind
        FROM crop_disease_knowledge
        ORDER BY CASE WHEN verification_status = 'pending_review' THEN 0 ELSE 1 END, created_at DESC
        LIMIT 40
      `.catch(() => []),
      sql`
        SELECT id, slug, pest_name AS title, category, reference_sources, verification_status, last_reviewed_date, 'pest' AS kind
        FROM crop_pest_knowledge
        ORDER BY CASE WHEN verification_status = 'pending_review' THEN 0 ELSE 1 END, created_at DESC
        LIMIT 40
      `.catch(() => []),
      sql`
        SELECT id, target_type, target_id, requested_by_user_id, status, reviewer_notes, created_at
        FROM agricultural_expert_reviews
        ORDER BY CASE WHEN status = 'pending' THEN 0 ELSE 1 END, created_at DESC
        LIMIT 40
      `.catch(() => []),
      sql`
        SELECT id, user_id, target_type, target_id, rating, helpful, reported_failure, feedback_notes, created_at
        FROM health_assessment_feedback
        ORDER BY created_at DESC
        LIMIT 30
      `.catch(() => []),
      sql`
        SELECT action, COUNT(*)::int AS fail_count
        FROM audit_logs
        WHERE action LIKE '%failed%' AND created_at >= NOW() - INTERVAL '7 days'
        GROUP BY action
        ORDER BY 2 DESC
      `.catch(() => []),
      sql`
        SELECT id, seller_id, seller_display_name, title, category, asking_price, currency, country, region, moderation_status, verification_status, created_at
        FROM marketplace_listings
        ORDER BY CASE WHEN moderation_status = 'pending_review' THEN 0 ELSE 1 END, created_at DESC
        LIMIT 40
      `.catch(() => []),
      sql`
        SELECT svr.id, svr.supplier_id, svr.user_id, sp.business_name, sp.country, sp.region, svr.business_registration_ref, svr.supporting_notes, svr.status, svr.created_at
        FROM supplier_verification_requests svr
        JOIN supplier_profiles sp ON sp.id = svr.supplier_id
        ORDER BY CASE WHEN svr.status = 'Pending review' THEN 0 ELSE 1 END, svr.created_at DESC
        LIMIT 40
      `.catch(() => []),
      sql`
        SELECT id, reporter_id, target_type, target_id, reason, details, status, created_at
        FROM marketplace_reports
        ORDER BY CASE WHEN status = 'Pending review' THEN 0 ELSE 1 END, created_at DESC
        LIMIT 40
      `.catch(() => []),
      sql`
        SELECT id, product, country, region, market_name, wholesale_price, retail_price, currency, unit, observed_date, verification_status
        FROM market_price_records
        ORDER BY CASE WHEN verification_status = 'community_submitted_unverified' THEN 0 ELSE 1 END, created_at DESC
        LIMIT 40
      `.catch(() => []),
      sql`
        SELECT
          (SELECT COUNT(*)::int FROM marketplace_listings WHERE moderation_status = 'approved') AS approved_listings,
          (SELECT COUNT(*)::int FROM marketplace_listings WHERE moderation_status = 'pending_review') AS pending_listings,
          (SELECT COUNT(*)::int FROM buyer_requirements WHERE status = 'Open') AS open_buyer_requests,
          (SELECT COUNT(*)::int FROM supplier_profiles WHERE verification_status = 'Verified') AS verified_suppliers,
          (SELECT COUNT(*)::int FROM marketplace_orders) AS total_orders
      `.catch(() => []),
      sql`
        SELECT
          (SELECT COUNT(*)::int FROM academy_courses WHERE publication_status = 'Published') AS published_courses,
          (SELECT COUNT(*)::int FROM academy_lessons WHERE publication_status IN ('Draft', 'Pending review')) AS pending_lessons,
          (SELECT COUNT(*)::int FROM academy_enrollments) AS enrollments,
          (SELECT COUNT(*)::int FROM academy_certificates WHERE status = 'issued') AS certificates_issued,
          (SELECT COUNT(*)::int FROM academy_discussions WHERE report_count > 0 AND is_hidden = FALSE) AS flagged_discussions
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
      cropHealthReports,
      livestockHealthReports,
      pendingHealthKnowledge: [...pendingDiseaseKnowledge, ...pendingPestKnowledge],
      expertReviews,
      healthFeedback,
      repeatedAiFailures,
      marketplaceStats: mktStatsRows[0] || {},
      marketplaceListingsQueue: mktListingsQueue,
      supplierApplications: mktSupplierApps,
      marketplaceReports: mktReports,
      marketplacePendingPrices: mktPendingPrices,
      academyStats: academyStatsRows[0] || {},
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

    if (action === 'review_health_report') {
      const targetType = d.targetType === 'livestock_health_report' ? 'livestock_health_report' : 'crop_health_report';
      const id = clampString(d.id, 64);
      const reviewNotes = clampString(d.reviewerNotes, 1000, 'Reviewed by agricultural specialist');
      if (!id) return res.status(400).json({ error: 'Report id is required.' });
      if (targetType === 'livestock_health_report') {
        await sql`
          UPDATE livestock_health_reports
          SET assessment_source = 'expert_reviewed',
              expert_review_notes = ${reviewNotes},
              status = ${d.status === 'resolved' ? 'resolved' : 'under_observation'},
              updated_at = NOW()
          WHERE id = ${id}::uuid
        `;
      } else {
        await sql`
          UPDATE crop_health_reports
          SET assessment_source = 'expert_reviewed',
              expert_review_notes = ${reviewNotes},
              status = ${d.status === 'resolved' ? 'resolved' : 'under_observation'},
              updated_at = NOW()
          WHERE id = ${id}::uuid
        `;
      }
      await sql`
        UPDATE agricultural_expert_reviews
        SET status = 'completed', assigned_reviewer_id = ${auth.userId}, reviewer_notes = ${reviewNotes}, reviewed_at = NOW()
        WHERE target_id = ${id} AND target_type = ${targetType}
      `.catch(() => undefined);
      await recordAuditLog({
        actorUserId: auth.userId,
        actorRole: auth.role,
        action: 'admin_review_health_report',
        resourceTable: targetType,
        resourceId: id,
        ipAddress: ip,
      });
      return res.status(200).json({ ok: true });
    }

    if (action === 'verify_health_knowledge') {
      const kind = d.kind === 'pest' ? 'pest' : 'disease';
      const id = clampString(d.id, 64);
      const decision = d.verificationStatus === 'approved' ? 'approved' : d.verificationStatus === 'rejected' ? 'rejected' : 'pending_review';
      if (!id) return res.status(400).json({ error: 'Article id is required.' });
      const today = new Date().toISOString().slice(0, 10);
      if (kind === 'pest') {
        await sql`
          UPDATE crop_pest_knowledge
          SET verification_status = ${decision}, last_reviewed_date = ${today}, reviewed_by = ${auth.email || auth.userId}, updated_at = NOW()
          WHERE id = ${id}::uuid
        `;
      } else {
        await sql`
          UPDATE crop_disease_knowledge
          SET verification_status = ${decision}, last_reviewed_date = ${today}, reviewed_by = ${auth.email || auth.userId}, updated_at = NOW()
          WHERE id = ${id}::uuid
        `;
      }
      await recordAuditLog({
        actorUserId: auth.userId,
        actorRole: auth.role,
        action: 'admin_verify_health_knowledge',
        resourceTable: kind === 'pest' ? 'crop_pest_knowledge' : 'crop_disease_knowledge',
        resourceId: id,
        ipAddress: ip,
        metadata: { decision },
      });
      return res.status(200).json({ ok: true, decision });
    }

    if (action === 'resolve_expert_review') {
      const id = clampString(d.id, 64);
      const status = clampString(d.status, 30, 'completed');
      const notes = clampString(d.reviewerNotes, 800, '');
      if (!id) return res.status(400).json({ error: 'Review id is required.' });
      await sql`
        UPDATE agricultural_expert_reviews
        SET status = ${status}, assigned_reviewer_id = ${auth.userId}, reviewer_notes = ${notes}, reviewed_at = NOW()
        WHERE id = ${id}::uuid
      `;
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

    if (action === 'moderate_marketplace_listing') {
      if (!hasRole(auth, ['administrator', 'content_editor'])) {
        return res.status(403).json({ error: 'Only administrators or editors may moderate listings.' });
      }
      const id = clampString(d.id, 64);
      const decision = ['approved', 'rejected', 'suspended'].includes(String(d.decision || ''))
        ? String(d.decision)
        : 'approved';
      const verStatus = decision === 'approved' && d.verifyListing === true ? 'Verified' : decision === 'rejected' ? 'Rejected' : decision === 'suspended' ? 'Suspended' : 'Unverified';
      const reason = clampString(d.reason, 400);
      if (!id) return res.status(400).json({ error: 'Listing id required.' });

      const rows = await sql`
        UPDATE marketplace_listings
        SET moderation_status = ${decision}, verification_status = ${verStatus}, updated_at = NOW()
        WHERE id = ${id}::uuid
        RETURNING seller_id, title
      `;
      if (rows.length > 0) {
        const l = rows[0] as Record<string, unknown>;
        await sql`
          INSERT INTO marketplace_moderation_logs (admin_user_id, action, target_table, target_id, decision, reason)
          VALUES (${auth.userId}, 'moderate_listing', 'marketplace_listings', ${id}, ${decision}, ${reason})
        `;
        await sql`
          INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, delivery_status, sent_at)
          VALUES (
            ${String(l.seller_id)}, 'marketplace_moderation',
            ${`Listing ${decision}: ${String(l.title || '')}`},
            ${reason || `Your marketplace listing status is now ${decision}.`},
            ${`mkt:mod:${id}:${decision}`}, 'in_app', 'sent', NOW()
          )
          ON CONFLICT (user_id, dedupe_key) DO NOTHING
        `.catch(() => undefined);
      }
      return res.status(200).json({ ok: true, decision });
    }

    if (action === 'review_supplier_application') {
      if (!hasRole(auth, ['administrator'])) {
        return res.status(403).json({ error: 'Only administrators may verify suppliers.' });
      }
      const supplierId = clampString(d.supplierId, 64);
      const decision = d.decision === 'Verified' ? 'Verified' : d.decision === 'Rejected' ? 'Rejected' : 'Suspended';
      const notes = clampString(d.notes, 400);
      if (!supplierId) return res.status(400).json({ error: 'supplierId required.' });

      const supRows = await sql`
        UPDATE supplier_profiles
        SET verification_status = ${decision}, verified_by = ${auth.userId}, updated_at = NOW()
        WHERE id = ${supplierId}::uuid
        RETURNING user_id, business_name
      `;
      await sql`
        UPDATE supplier_verification_requests
        SET status = ${decision === 'Suspended' ? 'Rejected' : decision}, reviewed_by = ${auth.userId}, review_notes = ${notes}, reviewed_at = NOW()
        WHERE supplier_id = ${supplierId}::uuid
      `;
      if (supRows.length > 0) {
        const s = supRows[0] as Record<string, unknown>;
        await sql`
          INSERT INTO marketplace_moderation_logs (admin_user_id, action, target_table, target_id, decision, reason)
          VALUES (${auth.userId}, 'review_supplier', 'supplier_profiles', ${supplierId}, ${decision}, ${notes})
        `;
        await sql`
          INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, delivery_status, sent_at)
          VALUES (
            ${String(s.user_id)}, 'supplier_verification',
            ${`Supplier Application: ${decision}`},
            ${`${String(s.business_name)} verification status updated to ${decision}. ${notes}`},
            ${`mkt:sup:${supplierId}:${decision}`}, 'in_app', 'sent', NOW()
          )
          ON CONFLICT (user_id, dedupe_key) DO NOTHING
        `.catch(() => undefined);
      }
      return res.status(200).json({ ok: true, decision });
    }

    if (action === 'verify_marketplace_profile') {
      if (!hasRole(auth, ['administrator'])) {
        return res.status(403).json({ error: 'Only administrators may verify marketplace profiles.' });
      }
      const userId = clampString(d.userId, 120);
      const status = ['Verified', 'Rejected', 'Suspended', 'Pending review', 'Unverified'].includes(String(d.verificationStatus || ''))
        ? String(d.verificationStatus)
        : 'Verified';
      if (!userId) return res.status(400).json({ error: 'userId required.' });
      await sql`
        UPDATE marketplace_profiles
        SET verification_status = ${status}, verified_by = ${auth.userId}, verified_at = NOW(), updated_at = NOW()
        WHERE user_id = ${userId}
      `;
      await sql`
        INSERT INTO marketplace_moderation_logs (admin_user_id, action, target_table, target_id, decision, reason)
        VALUES (${auth.userId}, 'verify_profile', 'marketplace_profiles', ${userId}, ${status}, ${clampString(d.reason, 300)})
      `;
      return res.status(200).json({ ok: true, status });
    }

    if (action === 'resolve_marketplace_report') {
      if (!hasRole(auth, ['administrator', 'content_editor'])) {
        return res.status(403).json({ error: 'Admin or editor role required.' });
      }
      const reportId = clampString(d.reportId, 64);
      const status = ['Resolved', 'Dismissed', 'Under investigation'].includes(String(d.status || '')) ? String(d.status) : 'Resolved';
      const notes = clampString(d.resolutionNotes, 400);
      if (!reportId) return res.status(400).json({ error: 'reportId required.' });
      await sql`
        UPDATE marketplace_reports
        SET status = ${status}, resolution_notes = ${notes}, resolved_by = ${auth.userId}, resolved_at = NOW()
        WHERE id = ${reportId}::uuid
      `;
      await sql`
        INSERT INTO marketplace_moderation_logs (admin_user_id, action, target_table, target_id, decision, reason)
        VALUES (${auth.userId}, 'resolve_report', 'marketplace_reports', ${reportId}, ${status}, ${notes})
      `;
      return res.status(200).json({ ok: true, status });
    }

    if (action === 'moderate_market_price_record') {
      if (!hasRole(auth, ['administrator', 'content_editor'])) {
        return res.status(403).json({ error: 'Admin or editor role required.' });
      }
      const recordId = clampString(d.recordId, 64);
      const status = d.decision === 'verified_provider' ? 'verified_provider' : 'rejected';
      if (!recordId) return res.status(400).json({ error: 'recordId required.' });
      await sql`
        UPDATE market_price_records
        SET verification_status = ${status},
            source_label = ${status === 'verified_provider' ? 'Reviewed & Approved Observation' : 'Rejected Submission'}
        WHERE id = ${recordId}::uuid
      `;
      await sql`
        INSERT INTO marketplace_moderation_logs (admin_user_id, action, target_table, target_id, decision, reason)
        VALUES (${auth.userId}, 'moderate_price_record', 'market_price_records', ${recordId}, ${status}, '')
      `;
      return res.status(200).json({ ok: true, status });
    }

    return res.status(400).json({ error: `Unsupported admin action: ${action}` });
  }

  return res.status(405).json({ error: 'Method not allowed' });
}
