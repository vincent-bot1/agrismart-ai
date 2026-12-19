# AGENTS.md — AgriSmart AI (Neon + Vercel + Android)

Instructions for AI coding agents working in this repository.

## 1. Neon Project Coordinates
- **Organization ID:** `org-fragrant-fog-32445913`
- **Project ID:** `fancy-recipe-13321783` (`AgriSmart-Ai`)
- **Primary Branch:** `main` (`br-polished-wind-aqqwfh34`)
- **Backend Directory:** `neon-backend/`
- **Vercel URL:** `https://agrismart-ai-three.vercel.app`
- **Neon Auth Base URL:** `https://ep-still-butterfly-aqyieupj.neonauth.c-8.us-east-1.aws.neon.tech/neondb/auth`
- **Data API JWKS URL:** `https://ep-still-butterfly-aqyieupj.neonauth.c-8.us-east-1.aws.neon.tech/neondb/auth/.well-known/jwks.json`

## 2. Quick Agent Tooling Setup (Local Machine)
Run these in your local terminal from the repo root (or `neon-backend/`) to install Neon CLI, Agent Skills, and MCP server access:

```bash
# Install Neon CLI, skills, and link project
npx neon@latest init -y --org-id org-fragrant-fog-32445913 --project-id fancy-recipe-13321783 --branch main --services postgres,functions

# Or link directly with branch ID
npx neon@latest link --project-id fancy-recipe-13321783 --branch-id br-polished-wind-aqqwfh34

# Or configure only the Neon MCP server (OAuth in IDE, or pass --api-key in CI)
npx neon@latest mcp
```

Remote MCP endpoint (also configured in `.mcp.json`): `https://mcp.neon.tech/mcp`

## 3. Database & Schema Rules
- Use **`DATABASE_URL`** (pooled `-pooler` string) for runtime serverless API handlers in `neon-backend/api/` and Neon Functions in `neon-backend/functions/`.
- Use **`DATABASE_URL_UNPOOLED`** (direct string) for Drizzle Kit (`npm run db:push`) and SQL migrations (`neon-backend/migrations/001..008`).
- Always test schema changes on a Neon preview branch before applying to `main`:
  ```bash
  npx neon@latest branches create --project-id fancy-recipe-13321783 --parent main --name dev/schema-check
  ```
- Existing schema, config, and Functions files live in:
  - `neon-backend/lib/schema.ts`
  - `neon-backend/lib/db.ts`
  - `neon-backend/lib/neonClients.ts`
  - `neon-backend/neon.ts`
  - `neon-backend/functions/farm-alerts-scheduler/index.ts` (slug `farmalerts`, 6-hour `schedule` trigger)
  - `neon-backend/functions/crop-photos-processor/index.ts` (slug `cropphotos`, `storage_object_created` trigger on `crop-photos`)

## 4. Authentication Rules
- Use **managed Neon Auth (Better Auth)** via `NEON_AUTH_BASE_URL` (or `BETTER_AUTH_URL` / `NEON_AUTH_URL` / `VITE_NEON_AUTH_URL` fallback).
- Do **NOT** use legacy Stack Auth variables (`NEXT_PUBLIC_STACK_PROJECT_ID`, `NEXT_PUBLIC_STACK_PUBLISHABLE_CLIENT_KEY`, `STACK_SECRET_SERVER_KEY`).
- Always keep `BETTER_AUTH_SECRET` (or `NEON_AUTH_COOKIE_SECRET`) server-side only (32+ random characters in Vercel environment variables).

## 5. Security Boundaries
- Never place `DATABASE_URL`, `DATABASE_URL_UNPOOLED`, `GEMINI_API_KEY`, `BETTER_AUTH_SECRET`, `NEON_AUTH_COOKIE_SECRET`, `CRON_SECRET`, `NEON_AI_GATEWAY_TOKEN`, or `AWS_SECRET_ACCESS_KEY` in the Android app (`app/`), root `.env.example`, or committed files.
- Android only consumes public base URLs (`NEON_API_BASE_URL`, `NEON_AUTH_URL`) and non-secret identifiers (`NEON_ORG_ID`, `NEON_PROJECT_ID`, `NEON_BRANCH`).

## 6. Build & Deploy Verification
- **Backend (`neon-backend/`):** Set Vercel **Root Directory** to `neon-backend` and **Node.js Version** to `22.x`. Verify locally with `cd neon-backend && npm install && npm run build`.
- **Android (`app/`):** Do not alter `signingConfigs` in `app/build.gradle.kts` or `debug.keystore*`. Verify with Gradle build and `./gradlew :app:testDebugUnitTest --tests "com.example.*"`.
