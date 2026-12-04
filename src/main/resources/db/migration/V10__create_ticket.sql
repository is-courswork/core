CREATE TYPE ticket_status AS ENUM (
    'PURCHASED',
    'REFUNDED',
    'CHECKED_IN',
    'NO_SHOW',
    'DENIED_BOARDING'
);

CREATE TABLE ticket
(
    id           UUID PRIMARY KEY,
    run_id       UUID           NOT NULL,
    flight_id    UUID           NOT NULL,
    passenger_id UUID           NOT NULL,
    cabin_class  cabin_class    NOT NULL,
    price        NUMERIC(14, 2) NOT NULL,
    status       ticket_status  NOT NULL,
    seat_id      UUID,
    purchased_at TIMESTAMPTZ    NOT NULL,

    CONSTRAINT uq_ticket_passenger UNIQUE (passenger_id),
    CONSTRAINT uq_ticket_seat UNIQUE (seat_id),

    CONSTRAINT fk_ticket_flight
        FOREIGN KEY (run_id, flight_id)
            REFERENCES flight (run_id, id)
            ON DELETE CASCADE,

    CONSTRAINT fk_ticket_passenger
        FOREIGN KEY (run_id, passenger_id)
            REFERENCES passenger (run_id, id)
            ON DELETE CASCADE,

    CONSTRAINT fk_ticket_seat
        FOREIGN KEY (flight_id, cabin_class, seat_id)
            REFERENCES seat (flight_id, cabin_class, id),

    CONSTRAINT chk_ticket_price CHECK (price >= 0),

    CONSTRAINT chk_ticket_seat_status
        CHECK ((seat_id IS NOT NULL) = (status = 'CHECKED_IN'))
);

CREATE INDEX idx_ticket_flight_class_status
    ON ticket (flight_id, cabin_class, status);
