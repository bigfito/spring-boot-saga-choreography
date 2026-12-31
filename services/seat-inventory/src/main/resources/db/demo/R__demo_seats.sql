-- Demo seats: three shows with five seats each. In every show one seat is held and another one is sold.
-- Existing rows are never touched, so running it again neither duplicates nor resets them.
WITH demo_show (show_id, seat_row, theater_id, screen_id, held_seat, sold_seat) AS (
    VALUES ('SHOW_101', 'A', 'THEATER_1', 'SCREEN_1', 3, 4),
           ('SHOW_202', 'B', 'THEATER_1', 'SCREEN_2', 3, 5),
           ('SHOW_303', 'C', 'THEATER_2', 'SCREEN_3', 2, 4)
), demo_seat AS (
    SELECT show_id,
           seat_row || seat AS seat_number,
           CASE seat WHEN held_seat THEN 'LOCKED' WHEN sold_seat THEN 'RESERVED' ELSE 'AVAILABLE' END AS status,
           -- Derived from its name, so the same seat always has the same booking.
           CASE WHEN seat IN (held_seat, sold_seat) THEN md5('DEMO_BOOKING_' || seat_row || seat)::uuid END
               AS booking_id
    FROM demo_show CROSS JOIN generate_series(1, 5) AS seat
), new_shows AS (
    INSERT INTO show (show_id, theater_id, screen_id)
    SELECT show_id, theater_id, screen_id FROM demo_show
    ON CONFLICT DO NOTHING
), new_reservations AS (
    -- They never expire: that is what keeps these seats held and sold forever.
    INSERT INTO seat_reservation (booking_id, show_id, amount, status, expires_at, created_at, updated_at)
    SELECT booking_id,
           show_id,
           1,
           CASE status WHEN 'RESERVED' THEN 'CONFIRMED' ELSE 'LOCKED' END,
           TIMESTAMPTZ '9999-12-31 00:00:00Z',
           now(),
           now()
    FROM demo_seat
    WHERE booking_id IS NOT NULL
    ON CONFLICT DO NOTHING
)
INSERT INTO seat_inventory (show_id, seat_number, status, current_booking_id, updated_at)
SELECT show_id, seat_number, status, booking_id, now()
FROM demo_seat
ORDER BY show_id, seat_number
ON CONFLICT DO NOTHING;
