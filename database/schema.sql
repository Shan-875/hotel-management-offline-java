-- =====================================================================
-- GrandStay Hotel Management Software - Normalized Relational SQL Schema
-- Compatible with SQLite 3, MySQL 8+, and PostgreSQL (ANSI SQL friendly)
-- =====================================================================

CREATE TABLE IF NOT EXISTS users (
    id            VARCHAR(32)  PRIMARY KEY,
    name          VARCHAR(120) NOT NULL,
    email         VARCHAR(150) NOT NULL UNIQUE,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN', 'STAFF')),
    salt          VARCHAR(64)  NOT NULL,
    password_hash VARCHAR(128) NOT NULL,
    created_at    TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS rooms (
    id              VARCHAR(32)   PRIMARY KEY,
    room_number     VARCHAR(16)   NOT NULL UNIQUE,
    room_type       VARCHAR(32)   NOT NULL CHECK (room_type IN ('Standard', 'Deluxe', 'Premium', 'Suite')),
    floor_no        INT           NOT NULL CHECK (floor_no >= 1),
    price_per_night DECIMAL(10,2) NOT NULL CHECK (price_per_night > 0),
    capacity        INT           NOT NULL CHECK (capacity >= 1),
    status          VARCHAR(20)   NOT NULL DEFAULT 'AVAILABLE'
                                  CHECK (status IN ('AVAILABLE', 'OCCUPIED', 'MAINTENANCE')),
    notes           TEXT          DEFAULT '',
    updated_at      VARCHAR(32)   NOT NULL,
    dirty           BOOLEAN       NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS guests (
    id              VARCHAR(32)  PRIMARY KEY,
    full_name       VARCHAR(150) NOT NULL,
    phone           VARCHAR(40)  DEFAULT '',
    email           VARCHAR(150) DEFAULT '',
    guest_type      VARCHAR(20)  NOT NULL DEFAULT 'DOMESTIC'
                                 CHECK (guest_type IN ('DOMESTIC', 'FOREIGN')),
    id_proof_type   VARCHAR(40)  DEFAULT '',
    id_proof_number VARCHAR(64)  DEFAULT '',
    address         TEXT         DEFAULT '',
    nationality     VARCHAR(60)  DEFAULT 'Indian',
    gender          VARCHAR(20)  DEFAULT '',
    dob             VARCHAR(16)  DEFAULT '',
    notes           TEXT         DEFAULT '',
    grc_number      VARCHAR(32)  DEFAULT '',
    created_at      VARCHAR(32)  NOT NULL,
    updated_at      VARCHAR(32)  NOT NULL,
    dirty           BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS bookings (
    id              VARCHAR(32)   PRIMARY KEY,
    guest_id        VARCHAR(32)   NOT NULL,
    room_id         VARCHAR(32)   NOT NULL,
    check_in_date   DATE          NOT NULL,
    check_out_date  DATE          NOT NULL,
    nights          INT           NOT NULL CHECK (nights >= 1),
    adults          INT           NOT NULL DEFAULT 1 CHECK (adults >= 1),
    children        INT           NOT NULL DEFAULT 0 CHECK (children >= 0),
    meal_plan       VARCHAR(10)   NOT NULL DEFAULT 'CP'
                                  CHECK (meal_plan IN ('EP', 'CP', 'MAP', 'AP')),
    rate_per_night  DECIMAL(10,2) NOT NULL CHECK (rate_per_night > 0),
    gst_percent     DECIMAL(5,2)  NOT NULL DEFAULT 12.00,
    subtotal        DECIMAL(10,2) NOT NULL,
    gst_amount      DECIMAL(10,2) NOT NULL,
    total_amount    DECIMAL(10,2) NOT NULL,
    amount_paid     DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    source          VARCHAR(40)   NOT NULL DEFAULT 'Online',
    status          VARCHAR(20)   NOT NULL DEFAULT 'CONFIRMED'
                                  CHECK (status IN ('CONFIRMED', 'CHECKED_IN', 'CHECKED_OUT', 'CANCELLED')),
    grc_number      VARCHAR(32)   DEFAULT '',
    check_in_time   VARCHAR(32)   DEFAULT '',
    check_out_time  VARCHAR(32)   DEFAULT '',
    notes           TEXT          DEFAULT '',
    created_at      VARCHAR(32)   NOT NULL,
    updated_at      VARCHAR(32)   NOT NULL,
    dirty           BOOLEAN       NOT NULL DEFAULT FALSE,
    CHECK (check_out_date > check_in_date),
    FOREIGN KEY (guest_id) REFERENCES guests(id),
    FOREIGN KEY (room_id)  REFERENCES rooms(id)
);

CREATE TABLE IF NOT EXISTS payments (
    id          VARCHAR(32)   PRIMARY KEY,
    booking_id  VARCHAR(32)   NOT NULL,
    amount      DECIMAL(10,2) NOT NULL CHECK (amount > 0),
    method      VARCHAR(32)   NOT NULL,
    type        VARCHAR(20)   NOT NULL CHECK (type IN ('ADVANCE', 'CHECKIN', 'CHECKOUT', 'REFUND')),
    notes       TEXT          DEFAULT '',
    paid_at     VARCHAR(32)   NOT NULL,
    source      VARCHAR(24)   NOT NULL DEFAULT 'ONLINE',
    updated_at  VARCHAR(32)   NOT NULL,
    dirty       BOOLEAN       NOT NULL DEFAULT FALSE,
    FOREIGN KEY (booking_id) REFERENCES bookings(id)
);

-- Indexes for fast availability checks, search, and front-desk queries
CREATE INDEX IF NOT EXISTS idx_rooms_status      ON rooms(status);
CREATE INDEX IF NOT EXISTS idx_guests_phone      ON guests(phone);
CREATE INDEX IF NOT EXISTS idx_bookings_dates    ON bookings(room_id, check_in_date, check_out_date);
CREATE INDEX IF NOT EXISTS idx_bookings_status   ON bookings(status);
CREATE INDEX IF NOT EXISTS idx_bookings_guest    ON bookings(guest_id);
CREATE INDEX IF NOT EXISTS idx_payments_booking  ON payments(booking_id);
