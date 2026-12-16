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

const URGENT_KEYWORDS = [
  'collapse', 'unable to stand', 'bleed', 'blood', 'seizure', 'convulsion',
  'bloat', 'gasping', 'labored breathing', 'struggling to breathe',
  'sudden death', 'high fever', 'poison', 'unconscious', 'choking',
];

const PROFESSIONAL_KEYWORDS = [
  'fever', 'diarrhea', 'scours', 'cough', 'discharge', 'swelling', 'limp',
  'mastitis', 'milk drop', 'egg drop', 'not eating', 'lethargy', 'lesion', 'wound',
];

function extractJsonObject(raw: string): Record<string, unknown> {
  const trimmed = raw.trim();
  const start = trimmed.indexOf('{');
  const end = trimmed.lastIndexOf('}');
  if (start >= 0 && end > start) {
    return JSON.parse(trimmed.slice(start, end + 1)) as Record<string, unknown>;
  }
  return JSON.parse(trimmed) as Record<string, unknown>;
}

function enforceUrgencySafety(
  aiUrgency: string,
  combinedText: string
): 'Routine observation' | 'Arrange professional assessment' | 'Urgent veterinary attention' {
  const lower = combinedText.toLowerCase();
  if (URGENT_KEYWORDS.some((kw) => lower.includes(kw))) {
    return 'Urgent veterinary attention';
  }
  if (aiUrgency === 'Urgent veterinary attention') {
    return 'Urgent veterinary attention';
  }
  if (
    aiUrgency === 'Arrange professional assessment' ||
    PROFESSIONAL_KEYWORDS.some((kw) => lower.includes(kw))
  ) {
    return 'Arrange professional assessment';
  }
  return 'Routine observation';
}

export default async function handler(req: VercelRequest, res: VercelResponse) {
  const auth = await resolveAuthContext(req);
  const ip = getClientIp(req);
  const sql = getSql();

  if (req.method === 'GET') {
    if (!auth) {
      return res.status(401).json({ error: 'Authentication required' });
    }
    await sql`SELECT set_config('app.current_user_id', ${auth.userId}, false)`.catch(() => undefined);

    const [animals, groups, reports, vaccinations, visits, reminders] = await Promise.all([
      sql`SELECT * FROM livestock_animals WHERE user_id = ${auth.userId} ORDER BY created_at DESC LIMIT 100`.catch(() => []),
      sql`SELECT * FROM livestock_groups WHERE user_id = ${auth.userId} ORDER BY created_at DESC LIMIT 100`.catch(() => []),
      sql`SELECT * FROM livestock_health_reports WHERE user_id = ${auth.userId} ORDER BY created_at DESC LIMIT 60`.catch(() => []),
      sql`SELECT * FROM livestock_vaccination_records WHERE user_id = ${auth.userId} ORDER BY COALESCE(next_due_date, administered_date, created_at) ASC LIMIT 100`.catch(() => []),
      sql`SELECT * FROM livestock_veterinary_visits WHERE user_id = ${auth.userId} ORDER BY visit_date DESC LIMIT 100`.catch(() => []),
      sql`SELECT * FROM livestock_care_reminders WHERE user_id = ${auth.userId} ORDER BY is_completed ASC, due_date ASC LIMIT 100`.catch(() => []),
    ]);

    return res.status(200).json({
      animals,
      groups,
      reports,
      vaccinations,
      visits,
      reminders,
    });
  }

  if (req.method === 'POST') {
    const rl = await checkRateLimit(`livestock_ai:${auth?.userId || ip}`, 20, 60);
    if (!rl.allowed) {
      return res.status(429).json({ error: 'Livestock health AI rate limit exceeded. Try again shortly.' });
    }

    const { geminiApiKey, gatewayBaseUrl, gatewayToken } = getAiProviderConfig();
    if (!geminiApiKey && !gatewayToken) {
      return res.status(503).json({
        error: 'Gemini AI provider is not configured. Set GEMINI_API_KEY or NEON_AI_GATEWAY_TOKEN in Vercel.',
      });
    }

    const body = (req.body || {}) as Record<string, unknown>;
    const species = clampString(body.species, 80, 'Cattle');
    const animalOrGroupLabel = clampString(body.animalOrGroupLabel, 120, species);
    const animalId = clampString(body.animalId, 64, '');
    const groupId = clampString(body.groupId, 64, '');
    const appetiteChanges = clampString(body.appetiteChanges, 300, '');
    const activityChanges = clampString(body.activityChanges, 300, '');
    const visibleAbnormalities = clampString(body.visibleAbnormalities, 400, '');
    const productionChanges = clampString(body.productionChanges, 300, '');
    const respiratoryOrDigestive = clampString(body.respiratoryOrDigestive, 400, '');
    const behaviorChanges = clampString(body.behaviorChanges, 300, '');
    const otherSymptoms = clampString(body.otherSymptoms, 500, '');
    const farmLocation = clampString(body.farmLocation, 120, '');
    const language = clampString(body.language, 8, 'en').toLowerCase();
    const imageObjectKey = clampString(body.imageObjectKey, 260, '');
    const imageSizeBytes = Math.round(toPositiveNumber(body.imageSizeBytes, 0, 10 * 1024 * 1024));
    const mimeType = clampString(body.mimeType, 40, 'image/jpeg').toLowerCase();
    const imageBase64 = typeof body.imageBase64 === 'string' ? body.imageBase64.trim() : undefined;

    const combinedObservations = [
      appetiteChanges,
      activityChanges,
      visibleAbnormalities,
      productionChanges,
      respiratoryOrDigestive,
      behaviorChanges,
      otherSymptoms,
    ]
      .filter(Boolean)
      .join(' | ');

    if (!combinedObservations && !imageBase64) {
      return res.status(400).json({ error: 'Please provide animal observations or attach an inspection photo.' });
    }

    const prompt = [
      'You are an educational Livestock Health Information Assistant.',
      'STRICT RULES:',
      '- Explicitly state that AI CANNOT confirm animal diseases or replace a qualified veterinarian.',
      '- NEVER generate medication prescriptions, antibiotic names, or drug dosages.',
      '- Categorize urgency strictly as one of: "Routine observation", "Arrange professional assessment", or "Urgent veterinary attention".',
      '- Any severe respiratory distress, collapse, bleeding, bloat, high fever, seizures, or rapid worsening MUST be "Urgent veterinary attention".',
      `Respond in language code: ${language}.`,
      `Species: ${species} (${animalOrGroupLabel})`,
      `Farm location: ${farmLocation || 'Not specified'}`,
      `Appetite changes: ${appetiteChanges || 'None noted'}`,
      `Activity changes: ${activityChanges || 'None noted'}`,
      `Visible abnormalities: ${visibleAbnormalities || 'None noted'}`,
      `Milk/egg/production changes: ${productionChanges || 'None noted'}`,
      `Respiratory or digestive signs: ${respiratoryOrDigestive || 'None noted'}`,
      `Behavior changes: ${behaviorChanges || 'None noted'}`,
      `Other symptoms: ${otherSymptoms || 'None noted'}`,
      'Return ONLY valid JSON:',
      '{',
      '  "urgencyCategory": "Routine observation | Arrange professional assessment | Urgent veterinary attention",',
      '  "possibleExplanations": ["educational possibility 1", "possibility 2"],',
      '  "educationalGuidance": "safe isolation, hydration, biosecurity, and observation steps without any drug dosages",',
      '  "followUpQuestions": ["question 1", "question 2", "question 3"],',
      '  "vetDisclaimer": "AI cannot confirm animal diseases or replace a qualified veterinarian."',
      '}',
    ].join('\n');

    try {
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
              generationConfig: { temperature: 0.2, responseMimeType: 'application/json', maxOutputTokens: 1200 },
            }),
          }
        );
        if (!resp.ok) return res.status(resp.status).json({ error: await resp.text() });
        const data = (await resp.json()) as {
          candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
        };
        raw = data.candidates?.[0]?.content?.parts?.map((p) => p.text || '').join('') || '{}';
      } else {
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
            messages: [{ role: 'user', content: prompt }],
          }),
        });
        if (!resp.ok) return res.status(resp.status).json({ error: await resp.text() });
        const data = (await resp.json()) as { choices?: Array<{ message?: { content?: string } }> };
        raw = data.choices?.[0]?.message?.content || '{}';
      }

      const parsed = extractJsonObject(raw);
      const urgencyCategory = enforceUrgencySafety(
        clampString(parsed.urgencyCategory, 60, 'Arrange professional assessment'),
        combinedObservations
      );
      const possibleExplanations = Array.isArray(parsed.possibleExplanations)
        ? parsed.possibleExplanations.map((x) => clampString(x, 260)).filter(Boolean).slice(0, 5)
        : ['Multiple infectious, nutritional, or stress factors require physical veterinary examination.'];
      const followUpQuestions = Array.isArray(parsed.followUpQuestions)
        ? parsed.followUpQuestions.map((x) => clampString(x, 260)).filter(Boolean).slice(0, 5)
        : ['How quickly did these signs appear?', 'Are other animals in the herd showing similar changes?'];
      const educationalGuidance = clampString(
        parsed.educationalGuidance,
        1000,
        'Isolate any unwell animals if safe, ensure clean drinking water and dry shelter, record temperature/feed intake notes, and contact a qualified veterinarian.'
      );
      const vetDisclaimer = clampString(
        parsed.vetDisclaimer,
        300,
        'AI cannot confirm animal diseases or replace a qualified veterinarian. No medication dosages are prescribed.'
      );

      let reportId: string | null = null;
      if (auth) {
        const ins = await sql`
          INSERT INTO livestock_health_reports (
            user_id, animal_id, group_id, species, animal_or_group_label,
            appetite_changes, activity_changes, visible_abnormalities, production_changes,
            respiratory_or_digestive, behavior_changes, other_symptoms,
            possible_explanations_json, educational_guidance, follow_up_questions_json,
            urgency_category, vet_disclaimer, assessment_source, status, image_object_key, is_ai_generated
          ) VALUES (
            ${auth.userId},
            ${animalId ? animalId : null}::uuid,
            ${groupId ? groupId : null}::uuid,
            ${species},
            ${animalOrGroupLabel},
            ${appetiteChanges}, ${activityChanges}, ${visibleAbnormalities}, ${productionChanges},
            ${respiratoryOrDigestive}, ${behaviorChanges}, ${otherSymptoms},
            ${JSON.stringify(possibleExplanations)}::jsonb,
            ${educationalGuidance},
            ${JSON.stringify(followUpQuestions)}::jsonb,
            ${urgencyCategory},
            ${vetDisclaimer},
            'ai_preliminary',
            'under_observation',
            ${imageObjectKey},
            TRUE
          )
          RETURNING id
        `.catch(() => []);
        reportId = ins[0]?.id ? String(ins[0].id) : null;
        if (reportId && imageObjectKey) {
          await sql`
            INSERT INTO livestock_health_images (report_id, user_id, bucket, object_key, mime_type, size_bytes)
            VALUES (${reportId}::uuid, ${auth.userId}, 'crop-photos', ${imageObjectKey}, ${mimeType}, ${imageSizeBytes})
          `.catch(() => undefined);
        }
      }

      await recordAuditLog({
        actorUserId: auth?.userId || 'anonymous',
        actorRole: auth?.role || 'guest',
        action: 'ai_livestock_health',
        resourceTable: 'livestock_health_reports',
        resourceId: reportId || species,
        ipAddress: ip,
        metadata: { urgencyCategory },
      });

      return res.status(200).json({
        reportId,
        species,
        animalOrGroupLabel,
        urgencyCategory,
        possibleExplanations,
        educationalGuidance,
        followUpQuestions,
        vetDisclaimer,
        isAiGenerated: true,
        assessmentSource: 'ai_preliminary',
      });
    } catch (err) {
      await recordAuditLog({
        actorUserId: auth?.userId || 'anonymous',
        actorRole: auth?.role || 'guest',
        action: 'ai_livestock_failed',
        resourceTable: 'livestock_health_reports',
        resourceId: species,
        ipAddress: ip,
      });
      return res.status(500).json({ error: err instanceof Error ? err.message : 'Livestock assessment failed' });
    }
  }

  if (req.method === 'PATCH') {
    if (!auth) return res.status(401).json({ error: 'Authentication required' });
    const d = (req.body || {}) as Record<string, unknown>;
    const reportId = clampString(d.reportId, 64);
    if (!reportId) return res.status(400).json({ error: 'reportId is required' });

    const nextStatus = clampString(d.status, 30, 'under_observation');
    const followUpNotes = clampString(d.followUpNotes, 1000, '');
    await sql`
      UPDATE livestock_health_reports
      SET status = ${nextStatus === 'resolved' ? 'resolved' : nextStatus === 'pending_review' ? 'pending_review' : 'under_observation'},
          follow_up_notes = CASE WHEN ${followUpNotes} <> '' THEN ${followUpNotes} ELSE follow_up_notes END,
          updated_at = NOW()
      WHERE id = ${reportId}::uuid AND user_id = ${auth.userId}
    `;
    return res.status(200).json({ ok: true });
  }

  return res.status(405).json({ error: 'Method not allowed' });
}
