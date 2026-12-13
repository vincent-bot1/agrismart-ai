# AgriSmart AI — Supabase Backend Setup

This Android app uses **Supabase** (PostgreSQL, Auth, Storage, and Edge Functions) as its cloud backend while preserving full offline resilience via Room & DataStore.

## 1. Database & RLS Setup
1. Open your Supabase project → **SQL Editor**.
2. Paste and execute `/supabase/migrations/001_agrismart_schema.sql`, followed by `/supabase/migrations/002_intelligence_engine.sql`.
   - `001_agrismart_schema.sql` creates all 28 core tables, RLS policies, and Storage buckets.
   - `002_intelligence_engine.sql` extends `profiles`, `crop_disease_reports`, and `farm_reminders`, and adds `farm_crops`, `crop_recommendations`, `saved_lessons`, and `knowledge_articles` with RLS.

## 2. Deploy Edge Functions & Server-Side Gemini Secret
Run with the Supabase CLI:
```bash
supabase secrets set GEMINI_API_KEY=your_gemini_api_key
supabase functions deploy agricultural-assistant
supabase functions deploy crop-image-analysis
```
Never place `GEMINI_API_KEY` inside the Android APK or `.env.example`.

## 3. Configure AI Studio Secrets for Android
In the **Secrets panel in AI Studio**, set:
- `SUPABASE_URL` = `https://<your-project-ref>.supabase.co`
- `SUPABASE_ANON_KEY` = `<your-supabase-publishable-or-anon-key>`

Rebuild the Android app so the Secrets Gradle Plugin injects them into `BuildConfig`.
