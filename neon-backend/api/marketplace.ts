import type { VercelRequest, VercelResponse } from '@vercel/node';
import { getSql } from '../lib/db.js';
import {
  checkRateLimit,
  clampString,
  getClientIp,
  recordAuditLog,
  resolveAuthContext,
  toPositiveNumber,
} from '../lib/security.js';

const VALID_ACCOUNT_ROLES = new Set([
  'Farmer',
  'Buyer',
  'Agricultural Supplier',
  'Cooperative',
  'Distributor',
  'Retailer',
  'Food Processor',
  'Service Provider',
]);

const VALID_BUYER_CATEGORIES = new Set([
  'Wholesalers',
  'Retailers',
  'Food processors',
  'Hotels and restaurants',
  'Exporters',
  'Distributors',
  'Cooperatives',
  'Institutional buyers',
  'Individual customers',
]);

const VALID_CONTACT_PREFS = new Set([
  'In-App Inquiry Only',
  'Share Phone Upon Agreement',
  'Public Business Contact',
]);

const VALID_AVAILABILITY = new Set(['Available', 'Low Stock', 'Paused', 'Sold Out', 'Expired']);
const VALID_LISTING_TYPES = new Set(['produce', 'livestock', 'equipment', 'inputs']);

export default async function handler(req: VercelRequest, res: VercelResponse) {
  const sql = getSql();
  const ip = getClientIp(req);

  if (req.method === 'GET') {
    const rl = await checkRateLimit(`mkt_read:${ip}`, 90, 60);
    if (!rl.allowed) return res.status(429).json({ error: 'Rate limit exceeded' });

    const scope = clampString(req.query.scope, 32, 'home');
    const q = clampString(req.query.q, 80, '');
    const category = clampString(req.query.category, 80, '');
    const country = clampString(req.query.country, 80, '');
    const region = clampString(req.query.region, 80, '');
    const listingType = clampString(req.query.listingType, 30, '');
    const availability = clampString(req.query.availability, 30, '');
    const sort = clampString(req.query.sort, 30, 'newest');
    const minPrice = req.query.minPrice !== undefined ? toPositiveNumber(req.query.minPrice, 0) : null;
    const maxPrice = req.query.maxPrice !== undefined ? toPositiveNumber(req.query.maxPrice, 1_000_000_000) : null;
    const minQty = req.query.minQty !== undefined ? toPositiveNumber(req.query.minQty, 0) : null;
    const limit = Math.min(50, Math.max(1, Math.round(toPositiveNumber(req.query.limit, 24, 50))));
    const offset = Math.max(0, Math.round(toPositiveNumber(req.query.offset, 0, 5000)));

    if (scope === 'profile' || scope === 'my_listings' || scope === 'favorites') {
      const auth = await resolveAuthContext(req);
      if (!auth) return res.status(401).json({ error: 'Authentication required' });

      if (scope === 'profile') {
        const rows = await sql`
          SELECT user_id, display_name, account_role, buyer_category, organization_name, country, region,
                 preferred_currency, preferred_unit, contact_preference, public_phone, public_email,
                 share_contact_publicly, bio, verification_status, created_at, updated_at
          FROM marketplace_profiles
          WHERE user_id = ${auth.userId}
          LIMIT 1
        `;
        return res.status(200).json({ ok: true, profile: rows[0] || null });
      }

      if (scope === 'my_listings') {
        const rows = await sql`
          SELECT l.*, COALESCE(
            (SELECT json_agg(json_build_object('id', img.id, 'bucket', img.bucket, 'object_key', img.object_key))
             FROM marketplace_listing_images img WHERE img.listing_id = l.id), '[]'::json
          ) AS images
          FROM marketplace_listings l
          WHERE l.seller_id = ${auth.userId}
          ORDER BY l.updated_at DESC
          LIMIT 100
        `;
        return res.status(200).json({ ok: true, listings: rows });
      }

      const favs = await sql`
        SELECT id, target_type, target_id, created_at
        FROM marketplace_favorites
        WHERE user_id = ${auth.userId}
        ORDER BY created_at DESC
        LIMIT 100
      `;
      return res.status(200).json({ ok: true, favorites: favs });
    }

    if (scope === 'requirements') {
      const rows = await sql`
        SELECT id, buyer_id, buyer_display_name, buyer_category, product_needed, category,
               quantity_required, unit, preferred_price_min, preferred_price_max, currency,
               country, region, delivery_preference, required_delivery_date, quality_requirements,
               additional_info, status, expires_at, created_at
        FROM buyer_requirements
        WHERE status = 'Open'
          AND (${q} = '' OR product_needed ILIKE ${`%${q}%`} OR buyer_display_name ILIKE ${`%${q}%`} OR quality_requirements ILIKE ${`%${q}%`})
          AND (${category} = '' OR category = ${category})
          AND (${country} = '' OR country ILIKE ${`%${country}%`})
          AND (${region} = '' OR region ILIKE ${`%${region}%`})
        ORDER BY created_at DESC
        LIMIT ${limit} OFFSET ${offset}
      `;
      return res.status(200).json({ ok: true, requirements: rows });
    }

    if (scope === 'suppliers') {
      const suppliers = await sql`
        SELECT s.id, s.user_id, s.business_name, s.description, s.country, s.region,
               CASE WHEN mp.share_contact_publicly = TRUE THEN s.contact_info ELSE 'In-App Inquiry Only' END AS contact_info,
               s.categories_json, s.website_url, s.verification_status, s.created_at,
               COALESCE(
                 (SELECT json_agg(json_build_object(
                    'id', p.id, 'product_name', p.product_name, 'category', p.category,
                    'price', p.price, 'currency', p.currency, 'unit', p.unit,
                    'photo_object_key', p.photo_object_key, 'availability_status', p.availability_status
                  )) FROM supplier_products p WHERE p.supplier_id = s.id),
                 '[]'::json
               ) AS products
        FROM supplier_profiles s
        LEFT JOIN marketplace_profiles mp ON mp.user_id = s.user_id
        WHERE s.verification_status <> 'Suspended'
          AND (${q} = '' OR s.business_name ILIKE ${`%${q}%`} OR s.description ILIKE ${`%${q}%`})
          AND (${country} = '' OR s.country ILIKE ${`%${country}%`})
          AND (${region} = '' OR s.region ILIKE ${`%${region}%`})
          AND (${category} = '' OR s.categories_json @> ${JSON.stringify([category])}::jsonb)
        ORDER BY CASE WHEN s.verification_status = 'Verified' THEN 0 ELSE 1 END, s.created_at DESC
        LIMIT ${limit} OFFSET ${offset}
      `;
      return res.status(200).json({ ok: true, suppliers });
    }

    if (scope === 'reviews') {
      const targetUserId = clampString(req.query.targetUserId, 120);
      const rows = await sql`
        SELECT id, reviewer_name, target_user_id, listing_id, rating, comment, created_at
        FROM marketplace_reviews
        WHERE (${targetUserId} = '' OR target_user_id = ${targetUserId})
        ORDER BY created_at DESC
        LIMIT 50
      `;
      return res.status(200).json({ ok: true, reviews: rows });
    }

    // Default: 'home' or 'listings' — public moderated listings (never expose private emails/phones)
    const orderClause =
      sort === 'price_asc'
        ? sql`l.asking_price ASC`
        : sort === 'price_desc'
          ? sql`l.asking_price DESC`
          : sort === 'qty_desc'
            ? sql`l.available_quantity DESC`
            : sql`l.is_featured DESC, l.created_at DESC`;

    const listings = await sql`
      SELECT l.id, l.seller_id, l.seller_display_name, l.listing_type, l.title, l.category,
             l.description, l.available_quantity, l.unit, l.asking_price, l.currency,
             l.country, l.region, l.collection_delivery_location, l.harvest_date, l.quality_grade,
             l.availability_status, l.contact_preference, l.verification_status, l.moderation_status,
             l.is_featured, l.expires_at, l.created_at,
             CASE WHEN mp.share_contact_publicly = TRUE THEN mp.public_phone ELSE '' END AS public_phone,
             COALESCE(
               (SELECT json_agg(json_build_object('id', img.id, 'bucket', img.bucket, 'object_key', img.object_key))
                FROM marketplace_listing_images img WHERE img.listing_id = l.id),
               '[]'::json
             ) AS images
      FROM marketplace_listings l
      LEFT JOIN marketplace_profiles mp ON mp.user_id = l.seller_id
      WHERE l.moderation_status = 'approved'
        AND l.availability_status <> 'Expired'
        AND (${q} = '' OR l.title ILIKE ${`%${q}%`} OR l.description ILIKE ${`%${q}%`} OR l.seller_display_name ILIKE ${`%${q}%`} OR l.category ILIKE ${`%${q}%`})
        AND (${category} = '' OR l.category = ${category})
        AND (${listingType} = '' OR l.listing_type = ${listingType})
        AND (${availability} = '' OR l.availability_status = ${availability})
        AND (${country} = '' OR l.country ILIKE ${`%${country}%`})
        AND (${region} = '' OR l.region ILIKE ${`%${region}%`})
        AND (${minPrice}::double precision IS NULL OR l.asking_price >= ${minPrice})
        AND (${maxPrice}::double precision IS NULL OR l.asking_price <= ${maxPrice})
        AND (${minQty}::double precision IS NULL OR l.available_quantity >= ${minQty})
      ORDER BY ${orderClause}
      LIMIT ${limit} OFFSET ${offset}
    `;

    if (scope === 'listings') {
      return res.status(200).json({ ok: true, listings, limit, offset });
    }

    const [categories, verifiedSuppliers, recentRequirements, priceRecords] = await Promise.all([
      sql`SELECT slug, name, section FROM marketplace_categories WHERE is_active = TRUE ORDER BY sort_order ASC`,
      sql`
        SELECT id, user_id, business_name, description, country, region, categories_json, website_url, verification_status
        FROM supplier_profiles
        WHERE verification_status = 'Verified'
        ORDER BY created_at DESC LIMIT 10
      `,
      sql`
        SELECT id, buyer_id, buyer_display_name, buyer_category, product_needed, category,
               quantity_required, unit, preferred_price_min, preferred_price_max, currency, country, region, required_delivery_date
        FROM buyer_requirements
        WHERE status = 'Open'
        ORDER BY created_at DESC LIMIT 12
      `,
      sql`
        SELECT id, product, category, country, region, market_name, wholesale_price, retail_price,
               currency, unit, trend, observed_date, source_label, verification_status
        FROM market_price_records
        ORDER BY observed_date DESC, created_at DESC LIMIT 30
      `,
    ]);

    return res.status(200).json({
      ok: true,
      categories,
      listings,
      verifiedSuppliers,
      featuredBuyers: recentRequirements,
      priceRecords,
    });
  }

  // Authenticated mutations
  const auth = await resolveAuthContext(req);
  if (!auth) return res.status(401).json({ error: 'Authentication required' });

  const rl = await checkRateLimit(`mkt_write:${auth.userId}`, 45, 60);
  if (!rl.allowed) return res.status(429).json({ error: 'Too many marketplace requests. Please wait a minute.' });

  const body = (req.body || {}) as Record<string, unknown>;
  const action = clampString(body.action || req.query.action, 50);

  if (req.method === 'POST') {
    if (action === 'upsert_profile') {
      const displayName = clampString(body.displayName, 120, 'AgriSmart Member');
      const rawRole = clampString(body.accountRole, 50, 'Farmer');
      const accountRole = VALID_ACCOUNT_ROLES.has(rawRole) ? rawRole : 'Farmer';
      const rawBuyerCat = clampString(body.buyerCategory, 60, '');
      const buyerCategory = VALID_BUYER_CATEGORIES.has(rawBuyerCat) ? rawBuyerCat : '';
      const contactPref = VALID_CONTACT_PREFS.has(String(body.contactPreference || ''))
        ? String(body.contactPreference)
        : 'In-App Inquiry Only';
      const shareContact = Boolean(body.shareContactPublicly === true);

      // Verification status can NEVER be self-assigned to 'Verified'.
      const rows = await sql`
        INSERT INTO marketplace_profiles (
          user_id, display_name, account_role, buyer_category, organization_name, country, region,
          preferred_currency, preferred_unit, contact_preference, public_phone, public_email,
          share_contact_publicly, bio, verification_status, updated_at
        ) VALUES (
          ${auth.userId}, ${displayName}, ${accountRole}, ${buyerCategory},
          ${clampString(body.organizationName, 120)}, ${clampString(body.country, 80, 'Kenya')},
          ${clampString(body.region, 80, 'Nakuru')}, ${clampString(body.preferredCurrency, 10, 'KES')},
          ${clampString(body.preferredUnit, 30, 'kg')}, ${contactPref},
          ${shareContact ? clampString(body.publicPhone, 40) : ''},
          ${shareContact ? clampString(body.publicEmail, 120) : ''},
          ${shareContact}, ${clampString(body.bio, 500)}, 'Unverified', NOW()
        )
        ON CONFLICT (user_id) DO UPDATE SET
          display_name = EXCLUDED.display_name,
          account_role = EXCLUDED.account_role,
          buyer_category = EXCLUDED.buyer_category,
          organization_name = EXCLUDED.organization_name,
          country = EXCLUDED.country,
          region = EXCLUDED.region,
          preferred_currency = EXCLUDED.preferred_currency,
          preferred_unit = EXCLUDED.preferred_unit,
          contact_preference = EXCLUDED.contact_preference,
          public_phone = EXCLUDED.public_phone,
          public_email = EXCLUDED.public_email,
          share_contact_publicly = EXCLUDED.share_contact_publicly,
          bio = EXCLUDED.bio,
          updated_at = NOW()
        RETURNING *
      `;
      return res.status(200).json({ ok: true, profile: rows[0] });
    }

    if (action === 'create_listing') {
      const title = clampString(body.title, 140);
      const category = clampString(body.category, 80);
      const qty = toPositiveNumber(body.availableQuantity, 0, 10_000_000);
      const price = toPositiveNumber(body.askingPrice, -1, 1_000_000_000);
      if (!title || !category || qty <= 0 || price < 0) {
        return res.status(400).json({ error: 'Valid title, category, positive quantity, and price are required.' });
      }
      const listingType = VALID_LISTING_TYPES.has(String(body.listingType || '')) ? String(body.listingType) : 'produce';
      const availability = VALID_AVAILABILITY.has(String(body.availabilityStatus || '')) ? String(body.availabilityStatus) : 'Available';
      const contactPref = VALID_CONTACT_PREFS.has(String(body.contactPreference || '')) ? String(body.contactPreference) : 'In-App Inquiry Only';

      // Never automatically label products as certified/organic without verification
      const rawGrade = clampString(body.qualityGrade, 60);
      const safeGrade = /certif|organic/i.test(rawGrade) ? `${rawGrade} (Unverified Claim)` : rawGrade;

      const inserted = await sql`
        INSERT INTO marketplace_listings (
          seller_id, seller_display_name, listing_type, title, category, description,
          available_quantity, unit, asking_price, currency, country, region,
          collection_delivery_location, harvest_date, quality_grade, availability_status,
          contact_preference, verification_status, moderation_status
        ) VALUES (
          ${auth.userId}, ${clampString(body.sellerDisplayName, 100, 'Farmer')}, ${listingType},
          ${title}, ${category}, ${clampString(body.description, 1500)},
          ${qty}, ${clampString(body.unit, 30, 'kg')}, ${price}, ${clampString(body.currency, 10, 'KES')},
          ${clampString(body.country, 80, 'Kenya')}, ${clampString(body.region, 80, 'Nakuru')},
          ${clampString(body.collectionDeliveryLocation, 140)}, ${clampString(body.harvestDate, 30)},
          ${safeGrade}, ${availability}, ${contactPref}, 'Unverified', 'pending_review'
        )
        RETURNING *
      `;
      const listing = inserted[0] as Record<string, unknown>;
      const imageObjectKey = clampString(body.imageObjectKey, 260);
      if (imageObjectKey && imageObjectKey.startsWith(`${auth.userId}/`)) {
        await sql`
          INSERT INTO marketplace_listing_images (listing_id, user_id, bucket, object_key, sort_order)
          VALUES (${String(listing.id)}::uuid, ${auth.userId}, 'crop-photos', ${imageObjectKey}, 0)
        `.catch(() => undefined);
      }
      await recordAuditLog({
        actorUserId: auth.userId,
        actorRole: auth.role,
        action: 'marketplace_create_listing',
        resourceTable: 'marketplace_listings',
        resourceId: String(listing.id),
        ipAddress: ip,
      });
      return res.status(201).json({ ok: true, listing });
    }

    if (action === 'update_listing' || action === 'pause_listing' || action === 'renew_listing') {
      const id = clampString(body.id, 64);
      if (!id) return res.status(400).json({ error: 'Listing id is required.' });
      const owned = await sql`SELECT id FROM marketplace_listings WHERE id = ${id}::uuid AND seller_id = ${auth.userId} LIMIT 1`;
      if (owned.length === 0) return res.status(403).json({ error: 'Forbidden: listing does not belong to you.' });

      if (action === 'pause_listing') {
        const nextAvail = body.paused === false ? 'Available' : 'Paused';
        await sql`UPDATE marketplace_listings SET availability_status = ${nextAvail}, updated_at = NOW() WHERE id = ${id}::uuid`;
        return res.status(200).json({ ok: true, availabilityStatus: nextAvail });
      }
      if (action === 'renew_listing') {
        await sql`
          UPDATE marketplace_listings
          SET availability_status = 'Available', expires_at = NOW() + INTERVAL '30 days', updated_at = NOW()
          WHERE id = ${id}::uuid
        `;
        return res.status(200).json({ ok: true });
      }
      await sql`
        UPDATE marketplace_listings
        SET title = COALESCE(NULLIF(${clampString(body.title, 140)}, ''), title),
            description = COALESCE(NULLIF(${clampString(body.description, 1500)}, ''), description),
            available_quantity = COALESCE(${body.availableQuantity !== undefined ? toPositiveNumber(body.availableQuantity, 0) : null}::double precision, available_quantity),
            asking_price = COALESCE(${body.askingPrice !== undefined ? toPositiveNumber(body.askingPrice, 0) : null}::double precision, asking_price),
            availability_status = COALESCE(NULLIF(${VALID_AVAILABILITY.has(String(body.availabilityStatus || '')) ? String(body.availabilityStatus) : ''}, ''), availability_status),
            updated_at = NOW()
        WHERE id = ${id}::uuid
      `;
      return res.status(200).json({ ok: true });
    }

    if (action === 'create_requirement') {
      const productNeeded = clampString(body.productNeeded, 140);
      const qty = toPositiveNumber(body.quantityRequired, 0, 10_000_000);
      if (!productNeeded || qty <= 0) {
        return res.status(400).json({ error: 'Product needed and positive quantity required are mandatory.' });
      }
      const buyerCat = VALID_BUYER_CATEGORIES.has(String(body.buyerCategory || '')) ? String(body.buyerCategory) : 'Wholesalers';
      const rows = await sql`
        INSERT INTO buyer_requirements (
          buyer_id, buyer_display_name, buyer_category, product_needed, category, quantity_required, unit,
          preferred_price_min, preferred_price_max, currency, country, region,
          delivery_preference, required_delivery_date, quality_requirements, additional_info
        ) VALUES (
          ${auth.userId}, ${clampString(body.buyerDisplayName, 100, 'Buyer')}, ${buyerCat}, ${productNeeded},
          ${clampString(body.category, 80, 'Other agricultural products')}, ${qty}, ${clampString(body.unit, 30, 'kg')},
          ${body.preferredPriceMin !== undefined ? toPositiveNumber(body.preferredPriceMin, 0) : null},
          ${body.preferredPriceMax !== undefined ? toPositiveNumber(body.preferredPriceMax, 0) : null},
          ${clampString(body.currency, 10, 'KES')}, ${clampString(body.country, 80, 'Kenya')},
          ${clampString(body.region, 80, 'Nairobi')}, ${clampString(body.deliveryPreference, 120, 'Buyer Collection or Delivery')},
          ${clampString(body.requiredDeliveryDate, 30)}, ${clampString(body.qualityRequirements, 240)},
          ${clampString(body.additionalInfo, 800)}
        )
        RETURNING *
      `;
      return res.status(201).json({ ok: true, requirement: rows[0] });
    }

    if (action === 'upsert_supplier') {
      const bizName = clampString(body.businessName, 140);
      if (!bizName) return res.status(400).json({ error: 'Business name is required.' });
      const categories = Array.isArray(body.categories)
        ? body.categories.slice(0, 12).map((c) => clampString(c, 60)).filter(Boolean)
        : [];
      const rows = await sql`
        INSERT INTO supplier_profiles (
          user_id, business_name, description, country, region, contact_info, categories_json, website_url, verification_status
        ) VALUES (
          ${auth.userId}, ${bizName}, ${clampString(body.description, 1000)},
          ${clampString(body.country, 80, 'Kenya')}, ${clampString(body.region, 80, 'Nakuru')},
          ${clampString(body.contactInfo, 160)}, ${JSON.stringify(categories)}::jsonb,
          ${clampString(body.websiteUrl, 200)}, 'Pending review'
        )
        RETURNING *
      `;
      const sup = rows[0] as Record<string, unknown>;
      await sql`
        INSERT INTO supplier_verification_requests (supplier_id, user_id, business_registration_ref, supporting_notes, status)
        VALUES (${String(sup.id)}::uuid, ${auth.userId}, ${clampString(body.registrationRef, 120)}, ${clampString(body.supportingNotes, 500)}, 'Pending review')
      `.catch(() => undefined);
      return res.status(201).json({ ok: true, supplier: sup });
    }

    if (action === 'create_supplier_product') {
      const supplierId = clampString(body.supplierId, 64);
      const productName = clampString(body.productName, 140);
      const price = toPositiveNumber(body.price, 0);
      if (!supplierId || !productName) return res.status(400).json({ error: 'supplierId and productName required.' });
      const owned = await sql`SELECT id FROM supplier_profiles WHERE id = ${supplierId}::uuid AND user_id = ${auth.userId} LIMIT 1`;
      if (owned.length === 0) return res.status(403).json({ error: 'Forbidden: supplier profile ownership required.' });
      const rows = await sql`
        INSERT INTO supplier_products (supplier_id, user_id, product_name, category, description, price, currency, unit, photo_object_key)
        VALUES (
          ${supplierId}::uuid, ${auth.userId}, ${productName}, ${clampString(body.category, 80, 'Farm tools')},
          ${clampString(body.description, 500)}, ${price}, ${clampString(body.currency, 10, 'KES')},
          ${clampString(body.unit, 30, 'unit')}, ${clampString(body.photoObjectKey, 260)}
        )
        RETURNING *
      `;
      return res.status(201).json({ ok: true, product: rows[0] });
    }

    if (action === 'toggle_favorite') {
      const targetType = ['listing', 'requirement', 'supplier'].includes(String(body.targetType || ''))
        ? String(body.targetType)
        : 'listing';
      const targetId = clampString(body.targetId, 80);
      if (!targetId) return res.status(400).json({ error: 'targetId required.' });
      const existing = await sql`
        SELECT id FROM marketplace_favorites WHERE user_id = ${auth.userId} AND target_type = ${targetType} AND target_id = ${targetId} LIMIT 1
      `;
      if (existing.length > 0) {
        await sql`DELETE FROM marketplace_favorites WHERE id = ${String(existing[0].id)}::uuid`;
        return res.status(200).json({ ok: true, saved: false });
      }
      await sql`
        INSERT INTO marketplace_favorites (user_id, target_type, target_id) VALUES (${auth.userId}, ${targetType}, ${targetId})
      `;
      return res.status(200).json({ ok: true, saved: true });
    }

    if (action === 'create_review') {
      const targetUserId = clampString(body.targetUserId, 120);
      const rating = Math.min(5, Math.max(1, Math.round(toPositiveNumber(body.rating, 5, 5))));
      if (!targetUserId || targetUserId === auth.userId) {
        return res.status(400).json({ error: 'Valid counterparty targetUserId required.' });
      }
      const rows = await sql`
        INSERT INTO marketplace_reviews (reviewer_id, reviewer_name, target_user_id, listing_id, rating, comment)
        VALUES (
          ${auth.userId}, ${clampString(body.reviewerName, 100, 'Member')}, ${targetUserId},
          ${body.listingId ? clampString(body.listingId, 64) : null}::uuid, ${rating}, ${clampString(body.comment, 500)}
        )
        RETURNING *
      `;
      return res.status(201).json({ ok: true, review: rows[0] });
    }

    if (action === 'create_report') {
      const targetType = ['listing', 'user', 'supplier', 'buyer_requirement', 'message'].includes(String(body.targetType || ''))
        ? String(body.targetType)
        : 'listing';
      const targetId = clampString(body.targetId, 100);
      const reason = clampString(body.reason, 160);
      if (!targetId || !reason) return res.status(400).json({ error: 'targetId and reason required.' });
      const rows = await sql`
        INSERT INTO marketplace_reports (reporter_id, target_type, target_id, reason, details)
        VALUES (${auth.userId}, ${targetType}, ${targetId}, ${reason}, ${clampString(body.details, 600)})
        RETURNING *
      `;
      return res.status(201).json({ ok: true, report: rows[0] });
    }

    if (action === 'submit_market_price') {
      const product = clampString(body.product, 120);
      const marketName = clampString(body.marketName, 120);
      if (!product || !marketName) return res.status(400).json({ error: 'product and marketName required.' });
      const today = new Date().toISOString().slice(0, 10);
      const rows = await sql`
        INSERT INTO market_price_records (
          submitted_by, product, category, country, region, market_name,
          wholesale_price, retail_price, currency, unit, trend, observed_date,
          source_label, verification_status
        ) VALUES (
          ${auth.userId}, ${product}, ${clampString(body.category, 40, 'Crop')},
          ${clampString(body.country, 80, 'Kenya')}, ${clampString(body.region, 80, 'Nairobi')}, ${marketName},
          ${body.wholesalePrice !== undefined ? toPositiveNumber(body.wholesalePrice, 0) : null},
          ${body.retailPrice !== undefined ? toPositiveNumber(body.retailPrice, 0) : null},
          ${clampString(body.currency, 10, 'KES')}, ${clampString(body.unit, 30, 'kg')},
          ${clampString(body.trend, 16, 'STABLE')}, ${clampString(body.observedDate, 20, today)},
          'Community Submitted (Unverified)', 'community_submitted_unverified'
        )
        RETURNING *
      `;
      return res.status(201).json({ ok: true, record: rows[0] });
    }

    return res.status(400).json({ error: `Unsupported marketplace action: ${action}` });
  }

  if (req.method === 'DELETE') {
    const entity = clampString(req.query.entity, 40);
    const id = clampString(req.query.id, 64);
    if (!id) return res.status(400).json({ error: 'id is required.' });

    if (entity === 'listing') {
      const del = await sql`DELETE FROM marketplace_listings WHERE id = ${id}::uuid AND seller_id = ${auth.userId} RETURNING id`;
      if (del.length === 0) return res.status(403).json({ error: 'Forbidden or not found.' });
      return res.status(200).json({ ok: true });
    }
    if (entity === 'requirement') {
      const del = await sql`DELETE FROM buyer_requirements WHERE id = ${id}::uuid AND buyer_id = ${auth.userId} RETURNING id`;
      if (del.length === 0) return res.status(403).json({ error: 'Forbidden or not found.' });
      return res.status(200).json({ ok: true });
    }
    return res.status(400).json({ error: 'Unsupported delete entity.' });
  }

  return res.status(405).json({ error: 'Method not allowed' });
}
