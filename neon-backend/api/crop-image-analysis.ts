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

const ALLOWED_IMAGE_MIME = new Set(['image/jpeg', 'image/png', 'image/webp']);
const MAX_BASE64_BYTES = 6 * 1024 * 1024;

function extractJsonObject(raw: string): Record<string, unknown> {
  const trimmed = raw.trim();
  const start = trimmed.indexOf('{');
  const end = trimmed.lastIndexOf('}');
  if (start >= 0 && end > start) {
    return JSON.parse(trimmed.slice(start, end + 1)) as Record<string, unknown>;
  }
  return JSON.parse(trimmed) as Record<string, unknown>;
}

function toCleanStringArray(value: unknown, maxItems = 6): string[] {
  if (!Array.isArray(value)) return [];
  return value
    .map((item) => clampString(item, 280))
    .filter((s) => s.length > 0 && !/\b\d+\s*(ml|g|l|oz)\s*\/\s*(l|ha|acre)/i.test(s)) // guard against unsupported pesticide dosage prescriptions
    .slice(0, maxItems);
}

export default async function handler(req: VercelRequest, res: VercelResponse) {
  if (req.method !== 'POST') {
    return res.status(405).json({ error: 'Method not allowed' });
  }

  const { geminiApiKey, gatewayBaseUrl, gatewayToken } = getAiProviderConfig();
  if (!geminiApiKey && !gatewayToken) {
    return res.status(503).json({
      error: 'Vision AI provider is not configured. Set GEMINI_API_KEY or NEON_AI_GATEWAY_TOKEN in Vercel.',
    });
  }

  const auth = await resolveAuthContext(req);
  const ip = getClientIp(req);
  const rl = await checkRateLimit(`vision:${auth?.userId || ip}`, 20, 60);
  if (!rl.allowed) {
    return res.status(429).json({ error: 'Plant Doctor rate limit exceeded. Try again shortly.' });
  }

  try {
    const body = (req.body || {}) as Record<string, unknown>;
    const cropName = clampString(body.cropName, 80, 'Unspecified Crop');
    const growthStage = clampString(body.growthStage, 80, 'Vegetative');
    const farmLocation = clampString(body.farmLocation, 140, '');
    const growingConditions = clampString(body.growingConditions, 300, '');
    const symptomNotes = clampString(body.symptomNotes, 1000, 'None provided');
    const symptomStarted = clampString(body.symptomStarted, 120, 'Unknown');
    const wateringInfo = clampString(body.wateringInfo, 120, 'Unknown');
    const recentActivities = clampString(body.recentActivities, 400, 'None');
    const imageObjectKey = clampString(body.imageObjectKey, 260, '');
    const imageSizeBytes = Math.round(toPositiveNumber(body.imageSizeBytes, 0, 10 * 1024 * 1024));

    const langMap: Record<string, string> = {
      en: 'Write all explanations clearly in English.',
      sw: 'Write all explanations clearly in Kiswahili.',
      fr: 'Write all explanations clearly in French (Français).',
      es: 'Write all explanations clearly in Spanish (Español).',
      pt: 'Write all explanations clearly in Portuguese (Português).',
      ar: 'Write all explanations clearly in Arabic (العربية).',
      hi: 'Write all explanations clearly in Hindi (हिन्दी).',
    };
    const language = clampString(body.language, 8, 'en').toLowerCase();
    const mimeType = clampString(body.mimeType, 40, 'image/jpeg').toLowerCase();
    const imageBase64 = typeof body.imageBase64 === 'string' ? body.imageBase64.trim() : undefined;

    if (imageBase64) {
      if (!ALLOWED_IMAGE_MIME.has(mimeType)) {
        return res.status(400).json({
          error: `Unsupported image format: ${mimeType}. Allowed: JPEG, PNG, WebP.`,
        });
      }
      const approxBytes = Math.floor((imageBase64.length * 3) / 4);
      if (approxBytes > MAX_BASE64_BYTES) {
        return res.status(413).json({ error: 'Uploaded image exceeds safe API inspection limit.' });
      }
    } else if (symptomNotes.length < 4) {
      return res.status(400).json({ error: 'Please upload a clear plant photo or describe the visible symptoms.' });
    }

    const langInstruction = langMap[language] || langMap.en;
    const prompt = [
      'You are an educational AI Plant Doctor assistant.',
      'CRITICAL RULES:',
      '- Never present output as a confirmed scientific or lab diagnosis.',
      '- Clearly separate directly visible symptoms from possible causes.',
      '- Never prescribe chemical pesticides, synthetic brand names, or chemical dosages.',
      '- Explain when physical field or lab inspection by an extension officer is necessary.',
      langInstruction,
      `Reported crop: ${cropName}`,
      `Growth stage: ${growthStage}`,
      `Farm location: ${farmLocation || 'Not specified'}`,
      `Growing conditions: ${growingConditions || 'Not specified'}`,
      `Farmer symptom notes: ${symptomNotes}`,
      `Symptom onset: ${symptomStarted}`,
      `Watering/rain: ${wateringInfo}`,
      `Recent farm work: ${recentActivities}`,
      'Return ONLY valid JSON with these exact keys:',
      '{',
      '  "cropIdentification": "string",',
      '  "possibleIssue": "string summary of most plausible preliminary possibilities",',
      '  "confidenceLabel": "AI Preliminary Assessment (Not a Confirmed Diagnosis)",',
      '  "uncertaintyLevel": "string explaining confidence limits and visual ambiguity",',
      '  "visibleSymptoms": "string describing ONLY what is visible/reported",',
      '  "alternativeExplanations": ["possible disease or pest-related causes..."],',
      '  "nutrientDeficiencies": ["possible nutrient deficiency hypotheses..."],',
      '  "environmentalStresses": ["possible heat, cold, water, or soil stress hypotheses..."],',
      '  "clarifyingQuestions": ["question 1", "question 2", "question 3"],',
      '  "safeNextSteps": ["safe cultural/sanitation/scouting steps, zero chemical dosages"],',
      '  "preventionRecommendations": ["long-term prevention step 1", "step 2"],',
      '  "whenToContactExpert": "clear guidance on when physical inspection is required"',
      '}',
    ].join('\n');

    let raw = '{}';
    if (geminiApiKey) {
      const parts: Array<Record<string, unknown>> = [{ text: prompt }];
      if (imageBase64) {
        parts.push({ inlineData: { mimeType, data: imageBase64 } });
      }
      const resp = await fetch(
        `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(geminiApiKey)}`,
        {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            contents: [{ role: 'user', parts }],
            generationConfig: { temperature: 0.2, responseMimeType: 'application/json', maxOutputTokens: 1400 },
          }),
        }
      );
      if (!resp.ok) {
        await recordAuditLog({
          actorUserId: auth?.userId || 'anonymous',
          actorRole: auth?.role || 'guest',
          action: 'ai_vision_failed',
          resourceTable: 'crop_health_reports',
          resourceId: cropName,
          ipAddress: ip,
          metadata: { status: resp.status },
        });
        return res.status(resp.status).json({ error: await resp.text() });
      }
      const data = (await resp.json()) as {
        candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
      };
      raw = data.candidates?.[0]?.content?.parts?.map((p) => p.text || '').join('') || '{}';
    } else {
      const contentParts: Array<Record<string, unknown>> = [{ type: 'text', text: prompt }];
      if (imageBase64) {
        contentParts.push({
          type: 'image_url',
          image_url: { url: `data:${mimeType};base64,${imageBase64}` },
        });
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
          response_format: { type: 'json_object' },
          messages: [{ role: 'user', content: contentParts }],
        }),
      });
      if (!resp.ok) {
        await recordAuditLog({
          actorUserId: auth?.userId || 'anonymous',
          actorRole: auth?.role || 'guest',
          action: 'ai_vision_failed',
          resourceTable: 'crop_health_reports',
          resourceId: cropName,
          ipAddress: ip,
          metadata: { status: resp.status },
        });
        return res.status(resp.status).json({ error: await resp.text() });
      }
      const data = (await resp.json()) as {
        choices?: Array<{ message?: { content?: string } }>;
      };
      raw = data.choices?.[0]?.message?.content || '{}';
    }

    const parsed = extractJsonObject(raw);
    const structured = {
      cropIdentification: clampString(parsed.cropIdentification, 140, cropName),
      possibleIssue: clampString(parsed.possibleIssue, 240, 'Preliminary Visual Inspection'),
      confidenceLabel: clampString(
        parsed.confidenceLabel,
        140,
        'AI Preliminary Assessment (Not a Confirmed Diagnosis)'
      ),
      uncertaintyLevel: clampString(
        parsed.uncertaintyLevel,
        400,
        'Visual photos and symptom notes alone cannot replace laboratory or physical field inspection.'
      ),
      visibleSymptoms: clampString(parsed.visibleSymptoms, 500, symptomNotes),
      alternativeExplanations: toCleanStringArray(parsed.alternativeExplanations),
      nutrientDeficiencies: toCleanStringArray(parsed.nutrientDeficiencies),
      environmentalStresses: toCleanStringArray(parsed.environmentalStresses),
      clarifyingQuestions: toCleanStringArray(parsed.clarifyingQuestions, 5),
      safeNextSteps: toCleanStringArray(parsed.safeNextSteps),
      preventionRecommendations: toCleanStringArray(parsed.preventionRecommendations),
      whenToContactExpert: clampString(
        parsed.whenToContactExpert,
        350,
        'Seek physical inspection from a certified agricultural extension officer if symptoms spread quickly or before applying any treatment.'
      ),
      isAiGenerated: true,
      assessmentSource: 'ai_preliminary',
    };

    let savedReportId: string | null = null;
    if (auth) {
      const sql = getSql();
      const inserted = await sql`
        INSERT INTO crop_health_reports (
          user_id, crop_name, growth_stage, farm_location, growing_conditions,
          visible_symptoms, crop_identification, possible_causes_json,
          nutrient_deficiency_json, environmental_stress_json, safe_management_json,
          prevention_steps_json, when_to_contact_expert, uncertainty_explanation,
          confidence_label, assessment_source, status, image_object_key, is_ai_generated
        ) VALUES (
          ${auth.userId}, ${cropName}, ${growthStage}, ${farmLocation}, ${growingConditions},
          ${structured.visibleSymptoms}, ${structured.cropIdentification},
          ${JSON.stringify(structured.alternativeExplanations)}::jsonb,
          ${JSON.stringify(structured.nutrientDeficiencies)}::jsonb,
          ${JSON.stringify(structured.environmentalStresses)}::jsonb,
          ${JSON.stringify(structured.safeNextSteps)}::jsonb,
          ${JSON.stringify(structured.preventionRecommendations)}::jsonb,
          ${structured.whenToContactExpert}, ${structured.uncertaintyLevel},
          ${structured.confidenceLabel}, 'ai_preliminary', 'under_observation', ${imageObjectKey}, TRUE
        )
        RETURNING id
      `.catch(() => []);

      savedReportId = inserted[0]?.id ? String(inserted[0].id) : null;
      if (savedReportId) {
        if (imageObjectKey) {
          await sql`
            INSERT INTO crop_health_images (report_id, user_id, bucket, object_key, mime_type, size_bytes)
            VALUES (${savedReportId}::uuid, ${auth.userId}, 'crop-photos', ${imageObjectKey}, ${mimeType}, ${imageSizeBytes})
          `.catch(() => undefined);
        }
        for (const qText of structured.clarifyingQuestions) {
          await sql`
            INSERT INTO crop_assessment_questions (report_id, user_id, question_text)
            VALUES (${savedReportId}::uuid, ${auth.userId}, ${qText})
          `.catch(() => undefined);
        }
      }
    }

    await recordAuditLog({
      actorUserId: auth?.userId || 'anonymous',
      actorRole: auth?.role || 'guest',
      action: 'ai_vision_analysis',
      resourceTable: 'crop_health_reports',
      resourceId: savedReportId || cropName,
      ipAddress: ip,
    });

    return res.status(200).json({ ...structured, reportId: savedReportId });
  } catch (err) {
    await recordAuditLog({
      actorUserId: auth?.userId || 'anonymous',
      actorRole: auth?.role || 'guest',
      action: 'ai_vision_failed',
      resourceTable: 'crop_health_reports',
      resourceId: 'error',
      ipAddress: ip,
      metadata: { message: err instanceof Error ? err.message.slice(0, 120) : 'parse_error' },
    });
    return res.status(500).json({ error: err instanceof Error ? err.message : 'Vision analysis failed' });
  }
}
