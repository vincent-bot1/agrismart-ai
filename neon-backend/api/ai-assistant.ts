import type { VercelRequest, VercelResponse } from '@vercel/node';
import { getSql } from '../lib/db.js';
import { getAiProviderConfig } from '../lib/neonClients.js';
import {
  checkRateLimit,
  clampString,
  getClientIp,
  recordAuditLog,
  resolveAuthContext,
} from '../lib/security.js';

export type AdvisorSpecialty =
  | 'CROP_FARMING'
  | 'LIVESTOCK_FARMING'
  | 'SOIL_MANAGEMENT'
  | 'IRRIGATION'
  | 'AGRIBUSINESS'
  | 'FARM_PLANNING'
  | 'CROP_PROBLEM'
  | 'LEARNING_TUTOR';

const SPECIALTY_PROMPTS: Record<AdvisorSpecialty, string> = {
  CROP_FARMING:
    'Specialize as a Global Crop Farming Advisor covering climate-adapted varieties, spacing, seedbed prep, crop nutrition, elevation zones, and harvest timing across diverse regions.',
  LIVESTOCK_FARMING:
    'Specialize as a Livestock & Poultry Advisor covering housing, balanced rations, biosecurity, vaccination timing, and humane care.',
  SOIL_MANAGEMENT:
    'Specialize as a Soil Health Advisor covering pH testing, organic matter/composting, erosion control, and targeted NPK/micronutrient stewardship.',
  IRRIGATION:
    'Specialize as an Irrigation & Water Advisor covering drip vs. furrow efficiency, moisture scheduling, rainwater harvesting, and root-zone conservation.',
  AGRIBUSINESS:
    'Specialize as an Agribusiness & Market Advisor covering cost-per-acre, break-even pricing, cooperative aggregation, grading, and buyer linkages.',
  FARM_PLANNING:
    'Specialize as a Farm Planning Advisor covering seasonal crop rotation, intercropping calendars, labor scheduling, and capital budgeting.',
  CROP_PROBLEM:
    'Specialize as an Integrated Pest & Disease Advisor covering field scouting, cultural/biological IPM controls, safe resistance rotation, and when to seek lab/extension inspection.',
  LEARNING_TUTOR:
    'Specialize as a Multilingual Agricultural Learning Tutor explaining WHY each practice works, concrete small-plot examples, mistakes to avoid, and follow-up lessons.',
};

const LANGUAGE_INSTRUCTIONS: Record<string, string> = {
  en: 'Respond clearly in English.',
  sw: 'Respond clearly in Kiswahili.',
  fr: 'Respond clearly in French (Français).',
  es: 'Respond clearly in Spanish (Español).',
  pt: 'Respond clearly in Portuguese (Português).',
  ar: 'Respond clearly in Arabic (العربية).',
  hi: 'Respond clearly in Hindi (हिन्दी).',
};

const LIMITATION_BY_LANG: Record<string, string> = {
  en: 'AI guidance is educational; verify chemical/veterinary dosages or severe outbreaks with a certified extension officer.',
  sw: 'Mwongozo huu wa AI ni wa kielimu; thibitisha kipimo cha kemikali au ugonjwa na afisa ugani.',
  fr: 'Ce guide IA est éducatif ; vérifiez les dosages chimiques ou vétérinaires auprès d’un conseiller agricole certifié.',
  es: 'Esta guía de IA es educativa; verifique dosis químicas o veterinarias con un técnico agrónomo certificado.',
  pt: 'Esta orientação de IA é educativa; confirme dosagens químicas ou veterinárias com um engenheiro agrônomo certificado.',
  ar: 'هذا التوجيه من الذكاء الاصطناعي تعليمي؛ تحقق من الجرعات الكيميائية أو البيطرية مع مرشد زراعي معتمد.',
  hi: 'यह एआई मार्गदर्शन शैक्षिक है; रासायनिक या पशु चिकित्सा खुराक की पुष्टि प्रमाणित कृषि अधिकारी से करें।',
};

async function callGeminiOrGateway(systemPrompt: string, userPrompt: string): Promise<{
  answer: string;
  provider: string;
}> {
  const { geminiApiKey, gatewayBaseUrl, gatewayToken } = getAiProviderConfig();

  if (geminiApiKey) {
    const resp = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(geminiApiKey)}`,
      {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          systemInstruction: { parts: [{ text: systemPrompt }] },
          contents: [{ role: 'user', parts: [{ text: userPrompt }] }],
          generationConfig: { temperature: 0.35, maxOutputTokens: 1200 },
        }),
      }
    );
    if (!resp.ok) {
      throw new Error(`Gemini API failed (${resp.status}): ${await resp.text()}`);
    }
    const data = (await resp.json()) as {
      candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
    };
    const text = data.candidates?.[0]?.content?.parts?.map((p) => p.text || '').join('').trim() || '';
    return { answer: text, provider: 'gemini-2.5-flash' };
  }

  if (gatewayToken) {
    const resp = await fetch(`${gatewayBaseUrl}/chat/completions`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${gatewayToken}`,
      },
      body: JSON.stringify({
        model: 'google/gemini-2.5-flash',
        temperature: 0.35,
        messages: [
          { role: 'system', content: systemPrompt },
          { role: 'user', content: userPrompt },
        ],
      }),
    });
    if (!resp.ok) {
      throw new Error(`Neon AI Gateway failed (${resp.status}): ${await resp.text()}`);
    }
    const data = (await resp.json()) as {
      choices?: Array<{ message?: { content?: string } }>;
    };
    return {
      answer: data.choices?.[0]?.message?.content?.trim() || '',
      provider: 'neon-ai-gateway',
    };
  }

  throw new Error('Neither GEMINI_API_KEY nor NEON_AI_GATEWAY_TOKEN is configured.');
}

export default async function handler(req: VercelRequest, res: VercelResponse) {
  if (req.method !== 'POST') {
    return res.status(405).json({ error: 'Method not allowed' });
  }

  const { geminiApiKey, gatewayToken } = getAiProviderConfig();
  if (!geminiApiKey && !gatewayToken) {
    return res.status(503).json({
      error: 'AI provider is not configured. Set GEMINI_API_KEY or NEON_AI_GATEWAY_TOKEN in Vercel.',
    });
  }

  const sql = getSql();
  const providerRows = await sql`
    SELECT enabled FROM data_providers WHERE provider_key = 'google_gemini' LIMIT 1
  `.catch(() => []);
  if (providerRows.length > 0 && providerRows[0]?.enabled === false) {
    return res.status(503).json({ error: 'AI Intelligence Engine is currently paused by the administrator.' });
  }

  const auth = await resolveAuthContext(req);
  const ip = getClientIp(req);
  const rl = await checkRateLimit(`ai:${auth?.userId || ip}`, 40, 60);
  if (!rl.allowed) {
    return res.status(429).json({ error: 'AI rate limit exceeded. Please wait a minute before asking again.' });
  }

  try {
    const body = (req.body || {}) as Record<string, unknown>;
    const question = clampString(body.question, 2500);
    if (!question) {
      return res.status(400).json({ error: 'Question cannot be empty.' });
    }
    const rawLang = clampString(body.language, 8, 'en').toLowerCase();
    const language = LANGUAGE_INSTRUCTIONS[rawLang] ? rawLang : 'en';
    const rawSpecialty = clampString(body.specialty, 40, 'LEARNING_TUTOR') as AdvisorSpecialty;
    const specialty: AdvisorSpecialty = SPECIALTY_PROMPTS[rawSpecialty] ? rawSpecialty : 'LEARNING_TUTOR';

    let dbContext: Record<string, unknown> = {};
    if (auth) {
      const [profileRows, farmRows, cropRows, livestockRows, activityRows, weatherAlerts, financeSummary] = await Promise.all([
        sql`SELECT country, county, town_location, farm_size_acres, soil_type, water_availability, farming_budget_kes, crops_cultivated, livestock_kept, ai_farm_context_consent FROM profiles WHERE user_id = ${auth.userId} LIMIT 1`.catch(() => []),
        sql`SELECT farm_name, country, region, county, town_location, elevation_m, soil_type, water_availability, farming_system FROM farms WHERE owner_id = ${auth.userId} ORDER BY created_at DESC LIMIT 5`.catch(() => []),
        sql`SELECT crop_name, variety, area_acres, growth_stage, irrigation_method, water_usage_liters, actual_yield_kg FROM farm_crops WHERE user_id = ${auth.userId} AND status = 'Active' LIMIT 10`.catch(() => []),
        sql`SELECT species, herd_name, head_count, health_status FROM farm_livestock WHERE user_id = ${auth.userId} LIMIT 10`.catch(() => []),
        sql`SELECT crop_name, title, category, scheduled_at FROM farm_activities WHERE user_id = ${auth.userId} AND is_completed = FALSE ORDER BY scheduled_at ASC LIMIT 8`.catch(() => []),
        sql`SELECT alert_type, severity, title, guidance FROM weather_alerts WHERE user_id = ${auth.userId} AND is_active = TRUE ORDER BY detected_at DESC LIMIT 4`.catch(() => []),
        sql`SELECT COALESCE((SELECT SUM(amount) FROM farm_income WHERE user_id = ${auth.userId}), 0) AS total_income, COALESCE((SELECT SUM(amount) FROM farm_expenses WHERE user_id = ${auth.userId}), 0) AS total_expense`.catch(() => []),
      ]);
      const prof = (profileRows[0] || {}) as Record<string, unknown>;
      if (prof.ai_farm_context_consent !== false) {
        dbContext = {
          savedProfile: prof,
          registeredFarms: farmRows,
          activeCrops: cropRows,
          livestock: livestockRows,
          upcomingTasks: activityRows,
          activeWeatherAlerts: weatherAlerts,
          financials: financeSummary[0] || {},
        };
      }
    }

    const langInstruction = LANGUAGE_INSTRUCTIONS[language];
    const systemPrompt = [
      'You are AgriSmart AI, a global agricultural intelligence advisor helping farmers worldwide (East Africa, West/Southern Africa, Americas, Europe, South Asia, Australia) with local climate, soil, crop, and livestock decisions.',
      SPECIALTY_PROMPTS[specialty],
      'Always explain WHY recommended practices work, give a concrete small-plot practical example, list safety precautions/mistakes to avoid, and cite verified organizations (FAO, CGIAR, KALRO, World Bank, University Extension) when provided.',
      'Keep standard scientific/metric units clear (mm, °C, kg, acres/ha). Be honest about uncertainty, avoid fabricating weather/yields/market prices, and advise consulting a certified extension officer or veterinarian for high-risk chemical or disease decisions.',
      langInstruction,
    ].join(' ');

    const userPayload = JSON.stringify({
      question,
      specialty,
      clientProfileContext: body.profileContext || {},
      clientFarmContext: body.farmContext || {},
      neonFarmContext: dbContext,
      retrievedSources: body.retrievedSources || [],
    });

    const { answer, provider } = await callGeminiOrGateway(systemPrompt, userPayload);

    await recordAuditLog({
      actorUserId: auth?.userId || 'anonymous',
      actorRole: auth?.role || 'guest',
      action: 'ai_request',
      resourceTable: 'ai_conversations',
      resourceId: specialty,
      ipAddress: ip,
      metadata: { language, provider, hasDbContext: Object.keys(dbContext).length > 0 },
    });

    return res.status(200).json({
      answer,
      specialty,
      provider,
      language,
      limitations: LIMITATION_BY_LANG[language] || LIMITATION_BY_LANG.en,
    });
  } catch (err) {
    return res.status(500).json({ error: err instanceof Error ? err.message : 'AI assistant error' });
  }
}
