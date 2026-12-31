-- Demo seats: three shows with five seats each. In every show one seat is held and another one is sold.
-- Existing seats are never touched, so running it again neither duplicates nor resets them.
WITH demo_show (show_id, seat_row, theater_id, screen_id, held_seat, sold_seat) AS (
    VALUES ('SHOW_101', 'A', 'THEATER_1', 'SCREEN_1', 3, 4),
           ('SHOW_202', 'B', 'THEATER_1', 'SCREEN_2', 3, 5),
           ('SHOW_303', 'C', 'THEATER_2', 'SCREEN_3', 2, 4)
)
INSERT INTO seat_inventory (theater_id, show_id, seat_number, screen_id, status, current_booking_id, last_updated)
SELECT theater_id,
       show_id,
       seat_row || seat,
       screen_id,
       CASE seat WHEN held_seat THEN 'LOCKED' WHEN sold_seat THEN 'RESERVED' ELSE 'AVAILABLE' END,
       CASE WHEN seat IN (held_seat, sold_seat) THEN 'DEMO_BOOKING_' || seat_row || seat END,
       now()
FROM demo_show CROSS JOIN generate_series(1, 5) AS seat
ORDER BY show_id, seat
ON CONFLICT DO NOTHING;
