ALTER TABLE payment
    ALTER COLUMN booking_id TYPE UUID USING booking_id::uuid,
    ADD CONSTRAINT ck_payment_amount CHECK (amount > 0);

COMMENT ON COLUMN payment.amount IS 'Whole credits, without decimals';
