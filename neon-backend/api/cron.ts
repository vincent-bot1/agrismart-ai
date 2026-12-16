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

  // 2b. Livestock Care Reminders & Vaccination Records due within 7 days
  const careReminders = await sql`
    SELECT user_id, reminder_type, title, species, due_date
    FROM livestock_care_reminders
    WHERE is_completed = FALSE
      AND due_date <= NOW() + INTERVAL '7 days'
    LIMIT 200
  `.catch(() => []);

  for (const r of careReminders as Array<Record<string, unknown>>) {
    const uid = String(r.user_id || '');
    const title = String(r.title || 'Preventive Care');
    const species = String(r.species || 'Livestock');
    const dedupe = `daily:care:${periodKey}:${species}:${title}`.slice(0, 150);
    const ins = await sql`
      INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, delivery_status, sent_at)
      VALUES (
        ${uid},
        'livestock_care',
        ${`Preventive Care Due: ${species}`},
        ${`${title} is due for ${species}. Review your Veterinary & Preventive Care log.`},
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

  // 2b2. Scheduled irrigation & asset maintenance reminders
  const dueIrrigations = await sql`
    SELECT user_id, crop_name, plot_name, irrigation_method, scheduled_next_at
    FROM irrigation_logs
    WHERE scheduled_next_at IS NOT NULL
      AND scheduled_next_at <= NOW() + INTERVAL '24 hours'
    LIMIT 150
  `.catch(() => []);

  let irrigationReminders = 0;
  for (const ir of dueIrrigations as Array<Record<string, unknown>>) {
    const uid = String(ir.user_id || '');
    const crop = String(ir.crop_name || 'Crop');
    const plot = String(ir.plot_name || 'Plot');
    const dedupe = `daily:irrigation:${periodKey}:${crop}:${plot}`.slice(0, 150);
    const ins = await sql`
      INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, delivery_status, sent_at)
      VALUES (
        ${uid},
        'irrigation_reminder',
        ${`Irrigation Due: ${crop} (${plot})`},
        ${`Scheduled ${String(ir.irrigation_method || 'irrigation')} cycle due within 24 hours. Check topsoil moisture & recent rainfall first.`},
        ${dedupe},
        'in_app',
        'sent',
        NOW()
      )
      ON CONFLICT (user_id, dedupe_key) DO NOTHING
      RETURNING id
    `.catch(() => []);
    if (ins.length > 0) irrigationReminders++;
  }

  const dueMaintenance = await sql`
    SELECT user_id, asset_name, asset_category, next_maintenance_date
    FROM farm_assets
    WHERE next_maintenance_date IS NOT NULL
      AND next_maintenance_date <= NOW() + INTERVAL '7 days'
    LIMIT 150
  `.catch(() => []);

  let maintenanceReminders = 0;
  for (const asst of dueMaintenance as Array<Record<string, unknown>>) {
    const uid = String(asst.user_id || '');
    const assetName = String(asst.asset_name || 'Equipment');
    const dedupe = `daily:maint:${periodKey}:${assetName}`.slice(0, 150);
    const ins = await sql`
      INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, delivery_status, sent_at)
      VALUES (
        ${uid},
        'asset_maintenance',
        ${`Equipment Service Due: ${assetName}`},
        ${`${assetName} (${String(asst.asset_category || 'Asset')}) has scheduled maintenance due within 7 days.`},
        ${dedupe},
        'in_app',
        'sent',
        NOW()
      )
      ON CONFLICT (user_id, dedupe_key) DO NOTHING
      RETURNING id
    `.catch(() => []);
    if (ins.length > 0) maintenanceReminders++;
  }

  // 2b3. Marketplace listing expiration & buyer requirement reminders
  const expiringListings = await sql`
    SELECT id, seller_id, title
    FROM marketplace_listings
    WHERE availability_status IN ('Available', 'Low Stock')
      AND expires_at <= NOW() + INTERVAL '72 hours'
      AND expires_at >= NOW() - INTERVAL '24 hours'
    LIMIT 100
  `.catch(() => []);

  let marketplaceReminders = 0;
  for (const lst of expiringListings as Array<Record<string, unknown>>) {
    const uid = String(lst.seller_id || '');
    const lid = String(lst.id || '');
    const dedupe = `daily:mkt_expire:${periodKey}:${lid}`.slice(0, 150);
    const ins = await sql`
      INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, delivery_status, sent_at)
      VALUES (
        ${uid},
        'marketplace_listing',
        ${`Listing Expiring Soon: ${String(lst.title || 'Produce')}`},
        'Your marketplace listing expires within 72 hours. Renew or update stock if still available.',
        ${dedupe},
        'in_app',
        'sent',
        NOW()
      )
      ON CONFLICT (user_id, dedupe_key) DO NOTHING
      RETURNING id
    `.catch(() => []);
    if (ins.length > 0) marketplaceReminders++;
  }

  const expiringReqs = await sql`
    SELECT id, buyer_id, product_needed
    FROM buyer_requirements
    WHERE status = 'Open'
      AND expires_at <= NOW() + INTERVAL '72 hours'
    LIMIT 100
  `.catch(() => []);

  for (const br of expiringReqs as Array<Record<string, unknown>>) {
    const uid = String(br.buyer_id || '');
    const bid = String(br.id || '');
    const dedupe = `daily:mkt_req:${periodKey}:${bid}`.slice(0, 150);
    const ins = await sql`
      INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, delivery_status, sent_at)
      VALUES (
        ${uid},
        'marketplace_requirement',
        ${`Buyer Request Expiring: ${String(br.product_needed || 'Produce')}`},
        'Review incoming seller offers or mark your buyer requirement as fulfilled.',
        ${dedupe},
        'in_app',
        'sent',
        NOW()
      )
      ON CONFLICT (user_id, dedupe_key) DO NOTHING
      RETURNING id
    `.catch(() => []);
    if (ins.length > 0) marketplaceReminders++;
  }

  // 2c. Pending expert reviews older than 24h -> notify admins/experts
  const pendingReviewCountRows = await sql`
    SELECT COUNT(*)::int AS cnt FROM agricultural_expert_reviews
    WHERE status = 'pending' AND created_at <= NOW() - INTERVAL '24 hours'
  `.catch(() => []);
  const pendingReviewsCount = Number((pendingReviewCountRows[0] as Record<string, unknown>)?.cnt || 0);
  if (pendingReviewsCount > 0) {
    const reviewers = await sql`
      SELECT user_id FROM users_rbac
      WHERE role IN ('administrator', 'agricultural_expert', 'content_editor') AND account_status = 'active'
      LIMIT 30
    `.catch(() => []);
    for (const rev of reviewers as Array<Record<string, unknown>>) {
      const uid = String(rev.user_id || '');
      const dedupe = `daily:pending_reviews:${periodKey}`;
      await sql`
        INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, delivery_status, sent_at)
        VALUES (
          ${uid},
          'expert_review_queue',
          'Pending Plant & Livestock Expert Reviews',
          ${`${pendingReviewsCount} farmer health report(s) are awaiting specialist review in the Admin QC Queue.`},
          ${dedupe},
          'in_app',
          'sent',
          NOW()
        )
        ON CONFLICT (user_id, dedupe_key) DO NOTHING
      `.catch(() => undefined);
    }
  }

  // 2d. Clean up expired soft-deleted or unlinked temporary upload records older than 30 days
  const cleanedRows = await sql`
    DELETE FROM stored_files
    WHERE (deleted_at IS NOT NULL AND deleted_at < NOW() - INTERVAL '30 days')
       OR (object_key LIKE '%/temp-%' AND created_at < NOW() - INTERVAL '7 days')
    RETURNING id
  `.catch(() => []);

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

  // 2c2. Learning Academy: incomplete course reminders, new course alerts & instructor review queue
  let academyReminders = 0;
  const staleEnrollments = await sql`
    SELECT e.user_id, e.course_id, c.title, e.progress_pct
    FROM academy_enrollments e
    JOIN academy_courses c ON c.id = e.course_id
    LEFT JOIN notification_preferences np ON np.user_id = e.user_id
    WHERE e.status = 'active'
      AND e.progress_pct < 100
      AND e.last_activity_at <= NOW() - INTERVAL '48 hours'
      AND COALESCE(np.academy_reminders_enabled, TRUE) = TRUE
    LIMIT 100
  `.catch(() => []);

  for (const enr of staleEnrollments as Array<Record<string, unknown>>) {
    const uid = String(enr.user_id || '');
    const cid = String(enr.course_id || '');
    const dedupe = `daily:acad_rem:${periodKey}:${cid}`.slice(0, 150);
    const ins = await sql`
      INSERT INTO academy_notifications (user_id, category, title, message, target_course_id, dedupe_key)
      VALUES (
        ${uid}, 'learning_reminder',
        ${`Continue Course: ${String(enr.title || 'AgriSmart Course')}`},
        ${`You are ${Number(enr.progress_pct || 0)}% complete. Resume your next lesson to keep your learning streak active.`},
        ${cid}::uuid,
        ${dedupe}
      )
      ON CONFLICT (user_id, dedupe_key) DO NOTHING
      RETURNING id
    `.catch(() => []);
    if (ins.length > 0) academyReminders++;
  }

  const newCourses = await sql`
    SELECT id, title FROM academy_courses
    WHERE publication_status = 'Published' AND updated_at >= NOW() - INTERVAL '24 hours'
    LIMIT 10
  `.catch(() => []);
  if (newCourses.length > 0) {
    const optedLearners = await sql`
      SELECT p.user_id FROM profiles p
      LEFT JOIN notification_preferences np ON np.user_id = p.user_id
      WHERE COALESCE(np.academy_new_courses_enabled, TRUE) = TRUE
      LIMIT 150
    `.catch(() => []);
    for (const nc of newCourses as Array<Record<string, unknown>>) {
      const cid = String(nc.id || '');
      const title = String(nc.title || 'New Course');
      for (const lrn of optedLearners as Array<Record<string, unknown>>) {
        const uid = String(lrn.user_id || '');
        const ins = await sql`
          INSERT INTO academy_notifications (user_id, category, title, message, target_course_id, dedupe_key)
          VALUES (
            ${uid}, 'new_course',
            ${`New Course Published: ${title}`},
            'A new verified course is now open in AgriSmart Learning Academy.',
            ${cid}::uuid,
            ${`new_course:${cid}`}
          )
          ON CONFLICT (user_id, dedupe_key) DO NOTHING
          RETURNING id
        `.catch(() => []);
        if (ins.length > 0) academyReminders++;
      }
    }
  }

  const emailStats = await dispatchOptionalResendEmails(periodKey);

  return {
    remindersCreated,
    overdueReminders,
    vaccineAlerts,
    irrigationReminders,
    maintenanceReminders,
    marketplaceReminders,
    academyReminders,
    pendingReviewsCount,
    cleanedUploads: cleanedRows.length,
    tipsSent,
    ...emailStats,
  };
}

async function runWeeklyTasks(periodKey: string) {
  const sql = getSql();
  const farmers = await sql`
    SELECT p.user_id, p.county,
      (SELECT COUNT(*)::int FROM farm_crops c WHERE c.user_id = p.user_id AND c.status = 'Active') AS active_crops,
      (SELECT COUNT(*)::int FROM farm_activities a WHERE a.user_id = p.user_id AND a.is_completed = FALSE) AS open_tasks,
      (SELECT COALESCE(SUM(head_count), 0)::int FROM farm_livestock l WHERE l.user_id = p.user_id) AS livestock_heads,
      (SELECT COUNT(*)::int FROM crop_health_reports ch WHERE ch.user_id = p.user_id AND ch.status = 'under_observation') AS open_crop_health,
      (SELECT COUNT(*)::int FROM livestock_health_reports lh WHERE lh.user_id = p.user_id AND lh.status = 'under_observation') AS open_livestock_health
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
        'Weekly Farm & Health Summary',
        ${`This week in ${String(f.county || 'your farm')}: ${Number(f.active_crops || 0)} active crop block(s), ${Number(f.livestock_heads || 0)} livestock head(s), ${Number(f.open_tasks || 0)} open task(s), and ${Number(f.open_crop_health || 0) + Number(f.open_livestock_health || 0)} health report(s) under observation.`},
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
      COALESCE((SELECT SUM(amount) FROM farm_income i WHERE i.user_id = p.user_id AND i.created_at >= NOW() - INTERVAL '30 days'), 0)
        + COALESCE((SELECT SUM(total_amount) FROM farm_income_sales s WHERE s.user_id = p.user_id AND s.sale_date >= NOW() - INTERVAL '30 days'), 0) AS income_30d,
      COALESCE((SELECT SUM(amount) FROM farm_expenses e WHERE e.user_id = p.user_id AND COALESCE(e.expense_date, e.created_at) >= NOW() - INTERVAL '30 days'), 0) AS expense_30d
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
