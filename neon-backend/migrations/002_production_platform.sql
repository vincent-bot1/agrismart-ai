-- AgriSmart AI — Migration 002: Production RBAC, Multi-Tenancy, Livestock, Cron Automation, Notifications, Storage & Audit Logs

CREATE TABLE IF NOT EXISTS users_rbac (
  user_id TEXT PRIMARY KEY,
  email TEXT NOT NULL,
  full_name TEXT NOT NULL DEFAULT 'Farmer',
  role TEXT NOT NULL DEFAULT 'farmer',
  email_verified BOOLEAN NOT NULL DEFAULT FALSE,
  expert_verified BOOLEAN NOT NULL DEFAULT FALSE,
  account_status TEXT NOT NULL DEFAULT 'active',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS farms (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  owner_id TEXT NOT NULL,
  farm_name TEXT NOT NULL DEFAULT 'Green Valley Shamba',
  country TEXT NOT NULL DEFAULT 'Kenya',
  county TEXT NOT NULL DEFAULT 'Nakuru',
  town_location TEXT NOT NULL DEFAULT '',
  size_acres DOUBLE PRECISION NOT NULL DEFAULT 1.0,
  soil_type TEXT NOT NULL DEFAULT 'Red Volcanic Loam',
  water_availability TEXT NOT NULL DEFAULT 'Seasonal Rain + Tank',
  budget_kes DOUBLE PRECISION NOT NULL DEFAULT 50000,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS farm_members (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  farm_id UUID NOT NULL REFERENCES farms(id) ON DELETE CASCADE,
  member_user_id TEXT NOT NULL,
  member_role TEXT NOT NULL DEFAULT 'worker',
  invited_by TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (farm_id, member_user_id)
);

CREATE TABLE IF NOT EXISTS farm_livestock (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  species TEXT NOT NULL,
  herd_name TEXT NOT NULL DEFAULT 'Main Herd / Flock',
  head_count INTEGER NOT NULL DEFAULT 1,
  purpose TEXT NOT NULL DEFAULT 'Mixed',
  housing_type TEXT NOT NULL DEFAULT 'Semi-Intensive',
  vaccination_notes TEXT NOT NULL DEFAULT '',
  next_vaccination_at TIMESTAMPTZ,
  health_status TEXT NOT NULL DEFAULT 'Healthy',
  photo_object_key TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS notifications (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  category TEXT NOT NULL,
  title TEXT NOT NULL,
  message TEXT NOT NULL,
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  dedupe_key TEXT NOT NULL,
  channel TEXT NOT NULL DEFAULT 'in_app',
  scheduled_for TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  sent_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (user_id, dedupe_key)
);

CREATE TABLE IF NOT EXISTS notification_preferences (
  user_id TEXT PRIMARY KEY,
  in_app_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  email_enabled BOOLEAN NOT NULL DEFAULT FALSE,
  push_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  weather_alerts_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  reminder_hours_before INTEGER NOT NULL DEFAULT 24,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS stored_files (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL,
  bucket TEXT NOT NULL,
  object_key TEXT NOT NULL,
  file_category TEXT NOT NULL DEFAULT 'crop_photo',
  mime_type TEXT NOT NULL DEFAULT 'image/jpeg',
  size_bytes BIGINT NOT NULL DEFAULT 0,
  deleted_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS weather_provider_logs (
  id BIGSERIAL PRIMARY KEY,
  region TEXT NOT NULL,
  provider_name TEXT NOT NULL,
  data_classification TEXT NOT NULL DEFAULT 'live_provider',
  payload_json JSONB NOT NULL DEFAULT '{}'::jsonb,
  status TEXT NOT NULL DEFAULT 'ok',
  fetched_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS cron_job_runs (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  job_name TEXT NOT NULL,
  period_key TEXT NOT NULL,
  status TEXT NOT NULL,
  attempts INTEGER NOT NULL DEFAULT 1,
  summary_json JSONB NOT NULL DEFAULT '{}'::jsonb,
  error_message TEXT NOT NULL DEFAULT '',
  started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  finished_at TIMESTAMPTZ,
  UNIQUE (job_name, period_key)
);

CREATE TABLE IF NOT EXISTS audit_logs (
  id BIGSERIAL PRIMARY KEY,
  actor_user_id TEXT NOT NULL,
  actor_role TEXT NOT NULL DEFAULT 'farmer',
  action TEXT NOT NULL,
  resource_table TEXT NOT NULL,
  resource_id TEXT NOT NULL DEFAULT '',
  ip_address TEXT NOT NULL DEFAULT '',
  metadata_json JSONB NOT NULL DEFAULT '{}'::jsonb,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS rate_limits (
  rate_key TEXT PRIMARY KEY,
  window_start TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  request_count INTEGER NOT NULL DEFAULT 1
);

ALTER TABLE profiles ADD COLUMN IF NOT EXISTS avatar_object_key TEXT NOT NULL DEFAULT '';
ALTER TABLE knowledge_articles ADD COLUMN IF NOT EXISTS publication_date TEXT NOT NULL DEFAULT '2026-01-15';
ALTER TABLE knowledge_articles ADD COLUMN IF NOT EXISTS editor_id TEXT NOT NULL DEFAULT 'system';
ALTER TABLE knowledge_articles ADD COLUMN IF NOT EXISTS ai_assisted_draft BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE farm_crops ADD COLUMN IF NOT EXISTS farm_id UUID REFERENCES farms(id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_farms_owner ON farms(owner_id);
CREATE INDEX IF NOT EXISTS idx_farm_livestock_user ON farm_livestock(user_id);
CREATE INDEX IF NOT EXISTS idx_notifications_user_read ON notifications(user_id, is_read, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_stored_files_user ON stored_files(user_id) WHERE deleted_at IS NULL;
CREATE INDEX IF NOT EXISTS idx_audit_logs_created ON audit_logs(created_at DESC);

-- RLS Policies for new multi-tenant tables
ALTER TABLE farms ENABLE ROW LEVEL SECURITY;
ALTER TABLE farm_members ENABLE ROW LEVEL SECURITY;
ALTER TABLE farm_livestock ENABLE ROW LEVEL SECURITY;
ALTER TABLE notifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE notification_preferences ENABLE ROW LEVEL SECURITY;
ALTER TABLE stored_files ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS farms_owner_policy ON farms;
CREATE POLICY farms_owner_policy ON farms
  USING (current_setting('app.current_user_id', true) = '' OR owner_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR owner_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS farm_livestock_owner_policy ON farm_livestock;
CREATE POLICY farm_livestock_owner_policy ON farm_livestock
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS notifications_owner_policy ON notifications;
CREATE POLICY notifications_owner_policy ON notifications
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS notif_prefs_owner_policy ON notification_preferences;
CREATE POLICY notif_prefs_owner_policy ON notification_preferences
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS stored_files_owner_policy ON stored_files;
CREATE POLICY stored_files_owner_policy ON stored_files
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));
