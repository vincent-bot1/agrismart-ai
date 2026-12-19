-- AgriSmart AI — Neon PostgreSQL Schema (Project: fancy-recipe-13321783, Branch: main / br-polished-wind-aqqwfh34)
-- Run against your Neon DATABASE_URL after `neon deploy`.

CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE IF NOT EXISTS profiles (
  user_id TEXT PRIMARY KEY,
  full_name TEXT NOT NULL,
  email TEXT NOT NULL,
  country TEXT NOT NULL DEFAULT 'Kenya',
  county TEXT NOT NULL DEFAULT 'Nakuru',
  town_location TEXT NOT NULL DEFAULT '',
  farm_size_acres DOUBLE PRECISION NOT NULL DEFAULT 1.0,
  soil_type TEXT NOT NULL DEFAULT 'Red Volcanic Loam',
  water_availability TEXT NOT NULL DEFAULT 'Seasonal Rain + Tank',
  farming_budget_kes DOUBLE PRECISION NOT NULL DEFAULT 50000,
  crops_cultivated JSONB NOT NULL DEFAULT '[]'::jsonb,
  livestock_kept JSONB NOT NULL DEFAULT '[]'::jsonb,
  farming_objectives JSONB NOT NULL DEFAULT '[]'::jsonb,
  preferred_language TEXT NOT NULL DEFAULT 'en',
  experience_level TEXT NOT NULL DEFAULT 'Intermediate',
  farming_interests JSONB NOT NULL DEFAULT '[]'::jsonb,
  ai_farm_context_consent BOOLEAN NOT NULL DEFAULT TRUE,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS farm_crops (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  crop_name TEXT NOT NULL,
  variety TEXT NOT NULL DEFAULT 'Standard',
  farm_location TEXT NOT NULL DEFAULT 'Main Plot',
  area_acres DOUBLE PRECISION NOT NULL DEFAULT 1.0,
  planting_method TEXT NOT NULL DEFAULT 'Direct Seeding',
  irrigation_method TEXT NOT NULL DEFAULT 'Rainfed',
  planting_date TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  expected_harvest_days INTEGER NOT NULL DEFAULT 90,
  growth_stage TEXT NOT NULL DEFAULT 'Planted',
  status TEXT NOT NULL DEFAULT 'Active',
  notes TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS farm_activities (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  crop_name TEXT NOT NULL,
  title TEXT NOT NULL,
  category TEXT NOT NULL DEFAULT 'Planting',
  scheduled_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  is_completed BOOLEAN NOT NULL DEFAULT FALSE,
  notes TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS farm_expenses (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  category TEXT NOT NULL,
  title TEXT NOT NULL,
  amount DOUBLE PRECISION NOT NULL,
  currency TEXT NOT NULL DEFAULT 'KES',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS farm_income (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  category TEXT NOT NULL,
  title TEXT NOT NULL,
  amount DOUBLE PRECISION NOT NULL,
  currency TEXT NOT NULL DEFAULT 'KES',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS crop_disease_reports (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  crop_name TEXT NOT NULL,
  symptoms_notes TEXT NOT NULL DEFAULT '',
  symptom_started TEXT NOT NULL DEFAULT '',
  watering_info TEXT NOT NULL DEFAULT '',
  recent_activities TEXT NOT NULL DEFAULT '',
  uncertainty_level TEXT NOT NULL DEFAULT '',
  image_object_key TEXT NOT NULL DEFAULT '',
  analysis_json TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS crop_recommendations (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  country TEXT NOT NULL,
  county TEXT NOT NULL,
  town_location TEXT NOT NULL DEFAULT '',
  soil_type TEXT NOT NULL,
  water_availability TEXT NOT NULL,
  land_size_acres DOUBLE PRECISION NOT NULL,
  budget_kes DOUBLE PRECISION NOT NULL,
  recommended_crop TEXT NOT NULL,
  suitability_score INTEGER NOT NULL,
  score_explanation TEXT NOT NULL,
  recommendation_json TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS saved_lessons (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  title TEXT NOT NULL,
  category TEXT NOT NULL DEFAULT 'AI Teacher',
  content TEXT NOT NULL,
  language TEXT NOT NULL DEFAULT 'en',
  source_citation TEXT NOT NULL DEFAULT 'AgriSmart AI Teacher',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS knowledge_articles (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  slug TEXT UNIQUE NOT NULL,
  title TEXT NOT NULL,
  category TEXT NOT NULL,
  description TEXT NOT NULL,
  full_lesson TEXT NOT NULL,
  language TEXT NOT NULL DEFAULT 'en',
  source_organization TEXT NOT NULL,
  source_url TEXT NOT NULL,
  verification_status TEXT NOT NULL DEFAULT 'cited_pending_local_review',
  last_reviewed_date TEXT NOT NULL DEFAULT '2026-01-15',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS market_prices (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  submitted_by TEXT NOT NULL,
  commodity TEXT NOT NULL,
  category TEXT NOT NULL,
  market_location TEXT NOT NULL,
  wholesale_price DOUBLE PRECISION NOT NULL,
  retail_price DOUBLE PRECISION NOT NULL,
  currency TEXT NOT NULL DEFAULT 'KES',
  unit TEXT NOT NULL,
  trend TEXT NOT NULL,
  buyer_info TEXT NOT NULL DEFAULT '',
  source_name TEXT NOT NULL DEFAULT 'Farmer Submitted',
  verification_status TEXT NOT NULL DEFAULT 'user_submitted',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS community_posts (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  author_id TEXT NOT NULL,
  author_name TEXT NOT NULL,
  author_location TEXT NOT NULL,
  category TEXT NOT NULL,
  title TEXT NOT NULL,
  body TEXT NOT NULL,
  image_object_key TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS expert_consultations (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  farmer_id TEXT NOT NULL,
  question TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'open',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS ai_conversations (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  role TEXT NOT NULL,
  message_text TEXT NOT NULL,
  language TEXT NOT NULL DEFAULT 'en',
  is_placeholder BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS realtime_events (
  id BIGSERIAL PRIMARY KEY,
  channel TEXT NOT NULL,
  event_type TEXT NOT NULL,
  payload JSONB NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_farm_crops_user ON farm_crops(user_id);
CREATE INDEX IF NOT EXISTS idx_farm_activities_user ON farm_activities(user_id);
CREATE INDEX IF NOT EXISTS idx_farm_expenses_user ON farm_expenses(user_id);
CREATE INDEX IF NOT EXISTS idx_farm_income_user ON farm_income(user_id);
CREATE INDEX IF NOT EXISTS idx_crop_recs_user ON crop_recommendations(user_id);
CREATE INDEX IF NOT EXISTS idx_disease_reports_user ON crop_disease_reports(user_id);
CREATE INDEX IF NOT EXISTS idx_saved_lessons_user ON saved_lessons(user_id);
CREATE INDEX IF NOT EXISTS idx_ai_conversations_user ON ai_conversations(user_id);
CREATE INDEX IF NOT EXISTS idx_realtime_events_id ON realtime_events(id DESC);

-- User-scoped Row-Level Security (enforced alongside API session checks)
ALTER TABLE profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE farm_crops ENABLE ROW LEVEL SECURITY;
ALTER TABLE farm_activities ENABLE ROW LEVEL SECURITY;
ALTER TABLE farm_expenses ENABLE ROW LEVEL SECURITY;
ALTER TABLE farm_income ENABLE ROW LEVEL SECURITY;
ALTER TABLE crop_disease_reports ENABLE ROW LEVEL SECURITY;
ALTER TABLE crop_recommendations ENABLE ROW LEVEL SECURITY;
ALTER TABLE saved_lessons ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_conversations ENABLE ROW LEVEL SECURITY;
ALTER TABLE expert_consultations ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS profiles_owner_policy ON profiles;
CREATE POLICY profiles_owner_policy ON profiles
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS farm_crops_owner_policy ON farm_crops;
CREATE POLICY farm_crops_owner_policy ON farm_crops
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS farm_activities_owner_policy ON farm_activities;
CREATE POLICY farm_activities_owner_policy ON farm_activities
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS farm_expenses_owner_policy ON farm_expenses;
CREATE POLICY farm_expenses_owner_policy ON farm_expenses
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS farm_income_owner_policy ON farm_income;
CREATE POLICY farm_income_owner_policy ON farm_income
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS disease_reports_owner_policy ON crop_disease_reports;
CREATE POLICY disease_reports_owner_policy ON crop_disease_reports
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS crop_recs_owner_policy ON crop_recommendations;
CREATE POLICY crop_recs_owner_policy ON crop_recommendations
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS saved_lessons_owner_policy ON saved_lessons;
CREATE POLICY saved_lessons_owner_policy ON saved_lessons
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS ai_conversations_owner_policy ON ai_conversations;
CREATE POLICY ai_conversations_owner_policy ON ai_conversations
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS expert_consultations_owner_policy ON expert_consultations;
CREATE POLICY expert_consultations_owner_policy ON expert_consultations
  USING (current_setting('app.current_user_id', true) = '' OR farmer_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR farmer_id = current_setting('app.current_user_id', true));
