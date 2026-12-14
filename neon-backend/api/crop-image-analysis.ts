import type { VercelRequest, VercelResponse } from '@vercel/node';
import { getAiProviderConfig } from '../lib/neonClients.js';
import {
  checkRateLimit,
  clampString,
  getClientIp,
  recordAuditLog,
  resolveAuthContext,
} from '../lib/security.js';

function extractJsonObject(raw: string): Record<string, unknown> {
  const trimmed = raw.trim();
  const start = trimmed.indexOf('{');
  const end = trimmed.lastIndexOf('}');
  if (start >= 0 && end > start) {
    return JSON.parse(trimmed.slice(start, end + 1)) as Record<string, unknown>;
  }
  return JSON.parse(trimmed) as Record<string, unknown>;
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
    return res.status(429).json({ error: 'Image analysis rate limit exceeded. Try again shortly.' });
  }

  try {
    const body = (req.body || {}) as Record<string, unknown>;
    const cropName = clampString(body.cropName, 80, 'Unknown');
    const symptomNotes = clampString(body.symptomNotes, 1000, 'None provided');
    const symptomStarted = clampString(body.symptomStarted, 120, 'Unknown');
    const wateringInfo = clampString(body.wateringInfo, 120, 'Unknown');
    const recentActivities = clampString(body.recentActivities, 400, 'None');
    const langMap: Record<string, string> = {
      en: 'Write descriptions in English.',
      sw: 'Write descriptions in Kiswahili.',
      fr: 'Write descriptions in French (Français).',
      es: 'Write descriptions in Spanish (Español).',
      pt: 'Write descriptions in Portuguese (Português).',
      ar: 'Write descriptions in Arabic (العربية).',
      hi: 'Write descriptions in Hindi (हिन्दी).',
    };
    const language = clampString(body.language, 8, 'en').toLowerCase();
    const imageBase64 = typeof body.imageBase64 === 'string' ? body.imageBase64 : undefined;
    const mimeType = clampString(body.mimeType, 40, 'image/jpeg');

    const langInstruction = langMap[language] || langMap.en;
    const prompt = [
      'Analyze this crop problem honestly. Visual inspection is NOT a confirmed lab diagnosis.',
      langInstruction,
      `Crop: ${cropName}`,
      `Symptoms: ${symptomNotes}`,
      `Onset: ${symptomStarted}`,
      `Watering/Rain: ${wateringInfo}`,
      `Recent farm activities: ${recentActivities}`,
      'Return ONLY strict JSON with keys: cropIdentification, possibleIssue, confidenceLabel, uncertaintyLevel, visibleSymptoms, alternativeExplanations (string[]), clarifyingQuestions (string[]), safeNextSteps (string[]), whenToContactExpert.',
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
            generationConfig: { temperature: 0.2, responseMimeType: 'application/json' },
          }),
        }
      );
      if (!resp.ok) {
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
        return res.status(resp.status).json({ error: await resp.text() });
      }
      const data = (await resp.json()) as {
        choices?: Array<{ message?: { content?: string } }>;
      };
      raw = data.choices?.[0]?.message?.content || '{}';
    }

    await recordAuditLog({
      actorUserId: auth?.userId || 'anonymous',
      actorRole: auth?.role || 'guest',
      action: 'ai_vision_analysis',
      resourceTable: 'crop_disease_reports',
      resourceId: cropName,
      ipAddress: ip,
    });

    return res.status(200).json(extractJsonObject(raw));
  } catch (err) {
    return res.status(500).json({ error: err instanceof Error ? err.message : 'Vision analysis failed' });
  }
}
