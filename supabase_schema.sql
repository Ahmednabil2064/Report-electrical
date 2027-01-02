-- =========================================================================
-- REPORT App — Supabase Sync Schema (SQL Editor)
-- Run this script once in your Supabase project's SQL Editor.
-- =========================================================================

-- 1. Sync snapshots table (stores latest metadata + optional JSON fallback)
CREATE TABLE IF NOT EXISTS public.app_sync_snapshots (
    workspace_id TEXT PRIMARY KEY,
    backup_version INTEGER NOT NULL DEFAULT 3,
    app_version TEXT NOT NULL DEFAULT '1.2.0',
    device_label TEXT NOT NULL DEFAULT '',
    has_zip_archive BOOLEAN NOT NULL DEFAULT FALSE,
    payload_json TEXT NOT NULL DEFAULT '{}',
    record_summary TEXT NOT NULL DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT workspace_id_format CHECK (workspace_id ~ '^[A-Za-z0-9_-]{3,48}$')
);

ALTER TABLE public.app_sync_snapshots ENABLE ROW LEVEL SECURITY;

-- Note: For team production deployments, restrict access using Supabase Auth
-- (e.g. TO authenticated). The policies below allow anonymous workspace sync
-- for initial setup; replace with authenticated policies before wide public release.
DROP POLICY IF EXISTS "Allow read sync snapshots" ON public.app_sync_snapshots;
CREATE POLICY "Allow read sync snapshots"
    ON public.app_sync_snapshots
    FOR SELECT
    USING (true);

DROP POLICY IF EXISTS "Allow insert sync snapshots" ON public.app_sync_snapshots;
CREATE POLICY "Allow insert sync snapshots"
    ON public.app_sync_snapshots
    FOR INSERT
    WITH CHECK (workspace_id ~ '^[A-Za-z0-9_-]{3,48}$');

DROP POLICY IF EXISTS "Allow update sync snapshots" ON public.app_sync_snapshots;
CREATE POLICY "Allow update sync snapshots"
    ON public.app_sync_snapshots
    FOR UPDATE
    USING (workspace_id ~ '^[A-Za-z0-9_-]{3,48}$')
    WITH CHECK (workspace_id ~ '^[A-Za-z0-9_-]{3,48}$');

-- 2. Private storage bucket for full compressed ZIP backups (includes photos)
INSERT INTO storage.buckets (id, name, public)
VALUES ('report-backups', 'report-backups', false)
ON CONFLICT (id) DO NOTHING;

DROP POLICY IF EXISTS "Allow read report backups" ON storage.objects;
CREATE POLICY "Allow read report backups"
    ON storage.objects
    FOR SELECT
    USING (bucket_id = 'report-backups');

DROP POLICY IF EXISTS "Allow upload report backups" ON storage.objects;
CREATE POLICY "Allow upload report backups"
    ON storage.objects
    FOR INSERT
    WITH CHECK (bucket_id = 'report-backups');

DROP POLICY IF EXISTS "Allow update report backups" ON storage.objects;
CREATE POLICY "Allow update report backups"
    ON storage.objects
    FOR UPDATE
    USING (bucket_id = 'report-backups')
    WITH CHECK (bucket_id = 'report-backups');
