ALTER TABLE flight
    ADD COLUMN check_in_closed BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE run_command
    ADD COLUMN purchase_request JSONB,
    ADD COLUMN ticket_id UUID REFERENCES ticket (id) ON
DELETE
CASCADE;

CREATE TABLE run_report
(
    run_id     UUID PRIMARY KEY REFERENCES run (id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL,
    summary    JSONB       NOT NULL,

    CONSTRAINT chk_run_report_summary
        CHECK (jsonb_typeof(summary) = 'object')
);
