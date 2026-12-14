import type { VercelRequest, VercelResponse } from '@vercel/node';
import { getSql } from '../lib/db.js';
import { checkRateLimit, clampString, getClientIp } from '../lib/security.js';

export default async function handler(req: VercelRequest, res: VercelResponse) {
  if (req.method !== 'GET') {
    return res.status(405).json({ error: 'Method not allowed' });
  }

  const ip = getClientIp(req);
  const rl = await checkRateLimit(`markets:${ip}`, 60, 60);
  if (!rl.allowed) {
    return res.status(429).json({ error: 'Rate limit exceeded' });
  }

  const sql = getSql();
  const countryFilter = clampString(req.query.country, 80, '');
  const categoryFilter = clampString(req.query.category, 40, '');
  const refresh = req.query.refresh === '1';

  const providerRows = await sql`SELECT enabled, last_sync_at, last_status FROM data_providers WHERE provider_key = 'wfp_market_feed' LIMIT 1`.catch(() => []);
  const providerEnabled = providerRows.length === 0 || providerRows[0]?.enabled !== false;

  let liveFeedNote = 'Showing stored verified & community-submitted market records.';
  let liveFeedReachable = false;

  if (refresh && providerEnabled) {
    // Attempt live public World Bank / HDX food-price metadata reachability check; never fabricate prices if unavailable.
    try {
      const wbResp = await fetch(
        'https://api.worldbank.org/v2/country/KEN/indicator/FP.CPI.TOTL.ZG?format=json&per_page=1',
        { signal: AbortSignal.timeout(5000) }
      );
      if (wbResp.ok) {
        liveFeedReachable = true;
        liveFeedNote = 'Public World Bank economic index reachable; commodity market rows remain separated by verification_status.';
        await sql`
          UPDATE data_providers SET last_sync_at = NOW(), last_status = 'ok', updated_at = NOW()
          WHERE provider_key = 'wfp_market_feed'
        `.catch(() => undefined);
      } else {
        liveFeedNote = `External market API returned HTTP ${wbResp.status}; no prices were fabricated.`;
      }
    } catch {
      liveFeedNote = 'External market provider currently unreachable; displaying existing verified & user-submitted entries only.';
      await sql`
        UPDATE data_providers SET last_status = 'unreachable', updated_at = NOW()
        WHERE provider_key = 'wfp_market_feed'
      `.catch(() => undefined);
    }
  }

  const rows = await sql`
    SELECT id, commodity, category, market_location, wholesale_price, retail_price,
           currency, unit, trend, buyer_info, source_name, verification_status,
           data_provider, collection_date, created_at
    FROM market_prices
    WHERE (${countryFilter} = '' OR market_location ILIKE ${`%${countryFilter}%`})
      AND (${categoryFilter} = '' OR category = ${categoryFilter})
    ORDER BY
      CASE WHEN verification_status = 'verified_provider' THEN 0
           WHEN verification_status = 'user_submitted' THEN 1
           ELSE 2 END,
      created_at DESC
    LIMIT 100
  `;

  return res.status(200).json({
    ok: true,
    providerEnabled,
    liveFeedReachable,
    liveFeedNote,
    rows,
  });
}
