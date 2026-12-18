-- Shared audit trail (FR-25): who, when, why for every money movement and admin/support action.
CREATE TABLE audit_logs (
    audit_id     UNIQUEIDENTIFIER NOT NULL,
    actor_id     VARCHAR(64)   NULL,
    actor_type   VARCHAR(20)   NOT NULL,
    action       VARCHAR(60)   NOT NULL,
    entity_type  VARCHAR(40)   NOT NULL,
    entity_id    VARCHAR(64)   NOT NULL,
    reason       VARCHAR(1000) NOT NULL,
    metadata     VARCHAR(2000) NULL,
    created_at   DATETIME2(6)  NOT NULL,
    CONSTRAINT pk_audit_logs PRIMARY KEY (audit_id),
    CONSTRAINT ck_audit_logs_actor_type CHECK (actor_type IN ('USER','SYSTEM'))
);
CREATE INDEX ix_audit_logs_entity ON audit_logs (entity_type, entity_id);
GO

CREATE TRIGGER trg_audit_logs_immutable ON audit_logs
INSTEAD OF UPDATE, DELETE
AS
BEGIN
    THROW 51001, 'audit_logs is immutable', 1;
END;
GO
