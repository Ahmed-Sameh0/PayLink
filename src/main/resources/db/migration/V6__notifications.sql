CREATE TABLE notifications (
    id                 UNIQUEIDENTIFIER NOT NULL,
    payment_reference  VARCHAR(100)     NOT NULL,
    customer_id        VARCHAR(100)     NOT NULL,
    channel            VARCHAR(20)      NOT NULL,
    recipient_address  VARCHAR(255)     NOT NULL,
    event_type         VARCHAR(40)      NOT NULL,
    subject            VARCHAR(255)     NOT NULL,
    body               VARCHAR(2000)    NOT NULL,
    status             VARCHAR(30)      NOT NULL,
    attempt_count      INT              NOT NULL,
    retry_count        INT              NOT NULL,
    max_retries        INT              NOT NULL,
    last_error         VARCHAR(1000)    NULL,
    created_at         DATETIME2(6)     NOT NULL,
    updated_at         DATETIME2(6)     NOT NULL,
    sent_at            DATETIME2(6)     NULL,
    CONSTRAINT pk_notifications PRIMARY KEY (id)
);

CREATE INDEX ix_notifications_payment_reference ON notifications (payment_reference);
CREATE INDEX ix_notifications_status ON notifications (status);
