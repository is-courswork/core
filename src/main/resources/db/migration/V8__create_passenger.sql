CREATE TABLE passenger
(
    id UUID PRIMARY KEY,
    run_id UUID NOT NULL REFERENCES run (id) ON DELETE CASCADE,
    full_name VARCHAR(160) NOT NULL,
    account_id UUID NOT NULL,

    account_owner_type owner_type
        GENERATED ALWAYS AS ('PASSENGER'::owner_type) STORED NOT NULL,

    CONSTRAINT uq_passenger_account UNIQUE (account_id),
    CONSTRAINT uq_passenger_run_id UNIQUE (run_id, id),

    CONSTRAINT fk_passenger_account
        FOREIGN KEY (run_id, account_id, account_owner_type)
        REFERENCES account (run_id, id, owner_type)
);
