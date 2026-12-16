-- 006_agrismart_marketplace.sql
-- AgriSmart AI Agricultural Marketplace Schema (Neon PostgreSQL)
-- Safe idempotent migration: never deletes existing tables or records.

-- 1. Marketplace Profiles (Farmers, Buyers, Suppliers, Cooperatives, Distributors, Retailers, Food Processors, Service Providers)
CREATE TABLE IF NOT EXISTS marketplace_profiles (
  user_id TEXT PRIMARY KEY REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  display_name TEXT NOT NULL DEFAULT 'AgriSmart Member',
  account_role TEXT NOT NULL DEFAULT 'Farmer' CHECK (account_role IN (
    'Farmer', 'Buyer', 'Agricultural Supplier', 'Cooperative',
    'Distributor', 'Retailer', 'Food Processor', 'Service Provider'
  )),
  buyer_category TEXT NOT NULL DEFAULT '',
  organization_name TEXT NOT NULL DEFAULT '',
  country TEXT NOT NULL DEFAULT 'Kenya',
  region TEXT NOT NULL DEFAULT 'Nakuru',
  preferred_currency TEXT NOT NULL DEFAULT 'KES',
  preferred_unit TEXT NOT NULL DEFAULT 'kg',
  contact_preference TEXT NOT NULL DEFAULT 'In-App Inquiry Only' CHECK (contact_preference IN (
    'In-App Inquiry Only', 'Share Phone Upon Agreement', 'Public Business Contact'
  )),
  public_phone TEXT NOT NULL DEFAULT '',
  public_email TEXT NOT NULL DEFAULT '',
  share_contact_publicly BOOLEAN NOT NULL DEFAULT FALSE,
  bio TEXT NOT NULL DEFAULT '',
  verification_status TEXT NOT NULL DEFAULT 'Unverified' CHECK (verification_status IN (
    'Unverified', 'Pending review', 'Verified', 'Rejected', 'Suspended'
  )),
  verified_by TEXT NOT NULL DEFAULT '',
  verified_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. Marketplace Categories (Produce, Livestock, Equipment & Inputs)
CREATE TABLE IF NOT EXISTS marketplace_categories (
  slug TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  section TEXT NOT NULL DEFAULT 'produce' CHECK (section IN ('produce', 'livestock', 'inputs', 'services')),
  sort_order INTEGER NOT NULL DEFAULT 100,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO marketplace_categories (slug, name, section, sort_order) VALUES
  ('maize', 'Maize', 'produce', 10),
  ('rice', 'Rice', 'produce', 20),
  ('wheat', 'Wheat', 'produce', 30),
  ('beans', 'Beans', 'produce', 40),
  ('peas', 'Peas', 'produce', 50),
  ('potatoes', 'Potatoes', 'produce', 60),
  ('sweet-potatoes', 'Sweet potatoes', 'produce', 70),
  ('tomatoes', 'Tomatoes', 'produce', 80),
  ('onions', 'Onions', 'produce', 90),
  ('cabbages', 'Cabbages', 'produce', 100),
  ('fruits', 'Fruits', 'produce', 110),
  ('vegetables', 'Vegetables', 'produce', 120),
  ('coffee', 'Coffee', 'produce', 130),
  ('tea', 'Tea', 'produce', 140),
  ('cereals', 'Cereals', 'produce', 150),
  ('dairy-products', 'Dairy products', 'livestock', 160),
  ('eggs', 'Eggs', 'livestock', 170),
  ('poultry', 'Poultry', 'livestock', 180),
  ('livestock', 'Livestock', 'livestock', 190),
  ('fish', 'Fish', 'livestock', 200),
  ('honey', 'Honey', 'livestock', 210),
  ('other-agricultural-products', 'Other agricultural products', 'produce', 220),
  ('seeds-seedlings', 'Seeds and seedlings', 'inputs', 230),
  ('fertilizer-soil-inputs', 'Fertilizer and soil inputs', 'inputs', 240),
  ('irrigation-equipment', 'Irrigation equipment', 'inputs', 250),
  ('farm-tools', 'Farm tools', 'inputs', 260),
  ('machinery', 'Machinery', 'inputs', 270),
  ('animal-feed', 'Animal feed', 'inputs', 280),
  ('veterinary-services', 'Veterinary services', 'services', 290),
  ('packaging-storage-transport', 'Packaging, storage & transport', 'services', 300)
ON CONFLICT (slug) DO NOTHING;

-- 3. Farmer Produce & Marketplace Listings
CREATE TABLE IF NOT EXISTS marketplace_listings (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  seller_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  farm_id UUID REFERENCES farms(id) ON DELETE SET NULL,
  seller_display_name TEXT NOT NULL DEFAULT 'Farmer',
  listing_type TEXT NOT NULL DEFAULT 'produce' CHECK (listing_type IN ('produce', 'livestock', 'equipment', 'inputs')),
  title TEXT NOT NULL,
  category TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  available_quantity DOUBLE PRECISION NOT NULL CHECK (available_quantity >= 0),
  unit TEXT NOT NULL DEFAULT 'kg',
  asking_price DOUBLE PRECISION NOT NULL CHECK (asking_price >= 0),
  currency TEXT NOT NULL DEFAULT 'KES',
  country TEXT NOT NULL DEFAULT 'Kenya',
  region TEXT NOT NULL DEFAULT 'Nakuru',
  collection_delivery_location TEXT NOT NULL DEFAULT '',
  harvest_date TEXT NOT NULL DEFAULT '',
  quality_grade TEXT NOT NULL DEFAULT '',
  availability_status TEXT NOT NULL DEFAULT 'Available' CHECK (availability_status IN (
    'Available', 'Low Stock', 'Paused', 'Sold Out', 'Expired'
  )),
  contact_preference TEXT NOT NULL DEFAULT 'In-App Inquiry Only',
  verification_status TEXT NOT NULL DEFAULT 'Unverified' CHECK (verification_status IN (
    'Unverified', 'Pending review', 'Verified', 'Rejected', 'Suspended'
  )),
  moderation_status TEXT NOT NULL DEFAULT 'pending_review' CHECK (moderation_status IN (
    'pending_review', 'approved', 'rejected', 'suspended'
  )),
  is_featured BOOLEAN NOT NULL DEFAULT FALSE,
  expires_at TIMESTAMPTZ NOT NULL DEFAULT (NOW() + INTERVAL '30 days'),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 4. Listing Images (S3-compatible object keys, never large binaries in Neon)
CREATE TABLE IF NOT EXISTS marketplace_listing_images (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  listing_id UUID NOT NULL REFERENCES marketplace_listings(id) ON DELETE CASCADE,
  user_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  bucket TEXT NOT NULL DEFAULT 'crop-photos',
  object_key TEXT NOT NULL,
  mime_type TEXT NOT NULL DEFAULT 'image/jpeg',
  size_bytes BIGINT NOT NULL DEFAULT 0,
  sort_order INTEGER NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 5. Buyer Purchase Requirements
CREATE TABLE IF NOT EXISTS buyer_requirements (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  buyer_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  buyer_display_name TEXT NOT NULL DEFAULT 'Buyer',
  buyer_category TEXT NOT NULL DEFAULT 'Wholesalers' CHECK (buyer_category IN (
    'Wholesalers', 'Retailers', 'Food processors', 'Hotels and restaurants',
    'Exporters', 'Distributors', 'Cooperatives', 'Institutional buyers', 'Individual customers'
  )),
  product_needed TEXT NOT NULL,
  category TEXT NOT NULL DEFAULT 'Other agricultural products',
  quantity_required DOUBLE PRECISION NOT NULL CHECK (quantity_required > 0),
  unit TEXT NOT NULL DEFAULT 'kg',
  preferred_price_min DOUBLE PRECISION,
  preferred_price_max DOUBLE PRECISION,
  currency TEXT NOT NULL DEFAULT 'KES',
  country TEXT NOT NULL DEFAULT 'Kenya',
  region TEXT NOT NULL DEFAULT 'Nairobi',
  delivery_preference TEXT NOT NULL DEFAULT 'Buyer Collection or Delivery',
  required_delivery_date TEXT NOT NULL DEFAULT '',
  quality_requirements TEXT NOT NULL DEFAULT '',
  additional_info TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL DEFAULT 'Open' CHECK (status IN ('Open', 'Fulfilled', 'Paused', 'Expired', 'Closed')),
  expires_at TIMESTAMPTZ NOT NULL DEFAULT (NOW() + INTERVAL '21 days'),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 6. Buyer-Seller Inquiries
CREATE TABLE IF NOT EXISTS marketplace_inquiries (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  listing_id UUID REFERENCES marketplace_listings(id) ON DELETE SET NULL,
  requirement_id UUID REFERENCES buyer_requirements(id) ON DELETE SET NULL,
  sender_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  recipient_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  sender_name TEXT NOT NULL DEFAULT 'Member',
  recipient_name TEXT NOT NULL DEFAULT 'Member',
  subject TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'New' CHECK (status IN (
    'New', 'Responded', 'Negotiating', 'Accepted', 'Completed', 'Cancelled'
  )),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 7. Negotiation Offers
CREATE TABLE IF NOT EXISTS marketplace_offers (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  inquiry_id UUID NOT NULL REFERENCES marketplace_inquiries(id) ON DELETE CASCADE,
  proposer_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  proposed_quantity DOUBLE PRECISION NOT NULL CHECK (proposed_quantity > 0),
  unit TEXT NOT NULL DEFAULT 'kg',
  proposed_unit_price DOUBLE PRECISION NOT NULL CHECK (proposed_unit_price >= 0),
  currency TEXT NOT NULL DEFAULT 'KES',
  delivery_terms TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL DEFAULT 'Submitted' CHECK (status IN ('Submitted', 'Countered', 'Accepted', 'Declined', 'Withdrawn')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 8. Inquiry Messages (Participant-isolated)
CREATE TABLE IF NOT EXISTS marketplace_messages (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  inquiry_id UUID NOT NULL REFERENCES marketplace_inquiries(id) ON DELETE CASCADE,
  sender_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  sender_name TEXT NOT NULL DEFAULT 'Member',
  message_text TEXT NOT NULL,
  shared_contact_info TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 9. Agricultural Suppliers Directory
CREATE TABLE IF NOT EXISTS supplier_profiles (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  business_name TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  country TEXT NOT NULL DEFAULT 'Kenya',
  region TEXT NOT NULL DEFAULT 'Nakuru',
  contact_info TEXT NOT NULL DEFAULT '',
  categories_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  website_url TEXT NOT NULL DEFAULT '',
  verification_status TEXT NOT NULL DEFAULT 'Pending review' CHECK (verification_status IN (
    'Unverified', 'Pending review', 'Verified', 'Rejected', 'Suspended'
  )),
  verified_by TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 10. Supplier Products
CREATE TABLE IF NOT EXISTS supplier_products (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  supplier_id UUID NOT NULL REFERENCES supplier_profiles(id) ON DELETE CASCADE,
  user_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  product_name TEXT NOT NULL,
  category TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  price DOUBLE PRECISION NOT NULL CHECK (price >= 0),
  currency TEXT NOT NULL DEFAULT 'KES',
  unit TEXT NOT NULL DEFAULT 'unit',
  photo_object_key TEXT NOT NULL DEFAULT '',
  availability_status TEXT NOT NULL DEFAULT 'Available',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 11. Supplier Verification Applications
CREATE TABLE IF NOT EXISTS supplier_verification_requests (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  supplier_id UUID NOT NULL REFERENCES supplier_profiles(id) ON DELETE CASCADE,
  user_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  business_registration_ref TEXT NOT NULL DEFAULT '',
  supporting_notes TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL DEFAULT 'Pending review' CHECK (status IN ('Pending review', 'Verified', 'Rejected')),
  reviewed_by TEXT NOT NULL DEFAULT '',
  review_notes TEXT NOT NULL DEFAULT '',
  reviewed_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 12. Saved / Favorite Listings & Suppliers
CREATE TABLE IF NOT EXISTS marketplace_favorites (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  target_type TEXT NOT NULL DEFAULT 'listing' CHECK (target_type IN ('listing', 'requirement', 'supplier')),
  target_id TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (user_id, target_type, target_id)
);

-- 13. Marketplace Reviews & Ratings
CREATE TABLE IF NOT EXISTS marketplace_reviews (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  reviewer_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  reviewer_name TEXT NOT NULL DEFAULT 'Member',
  target_user_id TEXT NOT NULL,
  listing_id UUID REFERENCES marketplace_listings(id) ON DELETE SET NULL,
  order_id UUID,
  rating INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
  comment TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 14. Marketplace Safety Reports & Disputes
CREATE TABLE IF NOT EXISTS marketplace_reports (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  reporter_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  target_type TEXT NOT NULL CHECK (target_type IN ('listing', 'user', 'supplier', 'buyer_requirement', 'message')),
  target_id TEXT NOT NULL,
  reason TEXT NOT NULL,
  details TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL DEFAULT 'Pending review' CHECK (status IN ('Pending review', 'Under investigation', 'Resolved', 'Dismissed')),
  resolution_notes TEXT NOT NULL DEFAULT '',
  resolved_by TEXT NOT NULL DEFAULT '',
  resolved_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 15. Optional Agreed Transactions & Order Tracking (No fake payment confirmations)
CREATE TABLE IF NOT EXISTS marketplace_orders (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  buyer_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  seller_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  buyer_name TEXT NOT NULL DEFAULT 'Buyer',
  seller_name TEXT NOT NULL DEFAULT 'Seller',
  listing_id UUID REFERENCES marketplace_listings(id) ON DELETE SET NULL,
  inquiry_id UUID REFERENCES marketplace_inquiries(id) ON DELETE SET NULL,
  product_title TEXT NOT NULL,
  quantity DOUBLE PRECISION NOT NULL CHECK (quantity > 0),
  unit TEXT NOT NULL DEFAULT 'kg',
  agreed_unit_price DOUBLE PRECISION NOT NULL CHECK (agreed_unit_price >= 0),
  currency TEXT NOT NULL DEFAULT 'KES',
  total_amount DOUBLE PRECISION NOT NULL CHECK (total_amount >= 0),
  delivery_arrangement TEXT NOT NULL DEFAULT 'Agreed directly between parties',
  transaction_date TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  order_status TEXT NOT NULL DEFAULT 'Agreement reached' CHECK (order_status IN (
    'Inquiry', 'Offer submitted', 'Agreement reached', 'Processing',
    'Ready for collection', 'In transit', 'Completed', 'Cancelled'
  )),
  payment_status TEXT NOT NULL DEFAULT 'unverified_manual_record' CHECK (payment_status IN (
    'unverified_manual_record', 'external_provider_pending', 'verified_by_gateway'
  )),
  payment_provider_ref TEXT NOT NULL DEFAULT '',
  notes TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 16. Order Status Event History
CREATE TABLE IF NOT EXISTS marketplace_order_events (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  order_id UUID NOT NULL REFERENCES marketplace_orders(id) ON DELETE CASCADE,
  actor_user_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  order_status TEXT NOT NULL,
  note TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 17. Market Price Sources & Structured Records
CREATE TABLE IF NOT EXISTS market_price_sources (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  source_key TEXT NOT NULL UNIQUE,
  source_name TEXT NOT NULL,
  source_type TEXT NOT NULL DEFAULT 'external_api' CHECK (source_type IN ('external_api', 'institutional_bulletin', 'community_observation')),
  endpoint_url TEXT NOT NULL DEFAULT '',
  is_configured BOOLEAN NOT NULL DEFAULT FALSE,
  last_checked_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO market_price_sources (source_key, source_name, source_type, endpoint_url, is_configured) VALUES
  ('world_bank_food_index', 'World Bank Economic Indicator API', 'external_api', 'https://api.worldbank.org/v2', TRUE),
  ('community_farmer_reports', 'Farmer Observed Market Submissions (Unverified until reviewed)', 'community_observation', '', TRUE)
ON CONFLICT (source_key) DO NOTHING;

CREATE TABLE IF NOT EXISTS market_price_records (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  source_id UUID REFERENCES market_price_sources(id) ON DELETE SET NULL,
  submitted_by TEXT NOT NULL DEFAULT 'system',
  product TEXT NOT NULL,
  category TEXT NOT NULL DEFAULT 'Crop',
  country TEXT NOT NULL DEFAULT 'Kenya',
  region TEXT NOT NULL DEFAULT 'Nairobi',
  market_name TEXT NOT NULL,
  wholesale_price DOUBLE PRECISION,
  retail_price DOUBLE PRECISION,
  currency TEXT NOT NULL DEFAULT 'KES',
  unit TEXT NOT NULL DEFAULT 'kg',
  trend TEXT NOT NULL DEFAULT 'STABLE',
  observed_date TEXT NOT NULL,
  source_label TEXT NOT NULL DEFAULT 'Community Submitted (Unverified)',
  verification_status TEXT NOT NULL DEFAULT 'community_submitted_unverified' CHECK (verification_status IN (
    'verified_provider', 'reference_historical', 'community_submitted_unverified', 'rejected'
  )),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 18. Marketplace Notifications (Deduplicated)
CREATE TABLE IF NOT EXISTS marketplace_notifications (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id TEXT NOT NULL REFERENCES users_rbac(user_id) ON DELETE CASCADE,
  category TEXT NOT NULL,
  title TEXT NOT NULL,
  message TEXT NOT NULL,
  target_type TEXT NOT NULL DEFAULT '',
  target_id TEXT NOT NULL DEFAULT '',
  dedupe_key TEXT NOT NULL,
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (user_id, dedupe_key)
);

-- 19. Marketplace Admin Moderation Audit Logs
CREATE TABLE IF NOT EXISTS marketplace_moderation_logs (
  id BIGSERIAL PRIMARY KEY,
  admin_user_id TEXT NOT NULL,
  action TEXT NOT NULL,
  target_table TEXT NOT NULL,
  target_id TEXT NOT NULL,
  decision TEXT NOT NULL,
  reason TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Performance & Search Indexes
CREATE INDEX IF NOT EXISTS idx_mkt_listings_search ON marketplace_listings(moderation_status, availability_status, country, region, category, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_mkt_listings_seller ON marketplace_listings(seller_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_mkt_listings_price ON marketplace_listings(asking_price);
CREATE INDEX IF NOT EXISTS idx_mkt_listing_imgs_listing ON marketplace_listing_images(listing_id, sort_order);
CREATE INDEX IF NOT EXISTS idx_buyer_req_search ON buyer_requirements(status, country, region, category, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_buyer_req_buyer ON buyer_requirements(buyer_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_mkt_inquiries_participants ON marketplace_inquiries(sender_id, recipient_id, updated_at DESC);
CREATE INDEX IF NOT EXISTS idx_mkt_offers_inquiry ON marketplace_offers(inquiry_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_mkt_messages_inquiry ON marketplace_messages(inquiry_id, created_at ASC);
CREATE INDEX IF NOT EXISTS idx_supplier_profiles_search ON supplier_profiles(verification_status, country, region);
CREATE INDEX IF NOT EXISTS idx_supplier_products_supplier ON supplier_products(supplier_id, category);
CREATE INDEX IF NOT EXISTS idx_mkt_orders_buyer_seller ON marketplace_orders(buyer_id, seller_id, updated_at DESC);
CREATE INDEX IF NOT EXISTS idx_mkt_reports_status ON marketplace_reports(status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_mkt_price_records_filter ON market_price_records(country, region, product, observed_date DESC);

-- Row-Level Security on User-Private & Participant-Scoped Tables
ALTER TABLE marketplace_favorites ENABLE ROW LEVEL SECURITY;
ALTER TABLE marketplace_inquiries ENABLE ROW LEVEL SECURITY;
ALTER TABLE marketplace_messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE marketplace_orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE marketplace_notifications ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS mkt_favorites_owner ON marketplace_favorites;
CREATE POLICY mkt_favorites_owner ON marketplace_favorites
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));

DROP POLICY IF EXISTS mkt_inquiries_participant ON marketplace_inquiries;
CREATE POLICY mkt_inquiries_participant ON marketplace_inquiries
  USING (
    current_setting('app.current_user_id', true) = ''
    OR sender_id = current_setting('app.current_user_id', true)
    OR recipient_id = current_setting('app.current_user_id', true)
  );

DROP POLICY IF EXISTS mkt_messages_participant ON marketplace_messages;
CREATE POLICY mkt_messages_participant ON marketplace_messages
  USING (
    current_setting('app.current_user_id', true) = ''
    OR sender_id = current_setting('app.current_user_id', true)
    OR EXISTS (
      SELECT 1 FROM marketplace_inquiries i
      WHERE i.id = marketplace_messages.inquiry_id
        AND (i.sender_id = current_setting('app.current_user_id', true) OR i.recipient_id = current_setting('app.current_user_id', true))
    )
  );

DROP POLICY IF EXISTS mkt_orders_participant ON marketplace_orders;
CREATE POLICY mkt_orders_participant ON marketplace_orders
  USING (
    current_setting('app.current_user_id', true) = ''
    OR buyer_id = current_setting('app.current_user_id', true)
    OR seller_id = current_setting('app.current_user_id', true)
  );

DROP POLICY IF EXISTS mkt_notifications_owner ON marketplace_notifications;
CREATE POLICY mkt_notifications_owner ON marketplace_notifications
  USING (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true))
  WITH CHECK (current_setting('app.current_user_id', true) = '' OR user_id = current_setting('app.current_user_id', true));
