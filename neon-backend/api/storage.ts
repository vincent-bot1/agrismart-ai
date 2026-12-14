import type { VercelRequest, VercelResponse } from '@vercel/node';
import { DeleteObjectCommand, GetObjectCommand, PutObjectCommand } from '@aws-sdk/client-s3';
import { getSignedUrl } from '@aws-sdk/s3-request-presigner';
import { getSql } from '../lib/db.js';
import { getS3Client } from '../lib/neonClients.js';
import {
  checkRateLimit,
  clampString,
  getClientIp,
  hasRole,
  recordAuditLog,
  resolveAuthContext,
  toPositiveNumber,
} from '../lib/security.js';

const ALLOWED_MIME = new Set([
  'image/jpeg',
  'image/png',
  'image/webp',
  'application/pdf',
]);

const ALLOWED_BUCKETS = new Set(['crop-photos', 'public-assets']);
const MAX_FILE_BYTES = 8 * 1024 * 1024; // 8 MB strict cap

export default async function handler(req: VercelRequest, res: VercelResponse) {
  const auth = await resolveAuthContext(req);
  if (!auth) {
    return res.status(401).json({ error: 'Authentication required' });
  }

  const ip = getClientIp(req);
  const rl = await checkRateLimit(`storage:${auth.userId}`, 40, 60);
  if (!rl.allowed) {
    return res.status(429).json({ error: 'Storage rate limit exceeded.' });
  }

  const sql = getSql();
  const s3 = getS3Client();
  const bucket = clampString(req.query.bucket || req.body?.bucket, 60, 'crop-photos');
  if (!ALLOWED_BUCKETS.has(bucket)) {
    return res.status(400).json({ error: 'Unsupported storage bucket.' });
  }

  if (req.method === 'POST') {
    const body = (req.body || {}) as Record<string, unknown>;
    const fileName = clampString(body.fileName, 120, `upload-${Date.now()}.jpg`).replace(/[^a-zA-Z0-9._-]/g, '_');
    const contentType = clampString(body.contentType, 80, 'image/jpeg').toLowerCase();
    const sizeBytes = Math.round(toPositiveNumber(body.sizeBytes, 0, MAX_FILE_BYTES + 1));
    const fileCategory = clampString(body.fileCategory, 40, 'crop_photo');

    if (!ALLOWED_MIME.has(contentType)) {
      return res.status(400).json({ error: `Unsupported file type: ${contentType}. Allowed: JPEG, PNG, WebP, PDF.` });
    }
    if (sizeBytes > MAX_FILE_BYTES) {
      return res.status(413).json({ error: 'File exceeds maximum 8 MB upload limit.' });
    }

    const key = `${auth.userId}/${fileCategory}/${Date.now()}-${fileName}`;
    const cmd = new PutObjectCommand({
      Bucket: bucket,
      Key: key,
      ContentType: contentType,
    });
    const uploadUrl = await getSignedUrl(s3, cmd, { expiresIn: 300 });

    await sql`
      INSERT INTO stored_files (user_id, bucket, object_key, file_category, mime_type, size_bytes)
      VALUES (${auth.userId}, ${bucket}, ${key}, ${fileCategory}, ${contentType}, ${sizeBytes})
    `;

    await recordAuditLog({
      actorUserId: auth.userId,
      actorRole: auth.role,
      action: 'storage_presign_upload',
      resourceTable: 'stored_files',
      resourceId: key,
      ipAddress: ip,
      metadata: { bucket, contentType, sizeBytes, fileCategory },
    });

    return res.status(200).json({ bucket, key, uploadUrl });
  }

  if (req.method === 'GET') {
    if (req.query.list === '1') {
      const files = await sql`
        SELECT id, bucket, object_key, file_category, mime_type, size_bytes, created_at
        FROM stored_files
        WHERE user_id = ${auth.userId} AND deleted_at IS NULL
        ORDER BY created_at DESC
        LIMIT 50
      `;
      const usageRows = await sql`
        SELECT COALESCE(SUM(size_bytes), 0) AS total_bytes, COUNT(*)::int AS file_count
        FROM stored_files
        WHERE user_id = ${auth.userId} AND deleted_at IS NULL
      `;
      return res.status(200).json({
        files,
        usage: usageRows[0] || { total_bytes: 0, file_count: 0 },
      });
    }

    const key = clampString(req.query.key, 260);
    if (!key) return res.status(400).json({ error: 'Missing object key' });
    // Enforce tenant isolation on private buckets
    if (bucket !== 'public-assets' && !key.startsWith(`${auth.userId}/`) && !hasRole(auth, ['administrator', 'agricultural_expert'])) {
      return res.status(403).json({ error: 'Forbidden: object belongs to another farmer.' });
    }
    const cmd = new GetObjectCommand({ Bucket: bucket, Key: key });
    const downloadUrl = await getSignedUrl(s3, cmd, { expiresIn: 3600 });
    return res.status(200).json({ bucket, key, downloadUrl });
  }

  if (req.method === 'DELETE') {
    const key = clampString(req.query.key, 260);
    if (!key) return res.status(400).json({ error: 'Missing object key' });
    if (!key.startsWith(`${auth.userId}/`) && !hasRole(auth, ['administrator'])) {
      return res.status(403).json({ error: 'Forbidden: cannot delete another user file.' });
    }
    await s3.send(new DeleteObjectCommand({ Bucket: bucket, Key: key })).catch(() => undefined);
    await sql`
      UPDATE stored_files SET deleted_at = NOW()
      WHERE object_key = ${key} AND (user_id = ${auth.userId} OR ${hasRole(auth, ['administrator'])})
    `;
    await recordAuditLog({
      actorUserId: auth.userId,
      actorRole: auth.role,
      action: 'storage_delete',
      resourceTable: 'stored_files',
      resourceId: key,
      ipAddress: ip,
    });
    return res.status(200).json({ ok: true });
  }

  return res.status(405).json({ error: 'Method not allowed' });
}
