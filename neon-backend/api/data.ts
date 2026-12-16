import type { VercelRequest, VercelResponse } from '@vercel/node';
import { getSql } from '../lib/db.js';
import {
  assertFarmMembership,
  checkRateLimit,
  clampString,
  getClientIp,
  hasRole,
  recordAuditLog,
  resolveAuthContext,
  toPositiveNumber,
} from '../lib/security.js';

const ALLOWED_TABLES = new Set([
  'profiles',
  'farms',
  'farm_members',
  'farm_crops',
  'farm_livestock',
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
  'weather_provider_logs',
  'weather_alerts',
  'planting_calendars',
  'crop_suitability_assessments',
  'agricultural_risk_reports',
  'farming_predictions',
]);

export default async function handler(req: VercelRequest, res: VercelResponse) {
  const table = String(req.query.table || '');
  if (!ALLOWED_TABLES.has(table)) {
    return res.status(400).json({ error: `Unsupported table: ${table}` });
  }

  const ip = getClientIp(req);
  const rl = await checkRateLimit(`data:${ip}:${req.method}`, 120, 60);
  if (!rl.allowed) {
    return res.status(429).json({ error: 'Rate limit exceeded. Please pause briefly.' });
  }

  const sql = getSql();

  if (req.method === 'GET') {
    const auth = await resolveAuthContext(req);
    const isPublic =
      table === 'knowledge_articles' ||
      table === 'market_prices' ||
      table === 'community_posts' ||
      table === 'weather_provider_logs';
    if (!auth && !isPublic) {
      return res.status(401).json({ error: 'Authentication required' });
    }

    const uid = auth?.userId || '';
    if (uid) {
      await sql`SELECT set_config('app.current_user_id', ${uid}, false)`.catch(() => undefined);
    }

    const limit = Math.min(100, Math.max(1, Number(req.query.limit || 100) || 100));
    const offset = Math.max(0, Number(req.query.offset || 0) || 0);

    let rows: Record<string, unknown>[] = [];
    switch (table) {
      case 'profiles':
        rows = await sql`SELECT * FROM profiles WHERE user_id = ${uid} LIMIT 1`;
        break;
      case 'farms':
        rows = await sql`
          SELECT f.* FROM farms f
          WHERE f.owner_id = ${uid}
             OR EXISTS (SELECT 1 FROM farm_members fm WHERE fm.farm_id = f.id AND fm.member_user_id = ${uid})
          ORDER BY f.created_at DESC
          LIMIT ${limit} OFFSET ${offset}
        `;
        break;
      case 'farm_members': {
        const farmId = clampString(req.query.farmId, 64);
        if (!farmId || !(await assertFarmMembership(uid, farmId))) {
          return res.status(403).json({ error: 'Forbidden: not a member of this farm.' });
        }
        rows = await sql`SELECT * FROM farm_members WHERE farm_id = ${farmId}::uuid ORDER BY created_at ASC LIMIT ${limit} OFFSET ${offset}`;
        break;
      }
      case 'farm_crops':
        rows = await sql`SELECT * FROM farm_crops WHERE user_id = ${uid} ORDER BY created_at DESC LIMIT ${limit} OFFSET ${offset}`;
        break;
      case 'farm_livestock':
        rows = await sql`SELECT * FROM farm_livestock WHERE user_id = ${uid} ORDER BY created_at DESC LIMIT ${limit} OFFSET ${offset}`;
        break;
      case 'farm_activities':
        rows = await sql`SELECT * FROM farm_activities WHERE user_id = ${uid} ORDER BY scheduled_at ASC LIMIT ${limit} OFFSET ${offset}`;
        break;
      case 'farm_expenses':
        rows = await sql`SELECT * FROM farm_expenses WHERE user_id = ${uid} ORDER BY created_at DESC LIMIT ${limit} OFFSET ${offset}`;
        break;
      case 'farm_income':
        rows = await sql`SELECT * FROM farm_income WHERE user_id = ${uid} ORDER BY created_at DESC LIMIT ${limit} OFFSET ${offset}`;
        break;
      case 'crop_disease_reports':
        rows = await sql`SELECT * FROM crop_disease_reports WHERE user_id = ${uid} ORDER BY created_at DESC LIMIT ${Math.min(limit, 50)} OFFSET ${offset}`;
        break;
      case 'crop_recommendations':
        rows = await sql`SELECT * FROM crop_recommendations WHERE user_id = ${uid} ORDER BY created_at DESC LIMIT ${Math.min(limit, 50)} OFFSET ${offset}`;
        break;
      case 'saved_lessons':
        rows = await sql`SELECT * FROM saved_lessons WHERE user_id = ${uid} ORDER BY created_at DESC LIMIT ${limit} OFFSET ${offset}`;
        break;
      case 'ai_conversations':
        rows = await sql`SELECT * FROM ai_conversations WHERE user_id = ${uid} ORDER BY created_at ASC LIMIT ${limit} OFFSET ${offset}`;
        break;
      case 'expert_consultations':
        rows = auth && hasRole(auth, ['agricultural_expert', 'administrator'])
          ? await sql`SELECT * FROM expert_consultations ORDER BY created_at DESC LIMIT ${limit} OFFSET ${offset}`
          : await sql`SELECT * FROM expert_consultations WHERE farmer_id = ${uid} ORDER BY created_at DESC LIMIT ${Math.min(limit, 50)} OFFSET ${offset}`;
        break;
      case 'knowledge_articles':
        rows = await sql`SELECT * FROM knowledge_articles ORDER BY created_at DESC LIMIT ${limit} OFFSET ${offset}`;
        break;
      case 'market_prices':
        rows = await sql`SELECT * FROM market_prices ORDER BY created_at DESC LIMIT ${limit} OFFSET ${offset}`;
        break;
      case 'community_posts':
        rows = await sql`SELECT * FROM community_posts ORDER BY created_at DESC LIMIT ${limit} OFFSET ${offset}`;
        break;
      case 'weather_provider_logs':
        rows = await sql`SELECT * FROM weather_provider_logs ORDER BY fetched_at DESC LIMIT ${Math.min(limit, 50)} OFFSET ${offset}`;
        break;
      case 'weather_alerts':
        rows = await sql`SELECT * FROM weather_alerts WHERE user_id = ${uid} ORDER BY detected_at DESC LIMIT ${Math.min(limit, 50)} OFFSET ${offset}`;
        break;
      case 'planting_calendars':
        rows = await sql`SELECT * FROM planting_calendars WHERE user_id = ${uid} ORDER BY created_at DESC LIMIT ${Math.min(limit, 50)} OFFSET ${offset}`;
        break;
      case 'crop_suitability_assessments':
        rows = await sql`SELECT * FROM crop_suitability_assessments WHERE user_id = ${uid} ORDER BY created_at DESC LIMIT ${Math.min(limit, 50)} OFFSET ${offset}`;
        break;
      case 'agricultural_risk_reports':
        rows = await sql`SELECT * FROM agricultural_risk_reports WHERE user_id = ${uid} ORDER BY created_at DESC LIMIT ${Math.min(limit, 50)} OFFSET ${offset}`;
        break;
      case 'farming_predictions':
        rows = await sql`SELECT * FROM farming_predictions WHERE user_id = ${uid} ORDER BY created_at DESC LIMIT ${Math.min(limit, 50)} OFFSET ${offset}`;
        break;
      default:
        rows = [];
    }
    return res.status(200).json({ rows, pagination: { limit, offset, count: rows.length } });
  }

  const auth = await resolveAuthContext(req);
  if (!auth) {
    return res.status(401).json({ error: 'Authentication required' });
  }
  const uid = auth.userId;
  await sql`SELECT set_config('app.current_user_id', ${uid}, false)`.catch(() => undefined);

  if (req.method === 'POST') {
    const d = (req.body || {}) as Record<string, unknown>;

    switch (table) {
      case 'profiles':
        await sql`
          INSERT INTO profiles (
            user_id, full_name, email, country, county, town_location,
            farm_size_acres, soil_type, water_availability, farming_budget_kes,
            crops_cultivated, livestock_kept, farming_objectives,
            preferred_language, experience_level, farming_interests, ai_farm_context_consent, avatar_object_key, updated_at
          ) VALUES (
            ${uid}, ${clampString(d.full_name, 100, 'Farmer')}, ${auth.email || clampString(d.email, 160)},
            ${clampString(d.country, 80, 'Kenya')}, ${clampString(d.county, 80, 'Nakuru')}, ${clampString(d.town_location, 100)},
            ${toPositiveNumber(d.farm_size_acres, 1, 100_000)}, ${clampString(d.soil_type, 80, 'Red Volcanic Loam')},
            ${clampString(d.water_availability, 80, 'Seasonal Rain + Tank')}, ${toPositiveNumber(d.farming_budget_kes, 50000)},
            ${JSON.stringify(Array.isArray(d.crops_cultivated) ? d.crops_cultivated : [])}::jsonb,
            ${JSON.stringify(Array.isArray(d.livestock_kept) ? d.livestock_kept : [])}::jsonb,
            ${JSON.stringify(Array.isArray(d.farming_objectives) ? d.farming_objectives : [])}::jsonb,
            ${clampString(d.preferred_language, 8, 'en')}, ${clampString(d.experience_level, 40, 'Intermediate')},
            ${JSON.stringify(Array.isArray(d.farming_interests) ? d.farming_interests : [])}::jsonb,
            ${Boolean(d.ai_farm_context_consent ?? true)}, ${clampString(d.avatar_object_key, 255)}, NOW()
          )
          ON CONFLICT (user_id) DO UPDATE SET
            full_name = EXCLUDED.full_name, country = EXCLUDED.country,
            county = EXCLUDED.county, town_location = EXCLUDED.town_location,
            farm_size_acres = EXCLUDED.farm_size_acres, soil_type = EXCLUDED.soil_type,
            water_availability = EXCLUDED.water_availability, farming_budget_kes = EXCLUDED.farming_budget_kes,
            crops_cultivated = EXCLUDED.crops_cultivated, livestock_kept = EXCLUDED.livestock_kept,
            farming_objectives = EXCLUDED.farming_objectives, preferred_language = EXCLUDED.preferred_language,
            experience_level = EXCLUDED.experience_level, farming_interests = EXCLUDED.farming_interests,
            ai_farm_context_consent = EXCLUDED.ai_farm_context_consent,
            avatar_object_key = CASE WHEN EXCLUDED.avatar_object_key = '' THEN profiles.avatar_object_key ELSE EXCLUDED.avatar_object_key END,
            updated_at = NOW()
        `;
        break;
      case 'farms': {
        const lat = typeof d.latitude === 'number' && Number.isFinite(d.latitude) ? d.latitude : null;
        const lon = typeof d.longitude === 'number' && Number.isFinite(d.longitude) ? d.longitude : null;
        const elev = typeof d.elevation_m === 'number' && Number.isFinite(d.elevation_m) ? d.elevation_m : null;
        await sql`
          INSERT INTO farms (
            owner_id, farm_name, country, region, county, town_location,
            district_locality, latitude, longitude, elevation_m, size_acres,
            land_unit, terrain, soil_type, water_availability, farming_system,
            irrigation_method, main_crops_json, livestock_categories_json, description, budget_kes
          )
          VALUES (
            ${uid}, ${clampString(d.farm_name, 100, 'My Farm')}, ${clampString(d.country, 80, 'Kenya')},
            ${clampString(d.region, 80, 'Rift Valley')}, ${clampString(d.county, 80, 'Nakuru')},
            ${clampString(d.town_location, 100)}, ${clampString(d.district_locality, 100)},
            ${lat}, ${lon}, ${elev},
            ${toPositiveNumber(d.size_acres, 1, 100_000)},
            ${clampString(d.land_unit, 24, 'Acres')}, ${clampString(d.terrain, 60, 'Gentle Slope')},
            ${clampString(d.soil_type, 80, 'Red Volcanic Loam')},
            ${clampString(d.water_availability, 80, 'Seasonal Rain + Tank')},
            ${clampString(d.farming_system, 80, 'Mixed Smallholder')},
            ${clampString(d.irrigation_method, 60, 'Rainfed')},
            ${JSON.stringify(Array.isArray(d.main_crops) ? d.main_crops : [])}::jsonb,
            ${JSON.stringify(Array.isArray(d.livestock_categories) ? d.livestock_categories : [])}::jsonb,
            ${clampString(d.description, 800)}, ${toPositiveNumber(d.budget_kes, 50000)}
          )
        `;
        break;
      }
      case 'farm_members': {
        const farmId = clampString(d.farm_id, 64);
        const memberUid = clampString(d.member_user_id, 100);
        const memberRole = clampString(d.member_role, 32, 'worker');
        if (!farmId || !memberUid || !(await assertFarmMembership(uid, farmId, ['owner', 'manager']))) {
          return res.status(403).json({ error: 'Only farm owners or managers can add members.' });
        }
        await sql`
          INSERT INTO farm_members (farm_id, member_user_id, member_role, invited_by)
          VALUES (${farmId}::uuid, ${memberUid}, ${memberRole}, ${uid})
          ON CONFLICT (farm_id, member_user_id) DO UPDATE SET member_role = EXCLUDED.member_role
        `;
        break;
      }
      case 'farm_crops': {
        const actualYield = typeof d.actual_yield_kg === 'number' && Number.isFinite(d.actual_yield_kg) && d.actual_yield_kg >= 0
          ? d.actual_yield_kg
          : null;
        await sql`
          INSERT INTO farm_crops (
            user_id, crop_name, variety, farm_location, area_acres, planting_method,
            irrigation_method, planting_date, expected_harvest_days, growth_stage, status,
            notes, water_usage_liters, actual_yield_kg, harvest_notes
          ) VALUES (
            ${uid}, ${clampString(d.crop_name, 80)}, ${clampString(d.variety, 80, 'Standard')},
            ${clampString(d.farm_location, 80, 'Main Plot')}, ${toPositiveNumber(d.area_acres, 1, 50_000)},
            ${clampString(d.planting_method, 60, 'Direct Seeding')}, ${clampString(d.irrigation_method, 60, 'Rainfed')},
            ${clampString(d.planting_date, 40, new Date().toISOString())}, ${Math.round(toPositiveNumber(d.expected_harvest_days, 90, 3650))},
            ${clampString(d.growth_stage, 60, 'Planted')}, ${clampString(d.status, 30, 'Active')},
            ${clampString(d.notes, 1000)}, ${toPositiveNumber(d.water_usage_liters, 0, 10_000_000)},
            ${actualYield}, ${clampString(d.harvest_notes, 500)}
          )
        `;
        break;
      }
      case 'farm_livestock':
        await sql`
          INSERT INTO farm_livestock (
            user_id, species, herd_name, head_count, purpose, housing_type,
            vaccination_notes, next_vaccination_at, health_status, photo_object_key
          ) VALUES (
            ${uid}, ${clampString(d.species, 60)}, ${clampString(d.herd_name, 80, 'Main Flock / Herd')},
            ${Math.max(1, Math.round(toPositiveNumber(d.head_count, 1, 100_000)))},
            ${clampString(d.purpose, 60, 'Mixed')}, ${clampString(d.housing_type, 60, 'Semi-Intensive')},
            ${clampString(d.vaccination_notes, 500)},
            ${d.next_vaccination_at ? String(d.next_vaccination_at) : null},
            ${clampString(d.health_status, 40, 'Healthy')}, ${clampString(d.photo_object_key, 255)}
          )
        `;
        break;
      case 'farm_activities':
        await sql`
          INSERT INTO farm_activities (
            user_id, plot_name, crop_name, title, category, scheduled_at,
            is_completed, status, priority, assigned_member_name, season_label, notes
          )
          VALUES (
            ${uid}, ${clampString(d.plot_name, 80, 'Main Plot')}, ${clampString(d.crop_name, 80)}, ${clampString(d.title, 160)},
            ${clampString(d.category, 60, 'Planting')}, ${clampString(d.scheduled_at, 40, new Date().toISOString())},
            ${Boolean(d.is_completed ?? false)}, ${clampString(d.status, 24, Boolean(d.is_completed) ? 'Completed' : 'Pending')},
            ${clampString(d.priority, 20, 'Medium')}, ${clampString(d.assigned_member_name, 100)},
            ${clampString(d.season_label, 60)}, ${clampString(d.notes, 500)}
          )
        `;
        break;
      case 'farm_expenses':
        await sql`
          INSERT INTO farm_expenses (user_id, category, title, amount, currency)
          VALUES (${uid}, ${clampString(d.category, 60)}, ${clampString(d.title, 160)}, ${toPositiveNumber(d.amount, 0)}, ${clampString(d.currency, 8, 'KES')})
        `;
        break;
      case 'farm_income':
        await sql`
          INSERT INTO farm_income (user_id, category, title, amount, currency)
          VALUES (${uid}, ${clampString(d.category, 60)}, ${clampString(d.title, 160)}, ${toPositiveNumber(d.amount, 0)}, ${clampString(d.currency, 8, 'KES')})
        `;
        break;
      case 'saved_lessons':
        await sql`
          INSERT INTO saved_lessons (user_id, title, category, content, language, source_citation)
          VALUES (${uid}, ${clampString(d.title, 160)}, ${clampString(d.category, 60, 'AI Teacher')}, ${clampString(d.content, 8000)}, ${clampString(d.language, 8, 'en')}, ${clampString(d.source_citation, 120, 'AgriSmart AI')})
        `;
        break;
      case 'ai_conversations':
        await sql`
          INSERT INTO ai_conversations (user_id, role, message_text, language, is_placeholder)
          VALUES (${uid}, ${clampString(d.role, 20, 'user')}, ${clampString(d.message_text, 10_000)}, ${clampString(d.language, 8, 'en')}, ${Boolean(d.is_placeholder ?? false)})
        `;
        break;
      case 'crop_recommendations':
        await sql`
          INSERT INTO crop_recommendations (user_id, country, county, town_location, soil_type, water_availability, land_size_acres, budget_kes, recommended_crop, suitability_score, score_explanation, recommendation_json)
          VALUES (${uid}, ${clampString(d.country, 80, 'Kenya')}, ${clampString(d.county, 80)}, ${clampString(d.town_location, 100)}, ${clampString(d.soil_type, 80)}, ${clampString(d.water_availability, 80)}, ${toPositiveNumber(d.land_size_acres, 1, 100_000)}, ${toPositiveNumber(d.budget_kes, 0)}, ${clampString(d.recommended_crop, 80)}, ${Math.round(toPositiveNumber(d.suitability_score, 0, 100))}, ${clampString(d.score_explanation, 600)}, ${clampString(d.recommendation_json, 8000, '{}')})
        `;
        break;
      case 'crop_disease_reports':
        await sql`
          INSERT INTO crop_disease_reports (user_id, crop_name, symptoms_notes, symptom_started, watering_info, recent_activities, uncertainty_level, image_object_key, analysis_json)
          VALUES (${uid}, ${clampString(d.crop_name, 80)}, ${clampString(d.symptoms_notes, 1000)}, ${clampString(d.symptom_started, 120)}, ${clampString(d.watering_info, 120)}, ${clampString(d.recent_activities, 300)}, ${clampString(d.uncertainty_level, 200)}, ${clampString(d.image_object_key, 255)}, ${clampString(d.analysis_json, 8000, '{}')})
        `;
        break;
      case 'expert_consultations':
        await sql`
          INSERT INTO expert_consultations (farmer_id, question, status)
          VALUES (${uid}, ${clampString(d.question, 2000)}, ${clampString(d.status, 30, 'open')})
        `;
        break;
      case 'knowledge_articles':
        if (!hasRole(auth, ['content_editor', 'administrator', 'agricultural_expert'])) {
          return res.status(403).json({ error: 'Only authorized editors, experts, or administrators can publish guides.' });
        }
        await sql`
          INSERT INTO knowledge_articles (
            slug, title, category, description, full_lesson, language,
            source_organization, source_url, verification_status, last_reviewed_date,
            publication_date, editor_id, ai_assisted_draft, country_relevance, crop_relevance
          ) VALUES (
            ${clampString(d.slug, 140)}, ${clampString(d.title, 200)}, ${clampString(d.category, 80)},
            ${clampString(d.description, 400)}, ${clampString(d.full_lesson, 10_000)}, ${clampString(d.language, 8, 'en')},
            ${clampString(d.source_organization, 160)}, ${clampString(d.source_url, 300)},
            ${clampString(d.verification_status, 60, 'cited_pending_local_review')},
            ${clampString(d.last_reviewed_date, 20, '2026-01-15')},
            ${clampString(d.publication_date, 20, new Date().toISOString().slice(0, 10))},
            ${uid}, ${Boolean(d.ai_assisted_draft ?? false)},
            ${clampString(d.country_relevance, 120, 'Global')}, ${clampString(d.crop_relevance, 120, 'General')}
          )
          ON CONFLICT (slug) DO NOTHING
        `;
        break;
      case 'market_prices':
        await sql`
          INSERT INTO market_prices (
            submitted_by, commodity, category, market_location, wholesale_price, retail_price,
            currency, unit, trend, buyer_info, source_name, verification_status, data_provider, collection_date
          )
          VALUES (
            ${uid}, ${clampString(d.commodity, 120)}, ${clampString(d.category, 60)}, ${clampString(d.market_location, 120)},
            ${toPositiveNumber(d.wholesale_price, 0)}, ${toPositiveNumber(d.retail_price, 0)},
            ${clampString(d.currency, 8, 'KES')}, ${clampString(d.unit, 40, 'kg')}, ${clampString(d.trend, 20, 'Stable')},
            ${clampString(d.buyer_info, 160)}, ${clampString(d.source_name, 80, 'Farmer Submitted')},
            ${clampString(d.verification_status, 40, 'user_submitted')},
            ${clampString(d.data_provider, 120, 'Community Submitted')},
            ${clampString(d.collection_date, 30, new Date().toISOString().slice(0, 10))}
          )
        `;
        break;
      case 'community_posts':
        await sql`
          INSERT INTO community_posts (author_id, author_name, author_location, category, title, body, image_object_key)
          VALUES (${uid}, ${clampString(d.author_name, 100, 'Farmer')}, ${clampString(d.author_location, 120, 'Kenya')}, ${clampString(d.category, 60, 'General')}, ${clampString(d.title, 180)}, ${clampString(d.body, 4000)}, ${clampString(d.image_object_key, 255)})
        `;
        break;
      case 'weather_provider_logs':
        await sql`
          INSERT INTO weather_provider_logs (region, provider_name, data_classification, payload_json, status)
          VALUES (${clampString(d.region, 80)}, ${clampString(d.provider_name, 80)}, ${clampString(d.data_classification, 40, 'live_provider')}, ${JSON.stringify(d.payload_json || {})}::jsonb, ${clampString(d.status, 30, 'ok')})
        `;
        break;
      case 'planting_calendars':
        await sql`
          INSERT INTO planting_calendars (
            user_id, country, region, crop_name, variety, primary_window, alternative_window,
            land_prep_guidance, seed_prep_guidance, water_management_guidance,
            seasonal_notes, risks_and_uncertainties, explanation
          ) VALUES (
            ${uid}, ${clampString(d.country, 80, 'Kenya')}, ${clampString(d.region, 80, 'Rift Valley')},
            ${clampString(d.crop_name, 80)}, ${clampString(d.variety, 80, 'Standard')},
            ${clampString(d.primary_window, 160)}, ${clampString(d.alternative_window, 160)},
            ${clampString(d.land_prep_guidance, 600)}, ${clampString(d.seed_prep_guidance, 600)},
            ${clampString(d.water_management_guidance, 600)}, ${clampString(d.seasonal_notes, 600)},
            ${clampString(d.risks_and_uncertainties, 600)}, ${clampString(d.explanation, 800)}
          )
        `;
        break;
      case 'crop_suitability_assessments':
        await sql`
          INSERT INTO crop_suitability_assessments (
            user_id, country, region, crop_name, variety, suitability_score,
            environmental_fit, water_requirements, climate_risks, soil_limitations,
            recommended_improvements, alternative_crops, missing_data_notes, disclaimer
          ) VALUES (
            ${uid}, ${clampString(d.country, 80, 'Kenya')}, ${clampString(d.region, 80, 'Rift Valley')},
            ${clampString(d.crop_name, 80)}, ${clampString(d.variety, 80, 'Standard')},
            ${Math.round(toPositiveNumber(d.suitability_score, 50, 100))},
            ${clampString(d.environmental_fit, 600)}, ${clampString(d.water_requirements, 500)},
            ${clampString(d.climate_risks, 500)}, ${clampString(d.soil_limitations, 500)},
            ${clampString(d.recommended_improvements, 600)},
            ${JSON.stringify(Array.isArray(d.alternative_crops) ? d.alternative_crops : [])}::jsonb,
            ${clampString(d.missing_data_notes, 400)}, ${clampString(d.disclaimer, 400)}
          )
        `;
        break;
      case 'agricultural_risk_reports':
        await sql`
          INSERT INTO agricultural_risk_reports (
            user_id, country, region, crop_name, overall_risk_score, risk_category,
            weather_risk_score, soil_water_risk_score, pest_disease_risk_score,
            market_risk_score, management_risk_score, evidence_json, consequences,
            mitigation_steps, uncertainty_note
          ) VALUES (
            ${uid}, ${clampString(d.country, 80, 'Kenya')}, ${clampString(d.region, 80, 'Rift Valley')},
            ${clampString(d.crop_name, 80, 'General Farm')}, ${Math.round(toPositiveNumber(d.overall_risk_score, 0, 100))},
            ${clampString(d.risk_category, 30, 'Moderate')},
            ${Math.round(toPositiveNumber(d.weather_risk_score, 0, 100))},
            ${Math.round(toPositiveNumber(d.soil_water_risk_score, 0, 100))},
            ${Math.round(toPositiveNumber(d.pest_disease_risk_score, 0, 100))},
            ${Math.round(toPositiveNumber(d.market_risk_score, 0, 100))},
            ${Math.round(toPositiveNumber(d.management_risk_score, 0, 100))},
            ${JSON.stringify(Array.isArray(d.evidence_json) ? d.evidence_json : [])}::jsonb,
            ${clampString(d.consequences, 600)},
            ${JSON.stringify(Array.isArray(d.mitigation_steps) ? d.mitigation_steps : [])}::jsonb,
            ${clampString(d.uncertainty_note, 500)}
          )
        `;
        break;
      case 'farming_predictions':
        await sql`
          INSERT INTO farming_predictions (
            user_id, crop_name, area_acres, actual_recorded_kg, historical_avg_kg,
            formula_estimate_low_kg, formula_estimate_high_kg, ai_scenario_kg,
            data_classification, assumptions_text
          ) VALUES (
            ${uid}, ${clampString(d.crop_name, 80)}, ${toPositiveNumber(d.area_acres, 1, 50_000)},
            ${typeof d.actual_recorded_kg === 'number' ? d.actual_recorded_kg : null},
            ${toPositiveNumber(d.historical_avg_kg, 0)},
            ${toPositiveNumber(d.formula_estimate_low_kg, 0)},
            ${toPositiveNumber(d.formula_estimate_high_kg, 0)},
            ${typeof d.ai_scenario_kg === 'number' ? d.ai_scenario_kg : null},
            ${clampString(d.data_classification, 60, 'transparent_formula_and_scenario')},
            ${clampString(d.assumptions_text, 800)}
          )
        `;
        break;
    }

    await recordAuditLog({
      actorUserId: uid,
      actorRole: auth.role,
      action: 'create',
      resourceTable: table,
      ipAddress: ip,
    });

    await sql`
      INSERT INTO realtime_events (channel, event_type, payload)
      VALUES (${table}, 'upsert', ${JSON.stringify({ userId: uid, table })}::jsonb)
    `.catch(() => undefined);

    return res.status(200).json({ ok: true });
  }

  if (req.method === 'PATCH') {
    const d = (req.body || {}) as Record<string, unknown>;
    switch (table) {
      case 'farm_crops': {
        const hasYield = typeof d.actual_yield_kg === 'number' && Number.isFinite(d.actual_yield_kg) && d.actual_yield_kg >= 0;
        const hasWater = typeof d.water_usage_liters === 'number' && Number.isFinite(d.water_usage_liters) && d.water_usage_liters >= 0;
        await sql`
          UPDATE farm_crops
          SET growth_stage = ${clampString(d.growth_stage, 60, 'Planted')},
              status = ${clampString(d.status, 30, 'Active')},
              water_usage_liters = CASE WHEN ${hasWater} THEN ${Number(d.water_usage_liters || 0)} ELSE water_usage_liters END,
              actual_yield_kg = CASE WHEN ${hasYield} THEN ${Number(d.actual_yield_kg || 0)} ELSE actual_yield_kg END,
              harvest_notes = COALESCE(NULLIF(${clampString(d.harvest_notes, 500)}, ''), harvest_notes)
          WHERE user_id = ${uid}
            AND crop_name = ${clampString(d.crop_name, 80)}
            AND variety = ${clampString(d.variety, 80, 'Standard')}
            AND farm_location = ${clampString(d.farm_location, 80, 'Main Plot')}
        `;
        break;
      }
      case 'farm_livestock':
        await sql`
          UPDATE farm_livestock
          SET head_count = ${Math.max(0, Math.round(toPositiveNumber(d.head_count, 1, 100_000)))},
              health_status = ${clampString(d.health_status, 40, 'Healthy')},
              vaccination_notes = ${clampString(d.vaccination_notes, 500)}
          WHERE user_id = ${uid}
            AND species = ${clampString(d.species, 60)}
            AND herd_name = ${clampString(d.herd_name, 80)}
        `;
        break;
      case 'farm_activities':
        await sql`
          UPDATE farm_activities
          SET is_completed = ${Boolean(d.is_completed ?? false)},
              status = COALESCE(NULLIF(${clampString(d.status, 24)}, ''), status),
              priority = COALESCE(NULLIF(${clampString(d.priority, 20)}, ''), priority),
              assigned_member_name = COALESCE(NULLIF(${clampString(d.assigned_member_name, 100)}, ''), assigned_member_name),
              category = COALESCE(NULLIF(${clampString(d.category, 60)}, ''), category),
              scheduled_at = COALESCE(NULLIF(${clampString(d.scheduled_at, 40)}, '')::timestamptz, scheduled_at),
              notes = COALESCE(NULLIF(${clampString(d.notes, 500)}, ''), notes)
          WHERE user_id = ${uid}
            AND crop_name = ${clampString(d.crop_name, 80)}
            AND title = ${clampString(d.title, 160)}
        `;
        break;
      case 'knowledge_articles':
        if (!hasRole(auth, ['content_editor', 'administrator', 'agricultural_expert'])) {
          return res.status(403).json({ error: 'Only authorized editors, experts, or administrators can verify guides.' });
        }
        await sql`
          UPDATE knowledge_articles
          SET verification_status = ${clampString(d.verification_status, 60, 'verified_institution')},
              last_reviewed_date = ${clampString(d.last_reviewed_date, 20, '2026-01-15')},
              editor_id = ${uid}
          WHERE slug = ${clampString(d.slug, 140)}
        `;
        break;
      default:
        return res.status(400).json({ error: `PATCH not supported for ${table}` });
    }

    await recordAuditLog({
      actorUserId: uid,
      actorRole: auth.role,
      action: 'update',
      resourceTable: table,
      ipAddress: ip,
    });

    return res.status(200).json({ ok: true });
  }

  if (req.method === 'DELETE') {
    const key = clampString(req.query.key, 160);
    const secondary = clampString(req.query.secondary, 160);
    const tertiary = clampString(req.query.tertiary, 160);

    switch (table) {
      case 'farms':
        await sql`DELETE FROM farms WHERE owner_id = ${uid} AND (id::text = ${key} OR farm_name = ${key})`;
        break;
      case 'farm_crops':
        await sql`
          DELETE FROM farm_crops
          WHERE user_id = ${uid}
            AND crop_name = ${key}
            AND variety = ${secondary}
            AND farm_location = ${tertiary}
        `;
        break;
      case 'farm_livestock':
        await sql`
          DELETE FROM farm_livestock
          WHERE user_id = ${uid}
            AND species = ${key}
            AND herd_name = ${secondary}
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
      case 'planting_calendars':
        await sql`DELETE FROM planting_calendars WHERE user_id = ${uid} AND (id::text = ${key} OR crop_name = ${key})`;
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

    await recordAuditLog({
      actorUserId: uid,
      actorRole: auth.role,
      action: 'delete',
      resourceTable: table,
      resourceId: key,
      ipAddress: ip,
    });

    return res.status(200).json({ ok: true });
  }

  return res.status(405).json({ error: 'Method not allowed' });
}
