import type { VercelRequest, VercelResponse } from '@vercel/node';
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
  const ip = getClientIp(req);
  const rl = await checkRateLimit(`health_centre:${ip}:${req.method}`, 90, 60);
  if (!rl.allowed) {
    return res.status(429).json({ error: 'Rate limit exceeded.' });
  }

  const sql = getSql();
  const auth = await resolveAuthContext(req);
  if (auth) {
    await sql`SELECT set_config('app.current_user_id', ${auth.userId}, false)`.catch(() => undefined);
  }

  if (req.method === 'GET') {
    const scope = clampString(req.query.scope, 40, 'all');
    const isReviewer = auth ? hasRole(auth, ['administrator', 'content_editor', 'agricultural_expert']) : false;

    const [diseases, pests] = await Promise.all([
      isReviewer
        ? sql`SELECT * FROM crop_disease_knowledge ORDER BY verification_status ASC, problem_name ASC LIMIT 120`.catch(() => [])
        : sql`SELECT * FROM crop_disease_knowledge WHERE verification_status = 'approved' ORDER BY problem_name ASC LIMIT 120`.catch(() => []),
      isReviewer
        ? sql`SELECT * FROM crop_pest_knowledge ORDER BY verification_status ASC, pest_name ASC LIMIT 120`.catch(() => [])
        : sql`SELECT * FROM crop_pest_knowledge WHERE verification_status = 'approved' ORDER BY pest_name ASC LIMIT 120`.catch(() => []),
    ]);

    if (!auth || scope === 'library') {
      return res.status(200).json({ diseases, pests });
    }

    const [cropReports, questions, expertReviews] = await Promise.all([
      sql`SELECT * FROM crop_health_reports WHERE user_id = ${auth.userId} ORDER BY created_at DESC LIMIT 80`.catch(() => []),
      sql`SELECT * FROM crop_assessment_questions WHERE user_id = ${auth.userId} ORDER BY created_at ASC LIMIT 200`.catch(() => []),
      sql`SELECT * FROM agricultural_expert_reviews WHERE requested_by_user_id = ${auth.userId} ORDER BY created_at DESC LIMIT 60`.catch(() => []),
    ]);

    return res.status(200).json({
      diseases,
      pests,
      cropReports,
      questions,
      expertReviews,
    });
  }

  if (!auth) {
    return res.status(401).json({ error: 'Authentication required' });
  }

  if (req.method === 'POST') {
    const d = (req.body || {}) as Record<string, unknown>;
    const entity = clampString(d.entity, 50);

    if (entity === 'livestock_animal') {
      const tag = clampString(d.animalTagOrName, 120);
      const species = clampString(d.species, 80);
      if (!tag || !species) return res.status(400).json({ error: 'animalTagOrName and species are required.' });
      const rows = await sql`
        INSERT INTO livestock_animals (
          user_id, animal_tag_or_name, species, breed, age_label, sex,
          farm_location, production_category, feeding_observations, production_observations, health_status
        ) VALUES (
          ${auth.userId}, ${tag}, ${species}, ${clampString(d.breed, 80, 'Mixed')},
          ${clampString(d.ageLabel, 60, 'Adult')}, ${clampString(d.sex, 30, 'Female')},
          ${clampString(d.farmLocation, 120, '')}, ${clampString(d.productionCategory, 80, 'Mixed')},
          ${clampString(d.feedingObservations, 300, '')}, ${clampString(d.productionObservations, 300, '')},
          ${clampString(d.healthStatus, 60, 'Routine observation')}
        )
        RETURNING *
      `;
      return res.status(201).json({ ok: true, item: rows[0] });
    }

    if (entity === 'livestock_group') {
      const groupName = clampString(d.groupName, 120);
      const species = clampString(d.species, 80);
      if (!groupName || !species) return res.status(400).json({ error: 'groupName and species are required.' });
      const headCount = Math.max(1, Math.round(toPositiveNumber(d.headCount, 1, 100_000)));
      const rows = await sql`
        INSERT INTO livestock_groups (
          user_id, group_name, species, breed, head_count, production_category,
          farm_location, feeding_observations, notes
        ) VALUES (
          ${auth.userId}, ${groupName}, ${species}, ${clampString(d.breed, 80, 'Mixed')},
          ${headCount}, ${clampString(d.productionCategory, 80, 'Mixed')},
          ${clampString(d.farmLocation, 120, '')}, ${clampString(d.feedingObservations, 300, '')},
          ${clampString(d.notes, 400, '')}
        )
        RETURNING *
      `;
      return res.status(201).json({ ok: true, item: rows[0] });
    }

    if (entity === 'vaccination_record') {
      const species = clampString(d.species, 80);
      const label = clampString(d.animalOrGroupLabel, 120, species);
      const vaccine = clampString(d.vaccineOrCheckName, 160);
      if (!species || !vaccine) return res.status(400).json({ error: 'species and vaccineOrCheckName are required.' });
      const nextDue = clampString(d.nextDueDate, 40, '');
      const administeredDate = clampString(d.administeredDate, 40, '');
      const rows = await sql`
        INSERT INTO livestock_vaccination_records (
          user_id, species, animal_or_group_label, vaccine_or_check_name,
          schedule_source, administered_date, next_due_date, provider_name, notes
        ) VALUES (
          ${auth.userId}, ${species}, ${label}, ${vaccine},
          ${clampString(d.scheduleSource, 160, 'Configurable Local Veterinary Guidance')},
          ${administeredDate ? administeredDate : null}::timestamptz,
          ${nextDue ? nextDue : null}::timestamptz,
          ${clampString(d.providerName, 120, '')},
          ${clampString(d.notes, 400, '')}
        )
        RETURNING *
      `;
      if (nextDue) {
        await sql`
          INSERT INTO livestock_care_reminders (user_id, reminder_type, title, species, due_date, notes)
          VALUES (${auth.userId}, 'vaccination', ${`${vaccine} (${label})`}, ${species}, ${nextDue}::timestamptz, ${clampString(d.notes, 300, '')})
        `.catch(() => undefined);
      }
      return res.status(201).json({ ok: true, item: rows[0] });
    }

    if (entity === 'veterinary_visit') {
      const species = clampString(d.species, 80);
      const label = clampString(d.animalOrGroupLabel, 120, species);
      const findings = clampString(d.findings, 600);
      if (!species || !findings) return res.status(400).json({ error: 'species and findings are required.' });
      const visitType = d.visitType === 'routine_check' ? 'routine_check' : 'vet_visit';
      const nextCheck = clampString(d.nextCheckDate, 40, '');
      const rows = await sql`
        INSERT INTO livestock_veterinary_visits (
          user_id, species, animal_or_group_label, visit_type,
          veterinarian_name, findings, professional_recommendations, next_check_date
        ) VALUES (
          ${auth.userId}, ${species}, ${label}, ${visitType},
          ${clampString(d.veterinarianName, 120, '')}, ${findings},
          ${clampString(d.professionalRecommendations, 600, '')},
          ${nextCheck ? nextCheck : null}::timestamptz
        )
        RETURNING *
      `;
      if (nextCheck) {
        await sql`
          INSERT INTO livestock_care_reminders (user_id, reminder_type, title, species, due_date, notes)
          VALUES (${auth.userId}, 'vet_followup', ${`Vet Follow-Up: ${label}`}, ${species}, ${nextCheck}::timestamptz, ${clampString(d.professionalRecommendations, 300, '')})
        `.catch(() => undefined);
      }
      return res.status(201).json({ ok: true, item: rows[0] });
    }

    if (entity === 'care_reminder') {
      const title = clampString(d.title, 160);
      const species = clampString(d.species, 80, 'Livestock');
      const dueDate = clampString(d.dueDate, 40);
      if (!title || !dueDate) return res.status(400).json({ error: 'title and dueDate are required.' });
      const rType = d.reminderType === 'vet_followup' || d.reminderType === 'routine_check' ? d.reminderType : 'vaccination';
      const rows = await sql`
        INSERT INTO livestock_care_reminders (user_id, reminder_type, title, species, due_date, notes)
        VALUES (${auth.userId}, ${rType}, ${title}, ${species}, ${dueDate}::timestamptz, ${clampString(d.notes, 300, '')})
        RETURNING *
      `;
      return res.status(201).json({ ok: true, item: rows[0] });
    }

    if (entity === 'knowledge_proposal') {
      const kind = d.kind === 'pest' ? 'pest' : 'disease';
      const name = clampString(d.name, 160);
      const category = clampString(d.category, 80);
      const symptoms = clampString(d.visibleSymptoms, 800);
      const guidance = clampString(d.safeManagementGuidance, 800);
      if (!name || !category || !symptoms || !guidance) {
        return res.status(400).json({ error: 'name, category, visibleSymptoms, and safeManagementGuidance are required.' });
      }
      const slug = `${kind}-${name.toLowerCase().replace(/[^a-z0-9]+/g, '-').slice(0, 48)}-${Date.now().toString(36)}`;
      const crops = Array.isArray(d.affectedCrops) ? d.affectedCrops : ['General Crops'];
      // Unverified submissions ALWAYS enter pending_review — never auto-approved.
      if (kind === 'pest') {
        await sql`
          INSERT INTO crop_pest_knowledge (
            slug, pest_name, category, affected_crops_json, visible_symptoms,
            associated_conditions, confused_with, prevention_info, safe_management_guidance,
            reference_sources, source_url, verification_status, submitted_by_user_id
          ) VALUES (
            ${slug}, ${name}, ${category}, ${JSON.stringify(crops)}::jsonb, ${symptoms},
            ${clampString(d.associatedConditions, 400, '')}, ${clampString(d.confusedWith, 300, '')},
            ${clampString(d.preventionInfo, 500, '')}, ${guidance},
            ${clampString(d.referenceSources, 160, 'Farmer Submission — Pending Verification')},
            ${clampString(d.sourceUrl, 240, '')}, 'pending_review', ${auth.userId}
          )
        `;
      } else {
        await sql`
          INSERT INTO crop_disease_knowledge (
            slug, problem_name, category, affected_crops_json, visible_symptoms,
            associated_conditions, confused_with, prevention_info, safe_management_guidance,
            reference_sources, source_url, verification_status, submitted_by_user_id
          ) VALUES (
            ${slug}, ${name}, ${category}, ${JSON.stringify(crops)}::jsonb, ${symptoms},
            ${clampString(d.associatedConditions, 400, '')}, ${clampString(d.confusedWith, 300, '')},
            ${clampString(d.preventionInfo, 500, '')}, ${guidance},
            ${clampString(d.referenceSources, 160, 'Farmer Submission — Pending Verification')},
            ${clampString(d.sourceUrl, 240, '')}, 'pending_review', ${auth.userId}
          )
        `;
      }
      await recordAuditLog({
        actorUserId: auth.userId,
        actorRole: auth.role,
        action: 'propose_health_knowledge',
        resourceTable: kind === 'pest' ? 'crop_pest_knowledge' : 'crop_disease_knowledge',
        resourceId: slug,
        ipAddress: ip,
      });
      return res.status(201).json({ ok: true, slug, verificationStatus: 'pending_review' });
    }

    if (entity === 'expert_review_request') {
      const targetType = clampString(d.targetType, 50);
      const targetId = clampString(d.targetId, 80);
      if (!targetType || !targetId) return res.status(400).json({ error: 'targetType and targetId required.' });
      await sql`
        INSERT INTO agricultural_expert_reviews (target_type, target_id, requested_by_user_id, status)
        VALUES (${targetType}, ${targetId}, ${auth.userId}, 'pending')
      `;
      if (targetType === 'crop_health_report') {
        await sql`UPDATE crop_health_reports SET status = 'pending_review', updated_at = NOW() WHERE id = ${targetId}::uuid AND user_id = ${auth.userId}`.catch(() => undefined);
      } else if (targetType === 'livestock_health_report') {
        await sql`UPDATE livestock_health_reports SET status = 'pending_review', updated_at = NOW() WHERE id = ${targetId}::uuid AND user_id = ${auth.userId}`.catch(() => undefined);
      }
      return res.status(201).json({ ok: true, status: 'pending' });
    }

    if (entity === 'feedback') {
      const targetType = d.targetType === 'livestock_health' ? 'livestock_health' : 'crop_health';
      const targetId = clampString(d.targetId, 80);
      const rating = Math.min(5, Math.max(1, Math.round(toPositiveNumber(d.rating, 5, 5))));
      const helpful = Boolean(d.helpful ?? true);
      const reportedFailure = Boolean(d.reportedFailure ?? false);
      const notes = clampString(d.feedbackNotes, 500, '');
      await sql`
        INSERT INTO health_assessment_feedback (user_id, target_type, target_id, rating, helpful, reported_failure, feedback_notes)
        VALUES (${auth.userId}, ${targetType}, ${targetId}, ${rating}, ${helpful}, ${reportedFailure}, ${notes})
      `;
      return res.status(201).json({ ok: true });
    }

    return res.status(400).json({ error: `Unsupported health entity: ${entity}` });
  }

  if (req.method === 'PATCH') {
    const d = (req.body || {}) as Record<string, unknown>;
    const action = clampString(d.action, 50);

    if (action === 'update_crop_report') {
      const reportId = clampString(d.reportId, 64);
      if (!reportId) return res.status(400).json({ error: 'reportId required' });
      const status = d.status === 'resolved' ? 'resolved' : d.status === 'pending_review' ? 'pending_review' : 'under_observation';
      const followUpNotes = clampString(d.followUpNotes, 1000, '');
      await sql`
        UPDATE crop_health_reports
        SET status = ${status},
            follow_up_notes = CASE WHEN ${followUpNotes} <> '' THEN ${followUpNotes} ELSE follow_up_notes END,
            updated_at = NOW()
        WHERE id = ${reportId}::uuid AND user_id = ${auth.userId}
      `;
      return res.status(200).json({ ok: true });
    }

    if (action === 'answer_question') {
      const qId = clampString(d.questionId, 64);
      const answer = clampString(d.farmerAnswer, 600);
      if (!qId) return res.status(400).json({ error: 'questionId required' });
      await sql`
        UPDATE crop_assessment_questions
        SET farmer_answer = ${answer}
        WHERE id = ${qId}::uuid AND user_id = ${auth.userId}
      `;
      return res.status(200).json({ ok: true });
    }

    if (action === 'toggle_care_reminder') {
      const reminderId = clampString(d.reminderId, 64);
      const completed = Boolean(d.isCompleted ?? true);
      if (!reminderId) return res.status(400).json({ error: 'reminderId required' });
      await sql`
        UPDATE livestock_care_reminders
        SET is_completed = ${completed}
        WHERE id = ${reminderId}::uuid AND user_id = ${auth.userId}
      `;
      return res.status(200).json({ ok: true });
    }

    return res.status(400).json({ error: `Unsupported health PATCH action: ${action}` });
  }

  return res.status(405).json({ error: 'Method not allowed' });
}
