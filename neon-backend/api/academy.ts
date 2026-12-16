import type { VercelRequest, VercelResponse } from '@vercel/node';
import crypto from 'node:crypto';
import { getSql } from '../lib/db.js';
import {
  checkRateLimit,
  clampString,
  getClientIp,
  hasRole,
  recordAuditLog,
  resolveAuthContext,
  toPositiveNumber,
} from '../lib/security.js';

export default async function handler(req: VercelRequest, res: VercelResponse) {
  const sql = getSql();
  const ip = getClientIp(req);

  if (req.method === 'GET') {
    const rl = await checkRateLimit(`acad_read:${ip}`, 100, 60);
    if (!rl.allowed) return res.status(429).json({ error: 'Rate limit exceeded' });

    const scope = clampString(req.query.scope, 32, 'home');

    // Public minimal certificate verification endpoint
    if (scope === 'verify') {
      const ref = clampString(req.query.ref, 80);
      if (!ref) return res.status(400).json({ error: 'Certificate reference number is required.' });
      const rows = await sql`
        SELECT certificate_ref, learner_display_name, course_title, completion_date,
               issuing_platform, status, verification_code, updated_at
        FROM academy_certificate_verification
        WHERE certificate_ref = ${ref}
        LIMIT 1
      `.catch(() => []);
      if (rows.length === 0) {
        return res.status(404).json({
          found: false,
          error: 'No certificate record matched that reference number.',
        });
      }
      return res.status(200).json({
        found: true,
        certificate: rows[0],
        disclaimer:
          'Platform-issued certificate of course completion by AgriSmart AI Learning Academy. Not a government-recognized qualification or formal university accreditation.',
      });
    }

    if (scope === 'course_detail') {
      const courseId = clampString(req.query.courseId, 64);
      const lang = clampString(req.query.lang, 8, 'en').toLowerCase();
      if (!courseId) return res.status(400).json({ error: 'courseId is required' });

      const auth = await resolveAuthContext(req);
      const canSeeDrafts = auth ? hasRole(auth, ['administrator', 'content_editor', 'agricultural_expert']) : false;

      const courseRows = await sql`
        SELECT c.*, cat.name AS category_name,
               COALESCE(i.display_name, c.author_name) AS instructor_name,
               COALESCE(i.credentials, '') AS instructor_credentials,
               COALESCE(i.is_verified, FALSE) AS instructor_verified
        FROM academy_courses c
        LEFT JOIN academy_categories cat ON cat.slug = c.category_slug
        LEFT JOIN academy_instructors i ON i.id = c.instructor_id
        WHERE c.id = ${courseId}::uuid
          AND (${canSeeDrafts} OR c.publication_status = 'Published')
        LIMIT 1
      `.catch(() => []);

      if (courseRows.length === 0) {
        return res.status(404).json({ error: 'Course not found or not published yet.' });
      }

      const [modules, lessons, references, quizzes, media, translations] = await Promise.all([
        sql`
          SELECT id, course_id, title, description, sort_order
          FROM academy_modules
          WHERE course_id = ${courseId}::uuid
          ORDER BY sort_order ASC
        `.catch(() => []),
        sql`
          SELECT id, course_id, module_id, slug, title, summary, written_content,
                 steps_json, practical_examples_json, tables_json, diagram_spec,
                 key_points_json, review_questions_json, further_reading_json,
                 duration_minutes, sort_order, publication_status, ai_assisted_draft,
                 author_user_id, reviewer_user_id, reviewed_at, updated_at
          FROM academy_lessons
          WHERE course_id = ${courseId}::uuid
            AND (${canSeeDrafts} OR publication_status = 'Published')
          ORDER BY sort_order ASC
        `.catch(() => []),
        sql`
          SELECT id, course_id, lesson_id, reference_title, source_organization, source_url,
                 publication_date, review_date, author, reviewer, verification_status
          FROM academy_references
          WHERE course_id = ${courseId}::uuid
             OR lesson_id IN (SELECT id FROM academy_lessons WHERE course_id = ${courseId}::uuid)
        `.catch(() => []),
        // IMPORTANT: Strip is_correct and accepted_answer_text before quiz submission!
        sql`
          SELECT q.id, q.course_id, q.lesson_id, q.title, q.description, q.passing_score_pct,
                 q.max_attempts, q.randomize_questions, q.time_limit_minutes, q.publication_status,
                 COALESCE(
                   (SELECT json_agg(
                     json_build_object(
                       'id', qq.id,
                       'question_type', qq.question_type,
                       'prompt', qq.prompt,
                       'recommended_lesson_id', qq.recommended_lesson_id,
                       'points', qq.points,
                       'sort_order', qq.sort_order,
                       'options', COALESCE(
                         (SELECT json_agg(
                           json_build_object(
                             'id', qo.id,
                             'option_label', qo.option_label,
                             'match_pair_key', CASE WHEN qq.question_type = 'matching' THEN qo.match_pair_key ELSE '' END,
                             'sort_order', qo.sort_order
                           ) ORDER BY qo.sort_order ASC
                         ) FROM academy_quiz_options qo WHERE qo.question_id = qq.id),
                         '[]'::json
                       )
                     ) ORDER BY qq.sort_order ASC
                   ) FROM academy_quiz_questions qq WHERE qq.quiz_id = q.id),
                   '[]'::json
                 ) AS questions
          FROM academy_quizzes q
          WHERE q.course_id = ${courseId}::uuid
            AND (${canSeeDrafts} OR q.publication_status = 'Published')
        `.catch(() => []),
        sql`
          SELECT m.*
          FROM academy_lesson_media m
          JOIN academy_lessons l ON l.id = m.lesson_id
          WHERE l.course_id = ${courseId}::uuid
          ORDER BY m.sort_order ASC
        `.catch(() => []),
        sql`
          SELECT target_type, target_id, language_code, translated_title, translated_summary,
                 translated_body, technical_terms_verified, status
          FROM academy_translations
          WHERE language_code = ${lang}
            AND status IN ('Approved', 'Published')
            AND (
              (target_type = 'course' AND target_id = ${courseId}::uuid)
              OR (target_type = 'lesson' AND target_id IN (SELECT id FROM academy_lessons WHERE course_id = ${courseId}::uuid))
            )
        `.catch(() => []),
      ]);

      return res.status(200).json({
        ok: true,
        course: courseRows[0],
        modules,
        lessons,
        references,
        quizzes,
        media,
        translations,
      });
    }

    if (scope === 'dashboard') {
      const auth = await resolveAuthContext(req);
      if (!auth) return res.status(401).json({ error: 'Authentication required' });
      await sql`SELECT set_config('app.current_user_id', ${auth.userId}, false)`.catch(() => undefined);

      const [enrollments, lessonProgress, quizAttempts, achievements, certificates, notifications, notifPrefs] =
        await Promise.all([
          sql`
            SELECT e.*, c.title AS course_title, c.category_slug, c.difficulty_level, c.estimated_duration_minutes
            FROM academy_enrollments e
            JOIN academy_courses c ON c.id = e.course_id
            WHERE e.user_id = ${auth.userId}
            ORDER BY e.last_activity_at DESC
          `.catch(() => []),
          sql`
            SELECT * FROM academy_lesson_progress
            WHERE user_id = ${auth.userId}
            ORDER BY last_viewed_at DESC
          `.catch(() => []),
          sql`
            SELECT qa.*, q.title AS quiz_title, q.course_id
            FROM academy_quiz_attempts qa
            JOIN academy_quizzes q ON q.id = qa.quiz_id
            WHERE qa.user_id = ${auth.userId}
            ORDER BY qa.submitted_at DESC
            LIMIT 50
          `.catch(() => []),
          sql`
            SELECT ua.achievement_code, ua.earned_at, a.title, a.description, a.badge_icon
            FROM academy_user_achievements ua
            JOIN academy_achievements a ON a.code = ua.achievement_code
            WHERE ua.user_id = ${auth.userId}
            ORDER BY ua.earned_at DESC
          `.catch(() => []),
          sql`
            SELECT * FROM academy_certificates
            WHERE user_id = ${auth.userId}
            ORDER BY issued_at DESC
          `.catch(() => []),
          sql`
            SELECT * FROM academy_notifications
            WHERE user_id = ${auth.userId}
            ORDER BY created_at DESC
            LIMIT 40
          `.catch(() => []),
          sql`
            SELECT academy_reminders_enabled, academy_new_courses_enabled
            FROM notification_preferences
            WHERE user_id = ${auth.userId}
            LIMIT 1
          `.catch(() => []),
        ]);

      // Calculate actual learning streak in consecutive UTC days from real lesson progress activity
      const activityDays = await sql`
        SELECT DISTINCT DATE(last_viewed_at AT TIME ZONE 'UTC') AS day_date
        FROM academy_lesson_progress
        WHERE user_id = ${auth.userId}
        ORDER BY day_date DESC
        LIMIT 60
      `.catch(() => []);

      let streakDays = 0;
      const todayUtc = new Date();
      let cursor = new Date(Date.UTC(todayUtc.getUTCFullYear(), todayUtc.getUTCMonth(), todayUtc.getUTCDate()));
      const dayStrings = new Set(
        (activityDays as Array<Record<string, unknown>>).map((r) => String(r.day_date || '').slice(0, 10))
      );
      if (!dayStrings.has(cursor.toISOString().slice(0, 10))) {
        cursor = new Date(cursor.getTime() - 86_400_000);
      }
      while (dayStrings.has(cursor.toISOString().slice(0, 10))) {
        streakDays++;
        cursor = new Date(cursor.getTime() - 86_400_000);
      }

      const totalMinutesRecorded = (enrollments as Array<Record<string, unknown>>).reduce(
        (acc, e) => acc + Number(e.learning_minutes_recorded || 0),
        0
      );

      return res.status(200).json({
        ok: true,
        enrollments,
        lessonProgress,
        quizAttempts,
        achievements,
        certificates,
        notifications,
        notificationPreferences: notifPrefs[0] || {
          academy_reminders_enabled: true,
          academy_new_courses_enabled: true,
        },
        stats: {
          streakDays,
          totalMinutesRecorded,
          completedCourses: (enrollments as Array<Record<string, unknown>>).filter((e) => e.status === 'completed').length,
          completedLessons: (lessonProgress as Array<Record<string, unknown>>).filter((l) => Boolean(l.is_completed)).length,
        },
      });
    }

    if (scope === 'discussions') {
      const courseId = clampString(req.query.courseId, 64);
      const groupName = clampString(req.query.groupName, 80);
      const limit = Math.min(50, Math.max(1, Math.round(toPositiveNumber(req.query.limit, 25, 50))));

      const discussions = await sql`
        SELECT d.id, d.course_id, d.lesson_id, d.author_display_name, d.group_name,
               d.title, d.body, d.is_resolved, d.report_count, d.created_at,
               COALESCE(
                 (SELECT json_agg(
                   json_build_object(
                     'id', c.id,
                     'author_display_name', c.author_display_name,
                     'is_instructor_reply', c.is_instructor_reply,
                     'body', c.body,
                     'is_helpful', c.is_helpful,
                     'created_at', c.created_at
                   ) ORDER BY c.created_at ASC
                 ) FROM academy_comments c WHERE c.discussion_id = d.id AND c.is_hidden = FALSE),
                 '[]'::json
               ) AS comments
        FROM academy_discussions d
        WHERE d.is_hidden = FALSE
          AND (${courseId} = '' OR d.course_id = ${courseId}::uuid)
          AND (${groupName} = '' OR d.group_name = ${groupName})
        ORDER BY d.created_at DESC
        LIMIT ${limit}
      `.catch(() => []);

      return res.status(200).json({ ok: true, discussions });
    }

    // Default: home / courses / paths catalog
    const q = clampString(req.query.q, 80, '');
    const categorySlug = clampString(req.query.category, 60, '');
    const difficulty = clampString(req.query.difficulty, 30, '');
    const limit = Math.min(50, Math.max(1, Math.round(toPositiveNumber(req.query.limit, 30, 50))));
    const offset = Math.max(0, Math.round(toPositiveNumber(req.query.offset, 0, 2000)));

    const [categories, courses, paths, instructors] = await Promise.all([
      sql`SELECT slug, name, description, icon_name, sort_order FROM academy_categories WHERE is_active = TRUE ORDER BY sort_order ASC`.catch(() => []),
      sql`
        SELECT c.id, c.slug, c.title, c.description, c.category_slug, cat.name AS category_name,
               c.difficulty_level, c.objectives_json, c.estimated_duration_minutes,
               COALESCE(i.display_name, c.author_name) AS author_name,
               c.thumbnail_url_or_key, c.passing_score_pct, c.is_featured, c.publication_status,
               c.ai_assisted_draft, c.created_at, c.updated_at,
               (SELECT COUNT(*)::int FROM academy_lessons l WHERE l.course_id = c.id AND l.publication_status = 'Published') AS lesson_count
        FROM academy_courses c
        LEFT JOIN academy_categories cat ON cat.slug = c.category_slug
        LEFT JOIN academy_instructors i ON i.id = c.instructor_id
        WHERE c.publication_status = 'Published'
          AND (${categorySlug} = '' OR c.category_slug = ${categorySlug})
          AND (${difficulty} = '' OR c.difficulty_level = ${difficulty})
          AND (${q} = '' OR c.title ILIKE ${`%${q}%`} OR c.description ILIKE ${`%${q}%`})
        ORDER BY c.is_featured DESC, c.updated_at DESC
        LIMIT ${limit} OFFSET ${offset}
      `.catch(() => []),
      sql`
        SELECT p.*, COALESCE(
          (SELECT json_agg(
            json_build_object('course_id', pc.course_id, 'sort_order', pc.sort_order, 'title', c.title, 'difficulty_level', c.difficulty_level)
            ORDER BY pc.sort_order ASC
          )
          FROM academy_learning_path_courses pc
          JOIN academy_courses c ON c.id = pc.course_id AND c.publication_status = 'Published'
          WHERE pc.path_id = p.id),
          '[]'::json
        ) AS courses
        FROM academy_learning_paths p
        WHERE p.is_active = TRUE
        ORDER BY p.is_custom ASC, p.created_at DESC
        LIMIT 30
      `.catch(() => []),
      sql`
        SELECT id, display_name, specialization, credentials, bio, organization, is_verified
        FROM academy_instructors
        WHERE is_verified = TRUE
        ORDER BY display_name ASC
        LIMIT 20
      `.catch(() => []),
    ]);

    return res.status(200).json({
      ok: true,
      categories,
      courses,
      paths,
      instructors,
      pagination: { limit, offset },
    });
  }

  // Authenticated write actions
  const auth = await resolveAuthContext(req);
  if (!auth) return res.status(401).json({ error: 'Authentication required' });
  await sql`SELECT set_config('app.current_user_id', ${auth.userId}, false)`.catch(() => undefined);

  const rl = await checkRateLimit(`acad_write:${auth.userId}`, 60, 60);
  if (!rl.allowed) return res.status(429).json({ error: 'Rate limit exceeded' });

  if (req.method === 'POST' || req.method === 'PATCH') {
    const d = (req.body || {}) as Record<string, unknown>;
    const action = clampString(d.action, 40);

    if (action === 'enroll') {
      const courseId = clampString(d.courseId, 64);
      if (!courseId) return res.status(400).json({ error: 'courseId is required' });
      const course = await sql`
        SELECT id, title FROM academy_courses WHERE id = ${courseId}::uuid AND publication_status = 'Published' LIMIT 1
      `;
      if (course.length === 0) {
        return res.status(404).json({ error: 'Published course not found' });
      }
      const rows = await sql`
        INSERT INTO academy_enrollments (user_id, course_id, status, progress_pct)
        VALUES (${auth.userId}, ${courseId}::uuid, 'active', 0)
        ON CONFLICT (user_id, course_id) DO UPDATE SET last_activity_at = NOW()
        RETURNING *
      `;
      return res.status(200).json({ ok: true, enrollment: rows[0] });
    }

    if (action === 'lesson_progress') {
      const courseId = clampString(d.courseId, 64);
      const lessonId = clampString(d.lessonId, 64);
      if (!courseId || !lessonId) return res.status(400).json({ error: 'courseId and lessonId required' });

      const completed = d.completed === true;
      const saved = d.saved === true;
      const addSeconds = Math.round(toPositiveNumber(d.timeSpentSeconds, 0, 7200));

      // Verify published lesson belongs to course
      const lessonCheck = await sql`
        SELECT id FROM academy_lessons
        WHERE id = ${lessonId}::uuid AND course_id = ${courseId}::uuid AND publication_status = 'Published'
        LIMIT 1
      `;
      if (lessonCheck.length === 0) return res.status(404).json({ error: 'Published lesson not found' });

      await sql`
        INSERT INTO academy_enrollments (user_id, course_id, status, last_lesson_id)
        VALUES (${auth.userId}, ${courseId}::uuid, 'active', ${lessonId}::uuid)
        ON CONFLICT (user_id, course_id) DO UPDATE
          SET last_lesson_id = ${lessonId}::uuid, last_activity_at = NOW()
      `;

      await sql`
        INSERT INTO academy_lesson_progress (
          user_id, course_id, lesson_id, is_completed, is_saved, time_spent_seconds, last_viewed_at, completed_at
        ) VALUES (
          ${auth.userId}, ${courseId}::uuid, ${lessonId}::uuid, ${completed}, ${saved}, ${addSeconds}, NOW(),
          ${completed ? new Date().toISOString() : null}
        )
        ON CONFLICT (user_id, lesson_id) DO UPDATE SET
          is_completed = academy_lesson_progress.is_completed OR EXCLUDED.is_completed,
          is_saved = CASE WHEN ${d.saved !== undefined} THEN ${saved} ELSE academy_lesson_progress.is_saved END,
          time_spent_seconds = academy_lesson_progress.time_spent_seconds + ${addSeconds},
          last_viewed_at = NOW(),
          completed_at = COALESCE(academy_lesson_progress.completed_at, EXCLUDED.completed_at)
      `;

      // Recompute actual course progress from published lessons
      const counts = await sql`
        SELECT
          (SELECT COUNT(*)::int FROM academy_lessons WHERE course_id = ${courseId}::uuid AND publication_status = 'Published') AS total_lessons,
          (SELECT COUNT(*)::int FROM academy_lesson_progress lp
           JOIN academy_lessons l ON l.id = lp.lesson_id
           WHERE lp.user_id = ${auth.userId} AND lp.course_id = ${courseId}::uuid AND lp.is_completed = TRUE AND l.publication_status = 'Published') AS done_lessons,
          (SELECT COALESCE(SUM(time_spent_seconds), 0)::int FROM academy_lesson_progress WHERE user_id = ${auth.userId} AND course_id = ${courseId}::uuid) AS total_sec
      `;
      const totalLessons = Number(counts[0]?.total_lessons || 0);
      const doneLessons = Number(counts[0]?.done_lessons || 0);
      const totalMinutes = Math.floor(Number(counts[0]?.total_sec || 0) / 60);
      const pct = totalLessons > 0 ? Math.min(100, Math.round((doneLessons * 100) / totalLessons)) : 0;

      // Check if quizzes also passed before marking course completed
      const reqQuiz = await sql`
        SELECT id, passing_score_pct FROM academy_quizzes
        WHERE course_id = ${courseId}::uuid AND publication_status = 'Published'
      `.catch(() => []);
      let quizzesSatisfied = true;
      for (const qz of reqQuiz as Array<Record<string, unknown>>) {
        const passedAttempt = await sql`
          SELECT id FROM academy_quiz_attempts
          WHERE quiz_id = ${String(qz.id)}::uuid AND user_id = ${auth.userId} AND passed = TRUE
          LIMIT 1
        `.catch(() => []);
        if (passedAttempt.length === 0) {
          quizzesSatisfied = false;
          break;
        }
      }
      const courseCompleted = pct >= 100 && quizzesSatisfied;

      await sql`
        UPDATE academy_enrollments
        SET progress_pct = ${pct},
            learning_minutes_recorded = ${totalMinutes},
            status = ${courseCompleted ? 'completed' : 'active'},
            completed_at = CASE WHEN ${courseCompleted} THEN COALESCE(completed_at, NOW()) ELSE completed_at END,
            last_activity_at = NOW()
        WHERE user_id = ${auth.userId} AND course_id = ${courseId}::uuid
      `;

      // Award genuine lesson-based achievements
      const totalCompletedRes = await sql`
        SELECT COUNT(*)::int AS cnt FROM academy_lesson_progress WHERE user_id = ${auth.userId} AND is_completed = TRUE
      `;
      const totalCompletedAll = Number(totalCompletedRes[0]?.cnt || 0);
      if (totalCompletedAll >= 1) {
        await sql`
          INSERT INTO academy_user_achievements (user_id, achievement_code)
          VALUES (${auth.userId}, 'first_lesson') ON CONFLICT (user_id, achievement_code) DO NOTHING
        `.catch(() => undefined);
      }
      if (totalCompletedAll >= 5) {
        await sql`
          INSERT INTO academy_user_achievements (user_id, achievement_code)
          VALUES (${auth.userId}, 'five_lessons') ON CONFLICT (user_id, achievement_code) DO NOTHING
        `.catch(() => undefined);
      }

      return res.status(200).json({
        ok: true,
        progressPct: pct,
        courseCompleted,
        learningMinutesRecorded: totalMinutes,
      });
    }

    if (action === 'issue_certificate') {
      const courseId = clampString(d.courseId, 64);
      const learnerName = clampString(d.learnerDisplayName, 120);
      if (!courseId) return res.status(400).json({ error: 'courseId is required' });

      // STRICT SERVER-SIDE VERIFICATION: never issue fake certificates!
      const courseRows = await sql`
        SELECT id, title, certificate_template_key, publication_status
        FROM academy_courses WHERE id = ${courseId}::uuid LIMIT 1
      `;
      if (courseRows.length === 0) return res.status(404).json({ error: 'Course not found' });
      const course = courseRows[0] as Record<string, unknown>;

      const lessonCounts = await sql`
        SELECT
          (SELECT COUNT(*)::int FROM academy_lessons WHERE course_id = ${courseId}::uuid AND publication_status = 'Published') AS total_lessons,
          (SELECT COUNT(*)::int FROM academy_lesson_progress lp
           JOIN academy_lessons l ON l.id = lp.lesson_id
           WHERE lp.user_id = ${auth.userId} AND lp.course_id = ${courseId}::uuid AND lp.is_completed = TRUE AND l.publication_status = 'Published') AS done_lessons
      `;
      const totalLessons = Number(lessonCounts[0]?.total_lessons || 0);
      const doneLessons = Number(lessonCounts[0]?.done_lessons || 0);
      if (totalLessons === 0 || doneLessons < totalLessons) {
        return res.status(400).json({
          error: `Completion requirements not met: ${doneLessons}/${totalLessons} published lessons completed.`,
        });
      }

      const quizzes = await sql`
        SELECT id, title FROM academy_quizzes
        WHERE course_id = ${courseId}::uuid AND publication_status = 'Published'
      `;
      for (const qz of quizzes as Array<Record<string, unknown>>) {
        const passed = await sql`
          SELECT id FROM academy_quiz_attempts
          WHERE quiz_id = ${String(qz.id)}::uuid AND user_id = ${auth.userId} AND passed = TRUE
          LIMIT 1
        `;
        if (passed.length === 0) {
          return res.status(400).json({
            error: `Assessment requirement not met: please pass quiz '${String(qz.title)}' first.`,
          });
        }
      }

      const profileRows = await sql`
        SELECT full_name FROM profiles WHERE user_id = ${auth.userId} LIMIT 1
      `.catch(() => []);
      const displayName = learnerName || String(profileRows[0]?.full_name || 'AgriSmart Learner');
      const existingCert = await sql`
        SELECT * FROM academy_certificates WHERE user_id = ${auth.userId} AND course_id = ${courseId}::uuid LIMIT 1
      `;
      if (existingCert.length > 0) {
        return res.status(200).json({ ok: true, certificate: existingCert[0], alreadyIssued: true });
      }

      const refCode = `AGRI-ACAD-${new Date().toISOString().slice(0, 4)}-${crypto.randomBytes(4).toString('hex').toUpperCase()}`;
      const verifySecret = crypto.randomBytes(6).toString('hex').toUpperCase();
      const today = new Date().toISOString().slice(0, 10);
      const baseApi = process.env.VERCEL_URL ? `https://${process.env.VERCEL_URL}` : '';
      const verificationUrl = `${baseApi}/api/academy?scope=verify&ref=${encodeURIComponent(refCode)}`;

      const inserted = await sql`
        INSERT INTO academy_certificates (
          certificate_ref, user_id, learner_display_name, course_id, course_title,
          completion_date, issuing_platform, template_key, status, verification_url
        ) VALUES (
          ${refCode}, ${auth.userId}, ${displayName}, ${courseId}::uuid, ${String(course.title)},
          ${today}, 'AgriSmart AI Learning Academy', ${String(course.certificate_template_key || 'standard_platform_completion')},
          'issued', ${verificationUrl}
        )
        RETURNING *
      `;
      const cert = inserted[0] as Record<string, unknown>;

      await sql`
        INSERT INTO academy_certificate_verification (
          certificate_ref, certificate_id, learner_display_name, course_title,
          completion_date, issuing_platform, status, verification_code
        ) VALUES (
          ${refCode}, ${String(cert.id)}::uuid, ${displayName}, ${String(course.title)},
          ${today}, 'AgriSmart AI Learning Academy', 'issued', ${verifySecret}
        )
        ON CONFLICT (certificate_ref) DO NOTHING
      `;

      await sql`
        UPDATE academy_enrollments
        SET status = 'completed', progress_pct = 100, completed_at = COALESCE(completed_at, NOW())
        WHERE user_id = ${auth.userId} AND course_id = ${courseId}::uuid
      `;

      await sql`
        INSERT INTO academy_user_achievements (user_id, achievement_code)
        VALUES (${auth.userId}, 'course_graduate') ON CONFLICT (user_id, achievement_code) DO NOTHING
      `.catch(() => undefined);

      await sql`
        INSERT INTO academy_notifications (user_id, category, title, message, target_course_id, dedupe_key)
        VALUES (
          ${auth.userId}, 'certificate_ready',
          'Certificate of Completion Issued',
          ${`Your AgriSmart platform completion certificate (${refCode}) for '${String(course.title)}' is ready.`},
          ${courseId}::uuid,
          ${`cert:${courseId}`}
        )
        ON CONFLICT (user_id, dedupe_key) DO NOTHING
      `.catch(() => undefined);

      await recordAuditLog({
        actorUserId: auth.userId,
        actorRole: auth.role,
        action: 'academy_issue_certificate',
        resourceTable: 'academy_certificates',
        resourceId: refCode,
        ipAddress: ip,
      });

      return res.status(201).json({ ok: true, certificate: cert });
    }

    if (action === 'save_custom_path') {
      const title = clampString(d.title, 120);
      const description = clampString(d.description, 400);
      const targetLevel = ['Beginner', 'Intermediate', 'Advanced'].includes(String(d.targetLevel || ''))
        ? String(d.targetLevel)
        : 'Beginner';
      const interestTag = clampString(d.interestTag, 80, 'Crop Farming');
      const courseIds = Array.isArray(d.courseIds) ? d.courseIds.map((c) => clampString(c, 64)).filter(Boolean) : [];
      if (!title || courseIds.length === 0) {
        return res.status(400).json({ error: 'Path title and at least one published courseId are required.' });
      }
      const slug = `custom-${auth.userId.slice(0, 8)}-${Date.now()}`;
      const rows = await sql`
        INSERT INTO academy_learning_paths (slug, title, description, target_level, interest_tag, is_custom, created_by_user_id)
        VALUES (${slug}, ${title}, ${description}, ${targetLevel}, ${interestTag}, TRUE, ${auth.userId})
        RETURNING *
      `;
      const pathRow = rows[0] as Record<string, unknown>;
      for (let i = 0; i < courseIds.length; i++) {
        await sql`
          INSERT INTO academy_learning_path_courses (path_id, course_id, sort_order)
          VALUES (${String(pathRow.id)}::uuid, ${courseIds[i]}::uuid, ${i + 1})
          ON CONFLICT (path_id, course_id) DO NOTHING
        `.catch(() => undefined);
      }
      return res.status(201).json({ ok: true, path: pathRow });
    }

    if (action === 'create_discussion') {
      const title = clampString(d.title, 180);
      const body = clampString(d.body, 2500);
      const courseId = clampString(d.courseId, 64);
      const lessonId = clampString(d.lessonId, 64);
      const groupName = clampString(d.groupName, 80, 'General Agronomy Learners');
      const displayName = clampString(d.authorDisplayName, 80, 'AgriSmart Learner');
      if (!title || !body) return res.status(400).json({ error: 'Title and question body are required.' });

      const rows = await sql`
        INSERT INTO academy_discussions (
          course_id, lesson_id, user_id, author_display_name, group_name, title, body
        ) VALUES (
          ${courseId ? `${courseId}` : null}::uuid,
          ${lessonId ? `${lessonId}` : null}::uuid,
          ${auth.userId}, ${displayName}, ${groupName}, ${title}, ${body}
        )
        RETURNING id, course_id, lesson_id, author_display_name, group_name, title, body, is_resolved, created_at
      `;
      return res.status(201).json({ ok: true, discussion: rows[0] });
    }

    if (action === 'add_comment') {
      const discussionId = clampString(d.discussionId, 64);
      const body = clampString(d.body, 2000);
      const displayName = clampString(d.authorDisplayName, 80, 'AgriSmart Learner');
      if (!discussionId || !body) return res.status(400).json({ error: 'discussionId and body required.' });

      const isInstructor = hasRole(auth, ['administrator', 'content_editor', 'agricultural_expert']);
      const rows = await sql`
        INSERT INTO academy_comments (discussion_id, user_id, author_display_name, is_instructor_reply, body)
        VALUES (${discussionId}::uuid, ${auth.userId}, ${displayName}, ${isInstructor}, ${body})
        RETURNING id, discussion_id, author_display_name, is_instructor_reply, body, is_helpful, created_at
      `;
      return res.status(201).json({ ok: true, comment: rows[0] });
    }

    if (action === 'mark_helpful') {
      const commentId = clampString(d.commentId, 64);
      if (!commentId) return res.status(400).json({ error: 'commentId required' });
      await sql`
        UPDATE academy_comments SET is_helpful = TRUE WHERE id = ${commentId}::uuid
      `;
      return res.status(200).json({ ok: true });
    }

    if (action === 'report_content') {
      const targetType = d.targetType === 'comment' ? 'comment' : 'discussion';
      const targetId = clampString(d.targetId, 64);
      if (!targetId) return res.status(400).json({ error: 'targetId required' });
      if (targetType === 'comment') {
        await sql`
          UPDATE academy_comments SET report_count = report_count + 1 WHERE id = ${targetId}::uuid
        `;
      } else {
        await sql`
          UPDATE academy_discussions SET report_count = report_count + 1 WHERE id = ${targetId}::uuid
        `;
      }
      await recordAuditLog({
        actorUserId: auth.userId,
        actorRole: auth.role,
        action: 'academy_report_content',
        resourceTable: targetType === 'comment' ? 'academy_comments' : 'academy_discussions',
        resourceId: targetId,
        ipAddress: ip,
        metadata: { reason: clampString(d.reason, 200) },
      });
      return res.status(200).json({ ok: true });
    }

    if (action === 'update_notification_prefs') {
      const reminders = d.academyRemindersEnabled !== false;
      const newCourses = d.academyNewCoursesEnabled !== false;
      await sql`
        INSERT INTO notification_preferences (user_id, academy_reminders_enabled, academy_new_courses_enabled, updated_at)
        VALUES (${auth.userId}, ${reminders}, ${newCourses}, NOW())
        ON CONFLICT (user_id) DO UPDATE SET
          academy_reminders_enabled = ${reminders},
          academy_new_courses_enabled = ${newCourses},
          updated_at = NOW()
      `;
      return res.status(200).json({ ok: true, academyRemindersEnabled: reminders, academyNewCoursesEnabled: newCourses });
    }

    if (action === 'mark_notification_read') {
      const notifId = clampString(d.notificationId, 64);
      if (!notifId) return res.status(400).json({ error: 'notificationId required' });
      await sql`
        UPDATE academy_notifications SET is_read = TRUE
        WHERE id = ${notifId}::uuid AND user_id = ${auth.userId}
      `;
      return res.status(200).json({ ok: true });
    }

    return res.status(400).json({ error: `Unsupported action: ${action}` });
  }

  return res.status(405).json({ error: 'Method not allowed' });
}
