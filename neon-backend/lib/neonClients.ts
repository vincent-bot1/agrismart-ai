import { S3Client } from '@aws-sdk/client-s3';
import crypto from 'node:crypto';
import { getSql, getUnpooledSql, getDb } from './db.js';

export { getSql, getUnpooledSql, getDb };

const EPHEMERAL_FALLBACK_SECRET = crypto.randomBytes(32).toString('hex');

export function getAuthSecret(): string {
  return (
    process.env.BETTER_AUTH_SECRET ||
    process.env.NEON_AUTH_COOKIE_SECRET ||
    process.env.NEON_AUTH_SECRET ||
    EPHEMERAL_FALLBACK_SECRET
  );
}

export function getAuthBaseUrl(): string {
  return (
    process.env.NEON_AUTH_BASE_URL ||
    process.env.BETTER_AUTH_URL ||
    process.env.NEON_AUTH_URL ||
    process.env.VITE_NEON_AUTH_URL ||
    ''
  ).replace(/\/$/, '');
}

export function getS3Client(): S3Client {
  return new S3Client({
    region: process.env.AWS_REGION || 'us-east-1',
    endpoint: process.env.AWS_ENDPOINT_URL_S3,
    forcePathStyle: true,
    credentials: {
      accessKeyId: process.env.AWS_ACCESS_KEY_ID || '',
      secretAccessKey: process.env.AWS_SECRET_ACCESS_KEY || '',
    },
  });
}

export function getAiProviderConfig() {
  return {
    geminiApiKey: process.env.GEMINI_API_KEY || '',
    gatewayBaseUrl: (process.env.NEON_AI_GATEWAY_BASE_URL || 'https://ai-gateway.neon.tech/v1').replace(/\/$/, ''),
    gatewayToken: process.env.NEON_AI_GATEWAY_TOKEN || '',
  };
}

export function signFallbackSession(userId: string, email: string): string {
  const secret = getAuthSecret();
  const payload = Buffer.from(
    JSON.stringify({ userId, email, iat: Date.now(), exp: Date.now() + 7 * 86_400_000 })
  ).toString('base64url');
  const sig = crypto.createHmac('sha256', secret).update(payload).digest('base64url');
  return `${payload}.${sig}`;
}

export function verifySessionToken(authHeader?: string): { userId: string; email?: string } | null {
  if (!authHeader) return null;
  const token = authHeader.replace(/^Bearer\s+/i, '').trim();
  if (!token) return null;

  const parts = token.split('.');
  if (parts.length === 2) {
    const [payload, sig] = parts;
    const secret = getAuthSecret();
    const expected = crypto.createHmac('sha256', secret).update(payload).digest('base64url');
    const a = Buffer.from(sig);
    const b = Buffer.from(expected);
    if (a.length === b.length && crypto.timingSafeEqual(a, b)) {
      try {
        const parsed = JSON.parse(Buffer.from(payload, 'base64url').toString('utf8'));
        if (parsed.exp && Number(parsed.exp) < Date.now()) return null;
        if (parsed.userId) return { userId: String(parsed.userId), email: parsed.email };
      } catch {
        return null;
      }
    }
  }
  return null;
}

export async function resolveAuthSession(authHeader?: string): Promise<{ userId: string; email?: string } | null> {
  const local = verifySessionToken(authHeader);
  if (local) return local;

  const authBase = getAuthBaseUrl();
  const token = authHeader?.replace(/^Bearer\s+/i, '').trim();
  if (!authBase || !token) return null;

  try {
    const resp = await fetch(`${authBase}/get-session`, {
      headers: {
        Authorization: `Bearer ${token}`,
        Cookie: `__Secure-better-auth.session_token=${token}; better-auth.session_token=${token}`,
      },
    });
    if (!resp.ok) return null;
    const data = (await resp.json()) as { user?: { id?: string; email?: string } };
    if (data?.user?.id) {
      return { userId: data.user.id, email: data.user.email };
    }
  } catch {
    return null;
  }
  return null;
}
