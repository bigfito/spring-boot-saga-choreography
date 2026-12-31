-- One row per booking: the primary key is what prevents a second charge.
CREATE TABLE payment (
    booking_id VARCHAR(255) PRIMARY KEY,
    amount     BIGINT      NOT NULL,
    status     VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT payment_status_check CHECK (status IN ('COMPLETED', 'DECLINED', 'REFUNDED', 'CANCELLED'))
);
