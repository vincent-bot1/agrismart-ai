import { neon } from '@neondatabase/serverless';
import { parseTriggerDelivery } from '@neon/functions/triggers';

/**
 * Neon Function: farm-alerts-scheduler
 * Trigger: schedule ("0 */6 * * *" UTC — every 6 hours)
 *
 * Checks Open-Meteo weather hazards for up to 15 farms with coordinates,
 * flags overdue farm tasks, surfaces upcoming livestock vaccinations,
 * and logs idempotent runs in `cron_job_runs`.
 */

type DeliveryEnvelope = {
  type?: string;
  data?: Record<string, unknown>;
  ok?: boolean;
  value?: { type?: string; data?: Record<string, unknown> };
  error?: unknown;
};

function json(body: Record<string, unknown>, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

function timingSafeEquals(a: string, b: string): boolean {
  if (!a || !b || a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

function isAuthorizedManualTrigger(request: Request): boolean {
  const secret = process.env.CRON_SECRET || '';
  if (!secret) return false;
  const auth = request.headers.get('authorization') || '';
  const bearer = auth.replace(/^Bearer\s+/i, '').trim();
  return timingSafeEquals(bearer, secret);
}

function buildPeriodKey(now = new Date()): string {
  // Hour-bucket UTC key: YYYY-MM-DDTHH
  return now.toISOString().slice(0, 13);
}

async function authenticateDelivery(
  request: Request
): Promise<{ ok: true; source: 'trigger' | 'manual_secret'; scheduledAt: string } | { ok: false; status: number; reason: string }> {
  if (isAuthorizedManualTrigger(request)) {
    return { ok: true, source: 'manual_secret', scheduledAt: new Date().toISOString() };
  }
  try {
    const raw = (await parseTriggerDelivery(request)) as unknown as DeliveryEnvelope;
    const envelope = raw?.value ? raw.value : raw;
    if (raw?.ok === false) {
      return { ok: false, status: 401, reason: 'Invalid trigger delivery signature or payload.' };
    }
    if (envelope?.type && envelope.type !== 'schedule') {
      return { ok: false, status: 400, reason: `Unsupported trigger type: ${envelope.type}` };
    }
    const scheduledAt = typeof envelope?.data?.scheduled_at === 'string'
      ? envelope.data.scheduled_at
      : new Date().toISOString();
    return { ok: true, source: 'trigger', scheduledAt };
  } catch {
    return { ok: false, status: 401, reason: 'Unauthorized trigger delivery.' };
  }
}

export default {
  async fetch(request: Request): Promise<Response> {
    if (request.method === 'GET') {
      return json({
        ok: true,
        function: 'farm-alerts-scheduler',
        schedule: '0 */6 * * *',
        databaseConfigured: Boolean(process.env.DATABASE_URL),
      });
    }

    if (request.method !== 'POST') {
      return json({ ok: false, error: 'Method not allowed' }, 405);
    }

    const auth = await authenticateDelivery(request);
    if (!auth.ok) {
      return json({ ok: false, error: auth.reason }, auth.status);
    }

    const dbUrl = process.env.DATABASE_URL || '';
    if (!dbUrl) {
      return json({ ok: false, error: 'DATABASE_URL is not configured.' }, 500);
    }

    const sql = neon(dbUrl);
    const jobName = 'neon_farm_alerts_6h';
    const periodKey = buildPeriodKey(new Date(auth.scheduledAt));

    const inserted = (await sql`
      INSERT INTO cron_job_runs (job_name, period_key, status, attempts)
      VALUES (${jobName}, ${periodKey}, 'running', 1)
      ON CONFLICT (job_name, period_key) DO NOTHING
      RETURNING id
    `) as Array<{ id: string }>;

    if (inserted.length === 0) {
      return json({
        ok: true,
        skipped: true,
        reason: 'already_ran_for_period',
        jobName,
        periodKey,
      });
    }

    const summary = {
      source: auth.source,
      farmsChecked: 0,
      weatherAlertsCreated: 0,
      overdueTaskAlertsCreated: 0,
      vaccinationAlertsCreated: 0,
    };

    try {
      // 1. Open-Meteo weather hazard check (up to 15 unique farm regions)
      const farms = (await sql`
        SELECT DISTINCT ON (country, region) id, owner_id, country, region, latitude, longitude
        FROM farms
        WHERE latitude IS NOT NULL AND longitude IS NOT NULL
        ORDER BY country, region, created_at DESC
        LIMIT 15
      `.catch(() => [])) as Array<Record<string, unknown>>;

      for (const farm of farms) {
        const lat = Number(farm.latitude);
        const lon = Number(farm.longitude);
        const ownerId = String(farm.owner_id || '');
        if (!ownerId || !Number.isFinite(lat) || !Number.isFinite(lon)) continue;

        const region = String(farm.region || 'Rift Valley');
        const url =
          `https://api.open-meteo.com/v1/forecast?latitude=${lat}&longitude=${lon}` +
          `&current=temperature_2m,relative_humidity_2m,precipitation,wind_speed_10m` +
          `&forecast_days=1&timezone=auto`;

        const resp = await fetch(url).catch(() => null);
        if (!resp || !resp.ok) continue;
        summary.farmsChecked += 1;

        const data = (await resp.json()) as {
          current?: {
            temperature_2m?: number;
            relative_humidity_2m?: number;
            precipitation?: number;
            wind_speed_10m?: number;
          };
        };

        const temp = Number(data.current?.temperature_2m ?? 0);
        const humidity = Number(data.current?.relative_humidity_2m ?? 0);
        const rain = Number(data.current?.precipitation ?? 0);
        const wind = Number(data.current?.wind_speed_10m ?? 0);

        const hazards: string[] = [];
        if (rain >= 15) hazards.push(`Heavy rain (${rain.toFixed(1)} mm)`);
        if (wind >= 40) hazards.push(`Strong winds (${wind.toFixed(0)} km/h)`);
        if (temp >= 34) hazards.push(`High heat (${temp.toFixed(1)} °C)`);
        if (humidity >= 88 && temp >= 16) hazards.push(`High fungal humidity (${humidity.toFixed(0)}%)`);

        if (hazards.length > 0) {
          const dedupeKey = `weather:hazard:${region.toLowerCase().replace(/\s+/g, '-')}:${periodKey}`;
          const alertRows = (await sql`
            INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, sent_at)
            VALUES (
              ${ownerId},
              'weather_alert',
              ${`Weather Advisory — ${region}`},
              ${`${hazards.join('; ')}. Inspect drainage, spraying timing, and livestock shelter.`},
              ${dedupeKey},
              'in_app',
              NOW()
            )
            ON CONFLICT (user_id, dedupe_key) DO NOTHING
            RETURNING id
          `.catch(() => [])) as Array<{ id: string }>;
          if (alertRows.length > 0) summary.weatherAlertsCreated += 1;
        }
      }

      // 2. Overdue farm task reminders
      const overdueTasks = (await sql`
        SELECT id, user_id, crop_name, title
        FROM farm_activities
        WHERE is_completed = FALSE
          AND scheduled_at < NOW()
        ORDER BY scheduled_at ASC
        LIMIT 50
      `.catch(() => [])) as Array<Record<string, unknown>>;

      for (const task of overdueTasks) {
        const userId = String(task.user_id || '');
        const taskId = String(task.id || '');
        if (!userId || !taskId) continue;
        const dedupeKey = `task:overdue:${taskId}:${periodKey.slice(0, 10)}`;
        const created = (await sql`
          INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, sent_at)
          VALUES (
            ${userId},
            'task_reminder',
            ${`Overdue Task: ${String(task.title || 'Farm Activity')}`},
            ${`Scheduled activity for ${String(task.crop_name || 'your farm')} is overdue. Mark done or reschedule in Farm Planner.`},
            ${dedupeKey},
            'in_app',
            NOW()
          )
          ON CONFLICT (user_id, dedupe_key) DO NOTHING
          RETURNING id
        `.catch(() => [])) as Array<{ id: string }>;
        if (created.length > 0) summary.overdueTaskAlertsCreated += 1;
      }

      // 3. Upcoming livestock vaccination reminders (next 48h)
      const vaccinations = (await sql`
        SELECT id, user_id, species, herd_name
        FROM farm_livestock
        WHERE next_vaccination_at IS NOT NULL
          AND next_vaccination_at <= NOW() + INTERVAL '48 hours'
          AND next_vaccination_at >= NOW() - INTERVAL '24 hours'
        LIMIT 50
      `.catch(() => [])) as Array<Record<string, unknown>>;

      for (const herd of vaccinations) {
        const userId = String(herd.user_id || '');
        const herdId = String(herd.id || '');
        if (!userId || !herdId) continue;
        const dedupeKey = `livestock:vax:${herdId}:${periodKey.slice(0, 10)}`;
        const created = (await sql`
          INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, sent_at)
          VALUES (
            ${userId},
            'livestock_alert',
            ${`Vaccination Due: ${String(herd.species || 'Livestock')}`},
            ${`Scheduled vaccination for ${String(herd.herd_name || 'your herd')} is due within 48 hours.`},
            ${dedupeKey},
            'in_app',
            NOW()
          )
          ON CONFLICT (user_id, dedupe_key) DO NOTHING
          RETURNING id
        `.catch(() => [])) as Array<{ id: string }>;
        if (created.length > 0) summary.vaccinationAlertsCreated += 1;
      }

      await sql`
        UPDATE cron_job_runs
        SET status = 'ok',
            summary_json = ${JSON.stringify(summary)}::jsonb,
            finished_at = NOW()
        WHERE job_name = ${jobName} AND period_key = ${periodKey}
      `;

      return json({ ok: true, jobName, periodKey, summary });
    } catch (error) {
      const message = error instanceof Error ? error.message.slice(0, 400) : 'Unexpected scheduler failure';
      await sql`
        UPDATE cron_job_runs
        SET status = 'failed',
            error_message = ${message},
            summary_json = ${JSON.stringify(summary)}::jsonb,
            finished_at = NOW()
        WHERE job_name = ${jobName} AND period_key = ${periodKey}
      `.catch(() => undefined);
      return json({ ok: false, error: message, jobName, periodKey }, 500);
    }
  },
};
