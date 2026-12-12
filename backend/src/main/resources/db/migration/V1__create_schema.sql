CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('USER','ADMIN')),
    created_at TIMESTAMPTZ NOT NULL
);
CREATE UNIQUE INDEX ux_users_email_lower ON users (LOWER(email));

CREATE TABLE events (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(60) NOT NULL,
    name VARCHAR(200) NOT NULL,
    venue VARCHAR(200) NOT NULL,
    category VARCHAR(80) NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL,
    ticket_price NUMERIC(12,2) NOT NULL CHECK (ticket_price >= 0),
    seats_available INTEGER NOT NULL CHECK (seats_available >= 0)
);
CREATE UNIQUE INDEX ux_events_code_lower ON events (LOWER(code));
CREATE INDEX ix_events_starts_at ON events (starts_at);

CREATE TABLE bookings (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    event_id BIGINT NOT NULL REFERENCES events(id),
    tickets INTEGER NOT NULL CHECK (tickets >= 1),
    total_price NUMERIC(12,2) NOT NULL CHECK (total_price >= 0),
    booked_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('CONFIRMED','CANCELLED'))
);
CREATE INDEX ix_bookings_user ON bookings (user_id);
CREATE INDEX ix_bookings_event ON bookings (event_id);
