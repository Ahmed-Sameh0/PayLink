ALTER TABLE payments
    ADD customer_id VARCHAR(100) NOT NULL DEFAULT '',
        biller_code VARCHAR(50)  NOT NULL DEFAULT '';

CREATE INDEX ix_payments_biller_created_at ON payments (biller_code, created_at);
CREATE INDEX ix_payments_customer_created_at ON payments (customer_id, created_at);

CREATE TABLE refund_requests (
    id                 UNIQUEIDENTIFIER NOT NULL,
    payment_reference  VARCHAR(100)     NOT NULL,
    customer_id        VARCHAR(100)     NOT NULL,
    reason             VARCHAR(1000)    NOT NULL,
    status             VARCHAR(30)      NOT NULL,
    requested_at       DATETIME2(6)     NOT NULL,
    decision_at        DATETIME2(6)     NULL,
    CONSTRAINT pk_refund_requests PRIMARY KEY (id),
    CONSTRAINT fk_refund_requests_payment FOREIGN KEY (payment_reference) REFERENCES payments (reference)
);
CREATE INDEX ix_refund_requests_payment ON refund_requests (payment_reference);

CREATE TABLE processed_callbacks (
    event_id      VARCHAR(150) NOT NULL,
    processed_at  DATETIME2(6) NOT NULL,
    CONSTRAINT pk_processed_callbacks PRIMARY KEY (event_id)
);