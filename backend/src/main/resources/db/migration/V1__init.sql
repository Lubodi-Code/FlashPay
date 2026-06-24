-- FlashPay schema. The ledger is append-only; account balances are derived state
-- kept in sync with the entries inside a single transaction.

CREATE TABLE accounts (
    id           UUID PRIMARY KEY,
    owner_name   VARCHAR(120)  NOT NULL,
    currency     VARCHAR(3)       NOT NULL,
    balance_minor BIGINT       NOT NULL CHECK (balance_minor >= 0),
    version      BIGINT        NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE TABLE transfers (
    id                     UUID PRIMARY KEY,
    source_account_id      UUID        NOT NULL REFERENCES accounts(id),
    destination_account_id UUID        NOT NULL REFERENCES accounts(id),
    amount_minor           BIGINT      NOT NULL CHECK (amount_minor > 0),
    currency               VARCHAR(3)     NOT NULL,
    status                 VARCHAR(10) NOT NULL,
    -- The unique key is the database-level guarantee of idempotency.
    idempotency_key        VARCHAR(120) NOT NULL UNIQUE,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE ledger_entries (
    id           UUID PRIMARY KEY,
    transfer_id  UUID        NOT NULL REFERENCES transfers(id),
    account_id   UUID        NOT NULL REFERENCES accounts(id),
    direction    VARCHAR(6)  NOT NULL CHECK (direction IN ('DEBIT', 'CREDIT')),
    amount_minor BIGINT      NOT NULL CHECK (amount_minor > 0),
    currency     VARCHAR(3)     NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_ledger_account ON ledger_entries(account_id, created_at DESC);
CREATE INDEX idx_ledger_transfer ON ledger_entries(transfer_id);

CREATE TABLE outbox_events (
    id             UUID PRIMARY KEY,
    aggregate_type VARCHAR(50)  NOT NULL,
    aggregate_id   UUID         NOT NULL,
    event_type     VARCHAR(50)  NOT NULL,
    payload        TEXT         NOT NULL,
    published      BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    published_at   TIMESTAMPTZ
);

-- Partial index: the poller only ever scans unpublished rows.
CREATE INDEX idx_outbox_unpublished ON outbox_events(created_at) WHERE published = FALSE;

-- Seed demo accounts (balances in céntimos: 1 000 000 minor = ₡10 000.00).
INSERT INTO accounts (id, owner_name, currency, balance_minor) VALUES
    ('11111111-1111-1111-1111-111111111111', 'Ana Rojas',       'CRC', 100000000),
    ('22222222-2222-2222-2222-222222222222', 'Bruno Castillo',  'CRC',  50000000),
    ('33333333-3333-3333-3333-333333333333', 'Carla Méndez',    'CRC',  25000000),
    ('44444444-4444-4444-4444-444444444444', 'Diego Fuentes',   'CRC',         0);
