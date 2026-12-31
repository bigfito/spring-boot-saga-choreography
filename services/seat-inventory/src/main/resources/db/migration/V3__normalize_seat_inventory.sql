-- The theater and the screen depend on the show, not on each seat.
-- If the seats of a show do not agree on them, this fails: somebody has to decide which one is right.
CREATE TABLE show (
    show_id    VARCHAR(64) PRIMARY KEY,
    theater_id VARCHAR(64) NOT NULL,
    screen_id  VARCHAR(64) NOT NULL
);
INSERT INTO show (show_id, theater_id, screen_id)
SELECT DISTINCT show_id, theater_id, screen_id FROM seat_inventory;

ALTER TABLE seat_inventory
    DROP COLUMN theater_id,
    DROP COLUMN screen_id,
    ADD CONSTRAINT fk_seat_inventory_show FOREIGN KEY (show_id) REFERENCES show (show_id);
ALTER TABLE seat_inventory RENAME COLUMN last_updated TO updated_at;

-- Booking ids are UUIDs, except the ones of the demo seats: R__demo_seats.sql derives them in the same way.
ALTER TABLE seat_reservation
    ALTER COLUMN booking_id TYPE UUID USING booking_id::uuid,
    ADD CONSTRAINT ck_seat_reservation_amount CHECK (amount > 0);
ALTER TABLE seat_inventory ALTER COLUMN current_booking_id TYPE UUID USING
    CASE WHEN starts_with(current_booking_id, 'DEMO_BOOKING_') THEN md5(current_booking_id)::uuid
         ELSE current_booking_id::uuid END;

-- Seats held without a reservation, as the demo ones were. Theirs never expires, so they stay as they are.
INSERT INTO seat_reservation (booking_id, show_id, amount, status, expires_at, created_at, updated_at)
SELECT DISTINCT current_booking_id,
       show_id,
       1,
       CASE status WHEN 'RESERVED' THEN 'CONFIRMED' ELSE 'LOCKED' END,
       TIMESTAMPTZ '9999-12-31 00:00:00Z',
       now(),
       now()
FROM seat_inventory
WHERE current_booking_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM seat_reservation WHERE booking_id = current_booking_id);

ALTER TABLE seat_inventory
    ADD CONSTRAINT fk_seat_inventory_booking FOREIGN KEY (current_booking_id) REFERENCES seat_reservation (booking_id);

COMMENT ON COLUMN seat_reservation.amount IS 'Whole credits, without decimals';
COMMENT ON COLUMN seat_reservation.show_id IS
    'Not a foreign key: a booking of a show that does not exist is also stored, as REJECTED';
