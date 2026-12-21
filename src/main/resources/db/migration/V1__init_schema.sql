CREATE TABLE citizen (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name     VARCHAR(100) NOT NULL,
    date_of_birth DATE         NOT NULL,
    email         VARCHAR(254) NOT NULL UNIQUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- One table for all document types (single-table inheritance).
-- document_type tells which subclass a row is; vehicle_class is only used by DRIVERS_LICENSE.
CREATE TABLE identity_document (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    document_type   VARCHAR(20)  NOT NULL
        CHECK (document_type IN ('PASSPORT', 'NATIONAL_ID', 'DRIVERS_LICENSE')),
    document_number VARCHAR(32)  NOT NULL UNIQUE,
    holder          VARCHAR(100) NOT NULL,
    issue_date      DATE         NOT NULL,
    expiry_date     DATE         NOT NULL,
    status          VARCHAR(20)  NOT NULL
        CHECK (status IN ('ACTIVE', 'SUSPENDED', 'REVOKED')),
    vehicle_class   VARCHAR(1),
    citizen_id      BIGINT       NOT NULL REFERENCES citizen (id),
    CHECK (document_type <> 'DRIVERS_LICENSE' OR vehicle_class IS NOT NULL)
);

CREATE INDEX idx_identity_document_citizen ON identity_document (citizen_id);

-- Who did what, to which record, and when.
CREATE TABLE audit_log (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    actor       VARCHAR(100) NOT NULL,
    action      VARCHAR(50)  NOT NULL,
    entity_type VARCHAR(50)  NOT NULL,
    entity_id   VARCHAR(64)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_log_entity ON audit_log (entity_type, entity_id);
