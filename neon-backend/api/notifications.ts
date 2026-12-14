import type { VercelRequest, VercelResponse } from '@vercel/node';
import { getSql } from '../lib/db.js';
import {
  checkRateLimit,
  clampString,
  getClientIp,
  recordAuditLog,
  resolveAuthContext,
  toPositiveNumber,
} from '../lib/security.js';

async function sendOptionalEmail(toEmail: string, title: string, message: string): Promise<boolean> {
  const apiKey = process.env.RESEND_API_KEY;
  if (!apiKey || !toEmail) return false;
  const from = process.env.EMAIL_FROM || 'AgriSmart AI <alerts@agrismart.local>';
  try {
    const resp = await fetch('https://api.resend.com/emails', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${apiKey}`,
      },
      body: JSON.stringify({
        from,
        to: [toEmail],
        subject: title,
        text: message,
      }),
    });
    return resp.ok;
  } catch {
    return false;
  }
}

export default async function handler(req: VercelRequest, res: VercelResponse) {
  const auth = await resolveAuthContext(req);
  if (!auth) {
    return res.status(401).json({ error: 'Authentication required' });
  }

  const ip = getClientIp(req);
  const rl = await checkRateLimit(`notif:${auth.userId}`, 60, 60);
  if (!rl.allowed) {
    return res.status(429).json({ error: 'Rate limit exceeded.' });
  }

  const sql = getSql();
  const uid = auth.userId;

  if (req.method === 'GET') {
    const [items, unreadRows, prefsRows] = await Promise.all([
      sql`
        SELECT id, category, title, message, is_read, dedupe_key, channel, scheduled_for, sent_at, created_at
        FROM notifications
        WHERE user_id = ${uid}
        ORDER BY created_at DESC
        LIMIT 60
      `,
      sql`SELECT COUNT(*)::int AS cnt FROM notifications WHERE user_id = ${uid} AND is_read = FALSE`,
      sql`
        SELECT in_app_enabled, email_enabled, push_enabled, weather_alerts_enabled, reminder_hours_before
        FROM notification_preferences
        WHERE user_id = ${uid}
        LIMIT 1
      `,
    ]);

    const prefs = (prefsRows[0] || {
      in_app_enabled: true,
      email_enabled: false,
      push_enabled: true,
      weather_alerts_enabled: true,
      reminder_hours_before: 24,
    }) as Record<string, unknown>;

    return res.status(200).json({
      notifications: items,
      unreadCount: Number((unreadRows[0] as Record<string, unknown>)?.cnt || 0),
      preferences: prefs,
    });
  }

  if (req.method === 'POST') {
    const d = (req.body || {}) as Record<string, unknown>;
    const category = clampString(d.category, 60, 'general');
    const title = clampString(d.title, 180);
    const message = clampString(d.message, 1500);
    const dedupeKey = clampString(d.dedupeKey, 160, `${category}:${Date.now()}`);
    if (!title || !message) {
      return res.status(400).json({ error: 'Notification title and message are required.' });
    }

    const prefsRows = await sql`
      SELECT email_enabled FROM notification_preferences WHERE user_id = ${uid} LIMIT 1
    `.catch(() => []);
    const emailEnabled = Boolean((prefsRows[0] as Record<string, unknown>)?.email_enabled);

    const inserted = await sql`
      INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, sent_at)
      VALUES (${uid}, ${category}, ${title}, ${message}, ${dedupeKey}, 'in_app', NOW())
      ON CONFLICT (user_id, dedupe_key) DO NOTHING
      RETURNING id
    `;

    let emailDispatched = false;
    if (inserted.length > 0 && emailEnabled && auth.email) {
      emailDispatched = await sendOptionalEmail(auth.email, title, message);
    }

    return res.status(200).json({
      ok: true,
      created: inserted.length > 0,
      emailDispatched,
    });
  }

  if (req.method === 'PATCH') {
    const d = (req.body || {}) as Record<string, unknown>;
    const action = clampString(d.action, 40, 'mark_read');

    if (action === 'mark_all_read') {
      await sql`UPDATE notifications SET is_read = TRUE WHERE user_id = ${uid} AND is_read = FALSE`;
      return res.status(200).json({ ok: true });
    }

    if (action === 'mark_read') {
      const id = clampString(d.id, 64);
      const isRead = Boolean(d.isRead ?? true);
      if (!id) return res.status(400).json({ error: 'Notification id is required.' });
      await sql`UPDATE notifications SET is_read = ${isRead} WHERE id = ${id}::uuid AND user_id = ${uid}`;
      return res.status(200).json({ ok: true });
    }

    if (action === 'update_preferences') {
      const inApp = Boolean(d.inAppEnabled ?? true);
      const email = Boolean(d.emailEnabled ?? false);
      const push = Boolean(d.pushEnabled ?? true);
      const weather = Boolean(d.weatherAlertsEnabled ?? true);
      const hours = Math.max(1, Math.min(168, Math.round(toPositiveNumber(d.reminderHoursBefore, 24, 168))));
      await sql`
        INSERT INTO notification_preferences (
          user_id, in_app_enabled, email_enabled, push_enabled, weather_alerts_enabled, reminder_hours_before, updated_at
        ) VALUES (${uid}, ${inApp}, ${email}, ${push}, ${weather}, ${hours}, NOW())
        ON CONFLICT (user_id) DO UPDATE SET
          in_app_enabled = EXCLUDED.in_app_enabled,
          email_enabled = EXCLUDED.email_enabled,
          push_enabled = EXCLUDED.push_enabled,
          weather_alerts_enabled = EXCLUDED.weather_alerts_enabled,
          reminder_hours_before = EXCLUDED.reminder_hours_before,
          updated_at = NOW()
      `;
      await recordAuditLog({
        actorUserId: uid,
        actorRole: auth.role,
        action: 'update_notification_preferences',
        resourceTable: 'notification_preferences',
        ipAddress: ip,
      });
      return res.status(200).json({ ok: true });
    }

    return res.status(400).json({ error: `Unsupported notification action: ${action}` });
  }

  return res.status(405).json({ error: 'Method not allowed' });
}
