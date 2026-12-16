# AgriSmart AI — Neon PostgreSQL, Drizzle, Auth, Storage & Vercel Setup

This project uses **Neon PostgreSQL** (`@neondatabase/serverless` + **Drizzle ORM**), **Better Auth / Neon Auth**, **Google Gemini**, **S3-compatible Object Storage**, and **Vercel Cron Jobs** in `/neon-backend`, paired with offline-first Room & DataStore persistence in the Android app.

- **Neon Organization ID:** `org-fragrant-fog-32445913`
- **Neon Project ID:** `bold-night-95911139`
- **Branch:** `production`

## 1. Environment Variables (Server-Side Only — `/neon-backend` & Vercel)
Configure these in Vercel (**Project Settings → Environment Variables**) for `Development`, `Preview`, and `Production` environments:

- `DATABASE_URL` — Pooled Neon Postgres connection string (`-pooler`) used for serverless API queries.
- `DATABASE_URL_UNPOOLED` — Direct Neon Postgres connection string used for Drizzle Kit & SQL schema migrations.
- `GEMINI_API_KEY` — Google Gemini API key (or `NEON_AI_GATEWAY_TOKEN` + `NEON_AI_GATEWAY_BASE_URL`).
- `BETTER_AUTH_SECRET` *(or `NEON_AUTH_COOKIE_SECRET`)* — Cryptographic session secret (32+ random characters).
- `BETTER_AUTH_URL` *(or `NEON_AUTH_BASE_URL`)* — Neon Auth base URL (e.g. `https://<endpoint>.neonauth.<region>.aws.neon.tech/neondb/auth`).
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
- **Point-in-Time Recovery (PITR):** Neon continuously retains WAL history on the `production` branch. To inspect data before an accidental delete/update without touching production, create an instant copy-on-write recovery branch targeting a timestamp:
  ```bash
  npx neon@latest branches create --project-id bold-night-95911139 --parent production --name recovery/check-pitr
  ```
- **Preview Isolation:** Pull requests automatically spin up isolated Neon preview branches via `/.github/workflows/neon-preview-branches.yml`, keeping development and production databases strictly separated.
- **Zero-Downtime Restores:** Validate schema changes on a preview branch before applying to `production`.

## 4. Autonomous Vercel Cron Jobs
`vercel.json` schedules:
- **Every 6 Hours (`0 */6 * * *`)**: `/api/cron?job=weather` — Syncs Open-Meteo forecasts for registered farm coordinates and detects drought, frost, flood, heat, and wind hazards.
- **Daily (`0 5 * * *`)**: `/api/cron?job=daily` — Generates deduplicated task reminders, vaccination alerts, and multilingual daily agronomy tips.
- **Weekly (`0 6 * * 1`)**: `/api/cron?job=weekly` — Sends weekly farm progress digests and flags stale knowledge articles (>180 days since review).
- **Monthly (`0 7 1 * *`)**: `/api/cron?job=monthly` — Sends 30-day farm financial P&L summaries.

## 5. Connect the Android App via AI Studio Secrets
In the **Secrets panel in AI Studio**, set:
- `NEON_API_BASE_URL` = `https://<your-vercel-domain>`
- `NEON_AUTH_URL` = `https://<your-neon-auth-endpoint>`
- `NEON_PROJECT_ID` = `bold-night-95911139`
- `NEON_BRANCH` = `production`
