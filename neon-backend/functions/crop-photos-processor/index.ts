import { neon } from '@neondatabase/serverless';
import { isStorageObjectCreatedTriggerInvocation, parseTriggerDelivery } from '@neon/functions/triggers';

/**
 * Neon Function: crop-photos-processor
 * Trigger: storage_object_created (bucket: "crop-photos")
 *
 * Authenticates incoming Object Storage upload notifications with
 * `parseTriggerDelivery`, validates file extension and path safety, and
 * records processing status in `stored_files` (migration 008).
 */

const ALLOWED_EXTENSIONS = new Set(['.jpg', '.jpeg', '.png', '.webp', '.pdf']);

function json(body: Record<string, unknown>, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

function getExtension(objectKey: string): string {
  const idx = objectKey.lastIndexOf('.');
  if (idx < 0) return '';
  return objectKey.slice(idx).toLowerCase();
}

function inferMimeType(ext: string): string {
  switch (ext) {
    case '.jpg':
    case '.jpeg':
      return 'image/jpeg';
    case '.png':
      return 'image/png';
    case '.webp':
      return 'image/webp';
    case '.pdf':
      return 'application/pdf';
    default:
      return 'application/octet-stream';
  }
}

export default {
  async fetch(request: Request): Promise<Response> {
    if (request.method === 'GET') {
      return json({
        ok: true,
        function: 'crop-photos-processor',
        bucket: 'crop-photos',
        allowedExtensions: Array.from(ALLOWED_EXTENSIONS),
      });
    }

    if (request.method !== 'POST') {
      return json({ ok: false, error: 'Method not allowed' }, 405);
    }

    const parsed = await parseTriggerDelivery(request);
    if (!parsed.ok) {
      return json({ ok: false, error: `Invalid trigger delivery (${parsed.error}).` }, 401);
    }
    if (!isStorageObjectCreatedTriggerInvocation(parsed.invocation)) {
      return json({ ok: false, error: `Unsupported trigger type: ${parsed.invocation.type}` }, 400);
    }

    const { bucketName: bucket, objectKey } = parsed.invocation.data;
    if (!objectKey) {
      return json({ ok: false, error: 'Missing objectKey in trigger payload.' }, 400);
    }

    const issues: string[] = [];
    if (objectKey.includes('..') || objectKey.startsWith('/') || objectKey.includes('\\')) {
      issues.push('unsafe_object_path');
    }
    const ext = getExtension(objectKey);
    if (!ALLOWED_EXTENSIONS.has(ext)) {
      issues.push(`disallowed_extension:${ext || 'none'}`);
    }

    const processingStatus = issues.length === 0 ? 'validated' : 'flagged';
    const processingNotes = issues.length === 0 ? 'ok' : issues.join(', ');
    const mimeType = inferMimeType(ext);

    const dbUrl = process.env.DATABASE_URL || '';
    if (!dbUrl) {
      return json({ ok: false, error: 'DATABASE_URL is not configured.' }, 500);
    }

    const sql = neon(dbUrl);
    const updated = (await sql`
      UPDATE stored_files
      SET processing_status = ${processingStatus},
          processing_notes = ${processingNotes},
          processed_at = NOW(),
          mime_type = CASE WHEN COALESCE(mime_type, '') = '' THEN ${mimeType} ELSE mime_type END
      WHERE bucket = ${bucket}
        AND object_key = ${objectKey}
        AND deleted_at IS NULL
      RETURNING id
    `) as Array<{ id: string }>;

    if (updated.length === 0) {
      // Infer owner from canonical `<userId>/...` key prefix if uploaded outside /api/storage
      const ownerPrefix = objectKey.includes('/') ? objectKey.split('/')[0] : 'system';
      await sql`
        INSERT INTO stored_files (
          user_id, bucket, object_key, file_category, mime_type, size_bytes,
          processing_status, processing_notes, processed_at
        )
        VALUES (
          ${ownerPrefix.slice(0, 120) || 'system'},
          ${bucket},
          ${objectKey},
          'crop_photo',
          ${mimeType},
          0,
          ${processingStatus},
          ${processingNotes},
          NOW()
        )
      `;
    }

    return json({
      ok: true,
      invocationId: parsed.invocation.invocationId,
      bucket,
      objectKey,
      processingStatus,
      processingNotes,
      updatedExisting: updated.length > 0,
    });
  },
};
