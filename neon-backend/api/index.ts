import type { VercelRequest, VercelResponse } from '@vercel/node';

export default function handler(_req: VercelRequest, res: VercelResponse) {
  return res.status(200).json({
    service: 'AgriSmart AI Neon Backend',
    status: 'ok',
    endpoints: [
      '/api/health',
      '/api/auth',
      '/api/data',
      '/api/weather',
      '/api/markets',
      '/api/ai-assistant',
      '/api/intelligence',
      '/api/crop-image-analysis',
      '/api/health-centre',
      '/api/livestock-health',
      '/api/farm-management',
      '/api/marketplace',
      '/api/marketplace-commerce',
      '/api/academy',
      '/api/academy-quiz-tutor',
      '/api/academy-admin',
      '/api/notifications',
      '/api/storage',
      '/api/realtime',
      '/api/admin',
      '/api/cron',
    ],
  });
}
