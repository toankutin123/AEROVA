\set ON_ERROR_STOP on
-- Run after db-seed. Read-only checks also work after normal user activity.
DO $$
BEGIN
  IF (SELECT count(*) FROM information_schema.tables WHERE table_schema='public' AND table_type='BASE TABLE') < 24 THEN
    RAISE EXCEPTION 'Missing application tables';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM app_settings WHERE setting_key='booking-v2-seeded') THEN
    RAISE EXCEPTION 'Full seed has not completed. Run docker compose run --rm db-seed';
  END IF;
  IF (SELECT count(*) FROM holiday_packages) < 31 OR (SELECT count(*) FROM flights) < 540 THEN
    RAISE EXCEPTION 'Incomplete holiday or flight seed';
  END IF;
  IF EXISTS (SELECT 1 FROM flights WHERE arrival<=departure OR origin=destination OR seats NOT BETWEEN 0 AND 120) THEN
    RAISE EXCEPTION 'Invalid flight schedule/inventory';
  END IF;
  IF EXISTS (
    SELECT 1 FROM flights f JOIN (
      SELECT flight_id,count(*) AS total,count(*) FILTER(WHERE NOT blocked AND order_id IS NULL) AS free
      FROM flight_seats GROUP BY flight_id
    ) s ON s.flight_id=f.id WHERE s.total<>120 OR s.free<>f.seats
  ) THEN RAISE EXCEPTION 'Seat map and available seat count do not agree'; END IF;
  IF EXISTS (
    SELECT 1 FROM booking_orders o WHERE o.total<>(SELECT sum(b.total) FROM flight_bookings b WHERE b.order_id=o.id)
  ) THEN RAISE EXCEPTION 'Order and leg totals do not agree'; END IF;
  IF EXISTS (
    SELECT 1 FROM trip_reviews r JOIN transfer_requests t ON t.id=r.transfer_id
    WHERE t.status<>'COMPLETED' OR r.driver_id IS DISTINCT FROM t.driver_id OR r.customer_id<>t.customer_id
  ) THEN RAISE EXCEPTION 'Review does not belong to completed customer/driver trip'; END IF;
  RAISE NOTICE 'PASS: schema, seed markers, schedules, inventory, booking totals and review relationships';
END $$;
SELECT 'app_users' AS table_name,count(*) AS rows FROM app_users
UNION ALL SELECT 'holiday_packages',count(*) FROM holiday_packages
UNION ALL SELECT 'flights',count(*) FROM flights
UNION ALL SELECT 'flight_bookings',count(*) FROM flight_bookings
UNION ALL SELECT 'booking_orders',count(*) FROM booking_orders
UNION ALL SELECT 'driver_profiles',count(*) FROM driver_profiles
UNION ALL SELECT 'transfer_requests',count(*) FROM transfer_requests
UNION ALL SELECT 'payments',count(*) FROM payments
UNION ALL SELECT 'trip_reviews',count(*) FROM trip_reviews
UNION ALL SELECT 'driver_activity',count(*) FROM driver_activity
UNION ALL SELECT 'site_content',count(*) FROM site_content;
SELECT * FROM v_driver_monthly_revenue ORDER BY month DESC,driver_id;
