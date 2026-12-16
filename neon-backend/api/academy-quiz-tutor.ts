import type { VercelRequest, VercelResponse } from '@vercel/node';
import { getSql } from '../lib/db.js';
import { getAiProviderConfig } from '../lib/neonClients.js';
import {
  checkRateLimit,
  clampString,
  getClientIp,
  hasRole,
  recordAuditLog,
  resolveAuthContext,
} from '../lib/security.js';

const LANGUAGE_MAP: Record<string, string> = {
  en: 'English',
  sw: 'Kiswahili',
  fr: 'French',
  es: 'Spanish',
  pt: 'Portuguese',
  ar: 'Arabic',
  hi: 'Hindi',
};

async function runGemini(systemPrompt: string, userPrompt: string): Promise<{ text: string; provider: string }> {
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
          generationConfig: { temperature: 0.35, maxOutputTokens: 1300 },
        }),
      }
    );
    if (!resp.ok) throw new Error(`Gemini error (${resp.status}): ${await resp.text()}`);
    const json = (await resp.json()) as {
      candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
    };
    return {
      text: json.candidates?.[0]?.content?.parts?.map((p) => p.text || '').join('').trim() || '',
      provider: 'gemini-2.5-flash',
    };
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
    if (!resp.ok) throw new Error(`Gateway error (${resp.status}): ${await resp.text()}`);
    const json = (await resp.json()) as {
      choices?: Array<{ message?: { content?: string } }>;
    };
    return {
      text: json.choices?.[0]?.message?.content?.trim() || '',
      provider: 'neon-ai-gateway',
    };
  }
  throw new Error('AI credentials not configured (GEMINI_API_KEY or NEON_AI_GATEWAY_TOKEN).');
}

export default async function handler(req: VercelRequest, res: VercelResponse) {
  if (req.method !== 'POST') {
    return res.status(405).json({ error: 'Method not allowed' });
  }

  const sql = getSql();
  const ip = getClientIp(req);
  const body = (req.body || {}) as Record<string, unknown>;
  const action = clampString(body.action, 40);

  if (action === 'submit_quiz') {
    const auth = await resolveAuthContext(req);
    if (!auth) return res.status(401).json({ error: 'Authentication required to submit quiz.' });
    await sql`SELECT set_config('app.current_user_id', ${auth.userId}, false)`.catch(() => undefined);

    const rl = await checkRateLimit(`acad_quiz:${auth.userId}`, 30, 60);
    if (!rl.allowed) return res.status(429).json({ error: 'Quiz submission rate limit exceeded.' });

    const quizId = clampString(body.quizId, 64);
    const answers = (body.answers || {}) as Record<string, unknown>;
    if (!quizId) return res.status(400).json({ error: 'quizId is required.' });

    const quizRows = await sql`
      SELECT id, course_id, title, passing_score_pct, max_attempts, publication_status
      FROM academy_quizzes WHERE id = ${quizId}::uuid LIMIT 1
    `;
    if (quizRows.length === 0) return res.status(404).json({ error: 'Quiz not found.' });
    const quiz = quizRows[0] as Record<string, unknown>;

    const attemptCountRows = await sql`
      SELECT COUNT(*)::int AS cnt FROM academy_quiz_attempts WHERE quiz_id = ${quizId}::uuid AND user_id = ${auth.userId}
    `;
    const attemptsUsed = Number(attemptCountRows[0]?.cnt || 0);
    const maxAttempts = Number(quiz.max_attempts || 5);
    if (attemptsUsed >= maxAttempts) {
      return res.status(400).json({ error: `Maximum quiz attempts (${maxAttempts}) reached.` });
    }

    const questions = await sql`
      SELECT id, question_type, prompt, explanation, accepted_answer_text, recommended_lesson_id, points
      FROM academy_quiz_questions
      WHERE quiz_id = ${quizId}::uuid
      ORDER BY sort_order ASC
    `;
    const allOptions = await sql`
      SELECT o.id, o.question_id, o.option_label, o.match_pair_key, o.is_correct
      FROM academy_quiz_options o
      JOIN academy_quiz_questions q ON q.id = o.question_id
      WHERE q.quiz_id = ${quizId}::uuid
    `;
    const optionsByQuestion = new Map<string, Array<Record<string, unknown>>>();
    for (const opt of allOptions as Array<Record<string, unknown>>) {
      const qid = String(opt.question_id);
      if (!optionsByQuestion.has(qid)) optionsByQuestion.set(qid, []);
      optionsByQuestion.get(qid)!.push(opt);
    }

    let pointsEarned = 0;
    let pointsTotal = 0;
    const feedback: Array<Record<string, unknown>> = [];

    for (const q of questions as Array<Record<string, unknown>>) {
      const qid = String(q.id);
      const qType = String(q.question_type);
      const pts = Math.max(1, Number(q.points || 1));
      pointsTotal += pts;
      const submitted = answers[qid];
      const opts = optionsByQuestion.get(qid) || [];

      let isCorrect = false;
      let selectedOptionIds: string[] = [];
      let textAnswer = '';
      let matchingPairs: Record<string, string> = {};

      if (qType === 'short_answer') {
        textAnswer = clampString(submitted, 300).toLowerCase();
        const keywords = String(q.accepted_answer_text || '')
          .split('|')
          .map((k) => k.trim().toLowerCase())
          .filter(Boolean);
        isCorrect = textAnswer.length > 0 && keywords.some((kw) => textAnswer.includes(kw));
      } else if (qType === 'matching') {
        matchingPairs =
          submitted && typeof submitted === 'object' && !Array.isArray(submitted)
            ? (submitted as Record<string, string>)
            : {};
        isCorrect =
          opts.length > 0 &&
          opts.every((opt) => {
            const label = String(opt.option_label);
            const expectedKey = String(opt.match_pair_key);
            return String(matchingPairs[label] || '').trim().toLowerCase() === expectedKey.trim().toLowerCase();
          });
      } else {
        // multiple_choice, true_false, scenario
        const selId = typeof submitted === 'string' ? submitted : Array.isArray(submitted) ? String(submitted[0] || '') : '';
        selectedOptionIds = selId ? [selId] : [];
        const correctOptIds = opts.filter((o) => Boolean(o.is_correct)).map((o) => String(o.id));
        isCorrect = selectedOptionIds.length === 1 && correctOptIds.includes(selectedOptionIds[0]);
      }

      if (isCorrect) pointsEarned += pts;
      feedback.push({
        questionId: qid,
        prompt: String(q.prompt),
        isCorrect,
        explanation: String(q.explanation || ''),
        recommendedLessonId: q.recommended_lesson_id || null,
        selectedOptionIds,
        textAnswer,
        matchingPairs,
      });
    }

    const scorePct = pointsTotal > 0 ? Math.round((pointsEarned * 100) / pointsTotal) : 0;
    const passingScore = Number(quiz.passing_score_pct || 70);
    const passed = scorePct >= passingScore;

    const attemptRows = await sql`
      INSERT INTO academy_quiz_attempts (
        quiz_id, user_id, score_pct, points_earned, points_total, passed, feedback_json
      ) VALUES (
        ${quizId}::uuid, ${auth.userId}, ${scorePct}, ${pointsEarned}, ${pointsTotal}, ${passed}, ${JSON.stringify(feedback)}::jsonb
      )
      RETURNING *
    `;
    const attempt = attemptRows[0] as Record<string, unknown>;

    for (const item of feedback) {
      await sql`
        INSERT INTO academy_quiz_answers (
          attempt_id, question_id, selected_option_ids_json, text_answer, matching_pairs_json, is_correct, explanation_shown
        ) VALUES (
          ${String(attempt.id)}::uuid,
          ${String(item.questionId)}::uuid,
          ${JSON.stringify(item.selectedOptionIds || [])}::jsonb,
          ${String(item.textAnswer || '')},
          ${JSON.stringify(item.matchingPairs || {})}::jsonb,
          ${Boolean(item.isCorrect)},
          ${String(item.explanation || '')}
        )
      `.catch(() => undefined);
    }

    if (passed) {
      await sql`
        INSERT INTO academy_user_achievements (user_id, achievement_code)
        VALUES (${auth.userId}, 'quiz_pass') ON CONFLICT (user_id, achievement_code) DO NOTHING
      `.catch(() => undefined);
    }

    await sql`
      INSERT INTO academy_notifications (user_id, category, title, message, target_course_id, dedupe_key)
      VALUES (
        ${auth.userId}, 'quiz_result',
        ${passed ? `Quiz Passed: ${String(quiz.title)}` : `Quiz Completed: ${String(quiz.title)}`},
        ${`You scored ${scorePct}% (${pointsEarned}/${pointsTotal}). Passing threshold: ${passingScore}%.`},
        ${String(quiz.course_id)}::uuid,
        ${`quiz:${String(attempt.id)}`}
      )
      ON CONFLICT (user_id, dedupe_key) DO NOTHING
    `.catch(() => undefined);

    return res.status(200).json({
      ok: true,
      attemptId: attempt.id,
      scorePct,
      pointsEarned,
      pointsTotal,
      passed,
      passingScorePct: passingScore,
      attemptsRemaining: Math.max(0, maxAttempts - (attemptsUsed + 1)),
      feedback,
    });
  }

  if (action === 'ai_tutor') {
    const { geminiApiKey, gatewayToken } = getAiProviderConfig();
    if (!geminiApiKey && !gatewayToken) {
      return res.status(503).json({ error: 'AI Tutor requires GEMINI_API_KEY or NEON_AI_GATEWAY_TOKEN configured in Vercel.' });
    }

    const auth = await resolveAuthContext(req);
    const rl = await checkRateLimit(`acad_tutor:${auth?.userId || ip}`, 35, 60);
    if (!rl.allowed) return res.status(429).json({ error: 'AI Tutor rate limit exceeded. Please pause briefly.' });

    const question = clampString(body.question, 2000);
    if (!question) return res.status(400).json({ error: 'Tutor question cannot be empty.' });

    const level = ['Beginner', 'Intermediate', 'Advanced'].includes(String(body.level || ''))
      ? String(body.level)
      : 'Beginner';
    const rawLang = clampString(body.language, 8, 'en').toLowerCase();
    const langName = LANGUAGE_MAP[rawLang] || 'English';
    const country = clampString(body.country, 80, 'Kenya / Global');
    const region = clampString(body.region, 80, 'General');

    // Fetch real published courses from Neon to recommend only genuine academy lessons
    const publishedCourses = await sql`
      SELECT id, title, category_slug, difficulty_level
      FROM academy_courses
      WHERE publication_status = 'Published'
      LIMIT 15
    `.catch(() => []);

    const catalogTitles = (publishedCourses as Array<Record<string, unknown>>)
      .map((c) => `${String(c.title)} (${String(c.difficulty_level)})`)
      .join('; ');

    const systemPrompt = [
      'You are the AgriSmart Learning Academy AI Agricultural Tutor.',
      `Adapt your explanation strictly to the learner level: ${level}.`,
      `Respond clearly in ${langName}.`,
      `Learner region context: ${region}, ${country}. Provide both East African/Kenyan and international applicability where helpful.`,
      'Structure your answer cleanly with:',
      '1) Clear Step-by-Step Explanation broken into digestible learning points.',
      '2) Practical Farm Example.',
      '3) Established Agronomic Facts vs. General Management Suggestions (clearly distinguish what is established science vs general practical suggestions, and explain any uncertainty).',
      '4) Optional Quick Comprehension Check (1–2 brief review questions for the learner).',
      '5) Recommended AgriSmart Academy Topics to review next.',
      'CRITICAL INTEGRITY RULES:',
      '- Never invent scientific facts, fabricated statistics, or fake URLs/citations.',
      '- Never claim you consulted external websites or studies that were not provided to you.',
      '- For severe crop outbreaks, agrochemical dosages, or sick livestock, advise verifying with a certified agricultural extension officer or licensed veterinarian.',
      catalogTitles ? `Published courses currently in database: ${catalogTitles}` : '',
    ]
      .filter(Boolean)
      .join('\n');

    try {
      const aiRes = await runGemini(systemPrompt, question);
      await recordAuditLog({
        actorUserId: auth?.userId || 'anonymous-learner',
        actorRole: auth?.role || 'farmer',
        action: 'ai_academy_tutor',
        resourceTable: 'academy_courses',
        ipAddress: ip,
        metadata: { level, lang: rawLang, provider: aiRes.provider },
      });
      return res.status(200).json({
        ok: true,
        label: 'AI-Generated Educational Guidance',
        provider: aiRes.provider,
        level,
        language: rawLang,
        answer: aiRes.text,
      });
    } catch (err) {
      return res.status(502).json({ error: err instanceof Error ? err.message : 'AI Tutor failed' });
    }
  }

  if (action === 'ai_draft_lesson') {
    const auth = await resolveAuthContext(req);
    if (!auth || !hasRole(auth, ['administrator', 'content_editor', 'agricultural_expert'])) {
      return res.status(403).json({ error: 'Only instructors, editors, or administrators can generate lesson drafts.' });
    }

    const courseId = clampString(body.courseId, 64);
    const topic = clampString(body.topic, 200);
    const difficulty = clampString(body.difficulty, 30, 'Intermediate');
    if (!courseId || !topic) return res.status(400).json({ error: 'courseId and topic required.' });

    const sysPrompt =
      'Generate a structured agricultural lesson draft in strict JSON: {"title":"","summary":"","writtenContent":"","steps":[""],"practicalExamples":[""],"keyPoints":[""],"reviewQuestions":[""]}. ' +
      'Never invent fake citations or unverified statistics. Mark uncertain regional specifics as requiring instructor verification.';
    try {
      const aiRes = await runGemini(sysPrompt, `Topic: ${topic}\nLevel: ${difficulty}`);
      const jsonMatch = aiRes.text.match(/\{[\s\S]*\}/);
      const parsed = jsonMatch ? (JSON.parse(jsonMatch[0]) as Record<string, unknown>) : {};
      const slug = `${topic.toLowerCase().replace(/[^a-z0-9]+/g, '-').slice(0, 48)}-${Date.now()}`;

      // Strictly save as Draft with ai_assisted_draft = TRUE; never auto-published!
      const inserted = await sql`
        INSERT INTO academy_lessons (
          course_id, slug, title, summary, written_content, steps_json, practical_examples_json,
          key_points_json, review_questions_json, publication_status, ai_assisted_draft, author_user_id
        ) VALUES (
          ${courseId}::uuid,
          ${slug},
          ${clampString(parsed.title, 180, topic)},
          ${clampString(parsed.summary, 400, 'AI-assisted draft pending instructor review.')},
          ${clampString(parsed.writtenContent, 6000, aiRes.text)},
          ${JSON.stringify(Array.isArray(parsed.steps) ? parsed.steps : [])}::jsonb,
          ${JSON.stringify(Array.isArray(parsed.practicalExamples) ? parsed.practicalExamples : [])}::jsonb,
          ${JSON.stringify(Array.isArray(parsed.keyPoints) ? parsed.keyPoints : [])}::jsonb,
          ${JSON.stringify(Array.isArray(parsed.reviewQuestions) ? parsed.reviewQuestions : [])}::jsonb,
          'Draft',
          TRUE,
          ${auth.userId}
        )
        RETURNING *
      `;
      await recordAuditLog({
        actorUserId: auth.userId,
        actorRole: auth.role,
        action: 'academy_ai_lesson_draft',
        resourceTable: 'academy_lessons',
        resourceId: String(inserted[0]?.id || ''),
        ipAddress: ip,
      });
      return res.status(201).json({
        ok: true,
        lesson: inserted[0],
        notice: 'Saved strictly as Draft (AI-Assisted). Human instructor review is required before publishing.',
      });
    } catch (err) {
      return res.status(502).json({ error: err instanceof Error ? err.message : 'AI draft generation failed' });
    }
  }

  return res.status(400).json({ error: `Unsupported action: ${action}` });
}
