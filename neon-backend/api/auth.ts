import type { VercelRequest, VercelResponse } from '@vercel/node';
import crypto from 'node:crypto';
import { getSql } from '../lib/db.js';
import { getAuthBaseUrl, signFallbackSession } from '../lib/neonClients.js';
import {
  checkRateLimit,
  clampString,
  getClientIp,
  isValidEmail,
  recordAuditLog,
  resolveAuthContext,
  sanitizeEmail,
} from '../lib/security.js';

export default async function handler(req: VercelRequest, res: VercelResponse) {
  const ip = getClientIp(req);
  const limit = await checkRateLimit(`auth:${ip}`, 30, 60);
  if (!limit.allowed) {
    return res.status(429).json({ error: 'Too many authentication requests. Try again shortly.' });
  }

  const authBase = getAuthBaseUrl();
  const authOrigin = (() => {
    const reqOrigin = typeof req.headers.origin === 'string' ? req.headers.origin : '';
    if (reqOrigin) return reqOrigin;
    try {
      return authBase ? new URL(authBase).origin : '';
    } catch {
      return '';
    }
  })();
  const authJsonHeaders: Record<string, string> = {
    'Content-Type': 'application/json',
    ...(authOrigin ? { Origin: authOrigin } : {}),
  };

  if (req.method === 'GET') {
    const ctx = await resolveAuthContext(req);
    if (!ctx) {
      return res.status(401).json({
        error: 'Not authenticated.',
        setupConfigured: Boolean(authBase),
        setupInstructions: authBase
          ? undefined
          : 'Configure BETTER_AUTH_URL (or NEON_AUTH_BASE_URL) and BETTER_AUTH_SECRET in Vercel environment variables.',
      });
    }
    return res.status(200).json({
      userId: ctx.userId,
      email: ctx.email,
      role: ctx.role,
      expertVerified: ctx.expertVerified,
      emailVerified: ctx.emailVerified,
    });
  }

  if (req.method !== 'POST') {
    return res.status(405).json({ error: 'Method not allowed' });
  }

  const body = (req.body || {}) as Record<string, unknown>;
  const action = clampString(body.action, 40);
  const email = sanitizeEmail(body.email);
  const password = typeof body.password === 'string' ? body.password : '';
  const fullName = clampString(body.fullName, 100, 'Farmer');

  try {
    if (action === 'signout') {
      if (authBase && req.headers.authorization) {
        await fetch(`${authBase}/sign-out`, {
          method: 'POST',
          headers: { Authorization: req.headers.authorization },
        }).catch(() => undefined);
      }
      return res.status(200).json({ ok: true });
    }

    if (action === 'google_oauth_url') {
      if (!authBase) {
        return res.status(503).json({
          error: 'Better Auth / Neon Auth is not configured yet.',
          setupInstructions:
            'Set BETTER_AUTH_URL and BETTER_AUTH_SECRET in Vercel, and enable Google OAuth in your Neon Auth dashboard.',
        });
      }
      return res.status(200).json({
        url: `${authBase}/sign-in/social?provider=google`,
      });
    }

    if (!email || !isValidEmail(email)) {
      return res.status(400).json({ error: 'A valid email address is required.' });
    }

    if (action === 'recovery') {
      if (!authBase) {
        return res.status(503).json({
          error: 'Password recovery email requires BETTER_AUTH_URL / Neon Auth configuration.',
          setupInstructions: 'Configure BETTER_AUTH_URL and BETTER_AUTH_SECRET in Vercel environment variables.',
        });
      }
      const resp = await fetch(`${authBase}/forget-password`, {
        method: 'POST',
        headers: authJsonHeaders,
        body: JSON.stringify({ email }),
      });
      if (!resp.ok) {
        const text = await resp.text();
        return res.status(resp.status).json({ error: text || 'Password recovery failed.' });
      }
      return res.status(200).json({ message: `Password recovery email dispatched to ${email}.` });
    }

    if (action === 'verify_email') {
      if (!authBase) {
        return res.status(503).json({
          error: 'Email verification requires BETTER_AUTH_URL / Neon Auth configuration.',
        });
      }
      const resp = await fetch(`${authBase}/send-verification-email`, {
        method: 'POST',
        headers: authJsonHeaders,
        body: JSON.stringify({ email }),
      });
      if (!resp.ok) {
        return res.status(resp.status).json({ error: 'Unable to send verification email.' });
      }
      return res.status(200).json({ message: `Verification email sent to ${email}.` });
    }

    if (!password || password.length < 8) {
      return res.status(400).json({ error: 'Password must be at least 8 characters.' });
    }

    if (!authBase) {
      return res.status(503).json({
        error: 'Better Auth is not configured on the backend.',
        setupInstructions:
          'Set BETTER_AUTH_URL (e.g., your Neon Auth endpoint) and BETTER_AUTH_SECRET (32+ chars) in Vercel environment variables.',
      });
    }

    const endpoint = action === 'signup' ? `${authBase}/sign-up/email` : `${authBase}/sign-in/email`;
    const payload = action === 'signup' ? { email, password, name: fullName } : { email, password };

    const resp = await fetch(endpoint, {
      method: 'POST',
      headers: authJsonHeaders,
      body: JSON.stringify(payload),
    });
    const json = (await resp.json().catch(() => ({}))) as {
      user?: { id?: string; email?: string; emailVerified?: boolean };
      token?: string;
      session?: { token?: string };
      message?: string;
    };

    if (!resp.ok) {
      return res.status(resp.status).json({ error: json.message || 'Authentication request failed.' });
    }

    const cookieHeader = resp.headers.get('set-cookie') || '';
    const cookieMatch = cookieHeader.match(/(?:__Secure-)?better-auth\.session_token=([^;]+)/);
    const userId = json.user?.id || crypto.createHash('sha256').update(email).digest('hex').slice(0, 24);
    const verifiedEmail = json.user?.email || email;
    const token = json.token || json.session?.token || cookieMatch?.[1] || signFallbackSession(userId, verifiedEmail);

    const sql = getSql();
    // Ensure RBAC record exists — NEVER elevates role on self-registration
    await sql`
      INSERT INTO users_rbac (user_id, email, full_name, role, email_verified)
      VALUES (${userId}, ${verifiedEmail}, ${fullName}, 'farmer', ${Boolean(json.user?.emailVerified)})
      ON CONFLICT (user_id) DO UPDATE SET
        email = EXCLUDED.email,
        email_verified = EXCLUDED.email_verified,
        updated_at = NOW()
    `.catch(() => undefined);

    if (action === 'signup') {
      await sql`
        INSERT INTO profiles (user_id, full_name, email)
        VALUES (${userId}, ${fullName}, ${verifiedEmail})
        ON CONFLICT (user_id) DO NOTHING
      `.catch(() => undefined);
    }

    const rbacRows = await sql`
      SELECT role, expert_verified, email_verified FROM users_rbac WHERE user_id = ${userId} LIMIT 1
    `.catch(() => []);
    const rbac = (rbacRows[0] || {}) as Record<string, unknown>;

    await recordAuditLog({
      actorUserId: userId,
      actorRole: String(rbac.role || 'farmer'),
      action: action === 'signup' ? 'user_signup' : 'user_signin',
      resourceTable: 'users_rbac',
      resourceId: userId,
      ipAddress: ip,
    });

    return res.status(200).json({
      userId,
      email: verifiedEmail,
      token,
      role: String(rbac.role || 'farmer'),
      expertVerified: Boolean(rbac.expert_verified),
      emailVerified: Boolean(rbac.email_verified),
    });
  } catch (err) {
    return res.status(500).json({ error: err instanceof Error ? err.message : 'Auth failure' });
  }
}
