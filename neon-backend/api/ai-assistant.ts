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
    const { question, language, profileContext, farmContext, retrievedSources } = (req.body || {}) as Record<string, unknown>;
    const langInstruction = language === 'sw' ? 'Respond clearly in Kiswahili.' : 'Respond clearly in English.';

    const systemPrompt = [
      'You are AgriSmart AI Teacher, a practical agricultural educator for farmers in Kenya and East Africa.',
      'Explain WHY each recommended practice works, give a concrete small-plot practical example, include safety precautions, and suggest follow-up lessons.',
      'Cite verified agricultural references (KALRO, FAO, CGIAR, university extension) when provided. Never fabricate yields, guaranteed profits, or lab diagnoses.',
      langInstruction,
    ].join(' ');

    const userMessage = JSON.stringify({ question, profileContext, farmContext, retrievedSources });

    const resp = await fetch(`${baseUrl}/chat/completions`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${token}`,
      },
      body: JSON.stringify({
        model: 'google/gemini-2.5-flash',
        temperature: 0.35,
        messages: [
          { role: 'system', content: systemPrompt },
          { role: 'user', content: userMessage },
        ],
      }),
    });

    if (!resp.ok) {
      const errText = await resp.text();
      return res.status(resp.status).json({ error: errText });
    }

    const data = (await resp.json()) as {
      choices?: Array<{ message?: { content?: string } }>;
    };
    const answer = data.choices?.[0]?.message?.content?.trim() || '';
    return res.status(200).json({ answer });
  } catch (err) {
    return res.status(500).json({ error: err instanceof Error ? err.message : 'Neon AI Gateway error' });
  }
}
