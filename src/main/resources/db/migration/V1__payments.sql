-- Person B's tables, written to match PaymentEntity / PaymentHistoryEntity exactly.
CREATE TABLE payments (
    reference              VARCHAR(100)  NOT NULL,
    idempotency_key        VARCHAR(150)  NOT NULL,
    bill_amount            DECIMAL(19,4) NOT NULL,
    bill_currency          VARCHAR(10)   NOT NULL,
    fee_amount             DECIMAL(19,4) NOT NULL,
    fee_currency           VARCHAR(10)   NOT NULL,
    total_amount           DECIMAL(19,4) NOT NULL,
    total_currency         VARCHAR(10)   NOT NULL,
    status                 VARCHAR(30)   NOT NULL,
    requery_attempt_count  INT           NOT NULL,
    created_at             DATETIME2(6)  NOT NULL,
    CONSTRAINT pk_payments PRIMARY KEY (reference),
    CONSTRAINT uk_payments_idempotency_key UNIQUE (idempotency_key)
);

CREATE TABLE payment_histories (
    id                 BIGINT IDENTITY(1,1) NOT NULL,
    payment_reference  VARCHAR(100)  NOT NULL,
    from_status        VARCHAR(30)   NOT NULL,
    to_status          VARCHAR(30)   NOT NULL,
    reason             VARCHAR(1000) NOT NULL,
    occurred_at        DATETIME2(6)  NOT NULL,
    CONSTRAINT pk_payment_histories PRIMARY KEY (id),
    CONSTRAINT fk_payment_histories_payment FOREIGN KEY (payment_reference) REFERENCES payments (reference)
);
CREATE INDEX ix_payment_histories_payment ON payment_histories (payment_reference);
