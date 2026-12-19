-- AgriSmart AI — Migration 008: Neon Functions processing metadata for stored_files
-- Adds lightweight validation status tracking for crop-photos-processor (storage_object_created trigger).

ALTER TABLE stored_files
  ADD COLUMN IF NOT EXISTS processing_status TEXT NOT NULL DEFAULT 'pending',
  ADD COLUMN IF NOT EXISTS processing_notes TEXT NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS processed_at TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS idx_stored_files_processing_status
  ON stored_files (bucket, processing_status)
  WHERE deleted_at IS NULL;
