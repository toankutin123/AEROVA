-- Data exploration in Adminer / pgAdmin / DBeaver. Amounts are integer VND.
SELECT table_name FROM information_schema.tables WHERE table_schema='public' AND table_type='BASE TABLE' ORDER BY table_name;
SELECT id,display_name,email,role,enabled FROM app_users ORDER BY id;
SELECT * FROM v_holiday_catalog ORDER BY city,id;
SELECT code,origin,destination,departure,arrival,price,seats FROM flights
WHERE departure >= CURRENT_TIMESTAMP ORDER BY departure LIMIT 30;
SELECT * FROM v_driver_statistics ORDER BY user_id;
SELECT * FROM v_driver_monthly_revenue ORDER BY month DESC;
SELECT a.created_at,u.display_name,a.transfer_id,a.event_type,a.message
FROM driver_activity a JOIN app_users u ON u.id=a.driver_id ORDER BY a.created_at DESC LIMIT 50;
SELECT r.driver_rating,r.quality_rating,r.comment,c.display_name AS customer,d.display_name AS driver
FROM trip_reviews r JOIN app_users c ON c.id=r.customer_id JOIN app_users d ON d.id=r.driver_id;
SELECT content_key,jsonb_array_length(payload) AS items,source_file FROM site_content;
