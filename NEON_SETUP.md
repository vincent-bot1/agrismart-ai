# AgriSmart AI — Neon PostgreSQL, Drizzle, Auth, Storage & Vercel Setup

This project uses **Neon PostgreSQL** (`@neondatabase/serverless` + **Drizzle ORM**), **Better Auth / Neon Auth**, **Google Gemini**, **S3-compatible Object Storage**, and **Vercel Cron Jobs** in `/neon-backend`, paired with offline-first Room & DataStore persistence in the Android app.

- **Neon Organization ID:** `org-fragrant-fog-32445913`
- **Neon Project ID:** `fancy-recipe-13321783` (`AgriSmart-Ai`)
- **Branch:** `main` (`br-polished-wind-aqqwfh34`)
- **Data API JWKS URL:** `https://ep-still-butterfly-aqyieupj.neonauth.c-8.us-east-1.aws.neon.tech/neondb/auth/.well-known/jwks.json`

## 1. Environment Variables (Server-Side Only — `/neon-backend` & Vercel)
Configure these in Vercel (**Project Settings → Environment Variables**) for `Development`, `Preview`, and `Production` environments:

- `DATABASE_URL` — Pooled Neon Postgres connection string (`-pooler`) used for serverless API queries.
- `DATABASE_URL_UNPOOLED` — Direct Neon Postgres connection string used for Drizzle Kit & SQL schema migrations.
- `GEMINI_API_KEY` — Google Gemini API key (or `NEON_AI_GATEWAY_TOKEN` + `NEON_AI_GATEWAY_BASE_URL`).
- `BETTER_AUTH_SECRET` *(or `NEON_AUTH_COOKIE_SECRET`)* — Cryptographic session secret (32+ random characters).
- `NEON_AUTH_BASE_URL` *(or `BETTER_AUTH_URL`)* — `https://ep-still-butterfly-aqyieupj.neonauth.c-8.us-east-1.aws.neon.tech/neondb/auth`
  *(Legacy Stack Auth variables `NEXT_PUBLIC_STACK_*` / `STACK_SECRET_SERVER_KEY` are **not** used.)*
- `CRON_SECRET` — Bearer token used by Vercel Cron Jobs to invoke `/api/cron`.
- `AWS_ENDPOINT_URL_S3`, `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_REGION` — S3-compatible object storage credentials.
- `RESEND_API_KEY` *(optional)* — Email delivery for alerts and reminders when opted in by a user.

> **Security rule:** Never place `DATABASE_URL`, `DATABASE_URL_UNPOOLED`, `GEMINI_API_KEY`, `BETTER_AUTH_SECRET`, `NEON_AUTH_COOKIE_SECRET`, `CRON_SECRET`, or `AWS_SECRET_ACCESS_KEY` into the Android APK or root `/.env.example`.

## 2. Database Schema & Migrations
Apply all four SQL migrations to `DATABASE_URL_UNPOOLED` (or push via Drizzle):

```bash
cd neon-backend
npm install
psql "$DATABASE_URL_UNPOOLED" -f migrations/001_agrismart_neon.sql
psql "$DATABASE_URL_UNPOOLED" -f migrations/002_production_platform.sql
psql "$DATABASE_URL_UNPOOLED" -f migrations/003_global_intelligence.sql
psql "$DATABASE_URL_UNPOOLED" -f migrations/004_plant_livestock_health.sql
psql "$DATABASE_URL_UNPOOLED" -f migrations/005_smart_farm_management.sql
psql "$DATABASE_URL_UNPOOLED" -f migrations/006_agrismart_marketplace.sql
psql "$DATABASE_URL_UNPOOLED" -f migrations/007_agrismart_learning_academy.sql
psql "$DATABASE_URL_UNPOOLED" -f migrations/008_neon_functions_metadata.sql
# Or inspect/push schema with Drizzle Kit:
npm run db:push
```

Verify TypeScript compilation and deploy to Vercel:

```bash
npm run build
vercel --prod
```

> **Vercel GitHub Deployment Note:** If deploying directly from GitHub in the Vercel Dashboard, set **Project Settings → Build and Deployment → Root Directory** to `neon-backend`. Otherwise Vercel will build from the Android repository root `/` and return `404 NOT_FOUND` on all routes.

## 3. Backup, Recovery & Branching Strategy (Neon)
- **Point-in-Time Recovery (PITR):** Neon continuously retains WAL history on the `main` branch. To inspect data before an accidental delete/update without touching production, create an instant copy-on-write recovery branch targeting a timestamp:
  ```bash
  npx neon@latest branches create --project-id fancy-recipe-13321783 --parent main --name recovery/check-pitr
  ```
- **Preview Isolation:** Pull requests automatically spin up isolated Neon preview branches via `/.github/workflows/neon-preview-branches.yml`, keeping development and production databases strictly separated.
- **Zero-Downtime Restores:** Validate schema changes on a preview branch before applying to `main`.

## 4. Autonomous Vercel Cron Jobs
`vercel.json` schedules a Vercel Hobby-compatible daily cron (`0 5 * * *` -> `/api/cron?job=all`), which runs:
- **`weather`** & **`daily`** tasks every day (Open-Meteo forecasts + hazard checks, task reminders, vaccination alerts, Academy study reminders, and daily tips).
- **`weekly`** tasks once per ISO week (progress digests & stale article checks; idempotently skipped on other days via `cron_job_runs`).
- **`monthly`** tasks once per month (30-day farm financial P&L summaries; idempotently skipped on other days).
*(On Vercel Pro plans, `/api/cron?job=weather` can additionally be scheduled every 6 hours.)*

## 5. Neon Functions & Triggers (`neon-backend/neon.ts`)
Two Neon Functions are declared in `neon-backend/neon.ts` using `parseTriggerDelivery` from `@neon/functions/triggers`:
- **`farmalerts`** (`functions/farm-alerts-scheduler/index.ts`, `schedule` trigger, `0 */6 * * *`) — checks Open-Meteo hazards, overdue farm tasks, and upcoming livestock vaccinations, logging idempotently into `cron_job_runs`.
- **`cropphotos`** (`functions/crop-photos-processor/index.ts`, `storage_object_created` trigger on bucket `crop-photos`) — validates uploaded crop photo metadata/paths and updates `stored_files.processing_status`.

Deploy locally after signing in with `neon login`:
```bash
cd neon-backend
npm install
npx neon@latest link --project-id fancy-recipe-13321783 --branch-id br-polished-wind-aqqwfh34
npx neon@latest deploy --env .env.local
```

## 6. Connect the Android App via AI Studio Secrets
In the **Secrets panel in AI Studio**, set:
- `NEON_API_BASE_URL` = `https://agrismart-ai-three.vercel.app`
- `NEON_AUTH_URL` = `https://ep-still-butterfly-aqyieupj.neonauth.c-8.us-east-1.aws.neon.tech/neondb/auth`
- `NEON_PROJECT_ID` = `fancy-recipe-13321783`
- `NEON_BRANCH` = `main`
