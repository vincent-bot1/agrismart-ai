-- AgriSmart AI — Migration 003: Global Farm Intelligence, Live Weather, Risk Analysis, Planting Calendars, Predictions & Data Providers

ALTER TABLE farms ADD COLUMN IF NOT EXISTS region TEXT NOT NULL DEFAULT 'Rift Valley';
ALTER TABLE farms ADD COLUMN IF NOT EXISTS latitude DOUBLE PRECISION;
ALTER TABLE farms ADD COLUMN IF NOT EXISTS longitude DOUBLE PRECISION;
ALTER TABLE farms ADD COLUMN IF NOT EXISTS elevation_m DOUBLE PRECISION;
ALTER TABLE farms ADD COLUMN IF NOT EXISTS farming_system TEXT NOT NULL DEFAULT 'Mixed Smallholder';

ALTER TABLE farm_crops ADD COLUMN IF NOT EXISTS water_usage_liters DOUBLE PRECISION NOT NULL DEFAULT 0;
ALTER TABLE farm_crops ADD COLUMN IF NOT EXISTS actual_yield_kg DOUBLE PRECISION;
ALTER TABLE farm_crops ADD COLUMN IF NOT EXISTS harvest_notes TEXT NOT NULL DEFAULT '';

ALTER TABLE knowledge_articles ADD COLUMN IF NOT EXISTS country_relevance TEXT NOT NULL DEFAULT 'Global';
ALTER TABLE knowledge_articles ADD COLUMN IF NOT EXISTS crop_relevance TEXT NOT NULL DEFAULT 'General';

ALTER TABLE market_prices ADD COLUMN IF NOT EXISTS data_provider TEXT NOT NULL DEFAULT 'Community / Reference';
ALTER TABLE market_prices ADD COLUMN IF NOT EXISTS collection_date TEXT NOT NULL DEFAULT '';

ALTER TABLE notifications ADD COLUMN IF NOT EXISTS delivery_status TEXT NOT NULL DEFAULT 'sent';
ALTER TABLE notifications ADD COLUMN IF NOT EXISTS retry_count INTEGER NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS data_providers (
  provider_key TEXT PRIMARY KEY,
  display_name TEXT NOT NULL,
  category TEXT NOT NULL, -- weather | geocoding | market | ai | notification
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  requires_secret BOOLEAN NOT NULL DEFAULT FALSE,
  env_key TEXT NOT NULL DEFAULT '',
  last_sync_at TIMESTAMPTZ,
  last_status TEXT NOT NULL DEFAULT 'ready',
  freshness_minutes INTEGER NOT NULL DEFAULT 60,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO data_providers (provider_key, display_name, category, enabled, requires_secret, env_key, last_status, freshness_minutes)
VALUES
  ('open_meteo', 'Open-Meteo Forecast & History API', 'weather', TRUE, FALSE, '', 'ready', 60),
  ('open_meteo_geo', 'Open-Meteo Geocoding & Elevation API', 'geocoding', TRUE, FALSE, '', 'ready', 1440),
  ('wfp_market_feed', 'WFP / HDX & Public Agricultural Market Feed', 'market', TRUE, FALSE, '', 'ready', 720),
  ('google_gemini', 'Google Gemini 2.5 Flash AI Engine', 'ai', TRUE, TRUE, 'GEMINI_API_KEY', 'pending_check', 0),
  ('resend_email', 'Resend Email Alert Delivery', 'notification', TRUE, TRUE, 'RESEND_API_KEY', 'pending_check', 0)
ON CONFLICT (provider_key) DO NOTHING;

CREATE TABLE IF NOT EXISTS weather_observations (
  id BIGSERIAL PRIMARY KEY,
  farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  country TEXT NOT NULL,
  region TEXT NOT NULL,
  latitude DOUBLE PRECISION NOT NULL,
  longitude DOUBLE PRECISION NOT NULL,
  elevation_m DOUBLE PRECISION,
  provider_name TEXT NOT NULL DEFAULT 'Open-Meteo',
  observation_time TEXT NOT NULL,
  temperature_c DOUBLE PRECISION NOT NULL,
  humidity_pct INTEGER NOT NULL,
  precipitation_mm DOUBLE PRECISION NOT NULL,
  wind_speed_kmh DOUBLE PRECISION NOT NULL,
  wind_direction_deg INTEGER,
  cloud_cover_pct INTEGER,
  weather_code INTEGER NOT NULL DEFAULT 0,
  is_historical BOOLEAN NOT NULL DEFAULT FALSE,
  fetched_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS weather_forecasts (
  id BIGSERIAL PRIMARY KEY,
  farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  country TEXT NOT NULL,
  region TEXT NOT NULL,
  latitude DOUBLE PRECISION NOT NULL,
  longitude DOUBLE PRECISION NOT NULL,
  provider_name TEXT NOT NULL DEFAULT 'Open-Meteo',
  forecast_date TEXT NOT NULL,
  temp_min_c DOUBLE PRECISION NOT NULL,
  temp_max_c DOUBLE PRECISION NOT NULL,
  precipitation_mm DOUBLE PRECISION NOT NULL,
  rain_probability_pct INTEGER NOT NULL DEFAULT 0,
  wind_speed_max_kmh DOUBLE PRECISION,
  fetched_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (country, region, forecast_date)
);

CREATE TABLE IF NOT EXISTS weather_alerts (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  country TEXT NOT NULL,
  region TEXT NOT NULL,
  alert_type TEXT NOT NULL, -- drought_dry_spell | excess_rain_flood | heat_stress | frost_risk | strong_wind | unusual_pattern
  severity TEXT NOT NULL DEFAULT 'moderate', -- low | moderate | high
  title TEXT NOT NULL,
  guidance TEXT NOT NULL,
  uncertainty_note TEXT NOT NULL,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  detected_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS planting_calendars (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  country TEXT NOT NULL,
  region TEXT NOT NULL,
  crop_name TEXT NOT NULL,
  variety TEXT NOT NULL DEFAULT 'Standard',
  primary_window TEXT NOT NULL,
  alternative_window TEXT NOT NULL,
  land_prep_guidance TEXT NOT NULL,
  seed_prep_guidance TEXT NOT NULL,
  water_management_guidance TEXT NOT NULL,
  seasonal_notes TEXT NOT NULL,
  risks_and_uncertainties TEXT NOT NULL,
  explanation TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS crop_suitability_assessments (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  country TEXT NOT NULL,
  region TEXT NOT NULL,
  crop_name TEXT NOT NULL,
  variety TEXT NOT NULL DEFAULT 'Standard',
  suitability_score INTEGER NOT NULL,
  environmental_fit TEXT NOT NULL,
  water_requirements TEXT NOT NULL,
  climate_risks TEXT NOT NULL,
  soil_limitations TEXT NOT NULL,
  recommended_improvements TEXT NOT NULL,
  alternative_crops JSONB NOT NULL DEFAULT '[]'::jsonb,
  missing_data_notes TEXT NOT NULL DEFAULT '',
  disclaimer TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS agricultural_risk_reports (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  country TEXT NOT NULL,
  region TEXT NOT NULL,
  crop_name TEXT NOT NULL DEFAULT 'General Farm',
  overall_risk_score INTEGER NOT NULL,
  risk_category TEXT NOT NULL, -- Low | Moderate | Elevated | High
  weather_risk_score INTEGER NOT NULL DEFAULT 0,
  soil_water_risk_score INTEGER NOT NULL DEFAULT 0,
  pest_disease_risk_score INTEGER NOT NULL DEFAULT 0,
  market_risk_score INTEGER NOT NULL DEFAULT 0,
  management_risk_score INTEGER NOT NULL DEFAULT 0,
  evidence_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  consequences TEXT NOT NULL,
  mitigation_steps JSONB NOT NULL DEFAULT '[]'::jsonb,
  uncertainty_note TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS farming_predictions (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  crop_name TEXT NOT NULL,
  area_acres DOUBLE PRECISION NOT NULL DEFAULT 1.0,
  actual_recorded_kg DOUBLE PRECISION,
  historical_avg_kg DOUBLE PRECISION NOT NULL,
  formula_estimate_low_kg DOUBLE PRECISION NOT NULL,
  formula_estimate_high_kg DOUBLE PRECISION NOT NULL,
  ai_scenario_kg DOUBLE PRECISION,
  data_classification TEXT NOT NULL DEFAULT 'transparent_formula_and_scenario',
  assumptions_text TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_weather_obs_region_time ON weather_observations(country, region, fetched_at DESC);
CREATE INDEX IF NOT EXISTS idx_weather_forecasts_region_date ON weather_forecasts(country, region, forecast_date);
CREATE INDEX IF NOT EXISTS idx_weather_alerts_user ON weather_alerts(user_id, detected_at DESC);
CREATE INDEX IF NOT EXISTS idx_planting_calendars_user ON planting_calendars(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_suitability_user ON crop_suitability_assessments(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_risk_reports_user ON agricultural_risk_reports(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_predictions_user ON farming_predictions(user_id, created_at DESC);

ALTER TABLE weather_alerts ENABLE ROW LEVEL SECURITY;
ALTER TABLE planting_calendars ENABLE ROW LEVEL SECURITY;
ALTER TABLE crop_suitability_assessments ENABLE ROW LEVEL SECURITY;
ALTER TABLE agricultural_risk_reports ENABLE ROW LEVEL SECURITY;
ALTER TABLE farming_predictions ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS weather_alerts_owner_policy ON weather_alerts;
CREATE POLICY weather_alerts_owner_policy ON weather_alerts
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS planting_calendars_owner_policy ON planting_calendars;
CREATE POLICY planting_calendars_owner_policy ON planting_calendars
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS suitability_owner_policy ON crop_suitability_assessments;
CREATE POLICY suitability_owner_policy ON crop_suitability_assessments
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS risk_reports_owner_policy ON agricultural_risk_reports;
CREATE POLICY risk_reports_owner_policy ON agricultural_risk_reports
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS predictions_owner_policy ON farming_predictions;
CREATE POLICY predictions_owner_policy ON farming_predictions
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));
