# AgriSmart AI — Neon Backend Setup

This project uses **Neon** (`postgres`, `auth`, `ai-gateway`, `object-storage`, `functions`, `realtime`) as its cloud backend for **AgriSmart AI**, with full offline resilience in Android via Room & DataStore.

- **Neon Organization ID:** `org-fragrant-fog-32445913`
- **Neon Project ID:** `bold-night-95911139`
- **Branch:** `production`

## 1. Initialize & Deploy Neon Services (from `/neon-backend`)
Run these commands on your workstation (with Node.js and browser access for `neon login`):

```bash
cd neon-backend
npm install
npx neon@latest login
npx neon@latest init -y \
  --org-id org-fragrant-fog-32445913 \
  --project-id bold-night-95911139 \
  --branch production \
  --services postgres,auth,ai-gateway,object-storage,functions,realtime
npx neon@latest deploy
```

`neon deploy` provisions `neon.ts` and writes server secrets into `.env.local` (including `DATABASE_URL`, `NEON_AUTH_*`, `NEON_AI_GATEWAY_BASE_URL`, `NEON_AI_GATEWAY_TOKEN`, and S3 Object Storage `AWS_*` keys).

Then apply `/neon-backend/migrations/001_agrismart_neon.sql` to `DATABASE_URL`:

```bash
psql "$DATABASE_URL" -f migrations/001_agrismart_neon.sql
```

## 2. Deploy the API Layer (Vercel or Neon Functions)
Copy `/neon-backend/.env.example` to `.env.local` (merged with `neon deploy` output) and ensure these server-side environment variables are set in Vercel:
- `DATABASE_URL`
- `NEON_AUTH_BASE_URL` (e.g. `https://ep-xxx.neonauth.us-east-2.aws.neon.build/neondb/auth`)
- `NEON_AUTH_COOKIE_SECRET` (at least 32 characters long)
- `NEON_AI_GATEWAY_BASE_URL` & `NEON_AI_GATEWAY_TOKEN`
- `AWS_ENDPOINT_URL_S3`, `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_REGION`

Verify TypeScript compilation before deploying:

```bash
npm run build
```

## 3. GitHub Actions PR Preview Branches
A workflow is configured in `/.github/workflows/neon-preview-branches.yml` to create preview branches, run `/neon-backend/migrations/001_agrismart_neon.sql`, post schema diffs, and clean up on PR close. In your GitHub repo **Settings → Secrets and variables → Actions**, configure:
- Variable: `NEON_PROJECT_ID` = `bold-night-95911139`
- Secret: `NEON_API_KEY` = `<your Neon API key>`

## 4. Connect the Android App via AI Studio Secrets
Never place `DATABASE_URL`, `NEON_AUTH_COOKIE_SECRET`, `NEON_API_KEY`, `AWS_SECRET_ACCESS_KEY`, or `NEON_AI_GATEWAY_TOKEN` inside the Android APK.
Instead, open the **Secrets panel in AI Studio** and set:
- `NEON_API_BASE_URL` = `https://<your-vercel-or-neon-api-domain>`
- `NEON_AUTH_URL` = `https://ep-xxx.neonauth.us-east-2.aws.neon.build/neondb/auth` (optional direct Neon Auth URL)
- `NEON_PROJECT_ID` = `bold-night-95911139`
- `NEON_BRANCH` = `production`
