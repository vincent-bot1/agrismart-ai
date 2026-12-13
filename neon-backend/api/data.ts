import type { VercelRequest, VercelResponse } from '@vercel/node';
import { getSql, resolveAuthSession } from '../lib/neonClients.js';

const ALLOWED_TABLES = new Set([
  'profiles',
  'farm_crops',
  'farm_activities',
  'farm_expenses',
  'farm_income',
  'crop_disease_reports',
  'crop_recommendations',
  'saved_lessons',
  'ai_conversations',
  'knowledge_articles',
  'market_prices',
  'community_posts',
  'expert_consultations',
]);

export default async function handler(req: VercelRequest, res: VercelResponse) {
  const table = String(req.query.table || '');
  if (!ALLOWED_TABLES.has(table)) {
    return res.status(400).json({ error: `Unsupported table: ${table}` });
  }

  const sql = getSql();

  if (req.method === 'GET') {
    const session = await resolveAuthSession(req.headers.authorization);
    const isPublic = table === 'knowledge_articles' || table === 'market_prices' || table === 'community_posts';
    if (!session && !isPublic) {
      return res.status(401).json({ error: 'Authentication required' });
    }

    const uid = session?.userId || '';
    if (uid) {
      await sql`SELECT set_config('app.current_user_id', ${uid}, false)`.catch(() => undefined);
    }

    let rows: Record<string, unknown>[] = [];
    switch (table) {
      case 'profiles':
        rows = await sql`SELECT * FROM profiles WHERE user_id = ${uid} LIMIT 1`;
        break;
      case 'farm_crops':
        rows = await sql`SELECT * FROM farm_crops WHERE user_id = ${uid} ORDER BY created_at DESC`;
        break;
      case 'farm_activities':
        rows = await sql`SELECT * FROM farm_activities WHERE user_id = ${uid} ORDER BY scheduled_at ASC`;
        break;
      case 'farm_expenses':
        rows = await sql`SELECT * FROM farm_expenses WHERE user_id = ${uid} ORDER BY created_at DESC LIMIT 100`;
        break;
      case 'farm_income':
        rows = await sql`SELECT * FROM farm_income WHERE user_id = ${uid} ORDER BY created_at DESC LIMIT 100`;
        break;
      case 'crop_disease_reports':
        rows = await sql`SELECT * FROM crop_disease_reports WHERE user_id = ${uid} ORDER BY created_at DESC LIMIT 50`;
        break;
      case 'crop_recommendations':
        rows = await sql`SELECT * FROM crop_recommendations WHERE user_id = ${uid} ORDER BY created_at DESC LIMIT 30`;
        break;
      case 'saved_lessons':
        rows = await sql`SELECT * FROM saved_lessons WHERE user_id = ${uid} ORDER BY created_at DESC`;
        break;
      case 'ai_conversations':
        rows = await sql`SELECT * FROM ai_conversations WHERE user_id = ${uid} ORDER BY created_at ASC LIMIT 100`;
        break;
      case 'expert_consultations':
        rows = await sql`SELECT * FROM expert_consultations WHERE farmer_id = ${uid} ORDER BY created_at DESC LIMIT 50`;
        break;
      case 'knowledge_articles':
        rows = await sql`SELECT * FROM knowledge_articles ORDER BY created_at DESC LIMIT 100`;
        break;
      case 'market_prices':
        rows = await sql`SELECT * FROM market_prices ORDER BY created_at DESC LIMIT 100`;
        break;
      case 'community_posts':
        rows = await sql`SELECT * FROM community_posts ORDER BY created_at DESC LIMIT 100`;
        break;
      default:
        rows = [];
    }
    return res.status(200).json({ rows });
  }

  if (req.method === 'POST') {
    const session = await resolveAuthSession(req.headers.authorization);
    if (!session) {
      return res.status(401).json({ error: 'Authentication required' });
    }

    const d = (req.body || {}) as Record<string, unknown>;
    const uid = session.userId;
    await sql`SELECT set_config('app.current_user_id', ${uid}, false)`.catch(() => undefined);

    switch (table) {
      case 'profiles':
        await sql`
          INSERT INTO profiles (
            user_id, full_name, email, country, county, town_location,
            farm_size_acres, soil_type, water_availability, farming_budget_kes,
            crops_cultivated, livestock_kept, farming_objectives,
            preferred_language, experience_level, farming_interests, ai_farm_context_consent, updated_at
          ) VALUES (
            ${uid}, ${String(d.full_name || 'Farmer')}, ${String(d.email || session.email || '')},
            ${String(d.country || 'Kenya')}, ${String(d.county || 'Nakuru')}, ${String(d.town_location || '')},
            ${Number(d.farm_size_acres || 1)}, ${String(d.soil_type || 'Red Volcanic Loam')},
            ${String(d.water_availability || 'Seasonal Rain + Tank')}, ${Number(d.farming_budget_kes || 50000)},
            ${JSON.stringify(d.crops_cultivated || [])}::jsonb,
            ${JSON.stringify(d.livestock_kept || [])}::jsonb,
            ${JSON.stringify(d.farming_objectives || [])}::jsonb,
            ${String(d.preferred_language || 'en')}, ${String(d.experience_level || 'Intermediate')},
            ${JSON.stringify(d.farming_interests || [])}::jsonb,
            ${Boolean(d.ai_farm_context_consent ?? true)}, NOW()
          )
          ON CONFLICT (user_id) DO UPDATE SET
            full_name = EXCLUDED.full_name, email = EXCLUDED.email, country = EXCLUDED.country,
            county = EXCLUDED.county, town_location = EXCLUDED.town_location,
            farm_size_acres = EXCLUDED.farm_size_acres, soil_type = EXCLUDED.soil_type,
            water_availability = EXCLUDED.water_availability, farming_budget_kes = EXCLUDED.farming_budget_kes,
            crops_cultivated = EXCLUDED.crops_cultivated, livestock_kept = EXCLUDED.livestock_kept,
            farming_objectives = EXCLUDED.farming_objectives, preferred_language = EXCLUDED.preferred_language,
            experience_level = EXCLUDED.experience_level, farming_interests = EXCLUDED.farming_interests,
            ai_farm_context_consent = EXCLUDED.ai_farm_context_consent, updated_at = NOW()
        `;
        break;
      case 'farm_crops':
        await sql`
          INSERT INTO farm_crops (
            user_id, crop_name, variety, farm_location, area_acres, planting_method,
            irrigation_method, planting_date, expected_harvest_days, growth_stage, status, notes
          ) VALUES (
            ${uid}, ${String(d.crop_name || '')}, ${String(d.variety || 'Standard')},
            ${String(d.farm_location || 'Main Plot')}, ${Number(d.area_acres || 1)},
            ${String(d.planting_method || 'Direct Seeding')}, ${String(d.irrigation_method || 'Rainfed')},
            ${String(d.planting_date || new Date().toISOString())}, ${Number(d.expected_harvest_days || 90)},
            ${String(d.growth_stage || 'Planted')}, ${String(d.status || 'Active')}, ${String(d.notes || '')}
          )
        `;
        break;
      case 'farm_activities':
        await sql`
          INSERT INTO farm_activities (user_id, crop_name, title, category, scheduled_at, is_completed, notes)
          VALUES (
            ${uid}, ${String(d.crop_name || '')}, ${String(d.title || '')},
            ${String(d.category || 'Planting')}, ${String(d.scheduled_at || new Date().toISOString())},
            ${Boolean(d.is_completed ?? false)}, ${String(d.notes || '')}
          )
        `;
        break;
      case 'farm_expenses':
        await sql`
          INSERT INTO farm_expenses (user_id, category, title, amount, currency)
          VALUES (${uid}, ${String(d.category || '')}, ${String(d.title || '')}, ${Number(d.amount || 0)}, ${String(d.currency || 'KES')})
        `;
        break;
      case 'farm_income':
        await sql`
          INSERT INTO farm_income (user_id, category, title, amount, currency)
          VALUES (${uid}, ${String(d.category || '')}, ${String(d.title || '')}, ${Number(d.amount || 0)}, ${String(d.currency || 'KES')})
        `;
        break;
      case 'saved_lessons':
        await sql`
          INSERT INTO saved_lessons (user_id, title, category, content, language, source_citation)
          VALUES (${uid}, ${String(d.title || '')}, ${String(d.category || 'AI Teacher')}, ${String(d.content || '')}, ${String(d.language || 'en')}, ${String(d.source_citation || 'AgriSmart AI')})
        `;
        break;
      case 'ai_conversations':
        await sql`
          INSERT INTO ai_conversations (user_id, role, message_text, language, is_placeholder)
          VALUES (${uid}, ${String(d.role || 'user')}, ${String(d.message_text || '')}, ${String(d.language || 'en')}, ${Boolean(d.is_placeholder ?? false)})
        `;
        break;
      case 'crop_recommendations':
        await sql`
          INSERT INTO crop_recommendations (user_id, country, county, town_location, soil_type, water_availability, land_size_acres, budget_kes, recommended_crop, suitability_score, score_explanation, recommendation_json)
          VALUES (${uid}, ${String(d.country || 'Kenya')}, ${String(d.county || '')}, ${String(d.town_location || '')}, ${String(d.soil_type || '')}, ${String(d.water_availability || '')}, ${Number(d.land_size_acres || 1)}, ${Number(d.budget_kes || 0)}, ${String(d.recommended_crop || '')}, ${Number(d.suitability_score || 0)}, ${String(d.score_explanation || '')}, ${String(d.recommendation_json || '{}')})
        `;
        break;
      case 'crop_disease_reports':
        await sql`
          INSERT INTO crop_disease_reports (user_id, crop_name, symptoms_notes, symptom_started, watering_info, recent_activities, uncertainty_level, image_object_key, analysis_json)
          VALUES (${uid}, ${String(d.crop_name || '')}, ${String(d.symptoms_notes || '')}, ${String(d.symptom_started || '')}, ${String(d.watering_info || '')}, ${String(d.recent_activities || '')}, ${String(d.uncertainty_level || '')}, ${String(d.image_object_key || '')}, ${String(d.analysis_json || '{}')})
        `;
        break;
      case 'expert_consultations':
        await sql`
          INSERT INTO expert_consultations (farmer_id, question, status)
          VALUES (${uid}, ${String(d.question || '')}, ${String(d.status || 'open')})
        `;
        break;
      case 'knowledge_articles':
        await sql`
          INSERT INTO knowledge_articles (slug, title, category, description, full_lesson, language, source_organization, source_url, verification_status, last_reviewed_date)
          VALUES (${String(d.slug || '')}, ${String(d.title || '')}, ${String(d.category || '')}, ${String(d.description || '')}, ${String(d.full_lesson || '')}, ${String(d.language || 'en')}, ${String(d.source_organization || '')}, ${String(d.source_url || '')}, ${String(d.verification_status || 'cited_pending_local_review')}, ${String(d.last_reviewed_date || '2026-01-15')})
          ON CONFLICT (slug) DO NOTHING
        `;
        break;
      case 'market_prices':
        await sql`
          INSERT INTO market_prices (submitted_by, commodity, category, market_location, wholesale_price, retail_price, currency, unit, trend, buyer_info, source_name, verification_status)
          VALUES (${uid}, ${String(d.commodity || '')}, ${String(d.category || '')}, ${String(d.market_location || '')}, ${Number(d.wholesale_price || 0)}, ${Number(d.retail_price || 0)}, ${String(d.currency || 'KES')}, ${String(d.unit || 'kg')}, ${String(d.trend || 'Stable')}, ${String(d.buyer_info || '')}, ${String(d.source_name || 'Farmer Submitted')}, ${String(d.verification_status || 'user_submitted')})
        `;
        break;
      case 'community_posts':
        await sql`
          INSERT INTO community_posts (author_id, author_name, author_location, category, title, body, image_object_key)
          VALUES (${uid}, ${String(d.author_name || 'Farmer')}, ${String(d.author_location || 'Kenya')}, ${String(d.category || 'General')}, ${String(d.title || '')}, ${String(d.body || '')}, ${String(d.image_object_key || '')})
        `;
        break;
    }

    await sql`
      INSERT INTO realtime_events (channel, event_type, payload)
      VALUES (${table}, 'upsert', ${JSON.stringify({ userId: uid, table })}::jsonb)
    `.catch(() => undefined);

    return res.status(200).json({ ok: true });
  }

  if (req.method === 'PATCH') {
    const session = await resolveAuthSession(req.headers.authorization);
    if (!session) {
      return res.status(401).json({ error: 'Authentication required' });
    }
    const d = (req.body || {}) as Record<string, unknown>;
    const uid = session.userId;
    await sql`SELECT set_config('app.current_user_id', ${uid}, false)`.catch(() => undefined);

    switch (table) {
      case 'farm_crops':
        await sql`
          UPDATE farm_crops
          SET growth_stage = ${String(d.growth_stage || 'Planted')},
              status = ${String(d.status || 'Active')}
          WHERE user_id = ${uid}
            AND crop_name = ${String(d.crop_name || '')}
            AND variety = ${String(d.variety || 'Standard')}
            AND farm_location = ${String(d.farm_location || 'Main Plot')}
        `;
        break;
      case 'farm_activities':
        await sql`
          UPDATE farm_activities
          SET is_completed = ${Boolean(d.is_completed ?? false)},
              category = COALESCE(NULLIF(${String(d.category || '')}, ''), category),
              scheduled_at = COALESCE(NULLIF(${String(d.scheduled_at || '')}, '')::timestamptz, scheduled_at),
              notes = COALESCE(NULLIF(${String(d.notes || '')}, ''), notes)
          WHERE user_id = ${uid}
            AND crop_name = ${String(d.crop_name || '')}
            AND title = ${String(d.title || '')}
        `;
        break;
      case 'knowledge_articles':
        await sql`
          UPDATE knowledge_articles
          SET verification_status = ${String(d.verification_status || 'verified_institution')},
              last_reviewed_date = ${String(d.last_reviewed_date || '2026-01-15')}
          WHERE slug = ${String(d.slug || '')}
        `;
        break;
      default:
        return res.status(400).json({ error: `PATCH not supported for ${table}` });
    }

    await sql`
      INSERT INTO realtime_events (channel, event_type, payload)
      VALUES (${table}, 'update', ${JSON.stringify({ userId: uid, table })}::jsonb)
    `.catch(() => undefined);

    return res.status(200).json({ ok: true });
  }

  if (req.method === 'DELETE') {
    const session = await resolveAuthSession(req.headers.authorization);
    if (!session) {
      return res.status(401).json({ error: 'Authentication required' });
    }
    const uid = session.userId;
    const key = String(req.query.key || '');
    const secondary = String(req.query.secondary || '');
    const tertiary = String(req.query.tertiary || '');
    await sql`SELECT set_config('app.current_user_id', ${uid}, false)`.catch(() => undefined);

    switch (table) {
      case 'farm_crops':
        await sql`
          DELETE FROM farm_crops
          WHERE user_id = ${uid}
            AND crop_name = ${key}
            AND variety = ${secondary}
            AND farm_location = ${tertiary}
        `;
        break;
      case 'farm_activities':
        await sql`
          DELETE FROM farm_activities
          WHERE user_id = ${uid}
            AND crop_name = ${key}
            AND title = ${secondary}
        `;
        break;
      case 'saved_lessons':
        await sql`DELETE FROM saved_lessons WHERE user_id = ${uid} AND title = ${key}`;
        break;
      case 'crop_disease_reports':
        await sql`DELETE FROM crop_disease_reports WHERE user_id = ${uid} AND crop_name = ${key}`;
        break;
      case 'farm_expenses':
        await sql`DELETE FROM farm_expenses WHERE user_id = ${uid} AND title = ${key}`;
        break;
      case 'farm_income':
        await sql`DELETE FROM farm_income WHERE user_id = ${uid} AND title = ${key}`;
        break;
      case 'ai_conversations':
        await sql`DELETE FROM ai_conversations WHERE user_id = ${uid}`;
        break;
      default:
        return res.status(400).json({ error: `DELETE not supported for ${table}` });
    }

    return res.status(200).json({ ok: true });
  }

  return res.status(405).json({ error: 'Method not allowed' });
}
