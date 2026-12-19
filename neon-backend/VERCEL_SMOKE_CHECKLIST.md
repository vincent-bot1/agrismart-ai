# AgriSmart AI — Neon Backend & Vercel Smoke Checklist

## 1. Vercel Project Settings
- **Root Directory**: `neon-backend`
- **Framework Preset**: `Other`
- **Build Command**: `npm run build`
- **Node.js Version**: `22.x`
- **Cron Plan**: Single daily Hobby-compatible cron `"0 5 * * *"` targeting `/api/cron?job=all` (configured in `vercel.json`).

## 2. Local TypeScript & Build Check
```bash
cd neon-backend
npm install
npm run build
```

## 3. Production Smoke Tests (Replace `<BASE_URL>` and `<TOKEN>`)
```bash
BASE_URL="https://agrismart-ai-three.vercel.app"

# 1. Landing page returns HTTP 200 (no 404 NOT_FOUND)
curl -fsS -o /dev/null -w "GET / => %{http_code}\n" "$BASE_URL/"

# 2. Health check
curl -fsS "$BASE_URL/api/health" | head -c 300; echo ""

# 3. Public Academy catalog
curl -fsS "$BASE_URL/api/academy?scope=home" | head -c 300; echo ""

# 4. Public Marketplace browse
curl -fsS "$BASE_URL/api/marketplace?scope=home" | head -c 300; echo ""

# 5. Authenticated Farm Management & Offline Sync replay check (requires bearer token)
curl -fsS -H "Authorization: Bearer $TOKEN" "$BASE_URL/api/data?table=profiles" | head -c 300; echo ""

# 6. Manual daily cron dry trigger (requires CRON_SECRET if configured)
curl -fsS -H "Authorization: Bearer $CRON_SECRET" "$BASE_URL/api/cron?job=all" | head -c 300; echo ""
```

## 4. Neon Functions & Migration 008 Check (`fancy-recipe-13321783` / `main`)
```bash
cd neon-backend
npx neon@latest link --project-id fancy-recipe-13321783 --branch-id br-polished-wind-aqqwfh34
psql "$DATABASE_URL_UNPOOLED" -f migrations/008_neon_functions_metadata.sql
npx neon@latest deploy --env .env.local
```

## 5. Android App Pointing to Vercel
Set `NEON_API_BASE_URL=https://agrismart-ai-three.vercel.app` in **AI Studio Secrets panel**, then rebuild.
