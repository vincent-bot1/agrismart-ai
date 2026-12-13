-- AgriSmart AI: Migration 002 — Complete Agricultural Intelligence Engine
-- Reuses existing tables from 001_agrismart_schema.sql and adds missing intelligence tables & columns.

-- 1. Extend profiles with full personalized farmer intelligence fields
ALTER TABLE public.profiles
  ADD COLUMN IF NOT EXISTS town_location TEXT DEFAULT '',
  ADD COLUMN IF NOT EXISTS farm_size_acres NUMERIC(10,2) NOT NULL DEFAULT 2.5,
  ADD COLUMN IF NOT EXISTS soil_type TEXT DEFAULT 'Red Volcanic Loam',
  ADD COLUMN IF NOT EXISTS water_availability TEXT DEFAULT 'Seasonal Rain + Tank',
  ADD COLUMN IF NOT EXISTS farming_budget_kes NUMERIC(14,2) NOT NULL DEFAULT 50000,
  ADD COLUMN IF NOT EXISTS crops_cultivated TEXT[] NOT NULL DEFAULT ARRAY['Maize', 'Beans'],
  ADD COLUMN IF NOT EXISTS livestock_kept TEXT[] NOT NULL DEFAULT ARRAY['Poultry'],
  ADD COLUMN IF NOT EXISTS farming_objectives TEXT[] NOT NULL DEFAULT ARRAY['Household Food', 'Commercial Profit'];

-- 2. Extend crop_disease_reports with onset & field activity context
ALTER TABLE public.crop_disease_reports
  ADD COLUMN IF NOT EXISTS symptom_started TEXT DEFAULT '',
  ADD COLUMN IF NOT EXISTS watering_info TEXT DEFAULT '',
  ADD COLUMN IF NOT EXISTS recent_activities TEXT DEFAULT '';

-- 3. Extend farm_reminders with editable title/category/crop
ALTER TABLE public.farm_reminders
  ADD COLUMN IF NOT EXISTS title TEXT DEFAULT '',
  ADD COLUMN IF NOT EXISTS crop_name TEXT DEFAULT '',
  ADD COLUMN IF NOT EXISTS category TEXT DEFAULT 'Irrigation';

-- 4. User planted crop lifecycle records (crop_records & crop_progress)
CREATE TABLE IF NOT EXISTS public.farm_crops (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  farm_id UUID REFERENCES public.farms(id) ON DELETE SET NULL,
  crop_name TEXT NOT NULL,
  variety TEXT NOT NULL DEFAULT 'Standard',
  farm_location TEXT NOT NULL DEFAULT 'Main Plot',
  area_acres NUMERIC(10,2) NOT NULL DEFAULT 1.0 CHECK (area_acres >= 0),
  planting_method TEXT NOT NULL DEFAULT 'Direct Seeding',
  irrigation_method TEXT NOT NULL DEFAULT 'Rainfed',
  planting_date TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  expected_harvest_days INT NOT NULL DEFAULT 90 CHECK (expected_harvest_days > 0),
  growth_stage TEXT NOT NULL DEFAULT 'Planted',
  status TEXT NOT NULL DEFAULT 'Active' CHECK (status IN ('Active', 'Harvested')),
  notes TEXT DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 5. Persisted smart crop recommendations
CREATE TABLE IF NOT EXISTS public.crop_recommendations (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  country TEXT NOT NULL,
  county TEXT NOT NULL,
  town_location TEXT DEFAULT '',
  soil_type TEXT NOT NULL,
  water_availability TEXT NOT NULL,
  land_size_acres NUMERIC(10,2) NOT NULL,
  budget_kes NUMERIC(14,2) NOT NULL,
  recommended_crop TEXT NOT NULL,
  suitability_score INT NOT NULL CHECK (suitability_score BETWEEN 0 AND 100),
  score_explanation TEXT NOT NULL,
  recommendation_json JSONB NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 6. Saved personal learning library answers & lessons
CREATE TABLE IF NOT EXISTS public.saved_lessons (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  title TEXT NOT NULL,
  category TEXT NOT NULL DEFAULT 'AI Teacher',
  content TEXT NOT NULL,
  language TEXT NOT NULL DEFAULT 'en' CHECK (language IN ('en', 'sw')),
  source_citation TEXT DEFAULT 'AgriSmart AI Teacher',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 7. Structured Agricultural Knowledge Base with Source & Verification Tracking
CREATE TABLE IF NOT EXISTS public.knowledge_articles (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  slug TEXT UNIQUE NOT NULL,
  title TEXT NOT NULL,
  category TEXT NOT NULL,
  description TEXT NOT NULL,
  full_lesson TEXT NOT NULL,
  language TEXT NOT NULL DEFAULT 'en' CHECK (language IN ('en', 'sw')),
  source_organization TEXT NOT NULL,
  source_url TEXT NOT NULL,
  verification_status TEXT NOT NULL DEFAULT 'cited_pending_local_review'
    CHECK (verification_status IN ('verified_institution', 'cited_pending_local_review', 'draft')),
  last_reviewed_date DATE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Indexes
CREATE INDEX IF NOT EXISTS idx_farm_crops_user ON public.farm_crops(user_id, planting_date DESC);
CREATE INDEX IF NOT EXISTS idx_crop_recs_user ON public.crop_recommendations(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_saved_lessons_user ON public.saved_lessons(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_knowledge_cat_lang ON public.knowledge_articles(category, language);

-- Enable RLS
ALTER TABLE public.farm_crops ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.crop_recommendations ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.saved_lessons ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.knowledge_articles ENABLE ROW LEVEL SECURITY;

-- RLS Policies
DROP POLICY IF EXISTS "Own farm crops" ON public.farm_crops;
CREATE POLICY "Own farm crops" ON public.farm_crops
  FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);

DROP POLICY IF EXISTS "Own crop recommendations" ON public.crop_recommendations;
CREATE POLICY "Own crop recommendations" ON public.crop_recommendations
  FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);

DROP POLICY IF EXISTS "Own saved lessons" ON public.saved_lessons;
CREATE POLICY "Own saved lessons" ON public.saved_lessons
  FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);

DROP POLICY IF EXISTS "Public read knowledge articles" ON public.knowledge_articles;
CREATE POLICY "Public read knowledge articles" ON public.knowledge_articles
  FOR SELECT USING (true);

DROP POLICY IF EXISTS "Admin manage knowledge articles" ON public.knowledge_articles;
CREATE POLICY "Admin manage knowledge articles" ON public.knowledge_articles
  FOR ALL USING (public.is_admin()) WITH CHECK (public.is_admin());

-- Updated-at triggers
DROP TRIGGER IF EXISTS trg_farm_crops_updated ON public.farm_crops;
CREATE TRIGGER trg_farm_crops_updated
  BEFORE UPDATE ON public.farm_crops
  FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

DROP TRIGGER IF EXISTS trg_knowledge_articles_updated ON public.knowledge_articles;
CREATE TRIGGER trg_knowledge_articles_updated
  BEFORE UPDATE ON public.knowledge_articles
  FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();
