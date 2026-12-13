import type { VercelRequest, VercelResponse } from '@vercel/node';
import { getSql } from '../lib/neonClients.js';

export default async function handler(req: VercelRequest, res: VercelResponse) {
  try {
    const sinceId = Number(req.query.sinceId || 0);
    const sql = getSql();
    const events = await sql`
      SELECT id, channel, event_type, payload, created_at
      FROM realtime_events
      WHERE id > ${sinceId}
      ORDER BY id ASC
      LIMIT 50
    `;
    return res.status(200).json({ events });
  } catch (err) {
    return res.status(500).json({ error: err instanceof Error ? err.message : 'Realtime feed failed' });
  }
}
