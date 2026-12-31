-- The public code identifies the booking in the three services, so it becomes the only key: booking_id means the
-- same everywhere and the internal number is no longer needed.
ALTER TABLE booking RENAME COLUMN booking_code TO booking_id;
ALTER TABLE booking ALTER COLUMN booking_id TYPE UUID USING booking_id::uuid;

-- The seats follow the new key. Their order is dropped because it means nothing to the saga.
-- Dropping a column also drops the constraints that use it.
ALTER TABLE booking_seat RENAME COLUMN booking_id TO old_booking_id;
ALTER TABLE booking_seat RENAME COLUMN seat_id TO seat_number;
ALTER TABLE booking_seat ADD COLUMN booking_id UUID;
UPDATE booking_seat SET booking_id = booking.booking_id FROM booking WHERE booking.id = old_booking_id;
ALTER TABLE booking_seat DROP COLUMN old_booking_id, DROP COLUMN seat_order;

ALTER TABLE booking DROP CONSTRAINT uk_booking_code, DROP COLUMN id;
ALTER TABLE booking ADD CONSTRAINT booking_pkey PRIMARY KEY (booking_id);
ALTER TABLE booking_seat
    ADD CONSTRAINT booking_seat_pkey PRIMARY KEY (booking_id, seat_number),
    ADD CONSTRAINT booking_seat_booking_id_fkey FOREIGN KEY (booking_id) REFERENCES booking (booking_id);

-- The moment in which the existing bookings finished is unknown: their creation is the only date we have.
ALTER TABLE booking ADD COLUMN updated_at TIMESTAMPTZ;
UPDATE booking SET updated_at = created_at;
ALTER TABLE booking ALTER COLUMN updated_at SET NOT NULL;

COMMENT ON COLUMN booking.amount IS 'Whole credits, without decimals';
