import type { VercelRequest, VercelResponse } from '@vercel/node';
import { getSql } from '../lib/db.js';
import { getAiProviderConfig } from '../lib/neonClients.js';
import {
  checkRateLimit,
  clampString,
  getClientIp,
  recordAuditLog,
  resolveAuthContext,
  toPositiveNumber,
} from '../lib/security.js';

const EXPENSE_CATEGORIES = new Set([
  'Seeds',
  'Seedlings',
  'Fertilizer',
  'Soil improvement',
  'Irrigation',
  'Water',
  'Labour',
  'Machinery',
  'Equipment maintenance',
  'Animal feed',
  'Veterinary services',
  'Transport',
  'Packaging',
  'Storage',
  'Land preparation',
  'Other expenses',
]);

const SALE_CATEGORIES = new Set([
  'Crop Sale',
  'Livestock Sale',
  'Milk Sale',
  'Egg Sale',
  'Other Farm Income',
]);

const ASSET_CATEGORIES = new Set([
  'Tools',
  'Machinery',
  'Irrigation Equipment',
  'Storage Facilities',
  'Vehicles',
  'Livestock Equipment',
  'Other Farm Assets',
]);

async function runGeminiGuidanceJson(systemPrompt: string, userPayload: string): Promise<Record<string, unknown> | null> {
  const { geminiApiKey, gatewayBaseUrl, gatewayToken } = getAiProviderConfig();
  if (!geminiApiKey && !gatewayToken) return null;
  try {
    if (geminiApiKey) {
      const resp = await fetch(
        `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(geminiApiKey)}`,
        {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            systemInstruction: { parts: [{ text: systemPrompt }] },
            contents: [{ role: 'user', parts: [{ text: userPayload }] }],
            generationConfig: { temperature: 0.2, responseMimeType: 'application/json', maxOutputTokens: 1200 },
          }),
        }
      );
      if (!resp.ok) return null;
      const data = (await resp.json()) as {
        candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
      };
      const raw = data.candidates?.[0]?.content?.parts?.map((p) => p.text || '').join('') || '';
      return JSON.parse(raw) as Record<string, unknown>;
    }
    const resp = await fetch(`${gatewayBaseUrl}/chat/completions`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${gatewayToken}`,
      },
      body: JSON.stringify({
        model: 'google/gemini-2.5-flash',
        temperature: 0.2,
        messages: [
          { role: 'system', content: systemPrompt },
          { role: 'user', content: userPayload },
        ],
      }),
    });
    if (!resp.ok) return null;
    const data = (await resp.json()) as { choices?: Array<{ message?: { content?: string } }> };
    const raw = (data.choices?.[0]?.message?.content || '').replace(/```json|```/g, '').trim();
    return JSON.parse(raw) as Record<string, unknown>;
  } catch {
    return null;
  }
}

export default async function handler(req: VercelRequest, res: VercelResponse) {
  const auth = await resolveAuthContext(req);
  if (!auth) {
    return res.status(401).json({ error: 'Authentication required' });
  }
  const uid = auth.userId;
  const ip = getClientIp(req);
  const rl = await checkRateLimit(`farm-mgmt:${uid}:${req.method}`, 120, 60);
  if (!rl.allowed) {
    return res.status(429).json({ error: 'Rate limit exceeded. Please pause briefly.' });
  }

  const sql = getSql();
  await sql`SELECT set_config('app.current_user_id', ${uid}, false)`.catch(() => undefined);

  const entity = clampString(req.query.entity || (req.body as Record<string, unknown> | undefined)?.entity, 48, 'summary');

  if (req.method === 'GET') {
    const limit = Math.min(100, Math.max(1, Number(req.query.limit || 100) || 100));
    const farmNameFilter = clampString(req.query.farmName, 100, '');

    switch (entity) {
      case 'plots': {
        const rows = await sql`
          SELECT * FROM farm_plots
          WHERE user_id = ${uid}
            AND (${farmNameFilter} = '' OR farm_name = ${farmNameFilter})
          ORDER BY layout_row ASC, layout_col ASC, created_at DESC
          LIMIT ${limit}
        `;
        return res.status(200).json({ rows });
      }
      case 'irrigation': {
        const rows = await sql`
          SELECT * FROM irrigation_logs
          WHERE user_id = ${uid}
          ORDER BY logged_at DESC
          LIMIT ${limit}
        `;
        return res.status(200).json({ rows });
      }
      case 'soil': {
        const rows = await sql`
          SELECT * FROM soil_tests
          WHERE user_id = ${uid}
          ORDER BY test_date DESC
          LIMIT ${limit}
        `;
        return res.status(200).json({ rows });
      }
      case 'expenses': {
        const category = clampString(req.query.category, 60, '');
        const crop = clampString(req.query.crop, 80, '');
        const rows = await sql`
          SELECT * FROM farm_expenses
          WHERE user_id = ${uid}
            AND (${category} = '' OR category = ${category})
            AND (${crop} = '' OR crop_or_activity ILIKE ${`%${crop}%`})
            AND (${farmNameFilter} = '' OR farm_name = ${farmNameFilter})
          ORDER BY expense_date DESC, created_at DESC
          LIMIT ${limit}
        `;
        return res.status(200).json({ rows });
      }
      case 'income_sales': {
        const rows = await sql`
          SELECT * FROM farm_income_sales
          WHERE user_id = ${uid}
            AND (${farmNameFilter} = '' OR farm_name = ${farmNameFilter})
          ORDER BY sale_date DESC
          LIMIT ${limit}
        `;
        return res.status(200).json({ rows });
      }
      case 'harvests': {
        const rows = await sql`
          SELECT * FROM crop_harvests
          WHERE user_id = ${uid}
          ORDER BY harvest_date DESC
          LIMIT ${limit}
        `;
        return res.status(200).json({ rows });
      }
      case 'assets': {
        const assets = await sql`
          SELECT * FROM farm_assets
          WHERE user_id = ${uid}
          ORDER BY next_maintenance_date ASC NULLS LAST, created_at DESC
          LIMIT ${limit}
        `;
        const maintenanceLogs = await sql`
          SELECT * FROM asset_maintenance_logs
          WHERE user_id = ${uid}
          ORDER BY service_date DESC
          LIMIT ${limit}
        `;
        return res.status(200).json({ rows: assets, maintenanceLogs });
      }
      case 'analytics': {
        const [expAgg] = await sql`
          SELECT COALESCE(SUM(amount), 0)::double precision AS total_expenses, COUNT(*)::int AS expense_count
          FROM farm_expenses WHERE user_id = ${uid}
        `;
        const [salesAgg] = await sql`
          SELECT COALESCE(SUM(total_amount), 0)::double precision AS total_sales,
                 COALESCE(SUM(quantity), 0)::double precision AS total_units_sold,
                 COUNT(*)::int AS sales_count
          FROM farm_income_sales WHERE user_id = ${uid}
        `;
        const [legacyIncomeAgg] = await sql`
          SELECT COALESCE(SUM(amount), 0)::double precision AS legacy_income, COUNT(*)::int AS legacy_count
          FROM farm_income WHERE user_id = ${uid}
        `;
        const [harvestAgg] = await sql`
          SELECT COALESCE(SUM(actual_yield_kg), 0)::double precision AS total_yield_kg,
                 COALESCE(SUM(post_harvest_loss_kg), 0)::double precision AS total_loss_kg,
                 COUNT(*)::int AS harvest_count
          FROM crop_harvests WHERE user_id = ${uid}
        `;
        const totalExpenses = Number(expAgg?.total_expenses || 0);
        const totalIncome = Number(salesAgg?.total_sales || 0) + Number(legacyIncomeAgg?.legacy_income || 0);
        const netResult = totalIncome - totalExpenses;
        const totalYieldKg = Number(harvestAgg?.total_yield_kg || 0);
        const totalUnitsSold = Number(salesAgg?.total_units_sold || 0);
        const incompleteFlags: string[] = [];
        if (Number(expAgg?.expense_count || 0) === 0) incompleteFlags.push('No farm expenses recorded yet.');
        if (Number(salesAgg?.sales_count || 0) + Number(legacyIncomeAgg?.legacy_count || 0) === 0) {
          incompleteFlags.push('No sales or income records recorded yet.');
        }
        if (totalYieldKg <= 0) incompleteFlags.push('No actual harvest quantities recorded yet.');

        return res.status(200).json({
          ok: true,
          analytics: {
            totalExpenses,
            totalIncome,
            grossMarginPct: totalIncome > 0 ? Number((((totalIncome - totalExpenses) / totalIncome) * 100).toFixed(1)) : null,
            netOperatingResult: netResult,
            costPerUnitProduced: totalYieldKg > 0 ? Number((totalExpenses / totalYieldKg).toFixed(2)) : null,
            revenuePerUnitSold: totalUnitsSold > 0 ? Number((totalIncome / totalUnitsSold).toFixed(2)) : null,
            totalYieldKg,
            totalPostHarvestLossKg: Number(harvestAgg?.total_loss_kg || 0),
            isConfirmedProfit: incompleteFlags.length === 0,
            incompleteDataWarnings: incompleteFlags,
            formulaDisclosure:
              'Net Operating Result = Recorded Farm Income - Recorded Farm Expenses. Cost/unit divides total recorded expenses by recorded harvest kg; missing records make results preliminary only.',
          },
        });
      }
      default:
        return res.status(400).json({ error: `Unsupported entity: ${entity}` });
    }
  }

  if (req.method === 'POST') {
    const d = (req.body || {}) as Record<string, unknown>;

    switch (entity) {
      case 'plots': {
        const unit = clampString(d.size_unit, 24, 'Acres');
        const sizeVal = toPositiveNumber(d.size_value, 1, 100_000);
        const acres = unit === 'Hectares' ? sizeVal * 2.47105 : unit === 'Square metres' ? sizeVal / 4046.8564 : sizeVal;
        await sql`
          INSERT INTO farm_plots (
            user_id, farm_name, plot_name, plot_code, size_value, size_unit, size_acres,
            soil_type, current_crop, previous_crop, rotation_history_json,
            planting_date, expected_harvest_date, irrigation_method, field_status,
            layout_row, layout_col, notes
          ) VALUES (
            ${uid}, ${clampString(d.farm_name, 100, 'Main Farm')}, ${clampString(d.plot_name, 80, 'Block A')},
            ${clampString(d.plot_code, 30, 'PLOT-A')}, ${sizeVal}, ${unit}, ${acres},
            ${clampString(d.soil_type, 80, 'Red Volcanic Loam')}, ${clampString(d.current_crop, 80)},
            ${clampString(d.previous_crop, 80)}, ${JSON.stringify(Array.isArray(d.rotation_history) ? d.rotation_history : [])}::jsonb,
            ${d.planting_date ? String(d.planting_date) : null},
            ${d.expected_harvest_date ? String(d.expected_harvest_date) : null},
            ${clampString(d.irrigation_method, 60, 'Rainfed')},
            ${clampString(d.field_status, 30, 'Active')},
            ${Math.max(0, Math.round(toPositiveNumber(d.layout_row, 0, 20)))},
            ${Math.max(0, Math.round(toPositiveNumber(d.layout_col, 0, 20)))},
            ${clampString(d.notes, 800)}
          )
        `;
        break;
      }
      case 'irrigation': {
        await sql`
          INSERT INTO irrigation_logs (
            user_id, farm_name, plot_name, crop_name, growth_stage, soil_type, plot_size_acres,
            irrigation_method, water_source, water_applied_liters, duration_minutes, recent_rainfall_mm,
            soil_moisture_observation, water_availability_note, measurement_source, weather_context,
            scheduled_next_at, notes
          ) VALUES (
            ${uid}, ${clampString(d.farm_name, 100, 'Main Farm')}, ${clampString(d.plot_name, 80, 'Main Plot')},
            ${clampString(d.crop_name, 80, 'Maize')}, ${clampString(d.growth_stage, 60, 'Vegetative')},
            ${clampString(d.soil_type, 80, 'Red Volcanic Loam')}, ${toPositiveNumber(d.plot_size_acres, 1, 50_000)},
            ${clampString(d.irrigation_method, 60, 'Drip')}, ${clampString(d.water_source, 80, 'Rainwater Tank')},
            ${toPositiveNumber(d.water_applied_liters, 0, 50_000_000)},
            ${Math.round(toPositiveNumber(d.duration_minutes, 0, 10_000))},
            ${toPositiveNumber(d.recent_rainfall_mm, 0, 2000)},
            ${clampString(d.soil_moisture_observation, 60, 'Moist')},
            ${clampString(d.water_availability_note, 120, 'Adequate')},
            ${['farmer_observation', 'estimated', 'sensor'].includes(String(d.measurement_source || '')) ? String(d.measurement_source) : 'farmer_observation'},
            ${clampString(d.weather_context, 240)},
            ${d.scheduled_next_at ? String(d.scheduled_next_at) : null},
            ${clampString(d.notes, 600)}
          )
        `;
        break;
      }
      case 'soil': {
        const ph = typeof d.ph_value === 'number' && Number.isFinite(d.ph_value) && d.ph_value > 0 && d.ph_value <= 14 ? d.ph_value : null;
        const om = typeof d.organic_matter_pct === 'number' && Number.isFinite(d.organic_matter_pct) && d.organic_matter_pct >= 0 && d.organic_matter_pct <= 100 ? d.organic_matter_pct : null;
        await sql`
          INSERT INTO soil_tests (
            user_id, farm_name, plot_name, soil_type, ph_value, organic_matter_pct,
            nitrogen_level, phosphorus_level, potassium_level, lab_tested,
            lab_or_source_name, observations, conservation_practices, test_date
          ) VALUES (
            ${uid}, ${clampString(d.farm_name, 100, 'Main Farm')}, ${clampString(d.plot_name, 80, 'Main Plot')},
            ${clampString(d.soil_type, 80, 'Red Volcanic Loam')}, ${ph}, ${om},
            ${clampString(d.nitrogen_level, 40, 'Not tested')},
            ${clampString(d.phosphorus_level, 40, 'Not tested')},
            ${clampString(d.potassium_level, 40, 'Not tested')},
            ${Boolean(d.lab_tested ?? false)},
            ${clampString(d.lab_or_source_name, 120, Boolean(d.lab_tested) ? 'Laboratory Test' : 'Farmer Field Observation')},
            ${clampString(d.observations, 800)},
            ${clampString(d.conservation_practices, 500)},
            ${clampString(d.test_date, 40, new Date().toISOString())}
          )
        `;
        break;
      }
      case 'expenses': {
        const cat = EXPENSE_CATEGORIES.has(String(d.category || '')) ? String(d.category) : 'Other expenses';
        await sql`
          INSERT INTO farm_expenses (
            user_id, farm_name, category, title, amount, currency,
            crop_or_activity, expense_date, receipt_object_key, fx_rate_note, notes
          ) VALUES (
            ${uid}, ${clampString(d.farm_name, 100, 'Main Farm')}, ${cat},
            ${clampString(d.title, 160, cat)}, ${toPositiveNumber(d.amount, 0, 100_000_000)},
            ${clampString(d.currency, 8, 'KES')}, ${clampString(d.crop_or_activity, 100)},
            ${clampString(d.expense_date, 40, new Date().toISOString())},
            ${clampString(d.receipt_object_key, 260)},
            ${clampString(d.fx_rate_note, 160, 'KES base; reference rates updated 2026-03-01')},
            ${clampString(d.notes, 600)}
          )
        `;
        break;
      }
      case 'income_sales': {
        const cat = SALE_CATEGORIES.has(String(d.sale_category || '')) ? String(d.sale_category) : 'Crop Sale';
        const qty = toPositiveNumber(d.quantity, 1, 10_000_000);
        const unitPrice = toPositiveNumber(d.unit_price, 0, 100_000_000);
        const total = toPositiveNumber(d.total_amount, qty * unitPrice, 1_000_000_000);
        await sql`
          INSERT INTO farm_income_sales (
            user_id, farm_name, sale_category, item_name, quantity, unit, unit_price,
            total_amount, currency, buyer_name, sale_date, fx_rate_note, notes
          ) VALUES (
            ${uid}, ${clampString(d.farm_name, 100, 'Main Farm')}, ${cat},
            ${clampString(d.item_name, 120, cat)}, ${qty}, ${clampString(d.unit, 32, 'kg')}, ${unitPrice},
            ${total}, ${clampString(d.currency, 8, 'KES')}, ${clampString(d.buyer_name, 120)},
            ${clampString(d.sale_date, 40, new Date().toISOString())},
            ${clampString(d.fx_rate_note, 160, 'KES base; reference rates updated 2026-03-01')},
            ${clampString(d.notes, 600)}
          )
        `;
        break;
      }
      case 'harvests': {
        const expected = typeof d.expected_yield_kg === 'number' && Number.isFinite(d.expected_yield_kg) && d.expected_yield_kg >= 0
          ? d.expected_yield_kg : null;
        const actual = typeof d.actual_yield_kg === 'number' && Number.isFinite(d.actual_yield_kg) && d.actual_yield_kg >= 0
          ? d.actual_yield_kg : null;
        await sql`
          INSERT INTO crop_harvests (
            user_id, farm_name, plot_name, crop_name, variety, season_label, area_acres,
            planting_date, expected_yield_kg, actual_yield_kg, harvest_date, yield_unit,
            quality_grade, post_harvest_loss_kg, storage_location, notes
          ) VALUES (
            ${uid}, ${clampString(d.farm_name, 100, 'Main Farm')}, ${clampString(d.plot_name, 80, 'Main Plot')},
            ${clampString(d.crop_name, 80, 'Maize')}, ${clampString(d.variety, 80, 'Standard')},
            ${clampString(d.season_label, 60, '2026 Season A')}, ${toPositiveNumber(d.area_acres, 1, 50_000)},
            ${d.planting_date ? String(d.planting_date) : null}, ${expected}, ${actual},
            ${clampString(d.harvest_date, 40, new Date().toISOString())}, ${clampString(d.yield_unit, 32, 'kg')},
            ${clampString(d.quality_grade, 40, 'Grade A')}, ${toPositiveNumber(d.post_harvest_loss_kg, 0, 10_000_000)},
            ${clampString(d.storage_location, 120, 'On-farm Dry Store')}, ${clampString(d.notes, 600)}
          )
        `;
        break;
      }
      case 'assets': {
        const cat = ASSET_CATEGORIES.has(String(d.asset_category || '')) ? String(d.asset_category) : 'Tools';
        await sql`
          INSERT INTO farm_assets (
            user_id, asset_name, asset_category, assigned_farm_name, assigned_plot_name,
            purchase_date, purchase_cost, currency, condition_status,
            last_maintenance_date, next_maintenance_date, maintenance_notes
          ) VALUES (
            ${uid}, ${clampString(d.asset_name, 120, 'Farm Tool')}, ${cat},
            ${clampString(d.assigned_farm_name, 100, 'Main Farm')}, ${clampString(d.assigned_plot_name, 80)},
            ${d.purchase_date ? String(d.purchase_date) : null},
            ${toPositiveNumber(d.purchase_cost, 0, 100_000_000)}, ${clampString(d.currency, 8, 'KES')},
            ${clampString(d.condition_status, 40, 'Good')},
            ${d.last_maintenance_date ? String(d.last_maintenance_date) : null},
            ${d.next_maintenance_date ? String(d.next_maintenance_date) : null},
            ${clampString(d.maintenance_notes, 600)}
          )
        `;
        break;
      }
      case 'ai_soil_rotation_advice': {
        const mode = clampString(d.adviceType, 40, 'soil');
        const language = clampString(d.language, 8, 'en');
        const soilType = clampString(d.soilType, 80, 'Red Volcanic Loam');
        const ph = d.phValue !== undefined && d.phValue !== null ? Number(d.phValue) : null;
        const currentCrop = clampString(d.currentCrop, 80, 'Maize');
        const previousCrop = clampString(d.previousCrop, 80, '');
        const region = clampString(d.region, 80, 'Nakuru');
        const country = clampString(d.country, 80, 'Kenya');

        const systemPrompt =
          mode === 'rotation'
            ? `You are an agronomy educator. Return JSON with keys: nextCropSuggestions (string[]), rationale (string), soilDiseaseBreakNote (string), regionalCaveat (string). Tailor suggestions to crop, soil, climate, and ${region}, ${country}. Never claim universal crop rotation rules. Respond in language code "${language}".`
            : `You are a soil conservation educator. Return JSON with keys: interpretation (string), conservationSteps (string[]), labTestingAdvice (string), safetyDisclaimer (string). NEVER fabricate soil test measurements, NEVER equate AI estimates to certified lab soil tests, and NEVER generate specific chemical or fertilizer dosages. Respond in language code "${language}".`;

        const ai = await runGeminiGuidanceJson(
          systemPrompt,
          JSON.stringify({ soilType, phValue: ph, currentCrop, previousCrop, region, country, observations: clampString(d.observations, 400) })
        );

        const fallback =
          mode === 'rotation'
            ? {
                nextCropSuggestions: ['Dry Beans / Legumes', 'Short-Cycle Brassicas (Kale/Cabbage)', 'Cover Crop / Green Manure'],
                rationale: `Following ${currentCrop} on ${soilType} with a nitrogen-fixing legume or distinct plant family helps interrupt soil-borne pests and diversify root depth.`,
                soilDiseaseBreakNote: 'Avoid replanting closely related crop families back-to-back on the same plot.',
                regionalCaveat: `Crop rotation suitability varies by ${region}, ${country} rainfall onset, elevation, and local market demand—verify with local extension officers.`,
              }
            : {
                interpretation: ph === null
                  ? `No laboratory pH or NPK reading was provided for ${soilType}. Visual observation alone cannot measure nutrient availability.`
                  : `Recorded pH ${ph.toFixed(1)} on ${soilType}. Soil pH influences how roots access nitrogen, phosphorus, and micronutrients.`,
                conservationSteps: [
                  'Add well-decomposed compost or farmyard manure to build organic matter and water retention.',
                  'Maintain surface mulch or cover crops to reduce topsoil erosion during heavy rain.',
                  'Avoid cultivating wet clay/heavy soils to minimize compaction and hardpan formation.',
                ],
                labTestingAdvice: 'Submit a composite 0–20 cm topsoil sample to an accredited agricultural soil laboratory before buying soil amendments.',
                safetyDisclaimer: 'Educational guidance only. AgriSmart AI never generates chemical or fertilizer dosages and does not replace laboratory soil analysis.',
              };

        return res.status(200).json({ ok: true, aiGenerated: Boolean(ai), guidance: ai || fallback });
      }
      default:
        return res.status(400).json({ error: `Unsupported POST entity: ${entity}` });
    }

    await recordAuditLog({
      actorUserId: uid,
      actorRole: auth.role,
      action: 'create',
      resourceTable: `farm_mgmt_${entity}`,
      ipAddress: ip,
    });
    return res.status(200).json({ ok: true });
  }

  if (req.method === 'DELETE') {
    const id = clampString(req.query.id, 64);
    if (!id) return res.status(400).json({ error: 'Missing id' });
    switch (entity) {
      case 'plots':
        await sql`DELETE FROM farm_plots WHERE user_id = ${uid} AND id::text = ${id}`;
        break;
      case 'irrigation':
        await sql`DELETE FROM irrigation_logs WHERE user_id = ${uid} AND id::text = ${id}`;
        break;
      case 'soil':
        await sql`DELETE FROM soil_tests WHERE user_id = ${uid} AND id::text = ${id}`;
        break;
      case 'expenses':
        await sql`DELETE FROM farm_expenses WHERE user_id = ${uid} AND id::text = ${id}`;
        break;
      case 'income_sales':
        await sql`DELETE FROM farm_income_sales WHERE user_id = ${uid} AND id::text = ${id}`;
        break;
      case 'harvests':
        await sql`DELETE FROM crop_harvests WHERE user_id = ${uid} AND id::text = ${id}`;
        break;
      case 'assets':
        await sql`DELETE FROM farm_assets WHERE user_id = ${uid} AND id::text = ${id}`;
        break;
      default:
        return res.status(400).json({ error: `Unsupported DELETE entity: ${entity}` });
    }
    return res.status(200).json({ ok: true });
  }

  return res.status(405).json({ error: 'Method not allowed' });
}
