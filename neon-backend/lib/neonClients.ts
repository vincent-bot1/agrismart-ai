import { neon } from '@neondatabase/serverless';
import { S3Client } from '@aws-sdk/client-s3';
import crypto from 'node:crypto';

export function getSql() {
  const url = process.env.DATABASE_URL || process.env.POSTGRES_URL;
  if (!url) {
    throw new Error('DATABASE_URL or POSTGRES_URL is not configured. Run `neon deploy` or connect Vercel Neon.');
  }
  return neon(url);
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

export function getAiGatewayConfig() {
  return {
    baseUrl: (process.env.NEON_AI_GATEWAY_BASE_URL || 'https://ai-gateway.neon.tech/v1').replace(/\/$/, ''),
    token: process.env.NEON_AI_GATEWAY_TOKEN || '',
  };
}

export function getAuthBaseUrl(): string {
  return (process.env.NEON_AUTH_BASE_URL || process.env.NEON_AUTH_URL || '').replace(/\/$/, '');
}

export function signFallbackSession(userId: string, email: string): string {
  const secret = process.env.NEON_AUTH_COOKIE_SECRET || process.env.NEON_AUTH_SECRET || process.env.DATABASE_URL || process.env.POSTGRES_URL || 'agrismart-dev-secret';
  const payload = Buffer.from(JSON.stringify({ userId, email, iat: Date.now() })).toString('base64url');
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
    const secret = process.env.NEON_AUTH_COOKIE_SECRET || process.env.NEON_AUTH_SECRET || process.env.DATABASE_URL || process.env.POSTGRES_URL || 'agrismart-dev-secret';
    const expected = crypto.createHmac('sha256', secret).update(payload).digest('base64url');
    if (sig === expected) {
      try {
        const parsed = JSON.parse(Buffer.from(payload, 'base64url').toString('utf8'));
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
