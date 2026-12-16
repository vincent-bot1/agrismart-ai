-- AgriSmart AI — Migration 004: AI Plant Doctor, Crop Disease & Pest Library, Livestock Health, Preventive Care & Expert QC

CREATE TABLE IF NOT EXISTS crop_health_reports (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  crop_name TEXT NOT NULL,
  growth_stage TEXT NOT NULL DEFAULT 'Vegetative',
  farm_location TEXT NOT NULL DEFAULT '',
  growing_conditions TEXT NOT NULL DEFAULT '',
  visible_symptoms TEXT NOT NULL,
  crop_identification TEXT NOT NULL DEFAULT '',
  possible_causes_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  nutrient_deficiency_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  environmental_stress_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  safe_management_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  prevention_steps_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  when_to_contact_expert TEXT NOT NULL DEFAULT '',
  uncertainty_explanation TEXT NOT NULL DEFAULT '',
  confidence_label TEXT NOT NULL DEFAULT 'AI Preliminary Assessment (Not a Lab Diagnosis)',
  assessment_source TEXT NOT NULL DEFAULT 'ai_preliminary' CHECK (assessment_source IN ('ai_preliminary', 'expert_reviewed')),
  status TEXT NOT NULL DEFAULT 'under_observation' CHECK (status IN ('under_observation', 'resolved', 'pending_review')),
  follow_up_notes TEXT NOT NULL DEFAULT '',
  expert_review_notes TEXT NOT NULL DEFAULT '',
  image_object_key TEXT NOT NULL DEFAULT '',
  is_ai_generated BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS crop_health_images (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  report_id UUID REFERENCES crop_health_reports(id) ON DELETE CASCADE,
  user_id TEXT NOT NULL,
  bucket TEXT NOT NULL DEFAULT 'crop-photos',
  object_key TEXT NOT NULL,
  mime_type TEXT NOT NULL DEFAULT 'image/jpeg',
  size_bytes BIGINT NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS crop_assessment_questions (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  report_id UUID NOT NULL REFERENCES crop_health_reports(id) ON DELETE CASCADE,
  user_id TEXT NOT NULL,
  question_text TEXT NOT NULL,
  farmer_answer TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS crop_disease_knowledge (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  slug TEXT NOT NULL UNIQUE,
  problem_name TEXT NOT NULL,
  category TEXT NOT NULL, -- Fungal diseases | Bacterial diseases | Viral diseases | Nutrient deficiencies | Soil-related problems | Water stress | Heat and cold stress
  affected_crops_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  visible_symptoms TEXT NOT NULL,
  associated_conditions TEXT NOT NULL,
  confused_with TEXT NOT NULL DEFAULT '',
  prevention_info TEXT NOT NULL,
  safe_management_guidance TEXT NOT NULL,
  reference_sources TEXT NOT NULL DEFAULT 'KALRO / FAO',
  source_url TEXT NOT NULL DEFAULT '',
  last_reviewed_date TEXT NOT NULL DEFAULT '2026-03-01',
  verification_status TEXT NOT NULL DEFAULT 'pending_review' CHECK (verification_status IN ('pending_review', 'approved', 'rejected')),
  submitted_by_user_id TEXT NOT NULL DEFAULT 'system',
  reviewed_by TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS crop_pest_knowledge (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  slug TEXT NOT NULL UNIQUE,
  pest_name TEXT NOT NULL,
  category TEXT NOT NULL, -- Insect pests | Mites and other crop pests
  affected_crops_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  visible_symptoms TEXT NOT NULL,
  associated_conditions TEXT NOT NULL,
  confused_with TEXT NOT NULL DEFAULT '',
  prevention_info TEXT NOT NULL,
  safe_management_guidance TEXT NOT NULL,
  reference_sources TEXT NOT NULL DEFAULT 'FAO / CABI / KALRO',
  source_url TEXT NOT NULL DEFAULT '',
  last_reviewed_date TEXT NOT NULL DEFAULT '2026-03-01',
  verification_status TEXT NOT NULL DEFAULT 'pending_review' CHECK (verification_status IN ('pending_review', 'approved', 'rejected')),
  submitted_by_user_id TEXT NOT NULL DEFAULT 'system',
  reviewed_by TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS livestock_groups (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  group_name TEXT NOT NULL,
  species TEXT NOT NULL,
  breed TEXT NOT NULL DEFAULT 'Mixed / Local',
  head_count INTEGER NOT NULL DEFAULT 1,
  production_category TEXT NOT NULL DEFAULT 'Mixed',
  farm_location TEXT NOT NULL DEFAULT '',
  feeding_observations TEXT NOT NULL DEFAULT '',
  notes TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS livestock_animals (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  group_id UUID REFERENCES livestock_groups(id) ON DELETE SET NULL,
  animal_tag_or_name TEXT NOT NULL,
  species TEXT NOT NULL,
  breed TEXT NOT NULL DEFAULT 'Mixed / Local',
  age_label TEXT NOT NULL DEFAULT 'Adult',
  sex TEXT NOT NULL DEFAULT 'Female',
  farm_location TEXT NOT NULL DEFAULT '',
  production_category TEXT NOT NULL DEFAULT 'Dairy / Meat / Eggs',
  feeding_observations TEXT NOT NULL DEFAULT '',
  production_observations TEXT NOT NULL DEFAULT '',
  health_status TEXT NOT NULL DEFAULT 'Routine observation',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS livestock_health_reports (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  animal_id UUID REFERENCES livestock_animals(id) ON DELETE SET NULL,
  group_id UUID REFERENCES livestock_groups(id) ON DELETE SET NULL,
  species TEXT NOT NULL,
  animal_or_group_label TEXT NOT NULL,
  appetite_changes TEXT NOT NULL DEFAULT '',
  activity_changes TEXT NOT NULL DEFAULT '',
  visible_abnormalities TEXT NOT NULL DEFAULT '',
  production_changes TEXT NOT NULL DEFAULT '',
  respiratory_or_digestive TEXT NOT NULL DEFAULT '',
  behavior_changes TEXT NOT NULL DEFAULT '',
  other_symptoms TEXT NOT NULL DEFAULT '',
  possible_explanations_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  educational_guidance TEXT NOT NULL,
  follow_up_questions_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  urgency_category TEXT NOT NULL DEFAULT 'Routine observation' CHECK (urgency_category IN ('Routine observation', 'Arrange professional assessment', 'Urgent veterinary attention')),
  vet_disclaimer TEXT NOT NULL DEFAULT 'AI cannot confirm animal diseases or replace a qualified veterinarian.',
  assessment_source TEXT NOT NULL DEFAULT 'ai_preliminary' CHECK (assessment_source IN ('ai_preliminary', 'expert_reviewed')),
  status TEXT NOT NULL DEFAULT 'under_observation' CHECK (status IN ('under_observation', 'resolved', 'pending_review')),
  follow_up_notes TEXT NOT NULL DEFAULT '',
  expert_review_notes TEXT NOT NULL DEFAULT '',
  image_object_key TEXT NOT NULL DEFAULT '',
  is_ai_generated BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS livestock_health_images (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  report_id UUID REFERENCES livestock_health_reports(id) ON DELETE CASCADE,
  user_id TEXT NOT NULL,
  bucket TEXT NOT NULL DEFAULT 'crop-photos',
  object_key TEXT NOT NULL,
  mime_type TEXT NOT NULL DEFAULT 'image/jpeg',
  size_bytes BIGINT NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS livestock_vaccination_records (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  animal_id UUID REFERENCES livestock_animals(id) ON DELETE SET NULL,
  group_id UUID REFERENCES livestock_groups(id) ON DELETE SET NULL,
  species TEXT NOT NULL,
  animal_or_group_label TEXT NOT NULL,
  vaccine_or_check_name TEXT NOT NULL,
  schedule_source TEXT NOT NULL DEFAULT 'Configurable Local Veterinary Guidance',
  administered_date TIMESTAMPTZ,
  next_due_date TIMESTAMPTZ,
  provider_name TEXT NOT NULL DEFAULT '',
  notes TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS livestock_veterinary_visits (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  animal_id UUID REFERENCES livestock_animals(id) ON DELETE SET NULL,
  group_id UUID REFERENCES livestock_groups(id) ON DELETE SET NULL,
  species TEXT NOT NULL,
  animal_or_group_label TEXT NOT NULL,
  visit_type TEXT NOT NULL DEFAULT 'vet_visit' CHECK (visit_type IN ('vet_visit', 'routine_check')),
  veterinarian_name TEXT NOT NULL DEFAULT '',
  visit_date TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  findings TEXT NOT NULL DEFAULT '',
  professional_recommendations TEXT NOT NULL DEFAULT '',
  next_check_date TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS livestock_care_reminders (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  animal_id UUID REFERENCES livestock_animals(id) ON DELETE SET NULL,
  group_id UUID REFERENCES livestock_groups(id) ON DELETE SET NULL,
  reminder_type TEXT NOT NULL DEFAULT 'vaccination' CHECK (reminder_type IN ('vaccination', 'vet_followup', 'routine_check')),
  title TEXT NOT NULL,
  species TEXT NOT NULL,
  due_date TIMESTAMPTZ NOT NULL,
  is_completed BOOLEAN NOT NULL DEFAULT FALSE,
  notes TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS agricultural_expert_reviews (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  target_type TEXT NOT NULL CHECK (target_type IN ('crop_health_report', 'livestock_health_report', 'crop_disease_knowledge', 'crop_pest_knowledge')),
  target_id TEXT NOT NULL,
  requested_by_user_id TEXT NOT NULL,
  assigned_reviewer_id TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'in_review', 'approved', 'rejected', 'completed')),
  reviewer_notes TEXT NOT NULL DEFAULT '',
  reviewed_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS health_assessment_feedback (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  target_type TEXT NOT NULL CHECK (target_type IN ('crop_health', 'livestock_health')),
  target_id TEXT NOT NULL,
  rating INTEGER NOT NULL DEFAULT 5 CHECK (rating BETWEEN 1 AND 5),
  helpful BOOLEAN NOT NULL DEFAULT TRUE,
  reported_failure BOOLEAN NOT NULL DEFAULT FALSE,
  feedback_notes TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Indexes for query speed & owner isolation
CREATE INDEX IF NOT EXISTS idx_crop_health_reports_user ON crop_health_reports(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_crop_health_images_user ON crop_health_images(user_id, report_id);
CREATE INDEX IF NOT EXISTS idx_crop_assess_q_report ON crop_assessment_questions(report_id, created_at ASC);
CREATE INDEX IF NOT EXISTS idx_crop_disease_kb_status ON crop_disease_knowledge(verification_status, category);
CREATE INDEX IF NOT EXISTS idx_crop_pest_kb_status ON crop_pest_knowledge(verification_status, category);
CREATE INDEX IF NOT EXISTS idx_livestock_groups_user ON livestock_groups(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_livestock_animals_user ON livestock_animals(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_livestock_health_reports_user ON livestock_health_reports(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_livestock_health_images_user ON livestock_health_images(user_id, report_id);
CREATE INDEX IF NOT EXISTS idx_livestock_vax_user_due ON livestock_vaccination_records(user_id, next_due_date);
CREATE INDEX IF NOT EXISTS idx_livestock_vet_user_date ON livestock_veterinary_visits(user_id, visit_date DESC);
CREATE INDEX IF NOT EXISTS idx_livestock_reminders_user_due ON livestock_care_reminders(user_id, is_completed, due_date);
CREATE INDEX IF NOT EXISTS idx_expert_reviews_status ON agricultural_expert_reviews(status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_health_feedback_target ON health_assessment_feedback(target_type, created_at DESC);

-- Enable Row-Level Security on farmer-owned tables
ALTER TABLE crop_health_reports ENABLE ROW LEVEL SECURITY;
ALTER TABLE crop_health_images ENABLE ROW LEVEL SECURITY;
ALTER TABLE crop_assessment_questions ENABLE ROW LEVEL SECURITY;
ALTER TABLE livestock_groups ENABLE ROW LEVEL SECURITY;
ALTER TABLE livestock_animals ENABLE ROW LEVEL SECURITY;
ALTER TABLE livestock_health_reports ENABLE ROW LEVEL SECURITY;
ALTER TABLE livestock_health_images ENABLE ROW LEVEL SECURITY;
ALTER TABLE livestock_vaccination_records ENABLE ROW LEVEL SECURITY;
ALTER TABLE livestock_veterinary_visits ENABLE ROW LEVEL SECURITY;
ALTER TABLE livestock_care_reminders ENABLE ROW LEVEL SECURITY;
ALTER TABLE health_assessment_feedback ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS crop_health_reports_owner ON crop_health_reports;
CREATE POLICY crop_health_reports_owner ON crop_health_reports
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS crop_health_images_owner ON crop_health_images;
CREATE POLICY crop_health_images_owner ON crop_health_images
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS crop_assess_q_owner ON crop_assessment_questions;
CREATE POLICY crop_assess_q_owner ON crop_assessment_questions
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS livestock_groups_owner ON livestock_groups;
CREATE POLICY livestock_groups_owner ON livestock_groups
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS livestock_animals_owner ON livestock_animals;
CREATE POLICY livestock_animals_owner ON livestock_animals
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS livestock_health_reports_owner ON livestock_health_reports;
CREATE POLICY livestock_health_reports_owner ON livestock_health_reports
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS livestock_health_images_owner ON livestock_health_images;
CREATE POLICY livestock_health_images_owner ON livestock_health_images
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS livestock_vax_owner ON livestock_vaccination_records;
CREATE POLICY livestock_vax_owner ON livestock_vaccination_records
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS livestock_vet_owner ON livestock_veterinary_visits;
CREATE POLICY livestock_vet_owner ON livestock_veterinary_visits
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS livestock_reminders_owner ON livestock_care_reminders;
CREATE POLICY livestock_reminders_owner ON livestock_care_reminders
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS health_feedback_owner ON health_assessment_feedback;
CREATE POLICY health_feedback_owner ON health_assessment_feedback
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

-- Seed starter verified disease & pest knowledge records from reputable agricultural sources (KALRO / FAO / CGIAR / CABI)
INSERT INTO crop_disease_knowledge (slug, problem_name, category, affected_crops_json, visible_symptoms, associated_conditions, confused_with, prevention_info, safe_management_guidance, reference_sources, source_url, last_reviewed_date, verification_status, reviewed_by)
VALUES
  ('late-blight-solanaceae', 'Late Blight (Phytophthora infestans)', 'Fungal diseases', '["Tomatoes", "Potatoes"]'::jsonb, 'Water-soaked dark green to brown blotches on leaf margins, white mold ring underside in humid dawn air, dark stem lesions.', 'Cool wet nights (12–22°C), heavy dew, overhead evening irrigation, dense unpruned canopy.', 'Early Blight (concentric target rings) or Bacterial Speck.', 'Plant certified seed/tubers, space rows for airflow, stake tomatoes, and irrigate root zones in early morning.', 'Remove and bury/bag heavily infected leaves; consult a local agronomist on approved protective options.', 'FAO & CIP / KALRO', 'https://www.fao.org', '2026-03-01', 'approved', 'Agronomy Seed Review'),
  ('bacterial-wilt-solanaceae', 'Bacterial Wilt (Ralstonia solanacearum)', 'Bacterial diseases', '["Tomatoes", "Potatoes", "Capsicum"]'::jsonb, 'Sudden green wilting of upper leaves during warm midday while leaves stay green; milky bacterial ooze streams from cut lower stem placed in clear water.', 'Warm moist soil, root knot nematode wounds, infested tools or run-off water.', 'Fusarium Wilt (brown vascular ring without milky ooze) or drought stress.', 'Use 3–4 year crop rotation with cereals/grasses, clean soil tools with dilute disinfectant, and avoid lowland drainage inflow.', 'Uproot and destroy confirmed wilted plants safely away from field water channels; never compost wilted stems.', 'KALRO & CGIAR', 'https://www.kalro.org', '2026-03-01', 'approved', 'Agronomy Seed Review'),
  ('maize-lethal-necrosis', 'Maize Lethal Necrosis / Viral Mosaic Complex', 'Viral diseases', '["Maize"]'::jsonb, 'Chlorotic mottling starting at base of young whorl leaves progressing to yellow streaks, stunted cob fill, and premature leaf edge drying.', 'High populations of vector thrips and aphids, continuous maize cropping without break crops.', 'Nitrogen deficiency or Maize Streak Virus.', 'Practice synchronized regional planting, rogue out early symptomatic seedlings, and rotate with legumes.', 'Control vector insects through field hygiene and border weed removal; seek county extension confirmation.', 'CIMMYT / CGIAR & KALRO', 'https://www.cimmyt.org', '2026-03-01', 'approved', 'Agronomy Seed Review'),
  ('nitrogen-magnesium-chlorosis', 'Nitrogen & Magnesium Chlorosis', 'Nutrient deficiencies', '["Maize", "Tomatoes", "Kale", "Spinach", "Cabbages"]'::jsonb, 'Nitrogen shows uniform pale yellowing on older lower leaves first; Magnesium shows yellow interveinal patterns while leaf veins stay green.', 'Leached sandy soils, heavy rainfall, low organic matter, or acidic soil pH (<5.3) locking nutrients.', 'Viral mosaic or waterlogged root hypoxia.', 'Test topsoil pH (0–20 cm), incorporate mature compost, and mulch beds before heavy rains.', 'Split side-dress nitrogen or apply dolomitic lime only after soil test confirms pH deficiency.', 'FAO Soil Portal', 'https://www.fao.org/soils-portal', '2026-03-01', 'approved', 'Agronomy Seed Review'),
  ('soil-acidity-compaction', 'Soil Acidity & Subsoil Hardpan', 'Soil-related problems', '["Maize", "Beans", "Potatoes", "Coffee", "Tea"]'::jsonb, 'Stubby forked roots, purple-tinted young leaves (phosphorus lock-up), shallow wilting between rains despite moist lower soil.', 'Repeated shallow hoeing/ploughing at the same depth or continuous acidifying fertilizer without lime/compost.', 'Nematode root damage or drought stress.', 'Break hardpans periodically via deep ripping/double digging and incorporate compost and cover crops.', 'Take a composite lab soil test and apply agricultural lime as advised by extension officers.', 'KALRO Soil Health', 'https://www.kalro.org', '2026-03-01', 'approved', 'Agronomy Seed Review'),
  ('water-stress-moisture-swing', 'Moisture Deficit & Blossom-End Stress', 'Water stress', '["Tomatoes", "Capsicum", "Watermelons", "Beans"]'::jsonb, 'Midday leaf rolling, flower drop, or sunken leathery dark spots at the blossom end of tomato/pepper fruits (calcium transport pause).', 'Irregular watering swings from bone-dry soil to sudden heavy flooding.', 'Fungal fruit rot.', 'Maintain steady topsoil moisture with 5–8 cm organic mulch and regular morning drip cycles.', 'Stabilize irrigation intervals before flowering and remove unmarketable blossom-end-rot fruits early.', 'FAO Water & Irrigation', 'https://www.fao.org', '2026-03-01', 'approved', 'Agronomy Seed Review'),
  ('heat-frost-blossom-stress', 'Heat Wave & Frost Injury', 'Heat and cold stress', '["Tomatoes", "Potatoes", "Beans", "Avocados"]'::jsonb, 'Heat >34°C causes pollen sterility and flower abortion; Frost <3°C causes water-soaked blackened leaf tips collapsing at sunrise.', 'Unseasonable heat spikes, exposed highland valleys, or late-spring cold fronts.', 'Herbicide drift or fungal blight.', 'Use windbreaks, shade netting for nurseries, and irrigate topsoil moist prior to forecast frost nights.', 'Allow frost-damaged stems 48 hours to reveal live buds before pruning; mulch root crowns.', 'FAO Climate-Smart Ag', 'https://www.fao.org', '2026-03-01', 'approved', 'Agronomy Seed Review')
ON CONFLICT (slug) DO NOTHING;

INSERT INTO crop_pest_knowledge (slug, pest_name, category, affected_crops_json, visible_symptoms, associated_conditions, confused_with, prevention_info, safe_management_guidance, reference_sources, source_url, last_reviewed_date, verification_status, reviewed_by)
VALUES
  ('fall-armyworm-maize', 'Fall Armyworm (Spodoptera frugiperda)', 'Insect pests', '["Maize", "Wheat", "Rice"]'::jsonb, 'Ragged window-pane holes on young whorl leaves and moist sawdust-like frass inside the funnel; four dark spots in a square on larva tail.', 'Warm dry spells after early maize emergence.', 'African Stalk Borer or mechanical hail damage.', 'Plant early with onset rains, intercrop maize with desmodium/beans (Push-Pull), and monitor twice weekly.', 'Hand-crush egg masses/early larvae in small plots and consult extension officers on approved biological controls (Bt/neem).', 'FAO FAMEWS & CABI', 'https://www.fao.org/fall-armyworm', '2026-03-01', 'approved', 'Agronomy Seed Review'),
  ('red-spider-mite', 'Two-Spotted / Red Spider Mite', 'Mites and other crop pests', '["Tomatoes", "Beans", "Capsicum", "Passion Fruit"]'::jsonb, 'Fine silvery-bronze stippling on upper leaf surface, tiny reddish dots and delicate silky webbing on leaf undersides.', 'Hot, dry, dusty conditions or greenhouse heat buildup; overuse of broad-spectrum sprays killing natural predators.', 'Early nutrient deficiency or powdery mildew.', 'Mulch soil to cut dust, keep plants well-watered, and conserve predatory mites.', 'Inspect undersides with a hand lens and consult an agronomist before selecting miticides.', 'CABI & ICIPE', 'https://www.icipe.org', '2026-03-01', 'approved', 'Agronomy Seed Review')
ON CONFLICT (slug) DO NOTHING;
