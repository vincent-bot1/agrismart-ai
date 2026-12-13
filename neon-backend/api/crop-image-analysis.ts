import type { VercelRequest, VercelResponse } from '@vercel/node';
import { getAiGatewayConfig } from '../lib/neonClients.js';

export default async function handler(req: VercelRequest, res: VercelResponse) {
  if (req.method !== 'POST') {
    return res.status(405).json({ error: 'Method not allowed' });
  }

  const { baseUrl, token } = getAiGatewayConfig();
  if (!token) {
    return res.status(503).json({ error: 'NEON_AI_GATEWAY_TOKEN is not configured.' });
  }

  try {
    const {
      cropName,
      symptomNotes,
      symptomStarted,
      wateringInfo,
      recentActivities,
      language,
      imageBase64,
      mimeType,
    } = (req.body || {}) as Record<string, string | undefined>;

    const langInstruction = language === 'sw' ? 'Write descriptions in Kiswahili.' : 'Write descriptions in English.';
    const prompt = [
      'Analyze this crop problem honestly. Visual inspection is NOT a confirmed lab diagnosis.',
      langInstruction,
      `Crop: ${cropName || 'Unknown'}`,
      `Symptoms: ${symptomNotes || 'None provided'}`,
      `Onset: ${symptomStarted || 'Unknown'}`,
      `Watering/Rain: ${wateringInfo || 'Unknown'}`,
      `Recent farm activities: ${recentActivities || 'None'}`,
      'Return strict JSON with keys: cropIdentification, possibleIssue, confidenceLabel, uncertaintyLevel, visibleSymptoms, alternativeExplanations (string[]), clarifyingQuestions (string[]), safeNextSteps (string[]), whenToContactExpert.',
    ].join('\n');

    const contentParts: Array<Record<string, unknown>> = [{ type: 'text', text: prompt }];
    if (imageBase64) {
      contentParts.push({
        type: 'image_url',
        image_url: { url: `data:${mimeType || 'image/jpeg'};base64,${imageBase64}` },
      });
    }

    const resp = await fetch(`${baseUrl}/chat/completions`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${token}`,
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
    const raw = data.choices?.[0]?.message?.content || '{}';
    return res.status(200).json(JSON.parse(raw));
  } catch (err) {
    return res.status(500).json({ error: err instanceof Error ? err.message : 'Vision analysis failed' });
  }
}
