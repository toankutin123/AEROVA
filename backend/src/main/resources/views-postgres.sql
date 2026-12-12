-- Inspect these views in Adminer. Revenue is counted by payment month in Vietnam.
CREATE OR REPLACE VIEW v_holiday_catalog AS
SELECT id, enabled, version, payload::jsonb->>'city' AS city,
       payload::jsonb->>'title' AS title, payload::jsonb->>'airport' AS airport,
       (payload::jsonb->>'nights')::int AS nights,
       (payload::jsonb->>'roomRate')::bigint AS room_rate,
       (payload::jsonb->>'discount')::bigint AS discount, updated_at
FROM holiday_packages;

CREATE OR REPLACE VIEW v_driver_monthly_revenue AS
SELECT t.driver_id, u.display_name,
       to_char(p.paid_at AT TIME ZONE 'Asia/Ho_Chi_Minh','YYYY-MM') AS month,
       count(*) AS paid_trips, sum(p.amount) AS revenue
FROM payments p JOIN transfer_requests t ON t.id=p.transfer_id
JOIN app_users u ON u.id=t.driver_id
WHERE p.status='SUCCEEDED'
GROUP BY t.driver_id,u.display_name,to_char(p.paid_at AT TIME ZONE 'Asia/Ho_Chi_Minh','YYYY-MM');

-- Separate correlated aggregates avoid multiplying trips when joining reviews/payments.
CREATE OR REPLACE VIEW v_driver_statistics AS
SELECT d.user_id,u.display_name,d.status,d.service_area,
  (SELECT count(DISTINCT a.transfer_id) FROM driver_activity a WHERE a.driver_id=d.user_id AND a.event_type='ACCEPTED') AS accepted_trips,
  (SELECT count(*) FROM transfer_requests t WHERE t.driver_id=d.user_id AND t.status='COMPLETED') AS completed_trips,
  (SELECT count(*) FROM trip_reviews r WHERE r.driver_id=d.user_id) AS review_count,
  (SELECT round(avg(r.driver_rating),2) FROM trip_reviews r WHERE r.driver_id=d.user_id) AS driver_rating
FROM driver_profiles d JOIN app_users u ON u.id=d.user_id;
