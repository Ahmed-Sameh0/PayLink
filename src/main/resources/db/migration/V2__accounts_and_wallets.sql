-- Accounts & Wallet module (Person A). Balances are NEVER stored: they are SUMs over ledger_entries.

CREATE TABLE users (
    user_id             UNIQUEIDENTIFIER NOT NULL,
    full_name           VARCHAR(120)  NOT NULL,
    phone_number        VARCHAR(20)   NOT NULL,
    email               VARCHAR(150)  NULL,
    password_hash       VARCHAR(255)  NOT NULL,
    role                VARCHAR(20)   NOT NULL,
    verification_level  VARCHAR(20)   NOT NULL,
    terminal_id         VARCHAR(50)   NULL,
    created_at          DATETIME2(6)  NOT NULL,
    CONSTRAINT pk_users PRIMARY KEY (user_id),
    CONSTRAINT uk_users_phone UNIQUE (phone_number),
    CONSTRAINT ck_users_role CHECK (role IN ('CUSTOMER','AGENT','ADMIN','SUPPORT')),
    CONSTRAINT ck_users_level CHECK (verification_level IN ('BASIC','VERIFIED'))
);

-- Replaces the ERD's is_blocked / blocked_until columns so the block source, reason and history are kept.
CREATE TABLE account_blocks (
    block_id       UNIQUEIDENTIFIER NOT NULL,
    user_id        UNIQUEIDENTIFIER NOT NULL,
    source         VARCHAR(20)   NOT NULL,
    reason         VARCHAR(500)  NOT NULL,
    blocked_at     DATETIME2(6)  NOT NULL,
    blocked_until  DATETIME2(6)  NULL,
    lifted_at      DATETIME2(6)  NULL,
    CONSTRAINT pk_account_blocks PRIMARY KEY (block_id),
    CONSTRAINT fk_account_blocks_user FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ck_account_blocks_source CHECK (source IN ('VELOCITY','SUPPORT'))
);
CREATE INDEX ix_account_blocks_user ON account_blocks (user_id);

CREATE TABLE wallets (
    wallet_id   UNIQUEIDENTIFIER NOT NULL,
    user_id     UNIQUEIDENTIFIER NOT NULL,
    currency    CHAR(3)       NOT NULL,
    status      VARCHAR(20)   NOT NULL,
    created_at  DATETIME2(6)  NOT NULL,
    CONSTRAINT pk_wallets PRIMARY KEY (wallet_id),
    CONSTRAINT uk_wallets_user UNIQUE (user_id),
    CONSTRAINT fk_wallets_user FOREIGN KEY (user_id) REFERENCES users (user_id)
);

-- Append-only. amount is always positive; direction says whether it adds to or subtracts from the bucket.
-- payment_reference points at payments.reference by value (no FK: not every entry belongs to a payment).
CREATE TABLE ledger_entries (
    seq                BIGINT IDENTITY(1,1) NOT NULL,
    entry_id           UNIQUEIDENTIFIER NOT NULL,
    wallet_id          UNIQUEIDENTIFIER NOT NULL,
    payment_reference  VARCHAR(100)  NULL,
    entry_type         VARCHAR(30)   NOT NULL,
    balance_bucket     VARCHAR(20)   NOT NULL,
    direction          VARCHAR(10)   NOT NULL,
    amount             DECIMAL(19,4) NOT NULL,
    currency           CHAR(3)       NOT NULL,
    reference          VARCHAR(100)  NOT NULL,
    created_at         DATETIME2(6)  NOT NULL,
    CONSTRAINT pk_ledger_entries PRIMARY KEY (seq),
    CONSTRAINT uk_ledger_entries_entry_id UNIQUE (entry_id),
    CONSTRAINT fk_ledger_entries_wallet FOREIGN KEY (wallet_id) REFERENCES wallets (wallet_id),
    CONSTRAINT ck_ledger_entries_amount CHECK (amount > 0),
    CONSTRAINT ck_ledger_entries_bucket CHECK (balance_bucket IN ('AVAILABLE','HELD')),
    CONSTRAINT ck_ledger_entries_direction CHECK (direction IN ('CREDIT','DEBIT')),
    CONSTRAINT ck_ledger_entries_type CHECK (entry_type IN
        ('TOP_UP','HOLD','HOLD_RELEASE','CAPTURE','REFUND','COMMISSION'))
);
-- Makes the balance SUM an index-only scan.
CREATE INDEX ix_ledger_wallet_bucket ON ledger_entries (wallet_id, balance_bucket) INCLUDE (direction, amount);
CREATE INDEX ix_ledger_wallet_reference ON ledger_entries (wallet_id, reference);
CREATE INDEX ix_ledger_type_payment ON ledger_entries (entry_type, payment_reference) INCLUDE (amount);
GO

-- The ledger is immutable: corrections are new compensating entries, never edits.
CREATE TRIGGER trg_ledger_entries_immutable ON ledger_entries
INSTEAD OF UPDATE, DELETE
AS
BEGIN
    THROW 51000, 'ledger_entries is append-only: post a compensating entry instead', 1;
END;
GO

CREATE TABLE funds_holds (
    hold_id            UNIQUEIDENTIFIER NOT NULL,
    wallet_id          UNIQUEIDENTIFIER NOT NULL,
    payment_reference  VARCHAR(100)  NOT NULL,
    amount             DECIMAL(19,4) NOT NULL,
    currency           CHAR(3)       NOT NULL,
    status             VARCHAR(20)   NOT NULL,
    created_at         DATETIME2(6)  NOT NULL,
    CONSTRAINT pk_funds_holds PRIMARY KEY (hold_id),
    -- one hold per payment: the database itself prevents a double reservation
    CONSTRAINT uk_funds_holds_payment_reference UNIQUE (payment_reference),
    CONSTRAINT fk_funds_holds_wallet FOREIGN KEY (wallet_id) REFERENCES wallets (wallet_id),
    CONSTRAINT ck_funds_holds_status CHECK (status IN ('ACTIVE','RELEASED','CAPTURED'))
);

CREATE TABLE wallet_top_ups (
    top_up_id       UNIQUEIDENTIFIER NOT NULL,
    wallet_id       UNIQUEIDENTIFIER NOT NULL,
    amount          DECIMAL(19,4) NOT NULL,
    currency        CHAR(3)       NOT NULL,
    method          VARCHAR(20)   NOT NULL,
    agent_id        UNIQUEIDENTIFIER NULL,
    status          VARCHAR(20)   NOT NULL,
    failure_reason  VARCHAR(255)  NULL,
    created_at      DATETIME2(6)  NOT NULL,
    CONSTRAINT pk_wallet_top_ups PRIMARY KEY (top_up_id),
    CONSTRAINT fk_wallet_top_ups_wallet FOREIGN KEY (wallet_id) REFERENCES wallets (wallet_id),
    CONSTRAINT fk_wallet_top_ups_agent FOREIGN KEY (agent_id) REFERENCES users (user_id),
    CONSTRAINT ck_wallet_top_ups_amount CHECK (amount > 0),
    CONSTRAINT ck_wallet_top_ups_method CHECK (method IN ('SIMULATED_CARD','AGENT_CASH')),
    CONSTRAINT ck_wallet_top_ups_status CHECK (status IN ('PENDING','SUCCEEDED','FAILED'))
);
