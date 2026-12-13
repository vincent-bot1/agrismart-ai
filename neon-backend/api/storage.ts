import type { VercelRequest, VercelResponse } from '@vercel/node';
import { GetObjectCommand, PutObjectCommand } from '@aws-sdk/client-s3';
import { getSignedUrl } from '@aws-sdk/s3-request-presigner';
import { getS3Client, resolveAuthSession } from '../lib/neonClients.js';

export default async function handler(req: VercelRequest, res: VercelResponse) {
  const session = await resolveAuthSession(req.headers.authorization);
  if (!session) {
    return res.status(401).json({ error: 'Authentication required' });
  }

  const bucket = String((req.query.bucket || req.body?.bucket || 'crop-photos'));
  const s3 = getS3Client();

  if (req.method === 'POST') {
    const { fileName, contentType } = (req.body || {}) as { fileName?: string; contentType?: string };
    const safeName = (fileName || `photo-${Date.now()}.jpg`).replace(/[^a-zA-Z0-9._-]/g, '_');
    const key = `${session.userId}/${Date.now()}-${safeName}`;
    const cmd = new PutObjectCommand({
      Bucket: bucket,
      Key: key,
      ContentType: contentType || 'image/jpeg',
    });
    const uploadUrl = await getSignedUrl(s3, cmd, { expiresIn: 300 });
    return res.status(200).json({ bucket, key, uploadUrl });
  }

  if (req.method === 'GET') {
    const key = String(req.query.key || '');
    if (!key) return res.status(400).json({ error: 'Missing object key' });
    const cmd = new GetObjectCommand({ Bucket: bucket, Key: key });
    const downloadUrl = await getSignedUrl(s3, cmd, { expiresIn: 3600 });
    return res.status(200).json({ bucket, key, downloadUrl });
  }

  return res.status(405).json({ error: 'Method not allowed' });
}
