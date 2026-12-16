import type { VercelRequest, VercelResponse } from '@vercel/node';
import { getSql } from '../lib/db.js';
import { getAiProviderConfig } from '../lib/neonClients.js';
import {
  checkRateLimit,
  clampString,
  getClientIp,
  recordAuditLog,
  resolveAuthContext,
  toPositiveNumber,
} from '../lib/security.js';

const VALID_INQUIRY_STATUSES = new Set(['New', 'Responded', 'Negotiating', 'Accepted', 'Completed', 'Cancelled']);
const VALID_ORDER_STATUSES = new Set([
  'Inquiry',
  'Offer submitted',
  'Agreement reached',
  'Processing',
  'Ready for collection',
  'In transit',
  'Completed',
  'Cancelled',
]);

async function createMarketplaceNotification(params: {
  userId: string;
  category: string;
  title: string;
  message: string;
  targetType: string;
  targetId: string;
  dedupeKey: string;
}) {
  const sql = getSql();
  await sql`
    INSERT INTO marketplace_notifications (user_id, category, title, message, target_type, target_id, dedupe_key)
    VALUES (
      ${params.userId}, ${params.category}, ${params.title}, ${params.message},
      ${params.targetType}, ${params.targetId}, ${params.dedupeKey}
    )
    ON CONFLICT (user_id, dedupe_key) DO NOTHING
  `.catch(() => undefined);

  await sql`
    INSERT INTO notifications (user_id, category, title, message, dedupe_key, channel, delivery_status, sent_at)
    VALUES (
      ${params.userId}, ${params.category}, ${params.title}, ${params.message},
      ${params.dedupeKey}, 'in_app', 'sent', NOW()
    )
    ON CONFLICT (user_id, dedupe_key) DO NOTHING
  `.catch(() => undefined);
}

async function runGeminiMarketplaceAssist(task: string, contextText: string): Promise<string | null> {
  const { geminiApiKey, gatewayBaseUrl, gatewayToken } = getAiProviderConfig();
  if (!geminiApiKey && !gatewayToken) return null;

  const systemPrompt =
    'You are the AgriSmart Marketplace Assistant. Help farmers, buyers, and suppliers write clear produce descriptions, organize listings, explain common grading terminology, compare provided listings, summarize buyer requirements, prepare buyer questions, explain market price notes, and identify incomplete listing fields. ' +
    'CRITICAL RULES: Never invent buyer demand, product availability, market prices, or supplier credentials. Always state clearly when data is missing. Do not claim any product is certified unless provided.';
  const userPrompt = `Task: ${task}\n\nUser-supplied marketplace context:\n${contextText}`;

  try {
    if (geminiApiKey) {
      const resp = await fetch(
        `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(geminiApiKey)}`,
        {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            systemInstruction: { parts: [{ text: systemPrompt }] },
            contents: [{ role: 'user', parts: [{ text: userPrompt }] }],
            generationConfig: { temperature: 0.25, maxOutputTokens: 900 },
          }),
        }
      );
      if (!resp.ok) return null;
      const data = (await resp.json()) as {
        candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
      };
      return data.candidates?.[0]?.content?.parts?.map((p) => p.text || '').join('').trim() || null;
    }

    const resp = await fetch(`${gatewayBaseUrl}/chat/completions`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${gatewayToken}` },
      body: JSON.stringify({
        model: 'google/gemini-2.5-flash',
        temperature: 0.25,
        messages: [
          { role: 'system', content: systemPrompt },
          { role: 'user', content: userPrompt },
        ],
      }),
    });
    if (!resp.ok) return null;
    const data = (await resp.json()) as { choices?: Array<{ message?: { content?: string } }> };
    return data.choices?.[0]?.message?.content?.trim() || null;
  } catch {
    return null;
  }
}

export default async function handler(req: VercelRequest, res: VercelResponse) {
  const auth = await resolveAuthContext(req);
  if (!auth) return res.status(401).json({ error: 'Authentication required' });

  const ip = getClientIp(req);
  const rl = await checkRateLimit(`mkt_comm:${auth.userId}`, 60, 60);
  if (!rl.allowed) return res.status(429).json({ error: 'Rate limit exceeded.' });

  const sql = getSql();

  if (req.method === 'GET') {
    const [inquiries, orders, notifications] = await Promise.all([
      sql`
        SELECT i.*,
          COALESCE((SELECT json_agg(m ORDER BY m.created_at ASC) FROM marketplace_messages m WHERE m.inquiry_id = i.id), '[]'::json) AS messages,
          COALESCE((SELECT json_agg(o ORDER BY o.created_at DESC) FROM marketplace_offers o WHERE o.inquiry_id = i.id), '[]'::json) AS offers
        FROM marketplace_inquiries i
        WHERE i.sender_id = ${auth.userId} OR i.recipient_id = ${auth.userId}
        ORDER BY i.updated_at DESC
        LIMIT 60
      `,
      sql`
        SELECT o.*,
          COALESCE((SELECT json_agg(ev ORDER BY ev.created_at ASC) FROM marketplace_order_events ev WHERE ev.order_id = o.id), '[]'::json) AS events
        FROM marketplace_orders o
        WHERE o.buyer_id = ${auth.userId} OR o.seller_id = ${auth.userId}
        ORDER BY o.updated_at DESC
        LIMIT 60
      `,
      sql`
        SELECT id, category, title, message, target_type, target_id, is_read, created_at
        FROM marketplace_notifications
        WHERE user_id = ${auth.userId}
        ORDER BY created_at DESC
        LIMIT 40
      `,
    ]);
    return res.status(200).json({ ok: true, inquiries, orders, notifications });
  }

  const body = (req.body || {}) as Record<string, unknown>;
  const action = clampString(body.action, 50);

  if (req.method === 'POST') {
    if (action === 'create_inquiry') {
      const recipientId = clampString(body.recipientId, 120);
      const subject = clampString(body.subject, 160);
      const messageText = clampString(body.messageText, 1000);
      if (!recipientId || !subject || !messageText) {
        return res.status(400).json({ error: 'recipientId, subject, and messageText are required.' });
      }
      if (recipientId === auth.userId) {
        return res.status(400).json({ error: 'Cannot send a marketplace inquiry to yourself.' });
      }

      const inqRows = await sql`
        INSERT INTO marketplace_inquiries (
          listing_id, requirement_id, sender_id, recipient_id, sender_name, recipient_name, subject, status
        ) VALUES (
          ${body.listingId ? clampString(body.listingId, 64) : null}::uuid,
          ${body.requirementId ? clampString(body.requirementId, 64) : null}::uuid,
          ${auth.userId}, ${recipientId},
          ${clampString(body.senderName, 100, 'Member')}, ${clampString(body.recipientName, 100, 'Member')},
          ${subject}, ${body.proposedUnitPrice !== undefined ? 'Negotiating' : 'New'}
        )
        RETURNING *
      `;
      const inquiry = inqRows[0] as Record<string, unknown>;
      const inquiryId = String(inquiry.id);

      await sql`
        INSERT INTO marketplace_messages (inquiry_id, sender_id, sender_name, message_text, shared_contact_info)
        VALUES (${inquiryId}::uuid, ${auth.userId}, ${clampString(body.senderName, 100, 'Member')}, ${messageText}, ${clampString(body.sharedContactInfo, 120)})
      `;

      if (body.proposedUnitPrice !== undefined && body.proposedQuantity !== undefined) {
        await sql`
          INSERT INTO marketplace_offers (inquiry_id, proposer_id, proposed_quantity, unit, proposed_unit_price, currency, delivery_terms)
          VALUES (
            ${inquiryId}::uuid, ${auth.userId},
            ${toPositiveNumber(body.proposedQuantity, 1)}, ${clampString(body.unit, 30, 'kg')},
            ${toPositiveNumber(body.proposedUnitPrice, 0)}, ${clampString(body.currency, 10, 'KES')},
            ${clampString(body.deliveryTerms, 180)}
          )
        `;
      }

      await createMarketplaceNotification({
        userId: recipientId,
        category: body.proposedUnitPrice !== undefined ? 'marketplace_offer' : 'marketplace_inquiry',
        title: body.proposedUnitPrice !== undefined ? `New Offer: ${subject}` : `New Inquiry: ${subject}`,
        message: `${clampString(body.senderName, 80, 'A member')} sent: ${messageText.slice(0, 140)}`,
        targetType: 'inquiry',
        targetId: inquiryId,
        dedupeKey: `mkt:inq:${inquiryId}`,
      });

      return res.status(201).json({ ok: true, inquiry });
    }

    if (action === 'send_message' || action === 'submit_offer') {
      const inquiryId = clampString(body.inquiryId, 64);
      if (!inquiryId) return res.status(400).json({ error: 'inquiryId required.' });
      const rows = await sql`
        SELECT id, sender_id, recipient_id, subject FROM marketplace_inquiries
        WHERE id = ${inquiryId}::uuid AND (sender_id = ${auth.userId} OR recipient_id = ${auth.userId})
        LIMIT 1
      `;
      if (rows.length === 0) return res.status(403).json({ error: 'Forbidden: not a participant in this inquiry.' });
      const inq = rows[0] as Record<string, unknown>;
      const counterpartyId = String(inq.sender_id) === auth.userId ? String(inq.recipient_id) : String(inq.sender_id);

      if (action === 'send_message') {
        const messageText = clampString(body.messageText, 1000);
        if (!messageText) return res.status(400).json({ error: 'messageText required.' });
        await sql`
          INSERT INTO marketplace_messages (inquiry_id, sender_id, sender_name, message_text, shared_contact_info)
          VALUES (${inquiryId}::uuid, ${auth.userId}, ${clampString(body.senderName, 100, 'Member')}, ${messageText}, ${clampString(body.sharedContactInfo, 120)})
        `;
        await sql`
          UPDATE marketplace_inquiries SET status = CASE WHEN status = 'New' THEN 'Responded' ELSE status END, updated_at = NOW()
          WHERE id = ${inquiryId}::uuid
        `;
        await createMarketplaceNotification({
          userId: counterpartyId,
          category: 'marketplace_message',
          title: `Reply on: ${String(inq.subject || 'Inquiry')}`,
          message: messageText.slice(0, 140),
          targetType: 'inquiry',
          targetId: inquiryId,
          dedupeKey: `mkt:msg:${inquiryId}:${Date.now()}`,
        });
        return res.status(201).json({ ok: true });
      }

      const qty = toPositiveNumber(body.proposedQuantity, 0);
      const price = toPositiveNumber(body.proposedUnitPrice, -1);
      if (qty <= 0 || price < 0) return res.status(400).json({ error: 'Positive quantity and price required.' });
      const offerRows = await sql`
        INSERT INTO marketplace_offers (inquiry_id, proposer_id, proposed_quantity, unit, proposed_unit_price, currency, delivery_terms)
        VALUES (
          ${inquiryId}::uuid, ${auth.userId}, ${qty}, ${clampString(body.unit, 30, 'kg')},
          ${price}, ${clampString(body.currency, 10, 'KES')}, ${clampString(body.deliveryTerms, 180)}
        )
        RETURNING *
      `;
      await sql`UPDATE marketplace_inquiries SET status = 'Negotiating', updated_at = NOW() WHERE id = ${inquiryId}::uuid`;
      await createMarketplaceNotification({
        userId: counterpartyId,
        category: 'marketplace_offer',
        title: `New Offer on ${String(inq.subject || 'Inquiry')}`,
        message: `Proposed ${qty} ${clampString(body.unit, 20, 'kg')} @ ${clampString(body.currency, 8, 'KES')} ${price}`,
        targetType: 'inquiry',
        targetId: inquiryId,
        dedupeKey: `mkt:offer:${String((offerRows[0] as Record<string, unknown>).id)}`,
      });
      return res.status(201).json({ ok: true, offer: offerRows[0] });
    }

    if (action === 'update_inquiry_status') {
      const inquiryId = clampString(body.inquiryId, 64);
      const status = clampString(body.status, 30);
      if (!inquiryId || !VALID_INQUIRY_STATUSES.has(status)) {
        return res.status(400).json({ error: 'Valid inquiryId and status required.' });
      }
      const upd = await sql`
        UPDATE marketplace_inquiries SET status = ${status}, updated_at = NOW()
        WHERE id = ${inquiryId}::uuid AND (sender_id = ${auth.userId} OR recipient_id = ${auth.userId})
        RETURNING id
      `;
      if (upd.length === 0) return res.status(403).json({ error: 'Forbidden or not found.' });
      return res.status(200).json({ ok: true, status });
    }

    if (action === 'create_order') {
      const buyerId = clampString(body.buyerId, 120, auth.userId);
      const sellerId = clampString(body.sellerId, 120);
      const productTitle = clampString(body.productTitle, 140);
      const qty = toPositiveNumber(body.quantity, 0);
      const unitPrice = toPositiveNumber(body.agreedUnitPrice, -1);
      if (!sellerId || !productTitle || qty <= 0 || unitPrice < 0) {
        return res.status(400).json({ error: 'sellerId, productTitle, positive quantity, and price required.' });
      }
      if (buyerId !== auth.userId && sellerId !== auth.userId) {
        return res.status(403).json({ error: 'Forbidden: you must be buyer or seller on the order.' });
      }
      const total = qty * unitPrice;
      const initialStatus = VALID_ORDER_STATUSES.has(String(body.orderStatus || '')) ? String(body.orderStatus) : 'Agreement reached';
      // Never claim payment is confirmed unless a real payment webhook confirms it.
      const orderRows = await sql`
        INSERT INTO marketplace_orders (
          buyer_id, seller_id, buyer_name, seller_name, listing_id, inquiry_id,
          product_title, quantity, unit, agreed_unit_price, currency, total_amount,
          delivery_arrangement, order_status, payment_status, notes
        ) VALUES (
          ${buyerId}, ${sellerId}, ${clampString(body.buyerName, 100, 'Buyer')}, ${clampString(body.sellerName, 100, 'Seller')},
          ${body.listingId ? clampString(body.listingId, 64) : null}::uuid,
          ${body.inquiryId ? clampString(body.inquiryId, 64) : null}::uuid,
          ${productTitle}, ${qty}, ${clampString(body.unit, 30, 'kg')}, ${unitPrice},
          ${clampString(body.currency, 10, 'KES')}, ${total},
          ${clampString(body.deliveryArrangement, 180, 'Agreed directly between parties')},
          ${initialStatus}, 'unverified_manual_record', ${clampString(body.notes, 600)}
        )
        RETURNING *
      `;
      const order = orderRows[0] as Record<string, unknown>;
      const orderId = String(order.id);
      await sql`
        INSERT INTO marketplace_order_events (order_id, actor_user_id, order_status, note)
        VALUES (${orderId}::uuid, ${auth.userId}, ${initialStatus}, 'Transaction recorded by participant (payment unverified/off-platform)')
      `;
      const counterpartyId = buyerId === auth.userId ? sellerId : buyerId;
      await createMarketplaceNotification({
        userId: counterpartyId,
        category: 'marketplace_order',
        title: `Order Recorded: ${productTitle}`,
        message: `${qty} ${clampString(body.unit, 20, 'kg')} recorded at status '${initialStatus}'.`,
        targetType: 'order',
        targetId: orderId,
        dedupeKey: `mkt:order:${orderId}:${initialStatus}`,
      });
      await recordAuditLog({
        actorUserId: auth.userId,
        actorRole: auth.role,
        action: 'marketplace_create_order',
        resourceTable: 'marketplace_orders',
        resourceId: orderId,
        ipAddress: ip,
      });
      return res.status(201).json({ ok: true, order });
    }

    if (action === 'update_order_status') {
      const orderId = clampString(body.orderId, 64);
      const nextStatus = clampString(body.orderStatus, 40);
      if (!orderId || !VALID_ORDER_STATUSES.has(nextStatus)) {
        return res.status(400).json({ error: 'Valid orderId and orderStatus required.' });
      }
      const existing = await sql`
        SELECT id, buyer_id, seller_id, product_title FROM marketplace_orders
        WHERE id = ${orderId}::uuid AND (buyer_id = ${auth.userId} OR seller_id = ${auth.userId})
        LIMIT 1
      `;
      if (existing.length === 0) return res.status(403).json({ error: 'Forbidden: not a participant in this order.' });
      const ord = existing[0] as Record<string, unknown>;
      await sql`UPDATE marketplace_orders SET order_status = ${nextStatus}, updated_at = NOW() WHERE id = ${orderId}::uuid`;
      await sql`
        INSERT INTO marketplace_order_events (order_id, actor_user_id, order_status, note)
        VALUES (${orderId}::uuid, ${auth.userId}, ${nextStatus}, ${clampString(body.note, 300)})
      `;
      const counterpartyId = String(ord.buyer_id) === auth.userId ? String(ord.seller_id) : String(ord.buyer_id);
      await createMarketplaceNotification({
        userId: counterpartyId,
        category: 'marketplace_order',
        title: `Order Status: ${nextStatus}`,
        message: `${String(ord.product_title || 'Order')} moved to '${nextStatus}'.`,
        targetType: 'order',
        targetId: orderId,
        dedupeKey: `mkt:order:${orderId}:${nextStatus}`,
      });
      return res.status(200).json({ ok: true, orderStatus: nextStatus });
    }

    if (action === 'ai_assist') {
      const task = clampString(body.task, 80, 'write_description');
      const contextText = clampString(body.contextText, 2500);
      if (!contextText) return res.status(400).json({ error: 'contextText is required.' });
      const aiText = await runGeminiMarketplaceAssist(task, contextText);
      const suggestion =
        aiText ||
        `AI-Generated Suggestion (Offline Assistant):\n` +
          `1. State exact crop/product, quantity, unit, harvest or availability date, and collection/delivery area.\n` +
          `2. Note observable quality traits (moisture/dryness, sorting, packaging) without unverified certification claims.\n` +
          `3. Agree written terms, inspection, and payment verification before dispatch.`;
      return res.status(200).json({
        ok: true,
        isAiSuggestion: true,
        aiSource: aiText ? 'gemini' : 'local_fallback',
        classificationLabel: 'AI-Generated Suggestion — Verify Marketplace Details Independently',
        suggestion,
      });
    }

    return res.status(400).json({ error: `Unsupported commerce action: ${action}` });
  }

  if (req.method === 'PATCH') {
    if (action === 'mark_notifications_read') {
      await sql`UPDATE marketplace_notifications SET is_read = TRUE WHERE user_id = ${auth.userId} AND is_read = FALSE`;
      return res.status(200).json({ ok: true });
    }
  }

  return res.status(405).json({ error: 'Method not allowed' });
}
