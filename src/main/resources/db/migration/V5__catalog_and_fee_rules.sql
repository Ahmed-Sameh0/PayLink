CREATE TABLE billers (
    biller_code VARCHAR(50) NOT NULL,
    name        VARCHAR(120) NOT NULL,
    enabled     BIT NOT NULL,
    CONSTRAINT pk_billers PRIMARY KEY (biller_code)
);

CREATE TABLE biller_services (
    id             BIGINT IDENTITY(1,1) NOT NULL,
    biller_code    VARCHAR(50) NOT NULL,
    service_type   VARCHAR(60) NOT NULL,
    minimum_amount DECIMAL(19,4) NOT NULL,
    maximum_amount DECIMAL(19,4) NOT NULL,
    currency       VARCHAR(10) NOT NULL,
    enabled        BIT NOT NULL,
    CONSTRAINT pk_biller_services PRIMARY KEY (id),
    CONSTRAINT fk_biller_services_biller FOREIGN KEY (biller_code)
        REFERENCES billers (biller_code),
    CONSTRAINT uk_biller_services_type UNIQUE (biller_code, service_type)
);

CREATE TABLE required_input_fields (
    id         BIGINT IDENTITY(1,1) NOT NULL,
    service_id BIGINT NOT NULL,
    name       VARCHAR(60) NOT NULL,
    data_type  VARCHAR(20) NOT NULL,
    required   BIT NOT NULL,
    CONSTRAINT pk_required_input_fields PRIMARY KEY (id),
    CONSTRAINT fk_required_input_fields_service FOREIGN KEY (service_id)
        REFERENCES biller_services (id),
    CONSTRAINT uk_required_input_fields_name UNIQUE (service_id, name)
);

CREATE TABLE fee_rules (
    biller_code                VARCHAR(50) NOT NULL,
    type                       VARCHAR(20) NOT NULL,
    fixed_amount               DECIMAL(19,4) NULL,
    percentage                 DECIMAL(9,6) NULL,
    minimum_fee                DECIMAL(19,4) NULL,
    threshold                  DECIMAL(19,4) NULL,
    fee_at_or_below_threshold  DECIMAL(19,4) NULL,
    fee_above_threshold        DECIMAL(19,4) NULL,
    commission_rate            DECIMAL(9,6) NOT NULL DEFAULT 0.40,
    minimum_payment            DECIMAL(19,4) NOT NULL DEFAULT 5.00,
    maximum_payment            DECIMAL(19,4) NOT NULL DEFAULT 10000.00,
    basic_daily_limit          DECIMAL(19,4) NOT NULL DEFAULT 5000.00,
    verified_daily_limit       DECIMAL(19,4) NOT NULL DEFAULT 30000.00,
    CONSTRAINT pk_fee_rules PRIMARY KEY (biller_code),
    CONSTRAINT fk_fee_rules_biller FOREIGN KEY (biller_code)
        REFERENCES billers (biller_code)
);

CREATE TABLE promotions (
    id         BIGINT IDENTITY(1,1) NOT NULL,
    biller_code VARCHAR(50) NOT NULL,
    starts_at  DATETIME2(6) NOT NULL,
    ends_at    DATETIME2(6) NOT NULL,
    enabled    BIT NOT NULL,
    CONSTRAINT pk_promotions PRIMARY KEY (id),
    CONSTRAINT fk_promotions_biller FOREIGN KEY (biller_code)
        REFERENCES billers (biller_code),
    CONSTRAINT ck_promotions_window CHECK (ends_at > starts_at)
);
CREATE INDEX ix_promotions_biller_window ON promotions (biller_code, starts_at, ends_at);

INSERT INTO billers (biller_code, name, enabled) VALUES
    ('ELECTROCO', 'ElectroCo', 1),
    ('AQUACO', 'AquaCo', 1),
    ('TOPUPNET', 'TopUpNet', 1);

INSERT INTO biller_services
    (biller_code, service_type, minimum_amount, maximum_amount, currency, enabled)
VALUES
    ('ELECTROCO', 'ELECTRICITY', 5.00, 10000.00, 'EGP', 1),
    ('AQUACO', 'WATER', 5.00, 10000.00, 'EGP', 1),
    ('TOPUPNET', 'MOBILE_TOPUP', 5.00, 10000.00, 'EGP', 1);

INSERT INTO required_input_fields (service_id, name, data_type, required)
SELECT id, 'meterNumber', 'NUMERIC', 1 FROM biller_services
WHERE biller_code = 'ELECTROCO' AND service_type = 'ELECTRICITY';
INSERT INTO required_input_fields (service_id, name, data_type, required)
SELECT id, 'accountNumber', 'NUMERIC', 1 FROM biller_services
WHERE biller_code = 'AQUACO' AND service_type = 'WATER';
INSERT INTO required_input_fields (service_id, name, data_type, required)
SELECT id, 'phoneNumber', 'NUMERIC', 1 FROM biller_services
WHERE biller_code = 'TOPUPNET' AND service_type = 'MOBILE_TOPUP';

INSERT INTO fee_rules
    (biller_code, type, fixed_amount, commission_rate)
VALUES ('ELECTROCO', 'FIXED', 2.50, 0.40);
INSERT INTO fee_rules
    (biller_code, type, percentage, minimum_fee, commission_rate)
VALUES ('AQUACO', 'PERCENTAGE', 0.015, 1.00, 0.40);
INSERT INTO fee_rules
    (biller_code, type, threshold, fee_at_or_below_threshold, fee_above_threshold,
     commission_rate)
VALUES ('TOPUPNET', 'TIERED', 200.00, 2.00, 4.00, 0.40);
