import type { VercelRequest, VercelResponse } from '@vercel/node';
import { getAiGatewayConfig, getAuthBaseUrl, getSql } from '../lib/neonClients.js';

export default async function handler(_req: VercelRequest, res: VercelResponse) {
  try {
    const sql = getSql();
    const rows = await sql`SELECT NOW() AS server_time`;
    const ai = getAiGatewayConfig();
    const authUrl = getAuthBaseUrl();

    return res.status(200).json({
      ok: true,
      projectId: 'bold-night-95911139',
      branch: 'production',
      services: {
        postgres: { connected: true, serverTime: rows[0]?.server_time },
        auth: { configured: Boolean(authUrl) },
        aiGateway: { configured: Boolean(ai.token), baseUrl: ai.baseUrl },
        objectStorage: { configured: Boolean(process.env.AWS_ENDPOINT_URL_S3 && process.env.AWS_ACCESS_KEY_ID) },
        realtime: { enabled: true },
      },
    });
  } catch (err) {
    return res.status(500).json({
      ok: false,
      error: err instanceof Error ? err.message : 'Neon health check failed',
    });
  }
}
