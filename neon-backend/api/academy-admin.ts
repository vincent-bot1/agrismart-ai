import type { VercelRequest, VercelResponse } from '@vercel/node';
import { getSql } from '../lib/db.js';
import {
  clampString,
  getClientIp,
  hasRole,
  recordAuditLog,
  resolveAuthContext,
  toPositiveNumber,
} from '../lib/security.js';

const VALID_STATUSES = new Set(['Draft', 'Pending review', 'Approved', 'Published', 'Archived']);

export default async function handler(req: VercelRequest, res: VercelResponse) {
  const auth = await resolveAuthContext(req);
  if (!auth) return res.status(401).json({ error: 'Authentication required' });
  if (!hasRole(auth, ['administrator', 'content_editor', 'agricultural_expert'])) {
    return res.status(403).json({
      error: 'Forbidden: administrator, content_editor, or agricultural_expert role required.',
    });
  }

  const sql = getSql();
  const ip = getClientIp(req);

  if (req.method === 'GET') {
    const [courses, pendingReviews, instructors, analyticsRows, certificates, flaggedDiscussions] = await Promise.all([
      sql`
        SELECT c.*, cat.name AS category_name,
               (SELECT COUNT(*)::int FROM academy_lessons l WHERE l.course_id = c.id) AS lessons_count,
               (SELECT COUNT(*)::int FROM academy_enrollments e WHERE e.course_id = c.id) AS enrolled_count
        FROM academy_courses c
        LEFT JOIN academy_categories cat ON cat.slug = c.category_slug
        ORDER BY c.updated_at DESC
        LIMIT 80
      `.catch(() => []),
      sql`
        SELECT l.id, l.course_id, l.title, l.publication_status, l.ai_assisted_draft, l.updated_at, c.title AS course_title
        FROM academy_lessons l
        JOIN academy_courses c ON c.id = l.course_id
        WHERE l.publication_status IN ('Draft', 'Pending review', 'Approved')
        ORDER BY l.updated_at DESC
        LIMIT 50
      `.catch(() => []),
      sql`
        SELECT * FROM academy_instructors ORDER BY created_at DESC LIMIT 40
      `.catch(() => []),
      sql`
        SELECT
          (SELECT COUNT(*)::int FROM academy_courses WHERE publication_status = 'Published') AS published_courses,
          (SELECT COUNT(*)::int FROM academy_lessons WHERE publication_status = 'Published') AS published_lessons,
          (SELECT COUNT(*)::int FROM academy_enrollments) AS total_enrollments,
          (SELECT COUNT(*)::int FROM academy_quiz_attempts) AS total_quiz_attempts,
          (SELECT COUNT(*)::int FROM academy_certificates WHERE status = 'issued') AS issued_certificates,
          (SELECT COUNT(*)::int FROM academy_discussions WHERE report_count > 0 AND is_hidden = FALSE) AS flagged_discussions
      `.catch(() => []),
      sql`
        SELECT id, certificate_ref, learner_display_name, course_title, completion_date, status, issued_at
        FROM academy_certificates
        ORDER BY issued_at DESC
        LIMIT 40
      `.catch(() => []),
      sql`
        SELECT id, title, author_display_name, group_name, report_count, is_hidden, created_at
        FROM academy_discussions
        WHERE report_count > 0 OR is_hidden = TRUE
        ORDER BY report_count DESC, created_at DESC
        LIMIT 40
      `.catch(() => []),
    ]);

    return res.status(200).json({
      ok: true,
      analytics: analyticsRows[0] || {},
      courses,
      pendingLessons: pendingReviews,
      instructors,
      certificates,
      flaggedDiscussions,
    });
  }

  if (req.method === 'POST' || req.method === 'PATCH') {
    const d = (req.body || {}) as Record<string, unknown>;
    const action = clampString(d.action, 50);

    if (action === 'upsert_course') {
      const id = clampString(d.id, 64);
      const title = clampString(d.title, 180);
      const description = clampString(d.description, 2000);
      const categorySlug = clampString(d.categorySlug, 60, 'crop-farming');
      const difficulty = ['Beginner', 'Intermediate', 'Advanced'].includes(String(d.difficultyLevel || ''))
        ? String(d.difficultyLevel)
        : 'Beginner';
      const durationMinutes = Math.max(5, Math.round(toPositiveNumber(d.estimatedDurationMinutes, 30, 2000)));
      const passingScorePct = Math.min(100, Math.max(40, Math.round(toPositiveNumber(d.passingScorePct, 70, 100))));
      const objectives = Array.isArray(d.objectives) ? d.objectives.map((o) => clampString(o, 240)).filter(Boolean) : [];
      const authorName = clampString(d.authorName, 120, auth.email || 'AgriSmart Instructor');
      const reqStatus = VALID_STATUSES.has(String(d.publicationStatus || '')) ? String(d.publicationStatus) : 'Draft';
      const aiAssisted = Boolean(d.aiAssistedDraft);

      // AI-assisted drafts must stay Draft or Pending review unless explicitly approved by an authorized reviewer
      const status =
        aiAssisted && reqStatus === 'Published' && !hasRole(auth, ['administrator', 'agricultural_expert'])
          ? 'Pending review'
          : reqStatus;

      if (!title) return res.status(400).json({ error: 'Course title is required.' });
      const slug = clampString(
        d.slug,
        80,
        `${title.toLowerCase().replace(/[^a-z0-9]+/g, '-').slice(0, 48)}-${Date.now()}`
      );

      let courseRow: Record<string, unknown>;
      if (id) {
        const updated = await sql`
          UPDATE academy_courses
          SET title = ${title},
              description = ${description},
              category_slug = ${categorySlug},
              difficulty_level = ${difficulty},
              objectives_json = ${JSON.stringify(objectives)}::jsonb,
              estimated_duration_minutes = ${durationMinutes},
              passing_score_pct = ${passingScorePct},
              author_name = ${authorName},
              is_featured = ${Boolean(d.isFeatured)},
              publication_status = ${status},
              updated_at = NOW()
          WHERE id = ${id}::uuid
          RETURNING *
        `;
        if (updated.length === 0) return res.status(404).json({ error: 'Course not found.' });
        courseRow = updated[0] as Record<string, unknown>;
      } else {
        const inserted = await sql`
          INSERT INTO academy_courses (
            slug, title, description, category_slug, difficulty_level, objectives_json,
            estimated_duration_minutes, author_user_id, author_name, passing_score_pct,
            is_featured, publication_status, ai_assisted_draft
          ) VALUES (
            ${slug}, ${title}, ${description}, ${categorySlug}, ${difficulty}, ${JSON.stringify(objectives)}::jsonb,
            ${durationMinutes}, ${auth.userId}, ${authorName}, ${passingScorePct},
            ${Boolean(d.isFeatured)}, ${status}, ${aiAssisted}
          )
          RETURNING *
        `;
        courseRow = inserted[0] as Record<string, unknown>;
      }

      await recordAuditLog({
        actorUserId: auth.userId,
        actorRole: auth.role,
        action: 'academy_upsert_course',
        resourceTable: 'academy_courses',
        resourceId: String(courseRow.id || ''),
        ipAddress: ip,
        metadata: { status, title },
      });

      return res.status(200).json({ ok: true, course: courseRow });
    }

    if (action === 'create_module') {
      const courseId = clampString(d.courseId, 64);
      const title = clampString(d.title, 180);
      const description = clampString(d.description, 600);
      const sortOrder = Math.max(1, Math.round(toPositiveNumber(d.sortOrder, 1, 100)));
      if (!courseId || !title) return res.status(400).json({ error: 'courseId and module title required.' });
      const rows = await sql`
        INSERT INTO academy_modules (course_id, title, description, sort_order)
        VALUES (${courseId}::uuid, ${title}, ${description}, ${sortOrder})
        RETURNING *
      `;
      return res.status(201).json({ ok: true, module: rows[0] });
    }

    if (action === 'upsert_lesson') {
      const id = clampString(d.id, 64);
      const courseId = clampString(d.courseId, 64);
      const moduleId = clampString(d.moduleId, 64);
      const title = clampString(d.title, 180);
      const summary = clampString(d.summary, 600);
      const writtenContent = clampString(d.writtenContent, 12000);
      const steps = Array.isArray(d.steps) ? d.steps : [];
      const examples = Array.isArray(d.practicalExamples) ? d.practicalExamples : [];
      const keyPoints = Array.isArray(d.keyPoints) ? d.keyPoints : [];
      const reviewQuestions = Array.isArray(d.reviewQuestions) ? d.reviewQuestions : [];
      const furtherReading = Array.isArray(d.furtherReading) ? d.furtherReading : [];
      const tables = Array.isArray(d.tables) ? d.tables : [];
      const diagramSpec = clampString(d.diagramSpec, 2000);
      const durationMinutes = Math.max(2, Math.round(toPositiveNumber(d.durationMinutes, 10, 300)));
      const sortOrder = Math.max(1, Math.round(toPositiveNumber(d.sortOrder, 1, 200)));
      const aiAssisted = Boolean(d.aiAssistedDraft);
      const requestedStatus = VALID_STATUSES.has(String(d.publicationStatus || '')) ? String(d.publicationStatus) : 'Draft';

      // AI-generated lessons cannot automatically become Published without explicit admin/expert review
      const status = aiAssisted && requestedStatus === 'Published' ? 'Pending review' : requestedStatus;

      if (!courseId || !title) return res.status(400).json({ error: 'courseId and title required.' });
      const slug = `${title.toLowerCase().replace(/[^a-z0-9]+/g, '-').slice(0, 48)}-${Date.now()}`;

      const rows = id
        ? await sql`
            UPDATE academy_lessons
            SET title = ${title}, summary = ${summary}, written_content = ${writtenContent},
                steps_json = ${JSON.stringify(steps)}::jsonb,
                practical_examples_json = ${JSON.stringify(examples)}::jsonb,
                tables_json = ${JSON.stringify(tables)}::jsonb,
                diagram_spec = ${diagramSpec},
                key_points_json = ${JSON.stringify(keyPoints)}::jsonb,
                review_questions_json = ${JSON.stringify(reviewQuestions)}::jsonb,
                further_reading_json = ${JSON.stringify(furtherReading)}::jsonb,
                duration_minutes = ${durationMinutes},
                sort_order = ${sortOrder},
                publication_status = ${status},
                updated_at = NOW()
            WHERE id = ${id}::uuid
            RETURNING *
          `
        : await sql`
            INSERT INTO academy_lessons (
              course_id, module_id, slug, title, summary, written_content,
              steps_json, practical_examples_json, tables_json, diagram_spec,
              key_points_json, review_questions_json, further_reading_json,
              duration_minutes, sort_order, publication_status, ai_assisted_draft, author_user_id
            ) VALUES (
              ${courseId}::uuid, ${moduleId ? `${moduleId}` : null}::uuid, ${slug}, ${title}, ${summary}, ${writtenContent},
              ${JSON.stringify(steps)}::jsonb, ${JSON.stringify(examples)}::jsonb, ${JSON.stringify(tables)}::jsonb, ${diagramSpec},
              ${JSON.stringify(keyPoints)}::jsonb, ${JSON.stringify(reviewQuestions)}::jsonb, ${JSON.stringify(furtherReading)}::jsonb,
              ${durationMinutes}, ${sortOrder}, ${status}, ${aiAssisted}, ${auth.userId}
            )
            RETURNING *
          `;

      return res.status(200).json({ ok: true, lesson: rows[0] });
    }

    if (action === 'add_reference') {
      const courseId = clampString(d.courseId, 64);
      const lessonId = clampString(d.lessonId, 64);
      const refTitle = clampString(d.referenceTitle, 240);
      const org = clampString(d.sourceOrganization, 160);
      const url = clampString(d.sourceUrl, 400);
      const pubDate = clampString(d.publicationDate, 30);
      const reviewDate = clampString(d.reviewDate, 30, new Date().toISOString().slice(0, 10));
      const author = clampString(d.author, 120);
      const status = VALID_STATUSES.has(String(d.verificationStatus || '')) ? String(d.verificationStatus) : 'Pending review';
      if (!refTitle || !org) return res.status(400).json({ error: 'referenceTitle and sourceOrganization required.' });

      const rows = await sql`
        INSERT INTO academy_references (
          course_id, lesson_id, reference_title, source_organization, source_url,
          publication_date, review_date, author, reviewer, verification_status
        ) VALUES (
          ${courseId ? `${courseId}` : null}::uuid,
          ${lessonId ? `${lessonId}` : null}::uuid,
          ${refTitle}, ${org}, ${url}, ${pubDate}, ${reviewDate}, ${author}, ${auth.email || auth.userId}, ${status}
        )
        RETURNING *
      `;
      return res.status(201).json({ ok: true, reference: rows[0] });
    }

    if (action === 'review_content') {
      if (!hasRole(auth, ['administrator', 'agricultural_expert'])) {
        return res.status(403).json({ error: 'Only verified agricultural experts or administrators may approve/publish content.' });
      }
      const targetType = ['course', 'lesson', 'reference', 'translation'].includes(String(d.targetType || ''))
        ? String(d.targetType)
        : 'lesson';
      const targetId = clampString(d.targetId, 64);
      const decision = VALID_STATUSES.has(String(d.status || '')) ? String(d.status) : 'Approved';
      const notes = clampString(d.reviewNotes, 600);
      if (!targetId) return res.status(400).json({ error: 'targetId required.' });

      if (targetType === 'course') {
        await sql`UPDATE academy_courses SET publication_status = ${decision}, updated_at = NOW() WHERE id = ${targetId}::uuid`;
      } else if (targetType === 'lesson') {
        await sql`
          UPDATE academy_lessons
          SET publication_status = ${decision}, reviewer_user_id = ${auth.userId}, reviewed_at = NOW(), updated_at = NOW()
          WHERE id = ${targetId}::uuid
        `;
      } else if (targetType === 'reference') {
        await sql`
          UPDATE academy_references
          SET verification_status = ${decision}, reviewer = ${auth.email || auth.userId}, review_date = ${new Date().toISOString().slice(0, 10)}
          WHERE id = ${targetId}::uuid
        `;
      } else if (targetType === 'translation') {
        await sql`
          UPDATE academy_translations
          SET status = ${decision}, technical_terms_verified = ${decision === 'Approved' || decision === 'Published'}, updated_at = NOW()
          WHERE id = ${targetId}::uuid
        `;
      }

      await sql`
        INSERT INTO academy_content_reviews (target_type, target_id, reviewer_id, status, review_notes)
        VALUES (${targetType}, ${targetId}, ${auth.userId}, ${decision}, ${notes})
      `;
      await recordAuditLog({
        actorUserId: auth.userId,
        actorRole: auth.role,
        action: 'academy_review_content',
        resourceTable: `academy_${targetType}s`,
        resourceId: targetId,
        ipAddress: ip,
        metadata: { decision, notes },
      });
      return res.status(200).json({ ok: true, status: decision });
    }

    if (action === 'create_quiz') {
      const courseId = clampString(d.courseId, 64);
      const lessonId = clampString(d.lessonId, 64);
      const title = clampString(d.title, 180);
      const passingScore = Math.min(100, Math.max(40, Math.round(toPositiveNumber(d.passingScorePct, 70, 100))));
      const maxAttempts = Math.min(20, Math.max(1, Math.round(toPositiveNumber(d.maxAttempts, 5, 20))));
      const questions = Array.isArray(d.questions) ? d.questions : [];
      if (!courseId || !title) return res.status(400).json({ error: 'courseId and quiz title required.' });

      const qRows = await sql`
        INSERT INTO academy_quizzes (course_id, lesson_id, title, passing_score_pct, max_attempts, publication_status)
        VALUES (${courseId}::uuid, ${lessonId ? `${lessonId}` : null}::uuid, ${title}, ${passingScore}, ${maxAttempts}, 'Published')
        RETURNING *
      `;
      const quiz = qRows[0] as Record<string, unknown>;
      for (let idx = 0; idx < questions.length; idx++) {
        const item = questions[idx] as Record<string, unknown>;
        const qType = ['multiple_choice', 'true_false', 'matching', 'short_answer', 'scenario'].includes(String(item.questionType || ''))
          ? String(item.questionType)
          : 'multiple_choice';
        const insQ = await sql`
          INSERT INTO academy_quiz_questions (
            quiz_id, question_type, prompt, explanation, accepted_answer_text, points, sort_order
          ) VALUES (
            ${String(quiz.id)}::uuid, ${qType}, ${clampString(item.prompt, 500)},
            ${clampString(item.explanation, 500)}, ${clampString(item.acceptedAnswerText, 300)},
            ${Math.max(1, Number(item.points || 1))}, ${idx + 1}
          )
          RETURNING id
        `;
        const qId = String(insQ[0]?.id || '');
        const opts = Array.isArray(item.options) ? item.options : [];
        for (let oi = 0; oi < opts.length; oi++) {
          const opt = opts[oi] as Record<string, unknown>;
          await sql`
            INSERT INTO academy_quiz_options (question_id, option_label, match_pair_key, is_correct, sort_order)
            VALUES (
              ${qId}::uuid,
              ${clampString(opt.optionLabel, 240)},
              ${clampString(opt.matchPairKey, 160)},
              ${Boolean(opt.isCorrect)},
              ${oi + 1}
            )
          `;
        }
      }
      return res.status(201).json({ ok: true, quiz });
    }

    if (action === 'manage_instructor') {
      if (!hasRole(auth, ['administrator'])) {
        return res.status(403).json({ error: 'Only administrators may verify or manage instructors.' });
      }
      const userId = clampString(d.userId, 120, auth.userId);
      const displayName = clampString(d.displayName, 120);
      const specialization = clampString(d.specialization, 120, 'General Agronomy');
      const credentials = clampString(d.credentials, 240);
      const org = clampString(d.organization, 160);
      const isVerified = Boolean(d.isVerified);
      if (!displayName) return res.status(400).json({ error: 'displayName required.' });

      const rows = await sql`
        INSERT INTO academy_instructors (user_id, display_name, specialization, credentials, organization, is_verified, verified_by)
        VALUES (${userId}, ${displayName}, ${specialization}, ${credentials}, ${org}, ${isVerified}, ${isVerified ? auth.userId : ''})
        ON CONFLICT (user_id) DO UPDATE SET
          display_name = EXCLUDED.display_name,
          specialization = EXCLUDED.specialization,
          credentials = EXCLUDED.credentials,
          organization = EXCLUDED.organization,
          is_verified = EXCLUDED.is_verified,
          verified_by = EXCLUDED.verified_by,
          updated_at = NOW()
        RETURNING *
      `;
      await recordAuditLog({
        actorUserId: auth.userId,
        actorRole: auth.role,
        action: 'academy_manage_instructor',
        resourceTable: 'academy_instructors',
        resourceId: String(rows[0]?.id || ''),
        ipAddress: ip,
        metadata: { userId, isVerified },
      });
      return res.status(200).json({ ok: true, instructor: rows[0] });
    }

    if (action === 'moderate_discussion') {
      const targetType = d.targetType === 'comment' ? 'comment' : 'discussion';
      const targetId = clampString(d.targetId, 64);
      const hidden = Boolean(d.isHidden);
      if (!targetId) return res.status(400).json({ error: 'targetId required' });
      if (targetType === 'comment') {
        await sql`UPDATE academy_comments SET is_hidden = ${hidden} WHERE id = ${targetId}::uuid`;
      } else {
        await sql`UPDATE academy_discussions SET is_hidden = ${hidden} WHERE id = ${targetId}::uuid`;
      }
      await recordAuditLog({
        actorUserId: auth.userId,
        actorRole: auth.role,
        action: 'academy_moderate_discussion',
        resourceTable: targetType === 'comment' ? 'academy_comments' : 'academy_discussions',
        resourceId: targetId,
        ipAddress: ip,
        metadata: { hidden },
      });
      return res.status(200).json({ ok: true, isHidden: hidden });
    }

    if (action === 'revoke_certificate') {
      if (!hasRole(auth, ['administrator'])) {
        return res.status(403).json({ error: 'Only administrators may revoke certificates.' });
      }
      const ref = clampString(d.certificateRef, 80);
      const reason = clampString(d.reason, 300, 'Revoked by administrator review');
      if (!ref) return res.status(400).json({ error: 'certificateRef required.' });
      await sql`
        UPDATE academy_certificates SET status = 'revoked', revoked_reason = ${reason}
        WHERE certificate_ref = ${ref}
      `;
      await sql`
        UPDATE academy_certificate_verification SET status = 'revoked', updated_at = NOW()
        WHERE certificate_ref = ${ref}
      `;
      await recordAuditLog({
        actorUserId: auth.userId,
        actorRole: auth.role,
        action: 'academy_revoke_certificate',
        resourceTable: 'academy_certificates',
        resourceId: ref,
        ipAddress: ip,
        metadata: { reason },
      });
      return res.status(200).json({ ok: true, status: 'revoked' });
    }

    if (action === 'upsert_translation') {
      const targetType = ['course', 'lesson', 'quiz'].includes(String(d.targetType || '')) ? String(d.targetType) : 'lesson';
      const targetId = clampString(d.targetId, 64);
      const lang = clampString(d.languageCode, 8).toLowerCase();
      const title = clampString(d.translatedTitle, 200);
      const summary = clampString(d.translatedSummary, 600);
      const bodyText = clampString(d.translatedBody, 12000);
      const verified = Boolean(d.technicalTermsVerified);
      const status = VALID_STATUSES.has(String(d.status || '')) ? String(d.status) : 'Pending review';
      if (!targetId || !lang || !title) return res.status(400).json({ error: 'targetId, languageCode, translatedTitle required.' });

      const rows = await sql`
        INSERT INTO academy_translations (
          target_type, target_id, language_code, translated_title, translated_summary, translated_body,
          technical_terms_verified, translator_notes, status
        ) VALUES (
          ${targetType}, ${targetId}::uuid, ${lang}, ${title}, ${summary}, ${bodyText},
          ${verified}, ${clampString(d.translatorNotes, 300)}, ${status}
        )
        ON CONFLICT (target_type, target_id, language_code) DO UPDATE SET
          translated_title = EXCLUDED.translated_title,
          translated_summary = EXCLUDED.translated_summary,
          translated_body = EXCLUDED.translated_body,
          technical_terms_verified = EXCLUDED.technical_terms_verified,
          translator_notes = EXCLUDED.translator_notes,
          status = EXCLUDED.status,
          updated_at = NOW()
        RETURNING *
      `;
      return res.status(200).json({ ok: true, translation: rows[0] });
    }

    return res.status(400).json({ error: `Unsupported academy admin action: ${action}` });
  }

  return res.status(405).json({ error: 'Method not allowed' });
}
