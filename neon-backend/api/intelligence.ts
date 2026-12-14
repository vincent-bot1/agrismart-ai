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

async function runGeminiJson(systemPrompt: string, userPayload: string): Promise<Record<string, unknown> | null> {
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
            generationConfig: { temperature: 0.25, responseMimeType: 'application/json', maxOutputTokens: 1200 },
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
        temperature: 0.25,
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
  if (req.method !== 'POST') {
    return res.status(405).json({ error: 'Method not allowed' });
  }

  const auth = await resolveAuthContext(req);
  const ip = getClientIp(req);
  const rl = await checkRateLimit(`intel:${auth?.userId || ip}`, 45, 60);
  if (!rl.allowed) {
    return res.status(429).json({ error: 'Intelligence rate limit exceeded.' });
  }

  const d = (req.body || {}) as Record<string, unknown>;
  const mode = clampString(d.mode, 40, 'planting_calendar');
  const country = clampString(d.country, 80, 'Kenya');
  const region = clampString(d.region, 80, 'Nakuru');
  const cropName = clampString(d.cropName, 80, 'Maize');
  const variety = clampString(d.variety, 80, 'Standard');
  const soilType = clampString(d.soilType, 80, 'Red Volcanic Loam');
  const waterAvailability = clampString(d.waterAvailability, 80, 'Seasonal Rain + Tank');
  const elevationM = d.elevationM !== undefined ? Number(d.elevationM) : null;
  const language = clampString(d.language, 8, 'en');
  const sql = getSql();

  if (mode === 'planting_calendar') {
    const rainNext14 = toPositiveNumber(d.forecastRain14dMm, 0, 2000);
    const hasIrrigation = waterAvailability.toLowerCase().includes('drip') || waterAvailability.toLowerCase().includes('borehole');
    const northernHemi = ['United States', 'Canada', 'United Kingdom', 'France', 'Germany', 'Spain', 'India'].some((c) =>
      country.toLowerCase().includes(c.toLowerCase())
    );
    const primaryWindow = northernHemi
      ? 'Spring Planting Window (March – May) after frost risk clears'
      : 'Long Rains Onset (March – April) once 20+ mm cumulative soil moisture establishes';
    const alternativeWindow = hasIrrigation
      ? 'Staggered Irrigated Cycle (Any dry-season month with drip backup for off-season market pricing)'
      : northernHemi
        ? 'Late-Summer / Autumn Short-Cycle Crop (August – September)'
        : 'Short Rains Onset (October – November) using early-maturing varieties';

    const aiPlan = await runGeminiJson(
      `Return valid JSON with keys: primaryWindow, alternativeWindow, landPrepGuidance, seedPrepGuidance, waterManagementGuidance, seasonalNotes, risksAndUncertainties, explanation. Respond in language code "${language}". Never rely on a single short forecast; combine seasonal climate, soil, irrigation, and elevation.`,
      JSON.stringify({ country, region, cropName, variety, soilType, waterAvailability, elevationM, forecastRain14dMm: rainNext14 })
    );

    const plan = {
      primaryWindow: clampString(aiPlan?.primaryWindow, 300, primaryWindow),
      alternativeWindow: clampString(aiPlan?.alternativeWindow, 300, alternativeWindow),
      landPrepGuidance: clampString(
        aiPlan?.landPrepGuidance,
        500,
        `Clear residues 2–3 weeks pre-plant, test ${soilType} pH (target 5.8–6.8), and incorporate mature compost.`
      ),
      seedPrepGuidance: clampString(
        aiPlan?.seedPrepGuidance,
        500,
        `Source certified ${variety} ${cropName} seed; treat or pre-germinate per seed pack guidelines.`
      ),
      waterManagementGuidance: clampString(
        aiPlan?.waterManagementGuidance,
        500,
        hasIrrigation
          ? 'Irrigate root zones early morning using mulch to halve evaporation.'
          : 'Construct tied ridges or sunken beds to capture rain; delay sowing until topsoil wets to 15 cm.'
      ),
      seasonalNotes: clampString(
        aiPlan?.seasonalNotes,
        500,
        `${region}, ${country} (14d outlook ${rainNext14.toFixed(1)} mm) requires balancing onset rain against mid-season dry spells.`
      ),
      risksAndUncertainties: clampString(
        aiPlan?.risksAndUncertainties,
        500,
        'Single 7-day weather forecasts cannot guarantee full-season rainfall; stagger planting dates across two blocks.'
      ),
      explanation: clampString(
        aiPlan?.explanation,
        600,
        `Combines ${cropName} (${variety}) maturity traits, ${soilType} drainage, and ${waterAvailability} access.`
      ),
    };

    if (auth && Boolean(d.saveToAccount ?? true)) {
      await sql`
        INSERT INTO planting_calendars (
          user_id, country, region, crop_name, variety, primary_window, alternative_window,
          land_prep_guidance, seed_prep_guidance, water_management_guidance, seasonal_notes,
          risks_and_uncertainties, explanation
        ) VALUES (
          ${auth.userId}, ${country}, ${region}, ${cropName}, ${variety},
          ${plan.primaryWindow}, ${plan.alternativeWindow}, ${plan.landPrepGuidance},
          ${plan.seedPrepGuidance}, ${plan.waterManagementGuidance}, ${plan.seasonalNotes},
          ${plan.risksAndUncertainties}, ${plan.explanation}
        )
      `.catch(() => undefined);
    }

    await recordAuditLog({
      actorUserId: auth?.userId || 'guest',
      actorRole: auth?.role || 'guest',
      action: 'ai_planting_calendar',
      resourceTable: 'planting_calendars',
      resourceId: cropName,
      ipAddress: ip,
    });

    return res.status(200).json({ ok: true, plan, aiGenerated: Boolean(aiPlan) });
  }

  if (mode === 'risk_analysis') {
    const rainNext7 = toPositiveNumber(d.forecastRain7dMm, 20, 1000);
    const maxTempC = toPositiveNumber(d.maxTempC, 25, 60);
    const minTempC = Number(d.minTempC ?? 14);
    const unknownSoil = soilType.toLowerCase().includes('unknown');
    const rainfed = waterAvailability.toLowerCase().includes('rainfed');

    const weatherRisk = rainNext7 < 5 || rainNext7 >= 80 || maxTempC >= 33 || minTempC <= 4 ? 72 : 34;
    const soilWaterRisk = (unknownSoil ? 25 : 10) + (rainfed ? 38 : 14);
    const pestDiseaseRisk = rainNext7 >= 40 ? 64 : 38;
    const marketRisk = ['tomatoes', 'cabbages', 'spinach', 'capsicum'].some((c) => cropName.toLowerCase().includes(c)) ? 68 : 42;
    const managementRisk = clampString(d.experienceLevel, 40) === 'Beginner' ? 56 : 32;
    const overallScore = Math.round((weatherRisk + soilWaterRisk + pestDiseaseRisk + marketRisk + managementRisk) / 5);
    const riskCategory = overallScore >= 70 ? 'High' : overallScore >= 52 ? 'Elevated' : overallScore >= 35 ? 'Moderate' : 'Low';

    const evidence = [
      `7-day weather outlook: ${rainNext7.toFixed(1)} mm rain, ${minTempC.toFixed(0)}°C–${maxTempC.toFixed(0)}°C in ${region}, ${country}.`,
      `Soil & water profile: ${soilType} under ${waterAvailability}.`,
      `Crop sensitivity (${cropName}): perishability & pest pressure factored.`,
    ];
    const mitigationSteps = [
      unknownSoil ? 'Complete a 0–20 cm laboratory soil pH & NPK test before fertilizing.' : `Maintain organic matter in ${soilType}.`,
      rainfed ? 'Add water-harvesting ridges and thick mulch before sowing.' : 'Schedule morning root-zone irrigation to reduce fungal leaf wetness.',
      'Scout 15 plants twice weekly for early pests and confirm buyers before peak harvest.',
    ];
    const consequences =
      riskCategory === 'High' || riskCategory === 'Elevated'
        ? 'Unmitigated stress could cause patchy germination, moisture shock, or price discounting at harvest peak.'
        : 'Manageable operational variance with routine field scouting and cash budgeting.';
    const uncertaintyNote =
      'Risk scores synthesize available weather forecasts and profile inputs; unmeasured soil pH, microclimate frost pockets, and sudden market shifts add uncertainty.';

    if (auth) {
      await sql`
        INSERT INTO agricultural_risk_reports (
          user_id, country, region, crop_name, overall_risk_score, risk_category,
          weather_risk_score, soil_water_risk_score, pest_disease_risk_score, market_risk_score, management_risk_score,
          evidence_json, consequences, mitigation_steps, uncertainty_note
        ) VALUES (
          ${auth.userId}, ${country}, ${region}, ${cropName}, ${overallScore}, ${riskCategory},
          ${weatherRisk}, ${soilWaterRisk}, ${pestDiseaseRisk}, ${marketRisk}, ${managementRisk},
          ${JSON.stringify(evidence)}::jsonb, ${consequences}, ${JSON.stringify(mitigationSteps)}::jsonb, ${uncertaintyNote}
        )
      `.catch(() => undefined);
    }

    return res.status(200).json({
      ok: true,
      report: {
        overallRiskScore: overallScore,
        riskCategory,
        breakdown: {
          weather: weatherRisk,
          soilAndWater: soilWaterRisk,
          pestAndDisease: pestDiseaseRisk,
          marketUncertainty: marketRisk,
          management: managementRisk,
        },
        evidence,
        consequences,
        mitigationSteps,
        uncertaintyNote,
      },
    });
  }

  if (mode === 'prediction') {
    const areaAcres = toPositiveNumber(d.areaAcres, 1, 10_000);
    const histAvg = toPositiveNumber(d.historicalAvgKg, 1200 * areaAcres, 1_000_000);
    const lowKg = Math.round(histAvg * 0.72);
    const highKg = Math.round(histAvg * 1.18);
    const aiScenarioKg = Math.round(histAvg * 0.96);
    const actualKg = d.actualRecordedKg !== undefined && d.actualRecordedKg !== null ? Number(d.actualRecordedKg) : null;
    const assumptionsText = `Based on ${areaAcres} acres of ${cropName} under ${waterAvailability} in ${region}, ${country}. Formula bands reflect -28% adverse weather to +18% optimal management; estimates are never guaranteed yields.`;

    if (auth) {
      await sql`
        INSERT INTO farming_predictions (
          user_id, crop_name, area_acres, actual_recorded_kg, historical_avg_kg,
          formula_estimate_low_kg, formula_estimate_high_kg, ai_scenario_kg, assumptions_text
        ) VALUES (
          ${auth.userId}, ${cropName}, ${areaAcres}, ${actualKg}, ${histAvg},
          ${lowKg}, ${highKg}, ${aiScenarioKg}, ${assumptionsText}
        )
      `.catch(() => undefined);
    }

    return res.status(200).json({
      ok: true,
      prediction: {
        cropName,
        areaAcres,
        actualRecordedKg: actualKg,
        historicalAvgKg: histAvg,
        formulaEstimateLowKg: lowKg,
        formulaEstimateHighKg: highKg,
        aiScenarioKg,
        assumptionsText,
      },
    });
  }

  return res.status(400).json({ error: `Unsupported intelligence mode: ${mode}` });
}
