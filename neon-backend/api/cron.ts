import type { VercelRequest, VercelResponse } from '@vercel/node';
import crypto from 'node:crypto';
import { getSql } from '../lib/db.js';
import { clampString, hasRole, recordAuditLog, resolveAuthContext } from '../lib/security.js';

function isAuthorizedCronSecret(req: VercelRequest): boolean {
  const secret = process.env.CRON_SECRET || '';
  if (!secret) return false;
  const authHeader = req.headers.authorization || '';
  const bearer = authHeader.replace(/^Bearer\s+/i, '').trim();
  const headerSecret = typeof req.headers['x-cron-secret'] === 'string' ? req.headers['x-cron-secret'].trim() : '';
  const candidate = bearer || headerSecret;
  if (!candidate) return false;
  const a = Buffer.from(candidate);
  const b = Buffer.from(secret);
  return a.length === b.length && crypto.timingSafeEqual(a, b);
}

function getPeriodKey(job: string, now = new Date()): string {
  const iso = now.toISOString();
  if (job === 'monthly') return iso.slice(0, 7); // YYYY-MM
  if (job === 'weather') return iso.slice(0, 13); // YYYY-MM-DDTHH
  if (job === 'weekly') {
    const d = new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate()));
    d.setUTCDate(d.getUTCDate() + 4 - (d.getUTCDay() || 7));
    const yearStart = new Date(Date.UTC(d.getUTCFullYear(), 0, 1));
    const weekNo = Math.ceil(((d.getTime() - yearStart.getTime()) / 86_400_000 + 1) / 7);
    return `${d.getUTCFullYear()}-W${String(weekNo).padStart(2, '0')}`;
  }
  return iso.slice(0, 10); // YYYY-MM-DD
}

async function dispatchOptionalResendEmails(periodKey: string): Promise<{ emailsSent: number; emailFailed: number }> {
  const resendKey = process.env.RESEND_API_KEY || '';
  if (!resendKey) return { emailsSent: 0, emailFailed: 0 };

  const sql = getSql();
  const providerRows = await sql`
    SELECT enabled FROM data_providers WHERE provider_key = 'resend_email' LIMIT 1
  `.catch(() => []);
  if (providerRows.length > 0 && providerRows[0]?.enabled === false) {
    return { emailsSent: 0, emailFailed: 0 };
  }

  const pending = await sql`
    SELECT n.id, n.title, n.message, p.email
    FROM notifications n
    JOIN profiles p ON p.user_id = n.user_id
    WHERE n.delivery_status = 'sent'
      AND n.channel = 'in_app'
      AND n.sent_at >= NOW() - INTERVAL '24 hours'
      AND COALESCE(p.email, '') <> ''
    ORDER BY n.sent_at DESC
    LIMIT 25
  `.catch(() => []);

  let emailsSent = 0;
  let emailFailed = 0;
  const fromEmail = process.env.RESEND_FROM_EMAIL || 'AgriSmart AI <alerts@agrismart.local>';

  for (const row of pending as Array<Record<string, unknown>>) {
    const toEmail = String(row.email || '');
    if (!toEmail.includes('@')) continue;
    try {
      const resp = await fetch('https://api.resend.com/emails', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${resendKey}`,
        },
        body: JSON.stringify({
          from: fromEmail,
          to: [toEmail],
          subject: `[AgriSmart AI] ${String(row.title || 'Farm Alert')}`,
          text: `${String(row.message || '')}\n\nPeriod: ${periodKey}`,
        }),
      });
      if (resp.ok) {
        emailsSent++;
        await sql`UPDATE notifications SET delivery_status = 'email_sent' WHERE id = ${Number(row.id)}`.catch(() => undefined);
      } else {
        emailFailed++;
        await sql`
          UPDATE notifications SET delivery_status = 'email_failed', retry_count = retry_count + 1 WHERE id = ${Number(row.id)}
        `.catch(() => undefined);
      }
    } catch {
      emailFailed++;
      await sql`
        UPDATE notifications SET delivery_status = 'email_failed', retry_count = retry_count + 1 WHERE id = ${Number(row.id)}
      `.catch(() => undefined);
    }
  }

  await sql`
    UPDATE data_providers
    SET last_sync_at = NOW(), last_status = ${emailFailed > 0 ? 'partial' : 'ok'}
    WHERE provider_key = 'resend_email'
  `.catch(() => undefined);

  return { emailsSent, emailFailed };
}

async function runWeatherSyncTasks(periodKey: string) {
  const sql = getSql();
  const providerRows = await sql`
    SELECT enabled FROM data_providers WHERE provider_key = 'open_meteo' LIMIT 1
  `.catch(() => []);
  if (providerRows.length > 0 && providerRows[0]?.enabled === false) {
    return { skipped: true, reason: 'open_meteo_disabled', locationsSynced: 0, alertsCreated: 0 };
  }

  const farms = await sql`
    SELECT DISTINCT ON (country, region) id, owner_id, country, region, latitude, longitude
    FROM farms
    WHERE latitude IS NOT NULL AND longitude IS NOT NULL
    ORDER BY country, region, created_at DESC
    LIMIT 25
  `.catch(() => []);

  let locationsSynced = 0;
  let alertsCreated = 0;

  for (const f of farms as Array<Record<string, unknown>>) {
    const lat = Number(f.latitude);
    const lon = Number(f.longitude);
    if (!Number.isFinite(lat) || !Number.isFinite(lon)) continue;
    const country = String(f.country || 'Kenya');
    const region = String(f.region || 'Rift Valley');
    const uid = String(f.owner_id || '');
    const farmId = String(f.id || '');

    const url =
      `https://api.open-meteo.com/v1/forecast?latitude=${lat}&longitude=${lon}` +
      `&current=temperature_2m,relative_humidity_2m,precipitation,wind_speed_10m` +
      `&daily=temperature_2m_max,temperature_2m_min,precipitation_sum,precipitation_probability_max,wind_speed_10m_max` +
      `&past_days=3&forecast_days=7&timezone=auto`;

    const resp = await fetch(url).catch(() => null);
    if (!resp || !resp.ok) continue;
    const data = (await resp.json()) as {
      daily?: {
        time?: string[];
        temperature_2m_max?: number[];
        temperature_2m_min?: number[];
        precipitation_sum?: number[];
        precipitation_probability_max?: number[];
        wind_speed_10m_max?: number[];
      };
    };

    const daily = data.daily;
    const dates = daily?.time || [];
    const maxTemps = daily?.temperature_2m_max || [];
    const minTemps = daily?.temperature_2m_min || [];
    const rainSums = daily?.precipitation_sum || [];
    const rainProbs = daily?.precipitation_probability_max || [];
    const windMax = daily?.wind_speed_10m_max || [];

    const futureRain7 = rainSums.slice(3, 10).reduce((acc, v) => acc + Number(v || 0), 0);
    const peakMax = Math.max(...maxTemps.slice(3, 10).map((v) => Number(v ?? 25)));
    const lowMin = Math.min(...minTemps.slice(3, 10).map((v) => Number(v ?? 15)));
    const peakWind = Math.max(...windMax.slice(3, 10).map((v) => Number(v ?? 10)));

    for (let i = 0; i < dates.length; i++) {
      await sql`
        INSERT INTO weather_forecasts (
          farm_id, country, region, latitude, longitude, provider_name,
          forecast_date, temp_min_c, temp_max_c, precipitation_mm, rain_probability_pct, wind_speed_max_kmh
        ) VALUES (
          ${farmId || null}::uuid, ${country}, ${region}, ${lat}, ${lon}, 'Open-Meteo',
          ${dates[i]}, ${Number(minTemps[i] ?? 15)}, ${Number(maxTemps[i] ?? 25)},
          ${Number(rainSums[i] ?? 0)}, ${Math.round(Number(rainProbs[i] ?? 0))}, ${Number(windMax[i] ?? 0)}
        )
        ON CONFLICT (country, region, forecast_date) DO UPDATE SET
          temp_min_c = EXCLUDED.temp_min_c,
          temp_max_c = EXCLUDED.temp_max_c,
          precipitation_mm = EXCLUDED.precipitation_mm,
          rain_probability_pct = EXCLUDED.rain_probability_pct,
          wind_speed_max_kmh = EXCLUDED.wind_speed_max_kmh,
          fetched_at = NOW()
      `.catch(() => undefined);
    }

    locationsSynced++;

    const detectedHazards: Array<{ type: string; severity: string; title: string; guidance: string }> = [];
    if (futureRain7 < 4 && peakMax >= 29) {
      detectedHazards.push({
        type: 'drought_dry_spell',
        severity: 'high',
        title: `Dry Spell Watch (${region})`,
        guidance: `7-day projected rainfall is only ${futureRain7.toFixed(1)} mm with highs up to ${peakMax.toFixed(0)}°C. Mulch beds and prioritize early-morning drip irrigation.`,
      });
    } else if (futureRain7 > 95) {
      detectedHazards.push({
        type: 'excess_rain_flood',
        severity: 'high',
        title: `Heavy Rain & Drainage Alert (${region})`,
        guidance: `Up to ${futureRain7.toFixed(0)} mm projected over 7 days. Clear drainage trenches and inspect foliage for fungal blight after rain.`,
      });
    }
    if (lowMin <= 3) {
      detectedHazards.push({
        type: 'frost_risk',
        severity: 'high',
        title: `Cold / Frost Advisory (${region})`,
        guidance: `Minimum forecast reaches ${lowMin.toFixed(1)}°C. Protect tender seedlings overnight with fleece or dry mulch.`,
      });
    }
    if (peakWind >= 42) {
      detectedHazards.push({
        type: 'strong_wind',
        severity: 'moderate',
        title: `Strong Wind Advisory (${region})`,
        guidance: `Peak wind gusts around ${peakWind.toFixed(0)} km/h expected. Reinforce trellises, shade nets, and postpone foliar spraying.`,
      });
    }

    for (const h of detectedHazards) {
      await sql`
        INSERT INTO weather_alerts (
          user_id, farm_id, country, region, alert_type, severity, title, guidance, uncertainty_note, is_active
        ) VALUES (
          ${uid}, ${farmId || null}::uuid, ${country}, ${region}, ${h.type}, ${h.severity},
          ${h.title}, ${h.guidance}, 'Forecast accuracy decreases beyond 5 days; verify locally.', TRUE
        )
      `.catch(() => undefined);

      const dedupe = `weather:${h.type}:${periodKey.slice(0, 10)}:${region}`.slice(0, 150);
      const ins = await sql`
        INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, delivery_status, sent_at)
        VALUES (${uid}, 'weather_alert', ${h.title}, ${h.guidance}, ${dedupe}, 'in_app', 'sent', NOW())
        ON CONFLICT (user_id, dedupe_key) DO NOTHING
        RETURNING id
      `.catch(() => []);
      if (ins.length > 0) alertsCreated++;
    }
  }

  await sql`
    UPDATE data_providers SET last_sync_at = NOW(), last_status = 'ok' WHERE provider_key = 'open_meteo'
  `.catch(() => undefined);

  return { skipped: false, locationsSynced, alertsCreated };
}

async function runDailyTasks(periodKey: string) {
  const sql = getSql();

  // 1. Due or overdue crop/farm tasks within next 48 hours -> deduplicated notifications
  const dueActivities = await sql`
    SELECT user_id, crop_name, title, category, scheduled_at
    FROM farm_activities
    WHERE is_completed = FALSE
      AND scheduled_at <= NOW() + INTERVAL '48 hours'
    LIMIT 200
  `;

  let remindersCreated = 0;
  let overdueReminders = 0;
  for (const row of dueActivities as Array<Record<string, unknown>>) {
    const uid = String(row.user_id || '');
    const title = String(row.title || '');
    const crop = String(row.crop_name || 'Farm');
    const scheduledTime = new Date(String(row.scheduled_at || '')).getTime();
    const isOverdue = Number.isFinite(scheduledTime) && scheduledTime < Date.now();
    if (isOverdue) overdueReminders++;

    const dedupe = `daily:activity:${periodKey}:${crop}:${title}`.slice(0, 150);
    const ins = await sql`
      INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, delivery_status, sent_at)
      VALUES (
        ${uid},
        'crop_reminder',
        ${`${isOverdue ? 'Overdue' : 'Due'} Task: ${crop}`},
        ${`${title} (${String(row.category || 'Task')}) ${isOverdue ? 'is past its scheduled date.' : 'is due within 48 hours.'}`},
        ${dedupe},
        'in_app',
        'sent',
        NOW()
      )
      ON CONFLICT (user_id, dedupe_key) DO NOTHING
      RETURNING id
    `.catch(() => []);
    if (ins.length > 0) remindersCreated++;
  }

  // 2. Upcoming livestock vaccinations within next 7 days
  const dueVaccines = await sql`
    SELECT user_id, species, herd_name, next_vaccination_at
    FROM farm_livestock
    WHERE next_vaccination_at IS NOT NULL
      AND next_vaccination_at <= NOW() + INTERVAL '7 days'
    LIMIT 200
  `.catch(() => []);

  let vaccineAlerts = 0;
  for (const row of dueVaccines as Array<Record<string, unknown>>) {
    const uid = String(row.user_id || '');
    const species = String(row.species || 'Livestock');
    const herd = String(row.herd_name || 'Herd');
    const dedupe = `daily:vaccine:${periodKey}:${species}:${herd}`.slice(0, 150);
    const ins = await sql`
      INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, delivery_status, sent_at)
      VALUES (
        ${uid},
        'livestock_vaccine',
        ${`Vaccination Check: ${species}`},
        ${`${herd} (${species}) has a scheduled vaccination check within 7 days.`},
        ${dedupe},
        'in_app',
        'sent',
        NOW()
      )
      ON CONFLICT (user_id, dedupe_key) DO NOTHING
      RETURNING id
    `.catch(() => []);
    if (ins.length > 0) vaccineAlerts++;
  }

  // 3. Daily seasonal scouting tip for active profiles
  const profiles = await sql`SELECT user_id, county, country, preferred_language FROM profiles LIMIT 200`;
  let tipsSent = 0;
  for (const p of profiles as Array<Record<string, unknown>>) {
    const uid = String(p.user_id || '');
    const place = `${String(p.county || 'your region')}${p.country ? `, ${String(p.country)}` : ''}`;
    const lang = String(p.preferred_language || 'en').toLowerCase();
    const dedupe = `daily:tip:${periodKey}`;
    const [tipTitle, tipBody] = (() => {
      switch (lang) {
        case 'sw':
          return ['Dokezo la Kilimo Leo', `Kagua unyevu wa udongo na chini ya majani (${place}) asubuhi kabla ya jua kali.`];
        case 'fr':
          return ['Conseil Agronomique du Jour', `Vérifiez l'humidité du sol à 10 cm et le revers des feuilles à ${place} tôt le matin.`];
        case 'es':
          return ['Consejo Agrícola Diario', `Revisa la humedad del suelo a 10 cm y el envés de las hojas en ${place} temprano en la mañana.`];
        case 'pt':
          return ['Dica Agronômica Diária', `Verifique a umidade do solo a 10 cm e o verso das folhas em ${place} logo pela manhã.`];
        case 'ar':
          return ['نصيحة زراعية يومية', `افحص رطوبة التربة على عمق 10 سم وأسفل الأوراق في ${place} صباحاً قبل اشتداد الحرارة.`];
        case 'hi':
          return ['दैनिक कृषि सुझाव', `दोपहर की गर्मी से पहले ${place} में सुबह 10 सेमी मिट्टी की नमी और पत्तियों के निचले हिस्से की जांच करें।`];
        default:
          return ['Daily Agronomy Tip', `Scout leaf undersides and check 10 cm soil moisture in ${place} early today before midday heat.`];
      }
    })();
    const ins = await sql`
      INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, delivery_status, sent_at)
      VALUES (${uid}, 'daily_tip', ${tipTitle}, ${tipBody}, ${dedupe}, 'in_app', 'sent', NOW())
      ON CONFLICT (user_id, dedupe_key) DO NOTHING
      RETURNING id
    `.catch(() => []);
    if (ins.length > 0) tipsSent++;
  }

  const emailStats = await dispatchOptionalResendEmails(periodKey);

  return { remindersCreated, overdueReminders, vaccineAlerts, tipsSent, ...emailStats };
}

async function runWeeklyTasks(periodKey: string) {
  const sql = getSql();
  const farmers = await sql`
    SELECT p.user_id, p.county,
      (SELECT COUNT(*)::int FROM farm_crops c WHERE c.user_id = p.user_id AND c.status = 'Active') AS active_crops,
      (SELECT COUNT(*)::int FROM farm_activities a WHERE a.user_id = p.user_id AND a.is_completed = FALSE) AS open_tasks,
      (SELECT COALESCE(SUM(head_count), 0)::int FROM farm_livestock l WHERE l.user_id = p.user_id) AS livestock_heads
    FROM profiles p
    LIMIT 200
  `;
  let summariesSent = 0;
  for (const f of farmers as Array<Record<string, unknown>>) {
    const uid = String(f.user_id || '');
    const dedupe = `weekly:summary:${periodKey}`;
    const ins = await sql`
      INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, delivery_status, sent_at)
      VALUES (
        ${uid},
        'weekly_summary',
        'Weekly Farm Progress Summary',
        ${`This week in ${String(f.county || 'your farm')}: ${Number(f.active_crops || 0)} active crop block(s), ${Number(f.livestock_heads || 0)} livestock head(s), and ${Number(f.open_tasks || 0)} open calendar task(s).`},
        ${dedupe},
        'in_app',
        'sent',
        NOW()
      )
      ON CONFLICT (user_id, dedupe_key) DO NOTHING
      RETURNING id
    `.catch(() => []);
    if (ins.length > 0) summariesSent++;
  }

  const staleRows = await sql`
    SELECT COUNT(*)::int AS stale_count
    FROM knowledge_articles
    WHERE last_reviewed_date < TO_CHAR(NOW() - INTERVAL '180 days', 'YYYY-MM-DD')
  `.catch(() => []);
  const staleArticles = Number((staleRows[0] as Record<string, unknown>)?.stale_count || 0);

  return { summariesSent, staleArticles };
}

async function runMonthlyTasks(periodKey: string) {
  const sql = getSql();
  const rows = await sql`
    SELECT p.user_id,
      COALESCE((SELECT SUM(amount) FROM farm_income i WHERE i.user_id = p.user_id AND i.created_at >= NOW() - INTERVAL '30 days'), 0) AS income_30d,
      COALESCE((SELECT SUM(amount) FROM farm_expenses e WHERE e.user_id = p.user_id AND e.created_at >= NOW() - INTERVAL '30 days'), 0) AS expense_30d
    FROM profiles p
    LIMIT 200
  `;
  let reportsSent = 0;
  for (const r of rows as Array<Record<string, unknown>>) {
    const uid = String(r.user_id || '');
    const inc = Number(r.income_30d || 0);
    const exp = Number(r.expense_30d || 0);
    const net = inc - exp;
    const dedupe = `monthly:pnl:${periodKey}`;
    const ins = await sql`
      INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, delivery_status, sent_at)
      VALUES (
        ${uid},
        'monthly_financial',
        'Monthly Farm Financial Digest',
        ${`30-Day Ledger: Income ${Math.round(inc).toLocaleString()}, Expenses ${Math.round(exp).toLocaleString()}, Net ${Math.round(net).toLocaleString()}.`},
        ${dedupe},
        'in_app',
        'sent',
        NOW()
      )
      ON CONFLICT (user_id, dedupe_key) DO NOTHING
      RETURNING id
    `.catch(() => []);
    if (ins.length > 0) reportsSent++;
  }
  return { reportsSent };
}

export async function executeScheduledJob(job: 'daily' | 'weekly' | 'monthly' | 'weather', force = false) {
  const sql = getSql();
  const periodKey = getPeriodKey(job);

  const existing = await sql`
    SELECT status, summary_json FROM cron_job_runs
    WHERE job_name = ${job} AND period_key = ${periodKey}
    LIMIT 1
  `.catch(() => []);

  if (!force && existing.length > 0 && existing[0]?.status === 'success') {
    return { skipped: true, job, periodKey, summary: existing[0].summary_json };
  }

  await sql`
    INSERT INTO cron_job_runs (job_name, period_key, status, attempts, started_at)
    VALUES (${job}, ${periodKey}, 'running', 1, NOW())
    ON CONFLICT (job_name, period_key) DO UPDATE SET
      status = 'running',
      attempts = cron_job_runs.attempts + 1,
      started_at = NOW(),
      error_message = ''
  `;

  try {
    const summary =
      job === 'weekly'
        ? await runWeeklyTasks(periodKey)
        : job === 'monthly'
          ? await runMonthlyTasks(periodKey)
          : job === 'weather'
            ? await runWeatherSyncTasks(periodKey)
            : await runDailyTasks(periodKey);

    await sql`
      UPDATE cron_job_runs
      SET status = 'success', summary_json = ${JSON.stringify(summary)}::jsonb, finished_at = NOW()
      WHERE job_name = ${job} AND period_key = ${periodKey}
    `;
    return { skipped: false, job, periodKey, summary };
  } catch (err) {
    const errMsg = err instanceof Error ? err.message : 'Cron execution error';
    await sql`
      UPDATE cron_job_runs
      SET status = 'failed', error_message = ${errMsg}, finished_at = NOW()
      WHERE job_name = ${job} AND period_key = ${periodKey}
    `.catch(() => undefined);
    throw err;
  }
}

export default async function handler(req: VercelRequest, res: VercelResponse) {
  const cronAllowed = isAuthorizedCronSecret(req);
  const auth = cronAllowed ? null : await resolveAuthContext(req);
  const isAdmin = auth ? hasRole(auth, ['administrator']) : false;

  if (!cronAllowed && !isAdmin) {
    return res.status(401).json({ error: 'Unauthorized: CRON_SECRET or administrator role required.' });
  }

  const jobParam = clampString(req.query.job || (req.body as Record<string, unknown> | undefined)?.job, 20, 'daily');
  const force = req.query.force === '1' || (req.body as Record<string, unknown> | undefined)?.force === true;

  try {
    const jobs: Array<'daily' | 'weekly' | 'monthly' | 'weather'> =
      jobParam === 'all'
        ? ['weather', 'daily', 'weekly', 'monthly']
        : jobParam === 'weekly' || jobParam === 'monthly' || jobParam === 'weather'
          ? [jobParam]
          : ['daily'];

    const results = [];
    for (const j of jobs) {
      results.push(await executeScheduledJob(j, force));
    }

    await recordAuditLog({
      actorUserId: auth?.userId || 'vercel-cron',
      actorRole: auth?.role || 'system',
      action: 'cron_execute',
      resourceTable: 'cron_job_runs',
      resourceId: jobParam,
      metadata: { results },
    });

    return res.status(200).json({ ok: true, results });
  } catch (err) {
    return res.status(500).json({ error: err instanceof Error ? err.message : 'Cron failed' });
  }
}
