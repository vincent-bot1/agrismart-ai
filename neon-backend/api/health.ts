import type { VercelRequest, VercelResponse } from '@vercel/node';
import { checkDatabaseHealth } from '../lib/db.js';
import { getAiProviderConfig, getAuthBaseUrl } from '../lib/neonClients.js';

export default async function handler(_req: VercelRequest, res: VercelResponse) {
  const dbHealth = await checkDatabaseHealth();
  const ai = getAiProviderConfig();
  const authUrl = getAuthBaseUrl();

  const status = dbHealth.connected ? 200 : 503;
  return res.status(status).json({
    ok: dbHealth.connected,
    projectId: 'fancy-recipe-13321783',
    branch: 'main',
    branchId: 'br-polished-wind-aqqwfh34',
    environment: dbHealth.environment,
    services: {
      postgres: {
        connected: dbHealth.connected,
        latencyMs: dbHealth.latencyMs,
        pooledConfigured: dbHealth.pooledConfigured,
        unpooledConfigured: dbHealth.unpooledConfigured,
        serverTime: dbHealth.serverTime,
        error: dbHealth.error,
      },
      auth: {
        configured: Boolean(authUrl),
        betterAuthSecretConfigured: Boolean(process.env.BETTER_AUTH_SECRET || process.env.NEON_AUTH_COOKIE_SECRET),
        googleOAuthConfigured: Boolean(process.env.GOOGLE_CLIENT_ID && process.env.GOOGLE_CLIENT_SECRET),
      },
      ai: {
        geminiDirectConfigured: Boolean(ai.geminiApiKey),
        neonGatewayConfigured: Boolean(ai.gatewayToken),
      },
      objectStorage: {
        configured: Boolean(process.env.AWS_ENDPOINT_URL_S3 && process.env.AWS_ACCESS_KEY_ID),
      },
      cron: {
        configured: Boolean(process.env.CRON_SECRET),
      },
      realtime: { enabled: true },
    },
  });
}
