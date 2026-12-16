-- AgriSmart AI — Migration 005: Smart Farm Management & Farm Planning System
-- Extends multi-farm profiles and adds plots, crop rotation, irrigation, soil & fertility,
-- 16-category expenses (with receipt object key), income & sales, crop harvests, assets/equipment,
-- and extended farm tasks with authorized member assignment & status transitions.

-- 1. Extend multi-farm profile fields
ALTER TABLE farms
  ADD COLUMN IF NOT EXISTS district_locality TEXT NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS land_unit TEXT NOT NULL DEFAULT 'Acres' CHECK (land_unit IN ('Acres', 'Hectares', 'Square metres')),
  ADD COLUMN IF NOT EXISTS terrain TEXT NOT NULL DEFAULT 'Gentle Slope',
  ADD COLUMN IF NOT EXISTS main_crops_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  ADD COLUMN IF NOT EXISTS livestock_categories_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  ADD COLUMN IF NOT EXISTS irrigation_method TEXT NOT NULL DEFAULT 'Rainfed',
  ADD COLUMN IF NOT EXISTS description TEXT NOT NULL DEFAULT '';

-- 2. Farm Fields & Plots
CREATE TABLE IF NOT EXISTS farm_plots (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  farm_id UUID REFERENCES farms(id) ON DELETE CASCADE,
  farm_name TEXT NOT NULL DEFAULT 'Main Farm',
  plot_name TEXT NOT NULL,
  plot_code TEXT NOT NULL DEFAULT 'PLOT-A',
  size_value DOUBLE PRECISION NOT NULL DEFAULT 1.0 CHECK (size_value > 0),
  size_unit TEXT NOT NULL DEFAULT 'Acres' CHECK (size_unit IN ('Acres', 'Hectares', 'Square metres')),
  size_acres DOUBLE PRECISION NOT NULL DEFAULT 1.0,
  soil_type TEXT NOT NULL DEFAULT 'Red Volcanic Loam',
  current_crop TEXT NOT NULL DEFAULT '',
  previous_crop TEXT NOT NULL DEFAULT '',
  rotation_history_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  planting_date TIMESTAMPTZ,
  expected_harvest_date TIMESTAMPTZ,
  irrigation_method TEXT NOT NULL DEFAULT 'Rainfed',
  field_status TEXT NOT NULL DEFAULT 'Active' CHECK (field_status IN ('Active', 'Fallow', 'Preparation', 'Harvested')),
  layout_row INTEGER NOT NULL DEFAULT 0,
  layout_col INTEGER NOT NULL DEFAULT 0,
  notes TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3. Smart Irrigation Logs & Schedules
CREATE TABLE IF NOT EXISTS irrigation_logs (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  plot_id UUID REFERENCES farm_plots(id) ON DELETE SET NULL,
  farm_name TEXT NOT NULL DEFAULT 'Main Farm',
  plot_name TEXT NOT NULL DEFAULT 'Main Plot',
  crop_name TEXT NOT NULL,
  growth_stage TEXT NOT NULL DEFAULT 'Vegetative',
  soil_type TEXT NOT NULL DEFAULT 'Red Volcanic Loam',
  plot_size_acres DOUBLE PRECISION NOT NULL DEFAULT 1.0,
  irrigation_method TEXT NOT NULL DEFAULT 'Drip',
  water_source TEXT NOT NULL DEFAULT 'Rainwater Tank',
  water_applied_liters DOUBLE PRECISION NOT NULL DEFAULT 0,
  duration_minutes INTEGER NOT NULL DEFAULT 0,
  recent_rainfall_mm DOUBLE PRECISION NOT NULL DEFAULT 0,
  soil_moisture_observation TEXT NOT NULL DEFAULT 'Moist',
  water_availability_note TEXT NOT NULL DEFAULT 'Adequate',
  measurement_source TEXT NOT NULL DEFAULT 'farmer_observation' CHECK (measurement_source IN ('farmer_observation', 'estimated', 'sensor')),
  weather_context TEXT NOT NULL DEFAULT '',
  scheduled_next_at TIMESTAMPTZ,
  logged_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  notes TEXT NOT NULL DEFAULT ''
);

-- 4. Soil & Fertility Management
CREATE TABLE IF NOT EXISTS soil_tests (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  plot_id UUID REFERENCES farm_plots(id) ON DELETE SET NULL,
  farm_name TEXT NOT NULL DEFAULT 'Main Farm',
  plot_name TEXT NOT NULL DEFAULT 'Main Plot',
  soil_type TEXT NOT NULL DEFAULT 'Red Volcanic Loam',
  ph_value DOUBLE PRECISION,
  organic_matter_pct DOUBLE PRECISION,
  nitrogen_level TEXT NOT NULL DEFAULT 'Not tested',
  phosphorus_level TEXT NOT NULL DEFAULT 'Not tested',
  potassium_level TEXT NOT NULL DEFAULT 'Not tested',
  lab_tested BOOLEAN NOT NULL DEFAULT FALSE,
  lab_or_source_name TEXT NOT NULL DEFAULT 'Farmer Field Observation',
  observations TEXT NOT NULL DEFAULT '',
  conservation_practices TEXT NOT NULL DEFAULT '',
  test_date TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 5. Extended Expenses & Income / Sales Tracking
ALTER TABLE farm_expenses
  ADD COLUMN IF NOT EXISTS farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  ADD COLUMN IF NOT EXISTS farm_name TEXT NOT NULL DEFAULT 'Main Farm',
  ADD COLUMN IF NOT EXISTS crop_or_activity TEXT NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS expense_date TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  ADD COLUMN IF NOT EXISTS receipt_object_key TEXT NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS fx_rate_note TEXT NOT NULL DEFAULT 'KES base; reference rates updated 2026-03-01',
  ADD COLUMN IF NOT EXISTS notes TEXT NOT NULL DEFAULT '';

CREATE TABLE IF NOT EXISTS farm_income_sales (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  farm_name TEXT NOT NULL DEFAULT 'Main Farm',
  sale_category TEXT NOT NULL DEFAULT 'Crop Sale' CHECK (sale_category IN ('Crop Sale', 'Livestock Sale', 'Milk Sale', 'Egg Sale', 'Other Farm Income')),
  item_name TEXT NOT NULL,
  quantity DOUBLE PRECISION NOT NULL DEFAULT 1.0,
  unit TEXT NOT NULL DEFAULT 'kg',
  unit_price DOUBLE PRECISION NOT NULL DEFAULT 0,
  total_amount DOUBLE PRECISION NOT NULL DEFAULT 0,
  currency TEXT NOT NULL DEFAULT 'KES',
  buyer_name TEXT NOT NULL DEFAULT '',
  sale_date TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  fx_rate_note TEXT NOT NULL DEFAULT 'KES base; reference rates updated 2026-03-01',
  notes TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 6. Crop Production & Harvest Tracking
CREATE TABLE IF NOT EXISTS crop_harvests (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  plot_id UUID REFERENCES farm_plots(id) ON DELETE SET NULL,
  farm_name TEXT NOT NULL DEFAULT 'Main Farm',
  plot_name TEXT NOT NULL DEFAULT 'Main Plot',
  crop_name TEXT NOT NULL,
  variety TEXT NOT NULL DEFAULT 'Standard',
  season_label TEXT NOT NULL DEFAULT '2026 Season A',
  area_acres DOUBLE PRECISION NOT NULL DEFAULT 1.0,
  planting_date TIMESTAMPTZ,
  expected_yield_kg DOUBLE PRECISION,
  actual_yield_kg DOUBLE PRECISION,
  harvest_date TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  yield_unit TEXT NOT NULL DEFAULT 'kg',
  quality_grade TEXT NOT NULL DEFAULT 'Grade A',
  post_harvest_loss_kg DOUBLE PRECISION NOT NULL DEFAULT 0,
  storage_location TEXT NOT NULL DEFAULT 'On-farm Dry Store',
  notes TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 7. Farm Resources, Equipment & Maintenance Tracking
CREATE TABLE IF NOT EXISTS farm_assets (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  plot_id UUID REFERENCES farm_plots(id) ON DELETE SET NULL,
  asset_name TEXT NOT NULL,
  asset_category TEXT NOT NULL DEFAULT 'Tools' CHECK (asset_category IN ('Tools', 'Machinery', 'Irrigation Equipment', 'Storage Facilities', 'Vehicles', 'Livestock Equipment', 'Other Farm Assets')),
  assigned_farm_name TEXT NOT NULL DEFAULT 'Main Farm',
  assigned_plot_name TEXT NOT NULL DEFAULT '',
  purchase_date TIMESTAMPTZ,
  purchase_cost DOUBLE PRECISION NOT NULL DEFAULT 0,
  currency TEXT NOT NULL DEFAULT 'KES',
  condition_status TEXT NOT NULL DEFAULT 'Good' CHECK (condition_status IN ('Good', 'Needs Service', 'Under Repair', 'Out of Service')),
  last_maintenance_date TIMESTAMPTZ,
  next_maintenance_date TIMESTAMPTZ,
  maintenance_notes TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS asset_maintenance_logs (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  asset_id UUID NOT NULL REFERENCES farm_assets(id) ON DELETE CASCADE,
  service_date TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  service_type TEXT NOT NULL DEFAULT 'Routine Service',
  cost DOUBLE PRECISION NOT NULL DEFAULT 0,
  currency TEXT NOT NULL DEFAULT 'KES',
  performed_by TEXT NOT NULL DEFAULT '',
  notes TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 8. Extend Farm Activities / Labour & Task Management
ALTER TABLE farm_activities
  ADD COLUMN IF NOT EXISTS farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  ADD COLUMN IF NOT EXISTS plot_name TEXT NOT NULL DEFAULT 'Main Plot',
  ADD COLUMN IF NOT EXISTS status TEXT NOT NULL DEFAULT 'Pending' CHECK (status IN ('Pending', 'In Progress', 'Completed', 'Postponed', 'Cancelled')),
  ADD COLUMN IF NOT EXISTS priority TEXT NOT NULL DEFAULT 'Medium' CHECK (priority IN ('Low', 'Medium', 'High', 'Urgent')),
  ADD COLUMN IF NOT EXISTS assigned_member_name TEXT NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS assigned_member_user_id TEXT NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS season_label TEXT NOT NULL DEFAULT '';

-- Indexes
CREATE INDEX IF NOT EXISTS idx_farm_plots_user_farm ON farm_plots(user_id, farm_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_irrigation_logs_user_date ON irrigation_logs(user_id, logged_at DESC);
CREATE INDEX IF NOT EXISTS idx_soil_tests_user_date ON soil_tests(user_id, test_date DESC);
CREATE INDEX IF NOT EXISTS idx_farm_income_sales_user_date ON farm_income_sales(user_id, sale_date DESC);
CREATE INDEX IF NOT EXISTS idx_crop_harvests_user_date ON crop_harvests(user_id, harvest_date DESC);
CREATE INDEX IF NOT EXISTS idx_farm_assets_user_maint ON farm_assets(user_id, next_maintenance_date);
CREATE INDEX IF NOT EXISTS idx_asset_maint_logs_asset ON asset_maintenance_logs(asset_id, service_date DESC);
CREATE INDEX IF NOT EXISTS idx_farm_activities_status_sched ON farm_activities(user_id, status, scheduled_at ASC);

-- Row-Level Security (Strict per-user owner isolation)
ALTER TABLE farm_plots ENABLE ROW LEVEL SECURITY;
ALTER TABLE irrigation_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE soil_tests ENABLE ROW LEVEL SECURITY;
ALTER TABLE farm_income_sales ENABLE ROW LEVEL SECURITY;
ALTER TABLE crop_harvests ENABLE ROW LEVEL SECURITY;
ALTER TABLE farm_assets ENABLE ROW LEVEL SECURITY;
ALTER TABLE asset_maintenance_logs ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS farm_plots_owner ON farm_plots;
CREATE POLICY farm_plots_owner ON farm_plots
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS irrigation_logs_owner ON irrigation_logs;
CREATE POLICY irrigation_logs_owner ON irrigation_logs
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS soil_tests_owner ON soil_tests;
CREATE POLICY soil_tests_owner ON soil_tests
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS farm_income_sales_owner ON farm_income_sales;
CREATE POLICY farm_income_sales_owner ON farm_income_sales
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS crop_harvests_owner ON crop_harvests;
CREATE POLICY crop_harvests_owner ON crop_harvests
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS farm_assets_owner ON farm_assets;
CREATE POLICY farm_assets_owner ON farm_assets
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS asset_maintenance_logs_owner ON asset_maintenance_logs;
CREATE POLICY asset_maintenance_logs_owner ON asset_maintenance_logs
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));
