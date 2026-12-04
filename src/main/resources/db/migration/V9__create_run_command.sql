CREATE TABLE run_command
(
    id              UUID PRIMARY KEY,
    run_id          UUID        NOT NULL REFERENCES run (id) ON DELETE CASCADE,
    idempotency_key TEXT        NOT NULL,
    command_type    VARCHAR(32) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL,
    reason          TEXT,

    CONSTRAINT uq_run_command_key UNIQUE (run_id, idempotency_key),
    CONSTRAINT chk_run_command_key CHECK (length(idempotency_key) > 0)
);
