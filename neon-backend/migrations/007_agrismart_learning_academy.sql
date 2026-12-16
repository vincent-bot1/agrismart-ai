-- 007_agrismart_learning_academy.sql
-- AgriSmart AI Learning Academy, Farmer Training & Certification Schema (Neon PostgreSQL)
-- Safe idempotent migration: preserves all existing tables and records.

-- 1. Academy Categories (6 core agricultural domains)
CREATE TABLE IF NOT EXISTS academy_categories (
  slug TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  icon_name TEXT NOT NULL DEFAULT 'school',
  sort_order INTEGER NOT NULL DEFAULT 10,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO academy_categories (slug, name, description, icon_name, sort_order) VALUES
  ('crop-farming', 'Crop Farming', 'Land prep, germination, nursery care, nutrition, pest & disease awareness, harvest and storage.', 'eco', 10),
  ('livestock-farming', 'Livestock Farming', 'Dairy, beef, poultry, goats, sheep, pigs, fish farming, housing, nutrition, welfare and biosecurity.', 'pets', 20),
  ('soil-water', 'Soil and Water Management', 'Soil types, testing, fertility, composting, erosion control, rainwater harvesting and irrigation.', 'water_drop', 30),
  ('modern-agtech', 'Modern Agricultural Technology', 'Smart farming, precision ag, drones overview, farm sensors, digital records, AI and greenhouses.', 'precision_manufacturing', 40),
  ('agri-business', 'Agricultural Business', 'Farm budgeting, profitability, marketing, value chains, cooperatives, supply chains and exports.', 'storefront', 50),
  ('sustainable-ag', 'Sustainable Agriculture', 'Agroforestry, crop rotation, conservation agriculture, IPM, biodiversity and climate adaptation.', 'forest', 60)
ON CONFLICT (slug) DO NOTHING;

-- 2. Academy Instructors
CREATE TABLE IF NOT EXISTS academy_instructors (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT UNIQUE REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  display_name TEXT NOT NULL,
  specialization TEXT NOT NULL DEFAULT 'General Agronomy',
  credentials TEXT NOT NULL DEFAULT '',
  bio TEXT NOT NULL DEFAULT '',
  organization TEXT NOT NULL DEFAULT '',
  is_verified BOOLEAN NOT NULL DEFAULT FALSE,
  verified_by TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3. Academy Courses
CREATE TABLE IF NOT EXISTS academy_courses (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  slug TEXT UNIQUE NOT NULL,
  title TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  category_slug TEXT NOT NULL REFERENCES academy_categories(slug) ON DELETE RESTRICT,
  difficulty_level TEXT NOT NULL DEFAULT 'Beginner' CHECK (difficulty_level IN ('Beginner', 'Intermediate', 'Advanced')),
  objectives_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  estimated_duration_minutes INTEGER NOT NULL DEFAULT 30 CHECK (estimated_duration_minutes > 0),
  instructor_id UUID REFERENCES academy_instructors(id) ON DELETE SET NULL,
  author_user_id TEXT NOT NULL DEFAULT 'system',
  author_name TEXT NOT NULL DEFAULT 'AgriSmart Curriculum Team',
  thumbnail_url_or_key TEXT NOT NULL DEFAULT '',
  passing_score_pct INTEGER NOT NULL DEFAULT 70 CHECK (passing_score_pct BETWEEN 40 AND 100),
  is_featured BOOLEAN NOT NULL DEFAULT FALSE,
  publication_status TEXT NOT NULL DEFAULT 'Draft' CHECK (publication_status IN ('Draft', 'Pending review', 'Approved', 'Published', 'Archived')),
  ai_assisted_draft BOOLEAN NOT NULL DEFAULT FALSE,
  certificate_template_key TEXT NOT NULL DEFAULT 'standard_platform_completion',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 4. Academy Modules
CREATE TABLE IF NOT EXISTS academy_modules (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  course_id UUID NOT NULL REFERENCES academy_courses(id) ON DELETE CASCADE,
  title TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  sort_order INTEGER NOT NULL DEFAULT 1,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 5. Academy Lessons
CREATE TABLE IF NOT EXISTS academy_lessons (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  course_id UUID NOT NULL REFERENCES academy_courses(id) ON DELETE CASCADE,
  module_id UUID REFERENCES academy_modules(id) ON DELETE SET NULL,
  slug TEXT NOT NULL,
  title TEXT NOT NULL,
  summary TEXT NOT NULL DEFAULT '',
  written_content TEXT NOT NULL DEFAULT '',
  steps_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  practical_examples_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  tables_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  diagram_spec TEXT NOT NULL DEFAULT '',
  key_points_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  review_questions_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  further_reading_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  duration_minutes INTEGER NOT NULL DEFAULT 10 CHECK (duration_minutes > 0),
  sort_order INTEGER NOT NULL DEFAULT 1,
  publication_status TEXT NOT NULL DEFAULT 'Draft' CHECK (publication_status IN ('Draft', 'Pending review', 'Approved', 'Published', 'Archived')),
  ai_assisted_draft BOOLEAN NOT NULL DEFAULT FALSE,
  author_user_id TEXT NOT NULL DEFAULT 'system',
  reviewer_user_id TEXT NOT NULL DEFAULT '',
  reviewed_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (course_id, slug)
);

-- 6. Academy Lesson Media (images, diagrams, audio, video, downloadable sheets + captions/transcripts)
CREATE TABLE IF NOT EXISTS academy_lesson_media (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  lesson_id UUID NOT NULL REFERENCES academy_lessons(id) ON DELETE CASCADE,
  media_type TEXT NOT NULL CHECK (media_type IN ('image', 'diagram', 'video', 'audio', 'document')),
  title TEXT NOT NULL,
  url_or_key TEXT NOT NULL DEFAULT '',
  license_attribution TEXT NOT NULL DEFAULT 'Original AgriSmart Educational Media',
  caption_text TEXT NOT NULL DEFAULT '',
  transcript_text TEXT NOT NULL DEFAULT '',
  duration_seconds INTEGER NOT NULL DEFAULT 0,
  sort_order INTEGER NOT NULL DEFAULT 1,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 7. Agricultural Content References & Quality Verification
CREATE TABLE IF NOT EXISTS academy_references (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  course_id UUID REFERENCES academy_courses(id) ON DELETE CASCADE,
  lesson_id UUID REFERENCES academy_lessons(id) ON DELETE CASCADE,
  reference_title TEXT NOT NULL,
  source_organization TEXT NOT NULL,
  source_url TEXT NOT NULL DEFAULT '',
  publication_date TEXT NOT NULL DEFAULT '',
  review_date TEXT NOT NULL DEFAULT '',
  author TEXT NOT NULL DEFAULT '',
  reviewer TEXT NOT NULL DEFAULT '',
  verification_status TEXT NOT NULL DEFAULT 'Pending review' CHECK (verification_status IN ('Draft', 'Pending review', 'Approved', 'Published', 'Archived')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 8. Learner Course Enrollments
CREATE TABLE IF NOT EXISTS academy_enrollments (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  course_id UUID NOT NULL REFERENCES academy_courses(id) ON DELETE CASCADE,
  status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'completed', 'paused')),
  last_lesson_id UUID REFERENCES academy_lessons(id) ON DELETE SET NULL,
  progress_pct INTEGER NOT NULL DEFAULT 0 CHECK (progress_pct BETWEEN 0 AND 100),
  learning_minutes_recorded INTEGER NOT NULL DEFAULT 0 CHECK (learning_minutes_recorded >= 0),
  enrolled_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  last_activity_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  completed_at TIMESTAMPTZ,
  UNIQUE (user_id, course_id)
);

-- 9. Lesson Progress & Bookmarks
CREATE TABLE IF NOT EXISTS academy_lesson_progress (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  course_id UUID NOT NULL REFERENCES academy_courses(id) ON DELETE CASCADE,
  lesson_id UUID NOT NULL REFERENCES academy_lessons(id) ON DELETE CASCADE,
  is_completed BOOLEAN NOT NULL DEFAULT FALSE,
  is_saved BOOLEAN NOT NULL DEFAULT FALSE,
  time_spent_seconds INTEGER NOT NULL DEFAULT 0 CHECK (time_spent_seconds >= 0),
  last_viewed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  completed_at TIMESTAMPTZ,
  UNIQUE (user_id, lesson_id)
);

-- 10. Personalized Learning Paths & 11. Path-Course Mapping
CREATE TABLE IF NOT EXISTS academy_learning_paths (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  slug TEXT UNIQUE NOT NULL,
  title TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  target_level TEXT NOT NULL DEFAULT 'Beginner' CHECK (target_level IN ('Beginner', 'Intermediate', 'Advanced')),
  interest_tag TEXT NOT NULL DEFAULT 'Crop Farming',
  is_custom BOOLEAN NOT NULL DEFAULT FALSE,
  created_by_user_id TEXT NOT NULL DEFAULT 'system',
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS academy_learning_path_courses (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  path_id UUID NOT NULL REFERENCES academy_learning_paths(id) ON DELETE CASCADE,
  course_id UUID NOT NULL REFERENCES academy_courses(id) ON DELETE CASCADE,
  sort_order INTEGER NOT NULL DEFAULT 1,
  UNIQUE (path_id, course_id)
);

-- 12. Quizzes, 13. Questions, 14. Options, 15. Attempts, 16. Answers
CREATE TABLE IF NOT EXISTS academy_quizzes (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  course_id UUID NOT NULL REFERENCES academy_courses(id) ON DELETE CASCADE,
  lesson_id UUID REFERENCES academy_lessons(id) ON DELETE SET NULL,
  title TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  passing_score_pct INTEGER NOT NULL DEFAULT 70 CHECK (passing_score_pct BETWEEN 40 AND 100),
  max_attempts INTEGER NOT NULL DEFAULT 5 CHECK (max_attempts BETWEEN 1 AND 50),
  randomize_questions BOOLEAN NOT NULL DEFAULT TRUE,
  time_limit_minutes INTEGER NOT NULL DEFAULT 0 CHECK (time_limit_minutes >= 0),
  publication_status TEXT NOT NULL DEFAULT 'Draft' CHECK (publication_status IN ('Draft', 'Pending review', 'Approved', 'Published', 'Archived')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS academy_quiz_questions (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  quiz_id UUID NOT NULL REFERENCES academy_quizzes(id) ON DELETE CASCADE,
  question_type TEXT NOT NULL CHECK (question_type IN ('multiple_choice', 'true_false', 'matching', 'short_answer', 'scenario')),
  prompt TEXT NOT NULL,
  explanation TEXT NOT NULL DEFAULT '',
  accepted_answer_text TEXT NOT NULL DEFAULT '',
  recommended_lesson_id UUID REFERENCES academy_lessons(id) ON DELETE SET NULL,
  points INTEGER NOT NULL DEFAULT 1 CHECK (points > 0),
  sort_order INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS academy_quiz_options (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  question_id UUID NOT NULL REFERENCES academy_quiz_questions(id) ON DELETE CASCADE,
  option_label TEXT NOT NULL,
  match_pair_key TEXT NOT NULL DEFAULT '',
  is_correct BOOLEAN NOT NULL DEFAULT FALSE,
  sort_order INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS academy_quiz_attempts (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  quiz_id UUID NOT NULL REFERENCES academy_quizzes(id) ON DELETE CASCADE,
  user_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  score_pct INTEGER NOT NULL DEFAULT 0 CHECK (score_pct BETWEEN 0 AND 100),
  points_earned INTEGER NOT NULL DEFAULT 0,
  points_total INTEGER NOT NULL DEFAULT 0,
  passed BOOLEAN NOT NULL DEFAULT FALSE,
  feedback_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  submitted_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS academy_quiz_answers (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  attempt_id UUID NOT NULL REFERENCES academy_quiz_attempts(id) ON DELETE CASCADE,
  question_id UUID NOT NULL REFERENCES academy_quiz_questions(id) ON DELETE CASCADE,
  selected_option_ids_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  text_answer TEXT NOT NULL DEFAULT '',
  matching_pairs_json JSONB NOT NULL DEFAULT '{}'::jsonb,
  is_correct BOOLEAN NOT NULL DEFAULT FALSE,
  explanation_shown TEXT NOT NULL DEFAULT ''
);

-- 17. Achievements & 18. User Achievements
CREATE TABLE IF NOT EXISTS academy_achievements (
  code TEXT PRIMARY KEY,
  title TEXT NOT NULL,
  description TEXT NOT NULL,
  badge_icon TEXT NOT NULL DEFAULT 'workspace_premium',
  criteria_json JSONB NOT NULL DEFAULT '{}'::jsonb,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO academy_achievements (code, title, description, badge_icon, criteria_json) VALUES
  ('first_lesson', 'First Lesson Completed', 'Completed your first practical lesson in AgriSmart Learning Academy.', 'menu_book', '{"lessonsCompleted": 1}'::jsonb),
  ('five_lessons', 'Dedicated Agronomist', 'Completed 5 structured lessons across the Academy.', 'school', '{"lessonsCompleted": 5}'::jsonb),
  ('quiz_pass', 'Knowledge Verified', 'Passed an official Academy assessment quiz.', 'quiz', '{"quizzesPassed": 1}'::jsonb),
  ('course_graduate', 'Course Graduate', 'Completed all lessons and passed assessments for a full course.', 'workspace_premium', '{"coursesCompleted": 1}'::jsonb),
  ('learning_streak_3', '3-Day Learning Streak', 'Studied on 3 consecutive days.', 'local_fire_department', '{"streakDays": 3}'::jsonb)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE IF NOT EXISTS academy_user_achievements (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  achievement_code TEXT NOT NULL REFERENCES academy_achievements(code) ON DELETE CASCADE,
  earned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  metadata_json JSONB NOT NULL DEFAULT '{}'::jsonb,
  UNIQUE (user_id, achievement_code)
);

-- 19. Certificates of Completion & 20. Public Verification Registry
CREATE TABLE IF NOT EXISTS academy_certificates (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  certificate_ref TEXT UNIQUE NOT NULL,
  user_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  learner_display_name TEXT NOT NULL,
  course_id UUID NOT NULL REFERENCES academy_courses(id) ON DELETE CASCADE,
  course_title TEXT NOT NULL,
  completion_date TEXT NOT NULL,
  issuing_platform TEXT NOT NULL DEFAULT 'AgriSmart AI Learning Academy',
  template_key TEXT NOT NULL DEFAULT 'standard_platform_completion',
  status TEXT NOT NULL DEFAULT 'issued' CHECK (status IN ('issued', 'revoked')),
  revoked_reason TEXT NOT NULL DEFAULT '',
  issued_by TEXT NOT NULL DEFAULT 'system_verified_completion',
  verification_url TEXT NOT NULL DEFAULT '',
  issued_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (user_id, course_id)
);

CREATE TABLE IF NOT EXISTS academy_certificate_verification (
  certificate_ref TEXT PRIMARY KEY,
  certificate_id UUID NOT NULL REFERENCES academy_certificates(id) ON DELETE CASCADE,
  learner_display_name TEXT NOT NULL,
  course_title TEXT NOT NULL,
  completion_date TEXT NOT NULL,
  issuing_platform TEXT NOT NULL DEFAULT 'AgriSmart AI Learning Academy',
  status TEXT NOT NULL DEFAULT 'issued' CHECK (status IN ('issued', 'revoked')),
  verification_code TEXT NOT NULL,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 21. Farmer Community Learning Discussions & 22. Comments
CREATE TABLE IF NOT EXISTS academy_discussions (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  course_id UUID REFERENCES academy_courses(id) ON DELETE CASCADE,
  lesson_id UUID REFERENCES academy_lessons(id) ON DELETE SET NULL,
  user_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  author_display_name TEXT NOT NULL DEFAULT 'Learner',
  group_name TEXT NOT NULL DEFAULT 'General Agronomy Learners',
  title TEXT NOT NULL,
  body TEXT NOT NULL,
  is_resolved BOOLEAN NOT NULL DEFAULT FALSE,
  is_hidden BOOLEAN NOT NULL DEFAULT FALSE,
  report_count INTEGER NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS academy_comments (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  discussion_id UUID NOT NULL REFERENCES academy_discussions(id) ON DELETE CASCADE,
  user_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  author_display_name TEXT NOT NULL DEFAULT 'Learner',
  is_instructor_reply BOOLEAN NOT NULL DEFAULT FALSE,
  body TEXT NOT NULL,
  is_helpful BOOLEAN NOT NULL DEFAULT FALSE,
  is_hidden BOOLEAN NOT NULL DEFAULT FALSE,
  report_count INTEGER NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 23. Content Review Workflow Logs
CREATE TABLE IF NOT EXISTS academy_content_reviews (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  target_type TEXT NOT NULL CHECK (target_type IN ('course', 'lesson', 'reference', 'translation')),
  target_id TEXT NOT NULL,
  reviewer_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  status TEXT NOT NULL CHECK (status IN ('Draft', 'Pending review', 'Approved', 'Published', 'Archived')),
  review_notes TEXT NOT NULL DEFAULT '',
  reviewed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 24. Multilingual Translations (Original lesson always preserved alongside verified translations)
CREATE TABLE IF NOT EXISTS academy_translations (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  target_type TEXT NOT NULL CHECK (target_type IN ('course', 'lesson', 'quiz')),
  target_id UUID NOT NULL,
  language_code TEXT NOT NULL CHECK (language_code IN ('en', 'sw', 'fr', 'es', 'pt', 'ar', 'hi')),
  translated_title TEXT NOT NULL,
  translated_summary TEXT NOT NULL DEFAULT '',
  translated_body TEXT NOT NULL DEFAULT '',
  technical_terms_verified BOOLEAN NOT NULL DEFAULT FALSE,
  translator_notes TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL DEFAULT 'Pending review' CHECK (status IN ('Draft', 'Pending review', 'Approved', 'Published', 'Archived')),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (target_type, target_id, language_code)
);

-- 25. Academy Notifications & Notification Preferences Extensions
CREATE TABLE IF NOT EXISTS academy_notifications (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  category TEXT NOT NULL,
  title TEXT NOT NULL,
  message TEXT NOT NULL,
  target_course_id UUID REFERENCES academy_courses(id) ON DELETE SET NULL,
  dedupe_key TEXT NOT NULL,
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  channel TEXT NOT NULL DEFAULT 'in_app',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (user_id, dedupe_key)
);

ALTER TABLE notification_preferences ADD COLUMN IF NOT EXISTS academy_reminders_enabled BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE notification_preferences ADD COLUMN IF NOT EXISTS academy_new_courses_enabled BOOLEAN NOT NULL DEFAULT TRUE;

-- Performance Indexes
CREATE INDEX IF NOT EXISTS idx_acad_courses_status_cat ON academy_courses(publication_status, category_slug, difficulty_level);
CREATE INDEX IF NOT EXISTS idx_acad_lessons_course ON academy_lessons(course_id, sort_order);
CREATE INDEX IF NOT EXISTS idx_acad_refs_course_lesson ON academy_references(course_id, lesson_id);
CREATE INDEX IF NOT EXISTS idx_acad_enrollments_user ON academy_enrollments(user_id, last_activity_at DESC);
CREATE INDEX IF NOT EXISTS idx_acad_progress_user ON academy_lesson_progress(user_id, course_id);
CREATE INDEX IF NOT EXISTS idx_acad_quiz_attempts_user ON academy_quiz_attempts(user_id, quiz_id, submitted_at DESC);
CREATE INDEX IF NOT EXISTS idx_acad_certs_user ON academy_certificates(user_id, issued_at DESC);
CREATE INDEX IF NOT EXISTS idx_acad_discussions_course ON academy_discussions(course_id, is_hidden, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_acad_comments_disc ON academy_comments(discussion_id, is_hidden, created_at ASC);
CREATE INDEX IF NOT EXISTS idx_acad_notif_user ON academy_notifications(user_id, is_read, created_at DESC);

-- User-Scoped Row-Level Security
ALTER TABLE academy_enrollments ENABLE ROW LEVEL SECURITY;
ALTER TABLE academy_lesson_progress ENABLE ROW LEVEL SECURITY;
ALTER TABLE academy_quiz_attempts ENABLE ROW LEVEL SECURITY;
ALTER TABLE academy_quiz_answers ENABLE ROW LEVEL SECURITY;
ALTER TABLE academy_user_achievements ENABLE ROW LEVEL SECURITY;
ALTER TABLE academy_certificates ENABLE ROW LEVEL SECURITY;
ALTER TABLE academy_notifications ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS acad_enrollments_owner ON academy_enrollments;
CREATE POLICY acad_enrollments_owner ON academy_enrollments
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS acad_progress_owner ON academy_lesson_progress;
CREATE POLICY acad_progress_owner ON academy_lesson_progress
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS acad_attempts_owner ON academy_quiz_attempts;
CREATE POLICY acad_attempts_owner ON academy_quiz_attempts
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS acad_achievements_owner ON academy_user_achievements;
CREATE POLICY acad_achievements_owner ON academy_user_achievements
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS acad_certs_owner ON academy_certificates;
CREATE POLICY acad_certs_owner ON academy_certificates
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS acad_notif_owner ON academy_notifications;
CREATE POLICY acad_notif_owner ON academy_notifications
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));
