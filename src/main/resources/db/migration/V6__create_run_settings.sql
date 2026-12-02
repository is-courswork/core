CREATE TABLE run_settings
(
    run_id UUID PRIMARY KEY REFERENCES run (id) ON DELETE CASCADE,

    simulation JSONB NOT NULL,
    timing     JSONB NOT NULL,
    flight     JSONB NOT NULL,
    pricing    JSONB NOT NULL,
    overbooking JSONB NOT NULL,
    costs      JSONB NOT NULL,

    CONSTRAINT chk_run_settings_simulation
        CHECK (jsonb_typeof(simulation) = 'object'),

    CONSTRAINT chk_run_settings_timing
        CHECK (jsonb_typeof(timing) = 'object'),

    CONSTRAINT chk_run_settings_flight
        CHECK (jsonb_typeof(flight) = 'object'),

    CONSTRAINT chk_run_settings_pricing
        CHECK (jsonb_typeof(pricing) = 'object'),

    CONSTRAINT chk_run_settings_overbooking
        CHECK (jsonb_typeof(overbooking) = 'object'),

    CONSTRAINT chk_run_settings_costs
        CHECK (jsonb_typeof(costs) = 'object')
);
