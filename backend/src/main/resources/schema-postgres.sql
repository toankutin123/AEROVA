CREATE TABLE IF NOT EXISTS app_users (
  id BIGSERIAL PRIMARY KEY,
  display_name VARCHAR(80) NOT NULL,
  email VARCHAR(254) NOT NULL UNIQUE,
  password_hash VARCHAR(512) NOT NULL,
  session_version INTEGER NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS password_reset_tokens (
  token_hash VARCHAR(64) PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
  expires_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_reset_user ON password_reset_tokens(user_id);

ALTER TABLE app_users ADD COLUMN IF NOT EXISTS role VARCHAR(10) NOT NULL DEFAULT 'USER';
ALTER TABLE app_users ADD COLUMN IF NOT EXISTS enabled BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE app_users ADD COLUMN IF NOT EXISTS phone VARCHAR(20) NOT NULL DEFAULT '';

CREATE TABLE IF NOT EXISTS holiday_packages (
  id VARCHAR(60) PRIMARY KEY,
  payload TEXT NOT NULL,
  enabled BOOLEAN NOT NULL DEFAULT FALSE,
  version INTEGER NOT NULL DEFAULT 0,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS saved_plans (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
  package_id VARCHAR(60) NOT NULL REFERENCES holiday_packages(id),
  payload TEXT NOT NULL,
  saved_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE(user_id, package_id)
);

CREATE TABLE IF NOT EXISTS app_settings (
  setting_key VARCHAR(60) PRIMARY KEY,
  setting_value VARCHAR(100) NOT NULL
);
INSERT INTO app_settings(setting_key, setting_value)
VALUES ('admin-lock', '1')
ON CONFLICT (setting_key) DO NOTHING;

CREATE TABLE IF NOT EXISTS driver_profiles (
  user_id BIGINT PRIMARY KEY REFERENCES app_users(id) ON DELETE CASCADE,
  status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
  rejection_reason VARCHAR(500) NOT NULL DEFAULT '',
  phone VARCHAR(20) NOT NULL,
  vehicle_type VARCHAR(30) NOT NULL,
  passenger_capacity INTEGER NOT NULL,
  service_area VARCHAR(40) NOT NULL,
  ready BOOLEAN NOT NULL DEFAULT FALSE,
  encrypted_payload TEXT NOT NULL,
  version INTEGER NOT NULL DEFAULT 0,
  submitted_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  reviewed_at TIMESTAMPTZ,
  reviewed_by BIGINT REFERENCES app_users(id)
);

CREATE TABLE IF NOT EXISTS transfer_requests (
  id BIGSERIAL PRIMARY KEY,
  customer_id BIGINT NOT NULL REFERENCES app_users(id),
  driver_id BIGINT REFERENCES app_users(id),
  direction VARCHAR(24) NOT NULL,
  airport VARCHAR(40) NOT NULL,
  pickup_date DATE NOT NULL,
  pickup_time TIME NOT NULL,
  pickup_address VARCHAR(300) NOT NULL,
  dropoff_address VARCHAR(300) NOT NULL,
  flight_code VARCHAR(20) NOT NULL DEFAULT '',
  passengers INTEGER NOT NULL,
  large_luggage INTEGER NOT NULL DEFAULT 0,
  small_luggage INTEGER NOT NULL DEFAULT 0,
  vehicle_type VARCHAR(30) NOT NULL,
  contact_name VARCHAR(80) NOT NULL,
  contact_phone VARCHAR(20) NOT NULL,
  child_seat BOOLEAN NOT NULL DEFAULT FALSE,
  note VARCHAR(500) NOT NULL DEFAULT '',
  price BIGINT NOT NULL,
  status VARCHAR(24) NOT NULL DEFAULT 'WAITING_DRIVER',
  pickup_code_hash VARCHAR(64) NOT NULL,
  cancel_reason VARCHAR(500) NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  accepted_at TIMESTAMPTZ,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  pickup_code_encrypted TEXT,
  driver_snapshot TEXT,
  code_attempts INTEGER NOT NULL DEFAULT 0,
  code_locked_until TIMESTAMPTZ,
  version INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_transfer_customer ON transfer_requests(customer_id, created_at);
CREATE INDEX IF NOT EXISTS idx_transfer_driver ON transfer_requests(driver_id, pickup_date, pickup_time);

CREATE TABLE IF NOT EXISTS app_notifications (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
  title VARCHAR(160) NOT NULL,
  message VARCHAR(1000) NOT NULL,
  link VARCHAR(200) NOT NULL DEFAULT '',
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  category VARCHAR(20) NOT NULL DEFAULT 'SYSTEM'
);
CREATE INDEX IF NOT EXISTS idx_notification_user ON app_notifications(user_id, created_at);

CREATE TABLE IF NOT EXISTS transport_mutex (id INTEGER PRIMARY KEY);
INSERT INTO transport_mutex(id)
VALUES (1)
ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS transfer_rates (
  id INTEGER PRIMARY KEY,
  sedan BIGINT NOT NULL,
  suv BIGINT NOT NULL,
  mpv BIGINT NOT NULL,
  van BIGINT NOT NULL,
  han BIGINT NOT NULL,
  sgn BIGINT NOT NULL,
  dad BIGINT NOT NULL,
  pqc BIGINT NOT NULL,
  dli BIGINT NOT NULL,
  child_seat BIGINT NOT NULL,
  extra_luggage BIGINT NOT NULL,
  version INTEGER NOT NULL DEFAULT 0
);
INSERT INTO transfer_rates(id, sedan, suv, mpv, van, han, sgn, dad, pqc, dli, child_seat, extra_luggage)
VALUES (1, 350000, 500000, 600000, 800000, 100000, 100000, 50000, 80000, 80000, 50000, 100000)
ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS booking_orders (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
  pnr VARCHAR(12) NOT NULL UNIQUE,
  request_key VARCHAR(80) NOT NULL,
  request_hash VARCHAR(64) NOT NULL,
  status VARCHAR(24) NOT NULL,
  total BIGINT NOT NULL,
  expires_at TIMESTAMPTZ NOT NULL,
  contact_name VARCHAR(80) NOT NULL,
  contact_email VARCHAR(254) NOT NULL,
  contact_phone VARCHAR(20) NOT NULL,
  ticket_token VARCHAR(64) NOT NULL UNIQUE,
  cancellation_reason VARCHAR(500) NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE(user_id, request_key)
);

CREATE TABLE IF NOT EXISTS flights (
  id BIGSERIAL PRIMARY KEY,
  code VARCHAR(16) NOT NULL,
  origin VARCHAR(3) NOT NULL,
  destination VARCHAR(3) NOT NULL,
  departure TIMESTAMPTZ NOT NULL,
  arrival TIMESTAMPTZ NOT NULL,
  price BIGINT NOT NULL CHECK(price > 0),
  seats INTEGER NOT NULL CHECK(seats >= 0),
  status VARCHAR(16) NOT NULL DEFAULT 'SCHEDULED',
  business_price BIGINT CHECK(business_price > 0),
  version BIGINT NOT NULL DEFAULT 0,
  UNIQUE(code, departure)
);

CREATE TABLE IF NOT EXISTS flight_bookings (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
  flight_id BIGINT NOT NULL REFERENCES flights(id),
  passengers INTEGER NOT NULL CHECK(passengers BETWEEN 1 AND 9),
  total BIGINT NOT NULL CHECK(total > 0),
  status VARCHAR(24) NOT NULL DEFAULT 'PENDING_PAYMENT',
  request_key VARCHAR(80) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE(user_id, request_key)
);
ALTER TABLE flight_bookings ADD COLUMN IF NOT EXISTS order_id BIGINT REFERENCES booking_orders(id) ON DELETE CASCADE;
ALTER TABLE flight_bookings ADD COLUMN IF NOT EXISTS cabin VARCHAR(16) NOT NULL DEFAULT 'ECONOMY';

CREATE TABLE IF NOT EXISTS payments (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
  booking_id BIGINT UNIQUE REFERENCES flight_bookings(id) ON DELETE CASCADE,
  transfer_id BIGINT UNIQUE REFERENCES transfer_requests(id) ON DELETE CASCADE,
  amount BIGINT NOT NULL CHECK(amount > 0),
  method VARCHAR(24) NOT NULL,
  status VARCHAR(16) NOT NULL,
  reference VARCHAR(80) NOT NULL UNIQUE,
  paid_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CHECK((booking_id IS NOT NULL AND transfer_id IS NULL) OR (booking_id IS NULL AND transfer_id IS NOT NULL))
);

CREATE TABLE IF NOT EXISTS trip_reviews (
  id BIGSERIAL PRIMARY KEY,
  transfer_id BIGINT NOT NULL UNIQUE REFERENCES transfer_requests(id) ON DELETE CASCADE,
  customer_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
  driver_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
  driver_rating INTEGER NOT NULL CHECK(driver_rating BETWEEN 1 AND 5),
  quality_rating INTEGER NOT NULL CHECK(quality_rating BETWEEN 1 AND 5),
  comment VARCHAR(1000) NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_payment_date ON payments(paid_at);
CREATE INDEX IF NOT EXISTS idx_booking_date ON flight_bookings(created_at);
CREATE INDEX IF NOT EXISTS idx_notification_day ON app_notifications(user_id, created_at, category);

CREATE TABLE IF NOT EXISTS booking_passengers (
  id BIGSERIAL PRIMARY KEY,
  order_id BIGINT NOT NULL REFERENCES booking_orders(id) ON DELETE CASCADE,
  passenger_index INTEGER NOT NULL,
  full_name VARCHAR(80) NOT NULL,
  date_of_birth DATE NOT NULL,
  gender VARCHAR(12) NOT NULL,
  document_encrypted TEXT NOT NULL,
  UNIQUE(order_id, passenger_index)
);

CREATE TABLE IF NOT EXISTS flight_seats (
  flight_id BIGINT NOT NULL REFERENCES flights(id) ON DELETE CASCADE,
  seat_code VARCHAR(4) NOT NULL,
  cabin VARCHAR(16) NOT NULL,
  blocked BOOLEAN NOT NULL DEFAULT FALSE,
  order_id BIGINT REFERENCES booking_orders(id) ON DELETE CASCADE,
  PRIMARY KEY(flight_id, seat_code)
);

CREATE TABLE IF NOT EXISTS passenger_seats (
  booking_id BIGINT NOT NULL REFERENCES flight_bookings(id) ON DELETE CASCADE,
  passenger_index INTEGER NOT NULL,
  seat_code VARCHAR(4) NOT NULL,
  PRIMARY KEY(booking_id, passenger_index),
  UNIQUE(booking_id, seat_code)
);

CREATE TABLE IF NOT EXISTS payment_refunds (
  id BIGSERIAL PRIMARY KEY,
  payment_id BIGINT NOT NULL UNIQUE REFERENCES payments(id) ON DELETE CASCADE,
  amount BIGINT NOT NULL CHECK(amount >= 0),
  fee BIGINT NOT NULL CHECK(fee >= 0),
  reference VARCHAR(80) NOT NULL UNIQUE,
  refunded_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS driver_activity (
  id BIGSERIAL PRIMARY KEY,
  driver_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
  transfer_id BIGINT REFERENCES transfer_requests(id) ON DELETE CASCADE,
  event_type VARCHAR(32) NOT NULL,
  message VARCHAR(500) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_driver_activity ON driver_activity(driver_id, created_at);
CREATE INDEX IF NOT EXISTS idx_order_expiry ON booking_orders(status, expires_at);
CREATE INDEX IF NOT EXISTS idx_refund_date ON payment_refunds(refunded_at);

CREATE TABLE IF NOT EXISTS booking_events (
  id BIGSERIAL PRIMARY KEY,
  order_id BIGINT NOT NULL REFERENCES booking_orders(id) ON DELETE CASCADE,
  event_type VARCHAR(24) NOT NULL,
  message VARCHAR(500) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS flight_changes (
  id BIGSERIAL PRIMARY KEY,
  flight_id BIGINT NOT NULL REFERENCES flights(id) ON DELETE CASCADE,
  old_departure TIMESTAMPTZ NOT NULL,
  old_arrival TIMESTAMPTZ NOT NULL,
  new_departure TIMESTAMPTZ NOT NULL,
  new_arrival TIMESTAMPTZ NOT NULL,
  old_status VARCHAR(16) NOT NULL,
  new_status VARCHAR(16) NOT NULL,
  reason VARCHAR(500) NOT NULL,
  actor_id BIGINT REFERENCES app_users(id) ON DELETE SET NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS flight_impacts (
  id BIGSERIAL PRIMARY KEY,
  change_id BIGINT NOT NULL REFERENCES flight_changes(id) ON DELETE CASCADE,
  booking_id BIGINT NOT NULL REFERENCES flight_bookings(id) ON DELETE CASCADE,
  status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
  customer_note VARCHAR(500) NOT NULL DEFAULT '',
  replacement_flight_id BIGINT REFERENCES flights(id),
  notified_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  responded_at TIMESTAMPTZ,
  UNIQUE(change_id, booking_id)
);
CREATE INDEX IF NOT EXISTS idx_flight_impacts_booking ON flight_impacts(booking_id, status);

-- Original home-page reference content. Does not represent live flight inventory.
CREATE TABLE IF NOT EXISTS site_content (
  content_key VARCHAR(60) PRIMARY KEY,
  payload JSONB NOT NULL,
  source_file VARCHAR(200) NOT NULL,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_flight_route_departure ON flights(origin,destination,departure);
CREATE INDEX IF NOT EXISTS idx_flight_bookings_order ON flight_bookings(order_id);
CREATE INDEX IF NOT EXISTS idx_trip_reviews_driver ON trip_reviews(driver_id,created_at);

-- Holidays use a separate ledger so existing flight/transfer payment constraints stay intact.
CREATE TABLE IF NOT EXISTS holiday_orders (
 id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
 user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
 request_key VARCHAR(80) NOT NULL, request_payload TEXT NOT NULL,
 package_id VARCHAR(60) NOT NULL REFERENCES holiday_packages(id), snapshot TEXT NOT NULL,
 total BIGINT NOT NULL CHECK(total>0), status VARCHAR(24) NOT NULL DEFAULT 'PENDING_PAYMENT',
 contact_name VARCHAR(80) NOT NULL, contact_email VARCHAR(254) NOT NULL, contact_phone VARCHAR(20) NOT NULL,
 departure_date DATE NOT NULL, expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(user_id,request_key)
);
CREATE TABLE IF NOT EXISTS holiday_payments (
 id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
 holiday_order_id BIGINT NOT NULL UNIQUE REFERENCES holiday_orders(id) ON DELETE CASCADE,
 user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
 amount BIGINT NOT NULL CHECK(amount>0), method VARCHAR(24) NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'SUCCEEDED', reference VARCHAR(80) NOT NULL UNIQUE,
 paid_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
 refunded_at TIMESTAMP WITH TIME ZONE, refund_reference VARCHAR(80) UNIQUE
);
CREATE TABLE IF NOT EXISTS holiday_order_events (
 id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
 order_id BIGINT NOT NULL REFERENCES holiday_orders(id) ON DELETE CASCADE,
 event_type VARCHAR(24) NOT NULL, message VARCHAR(500) NOT NULL,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_holiday_payment_day ON holiday_payments(paid_at);
CREATE INDEX IF NOT EXISTS idx_holiday_order_user ON holiday_orders(user_id,created_at);
-- Voucher được phát cho mọi tài khoản hoặc một khách cụ thể; mỗi đơn tối đa một mã.
CREATE TABLE IF NOT EXISTS vouchers (
 code VARCHAR(32) PRIMARY KEY, scope VARCHAR(12) NOT NULL, kind VARCHAR(12) NOT NULL,
 discount_value BIGINT NOT NULL, max_discount BIGINT NOT NULL, min_spend BIGINT NOT NULL DEFAULT 0,
 max_uses INTEGER NOT NULL, recipient_id BIGINT REFERENCES app_users(id) ON DELETE CASCADE,
 starts_at TIMESTAMPTZ NOT NULL, ends_at TIMESTAMPTZ NOT NULL,
 enabled BOOLEAN NOT NULL DEFAULT TRUE, created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS voucher_applications (
 id BIGSERIAL PRIMARY KEY,
 code VARCHAR(32) NOT NULL REFERENCES vouchers(code), user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
 booking_order_id BIGINT UNIQUE REFERENCES booking_orders(id) ON DELETE CASCADE,
 holiday_order_id BIGINT UNIQUE REFERENCES holiday_orders(id) ON DELETE CASCADE,
 original_total BIGINT NOT NULL, discount BIGINT NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CHECK ((booking_order_id IS NULL) <> (holiday_order_id IS NULL))
);
CREATE INDEX IF NOT EXISTS idx_voucher_applications_code ON voucher_applications(code,user_id);

-- Một đánh giá cho mỗi combo đã sử dụng và thanh toán thành công.
CREATE TABLE IF NOT EXISTS holiday_reviews (
 id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
 order_id BIGINT NOT NULL UNIQUE REFERENCES holiday_orders(id) ON DELETE CASCADE,
 user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
 rating INTEGER NOT NULL CHECK(rating BETWEEN 1 AND 5),
 stay_rating INTEGER NOT NULL CHECK(stay_rating BETWEEN 1 AND 5),
 comment VARCHAR(1000) NOT NULL DEFAULT '',
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_holiday_reviews_user ON holiday_reviews(user_id,created_at);

-- One issued e-ticket per passenger per leg; survives a rebooking of the same leg.
CREATE TABLE IF NOT EXISTS flight_tickets (
 ticket_number VARCHAR(40) PRIMARY KEY,
 booking_id BIGINT NOT NULL REFERENCES flight_bookings(id) ON DELETE CASCADE,
 passenger_index INTEGER NOT NULL,
 issued_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(booking_id,passenger_index)
);

-- Transfer km pricing: additive migration; existing trips keep their booked price.
ALTER TABLE transfer_requests ADD COLUMN IF NOT EXISTS pickup_region VARCHAR(40);
ALTER TABLE transfer_requests ADD COLUMN IF NOT EXISTS route_id VARCHAR(60);
ALTER TABLE transfer_requests ADD COLUMN IF NOT EXISTS distance_km DECIMAL(8,2);
ALTER TABLE transfer_requests ADD COLUMN IF NOT EXISTS fare_snapshot TEXT;
ALTER TABLE transfer_rates ADD COLUMN IF NOT EXISTS sedan_per_km BIGINT NOT NULL DEFAULT 12000;
ALTER TABLE transfer_rates ADD COLUMN IF NOT EXISTS suv_per_km BIGINT NOT NULL DEFAULT 15000;
ALTER TABLE transfer_rates ADD COLUMN IF NOT EXISTS mpv_per_km BIGINT NOT NULL DEFAULT 18000;
ALTER TABLE transfer_rates ADD COLUMN IF NOT EXISTS van_per_km BIGINT NOT NULL DEFAULT 22000;

-- Admin analytics: range queries and operational queues. Additive for existing databases.
CREATE INDEX IF NOT EXISTS idx_analytics_users_created ON app_users(role,created_at);
CREATE INDEX IF NOT EXISTS idx_analytics_orders_created ON booking_orders(created_at);
CREATE INDEX IF NOT EXISTS idx_analytics_transfers_created ON transfer_requests(created_at);
CREATE INDEX IF NOT EXISTS idx_analytics_transfers_status ON transfer_requests(status,updated_at);
CREATE INDEX IF NOT EXISTS idx_analytics_holiday_created ON holiday_orders(created_at);
CREATE INDEX IF NOT EXISTS idx_analytics_holiday_refunded ON holiday_payments(refunded_at);
CREATE INDEX IF NOT EXISTS idx_analytics_review_created ON trip_reviews(created_at);

-- Flight-linked transfers: additive; historical manual trips remain valid.
ALTER TABLE transfer_requests ADD COLUMN IF NOT EXISTS booking_id BIGINT REFERENCES flight_bookings(id);
ALTER TABLE transfer_requests ADD COLUMN IF NOT EXISTS flight_snapshot TEXT;
ALTER TABLE transfer_requests ADD COLUMN IF NOT EXISTS vehicle_recommendation TEXT;
CREATE INDEX IF NOT EXISTS idx_transfer_booking_direction ON transfer_requests(booking_id,direction,status);

-- Personalization is scoped to the authenticated account. No booking tables altered.
CREATE TABLE IF NOT EXISTS user_travel_preferences (
 user_id BIGINT PRIMARY KEY REFERENCES app_users(id) ON DELETE CASCADE,
 payload TEXT NOT NULL, version INTEGER NOT NULL DEFAULT 0, updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS user_recommendation_events (
 user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE, package_id VARCHAR(60) NOT NULL,
 liked BOOLEAN NOT NULL DEFAULT FALSE, hidden BOOLEAN NOT NULL DEFAULT FALSE, updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(user_id,package_id)
);
CREATE TABLE IF NOT EXISTS ai_memory_proposals (
 id VARCHAR(36) PRIMARY KEY, user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
 payload TEXT NOT NULL, base_version INTEGER NOT NULL, expires_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE TABLE IF NOT EXISTS ai_daily_usage (
 user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE, usage_day DATE NOT NULL, requests INTEGER NOT NULL,
 PRIMARY KEY(user_id,usage_day)
);

-- Người dùng yêu cầu thông báo khi xuất hiện chuyến theo tuyến, ngày và khoảng giờ Việt Nam.
CREATE TABLE IF NOT EXISTS flight_watches (
 id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
 user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
 origin VARCHAR(3) NOT NULL, destination VARCHAR(3) NOT NULL,
 travel_date DATE NOT NULL, from_time TIME NOT NULL, to_time TIME NOT NULL, max_price BIGINT,
 status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE', matched_flight_id BIGINT REFERENCES flights(id),
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 matched_at TIMESTAMPTZ
);
ALTER TABLE flight_watches ADD COLUMN IF NOT EXISTS max_price BIGINT;
CREATE INDEX IF NOT EXISTS idx_flight_watch_match ON flight_watches(status,origin,destination,travel_date);

-- Một đánh giá thật cho mỗi chặng vé; chỉ khách có booking đã thanh toán mới được gửi.
CREATE TABLE IF NOT EXISTS flight_reviews (
 id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
 booking_id BIGINT NOT NULL UNIQUE REFERENCES flight_bookings(id) ON DELETE CASCADE,
 flight_id BIGINT NOT NULL REFERENCES flights(id),
 user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
 rating INTEGER NOT NULL CHECK(rating BETWEEN 1 AND 5),
 comfort_rating INTEGER NOT NULL CHECK(comfort_rating BETWEEN 1 AND 5),
 comment VARCHAR(1000) NOT NULL DEFAULT '',
 public_comment BOOLEAN NOT NULL DEFAULT FALSE,
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
ALTER TABLE flight_reviews ADD COLUMN IF NOT EXISTS public_comment BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX IF NOT EXISTS idx_flight_review_route ON flight_reviews(flight_id,created_at);

-- Lưu hành động do admin duyệt dựa trên phân tích đánh giá tài xế.
CREATE TABLE IF NOT EXISTS driver_review_actions (
 id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
 driver_id BIGINT NOT NULL REFERENCES app_users(id),
 admin_id BIGINT NOT NULL REFERENCES app_users(id),
 action_type VARCHAR(12) NOT NULL CHECK(action_type IN ('PRAISE','COACH')),
 note VARCHAR(300) NOT NULL,
 review_count INTEGER NOT NULL,
 average_rating DECIMAL(3,1) NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_driver_review_actions_driver ON driver_review_actions(driver_id,created_at);

-- Hội thoại và bộ nhớ AI theo tài khoản; migration bổ sung, không xóa dữ liệu đặt vé.
CREATE TABLE IF NOT EXISTS ai_conversations (
 id VARCHAR(36) PRIMARY KEY, user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
 scope VARCHAR(12) NOT NULL CHECK(scope IN ('TRAVEL','ADMIN')), title VARCHAR(100) NOT NULL,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_ai_conversations_owner ON ai_conversations(user_id,scope,updated_at);
CREATE TABLE IF NOT EXISTS ai_messages (
 id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
 conversation_id VARCHAR(36) NOT NULL REFERENCES ai_conversations(id) ON DELETE CASCADE,
 role VARCHAR(12) NOT NULL CHECK(role IN ('user','assistant')), payload TEXT NOT NULL,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_ai_messages_conversation ON ai_messages(conversation_id,id);
CREATE TABLE IF NOT EXISTS ai_memory_settings (
 user_id BIGINT PRIMARY KEY REFERENCES app_users(id) ON DELETE CASCADE,
 enabled BOOLEAN NOT NULL DEFAULT TRUE, version INTEGER NOT NULL DEFAULT 0
);
-- Bổ sung an toàn trên database cũ: lịch sử chuyến đi chỉ dùng khi khách tự bật.
ALTER TABLE ai_memory_settings ADD COLUMN IF NOT EXISTS history_enabled BOOLEAN NOT NULL DEFAULT FALSE;
CREATE TABLE IF NOT EXISTS ai_travel_memories (
 id VARCHAR(36) PRIMARY KEY, user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
 text VARCHAR(500) NOT NULL, created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS ai_note_proposals (
 id VARCHAR(36) PRIMARY KEY, user_id BIGINT NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
 payload TEXT NOT NULL, expires_at TIMESTAMP WITH TIME ZONE NOT NULL
);
