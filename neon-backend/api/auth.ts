import type { VercelRequest, VercelResponse } from '@vercel/node';
import crypto from 'node:crypto';
import { getAuthBaseUrl, getSql, signFallbackSession } from '../lib/neonClients.js';

export default async function handler(req: VercelRequest, res: VercelResponse) {
  if (req.method !== 'POST') {
    return res.status(405).json({ error: 'Method not allowed' });
  }

  const { action, email, password, fullName } = (req.body || {}) as {
    action?: 'signup' | 'signin' | 'recovery' | 'signout';
    email?: string;
    password?: string;
    fullName?: string;
  };

  const authBase = getAuthBaseUrl();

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

    if (!email) {
      return res.status(400).json({ error: 'Email is required.' });
    }

    if (action === 'recovery') {
      if (authBase) {
        const resp = await fetch(`${authBase}/forget-password`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ email }),
        });
        if (!resp.ok) {
          const text = await resp.text();
          return res.status(resp.status).json({ error: text || 'Password recovery failed.' });
        }
      }
      return res.status(200).json({ message: `Password recovery requested for ${email}.` });
    }

    if (!password || password.length < 8) {
      return res.status(400).json({ error: 'Password must be at least 8 characters.' });
    }

    // Use Neon Auth when NEON_AUTH_BASE_URL is provisioned
    if (authBase) {
      const endpoint = action === 'signup' ? `${authBase}/sign-up/email` : `${authBase}/sign-in/email`;
      const payload =
        action === 'signup'
          ? { email, password, name: fullName || 'Farmer' }
          : { email, password };

      const resp = await fetch(endpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload),
      });
      const json = (await resp.json().catch(() => ({}))) as {
        user?: { id?: string; email?: string };
        token?: string;
        session?: { token?: string };
        message?: string;
      };

      if (!resp.ok) {
        return res.status(resp.status).json({ error: json.message || 'Neon Auth request failed.' });
      }

      const cookieHeader = resp.headers.get('set-cookie') || '';
      const cookieMatch = cookieHeader.match(/(?:__Secure-)?better-auth\.session_token=([^;]+)/);
      const userId = json.user?.id || crypto.createHash('sha256').update(email.toLowerCase()).digest('hex').slice(0, 24);
      const token = json.token || json.session?.token || cookieMatch?.[1] || signFallbackSession(userId, email);
      if (action === 'signup') {
        const sql = getSql();
        await sql`
          INSERT INTO profiles (user_id, full_name, email)
          VALUES (${userId}, ${fullName || 'Farmer'}, ${json.user?.email || email})
          ON CONFLICT (user_id) DO NOTHING
        `.catch(() => undefined);
      }
      return res.status(200).json({ userId, email: json.user?.email || email, token });
    }

    // Postgres-backed session fallback when Neon Auth URL is not directly bound
    const sql = getSql();
    const userId = crypto.createHash('sha256').update(email.toLowerCase()).digest('hex').slice(0, 24);
    if (action === 'signup') {
      await sql`
        INSERT INTO profiles (user_id, full_name, email)
        VALUES (${userId}, ${fullName || 'Farmer'}, ${email})
        ON CONFLICT (user_id) DO NOTHING
      `;
    }
    const token = signFallbackSession(userId, email);
    return res.status(200).json({ userId, email, token });
  } catch (err) {
    return res.status(500).json({ error: err instanceof Error ? err.message : 'Auth failure' });
  }
}
