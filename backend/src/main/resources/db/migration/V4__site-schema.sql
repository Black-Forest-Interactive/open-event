CREATE SEQUENCE site_seq;
CREATE TABLE site
(
    id          BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('site_seq'::regclass),
    name        VARCHAR(255) NOT NULL,
    description TEXT         NOT NULL,
    status      VARCHAR(255) NOT NULL,
    image_url   VARCHAR(255) NOT NULL,
    address_id  BIGINT       NOT NULL REFERENCES address (id),

    created     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated     TIMESTAMP WITHOUT TIME ZONE
);

CREATE SEQUENCE permission_set_seq;
CREATE TABLE permission_set
(
    id          BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('permission_set_seq'::regclass),
    name        VARCHAR(255) NOT NULL,
    description TEXT         NOT NULL,
    roles       TEXT         NOT NULL,

    created     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated     TIMESTAMP WITHOUT TIME ZONE
);

CREATE TABLE site_permission_set
(
    site_id           BIGINT NOT NULL REFERENCES site (id),
    permission_set_id BIGINT NOT NULL REFERENCES permission_set (id) ON DELETE CASCADE,
    PRIMARY KEY (site_id, permission_set_id)
);

CREATE TABLE permission_set_account
(
    permission_set_id BIGINT NOT NULL REFERENCES permission_set (id) ON DELETE CASCADE,
    account_id        BIGINT NOT NULL REFERENCES account (id) ON DELETE CASCADE,
    PRIMARY KEY (permission_set_id, account_id)
);

CREATE TABLE group_permission_set
(
    group_id          BIGINT NOT NULL REFERENCES groups (id),
    permission_set_id BIGINT NOT NULL REFERENCES permission_set (id) ON DELETE CASCADE,
    PRIMARY KEY (group_id, permission_set_id)
);

CREATE SEQUENCE room_seq;
CREATE TABLE room
(
    id                    BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('room_seq'::regclass),
    site_id               BIGINT       NOT NULL REFERENCES site (id),
    name                  VARCHAR(255) NOT NULL,
    label                 VARCHAR(255) NOT NULL,
    floor                 INTEGER,
    capacity              INTEGER,
    type                  VARCHAR(255) NOT NULL,
    status                VARCHAR(255) NOT NULL,
    confirmation_required BOOLEAN      NOT NULL,

    created               TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated               TIMESTAMP WITHOUT TIME ZONE
);

CREATE SEQUENCE venue_seq;
CREATE TABLE venue
(
    id          BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('venue_seq'::regclass),
    room_id     BIGINT       NOT NULL UNIQUE REFERENCES room (id) ON DELETE CASCADE,
    name        VARCHAR(255) NOT NULL,
    description TEXT         NOT NULL,
    status      VARCHAR(255) NOT NULL,

    created     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated     TIMESTAMP WITHOUT TIME ZONE
);

CREATE TABLE venue_access
(
    venue_id BIGINT NOT NULL REFERENCES venue (id) ON DELETE CASCADE,
    group_id BIGINT NOT NULL,
    PRIMARY KEY (venue_id, group_id)
);

CREATE SEQUENCE venue_layout_seq;
CREATE TABLE venue_layout
(
    id             BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('venue_layout_seq'::regclass),
    venue_id       BIGINT       NOT NULL REFERENCES venue (id) ON DELETE CASCADE,
    name           VARCHAR(255) NOT NULL,
    default_layout BOOLEAN      NOT NULL,
    floor_url      VARCHAR(255) NOT NULL,
    floor_opacity  INTEGER,
    floor_scale    INTEGER,
    floor_x        INTEGER,
    floor_y        INTEGER,

    created        TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated        TIMESTAMP WITHOUT TIME ZONE
);
CREATE INDEX venue_layout_venue_id_idx ON venue_layout (venue_id);
CREATE UNIQUE INDEX venue_layout_default_idx ON venue_layout (venue_id) WHERE default_layout;

CREATE SEQUENCE venue_layout_block_seq;
CREATE TABLE venue_layout_block
(
    id         BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('venue_layout_block_seq'::regclass),
    layout_id  BIGINT       NOT NULL REFERENCES venue_layout (id) ON DELETE CASCADE,
    type       VARCHAR(255) NOT NULL,
    name       VARCHAR(255) NOT NULL,
    capacity   INTEGER,
    accessible BOOLEAN      NOT NULL,
    pos_x      INTEGER,
    pos_y      INTEGER,
    rotation   INTEGER      NOT NULL,
    sort_order INTEGER      NOT NULL,

    created    TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated    TIMESTAMP WITHOUT TIME ZONE
);
CREATE INDEX venue_layout_block_layout_id_idx ON venue_layout_block (layout_id);

CREATE SEQUENCE venue_layout_seat_seq;
CREATE TABLE venue_layout_seat
(
    id          BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('venue_layout_seat_seq'::regclass),
    block_id    BIGINT       NOT NULL REFERENCES venue_layout_block (id) ON DELETE CASCADE,
    row_label   VARCHAR(255) NOT NULL,
    seat_number INTEGER      NOT NULL,
    type        VARCHAR(255) NOT NULL,
    pos_x       INTEGER,
    pos_y       INTEGER,

    created     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated     TIMESTAMP WITHOUT TIME ZONE,
    UNIQUE (block_id, row_label, seat_number) DEFERRABLE INITIALLY DEFERRED
);

CREATE TABLE room_access
(
    room_id  BIGINT NOT NULL REFERENCES room (id) ON DELETE CASCADE,
    group_id BIGINT NOT NULL REFERENCES groups (id) ON DELETE CASCADE,
    PRIMARY KEY (room_id, group_id)
);

CREATE SEQUENCE room_booking_series_seq;
CREATE TABLE room_booking_series
(
    id          BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('room_booking_series_seq'::regclass),
    room_id     BIGINT       NOT NULL REFERENCES room (id) ON DELETE CASCADE,
    group_id    BIGINT       NOT NULL REFERENCES groups (id) ON DELETE CASCADE,
    account_id  BIGINT       NOT NULL REFERENCES account (id),
    schedule_id BIGINT       NOT NULL REFERENCES schedule (id),
    title       VARCHAR(255) NOT NULL,
    valid_until DATE         NOT NULL,

    created     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated     TIMESTAMP WITHOUT TIME ZONE
);

CREATE SEQUENCE room_booking_seq;
CREATE TABLE room_booking
(
    id         BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('room_booking_seq'::regclass),
    room_id    BIGINT       NOT NULL REFERENCES room (id) ON DELETE CASCADE,
    group_id   BIGINT       NOT NULL REFERENCES groups (id) ON DELETE CASCADE,
    account_id BIGINT       NOT NULL REFERENCES account (id),
    series_id  BIGINT REFERENCES room_booking_series (id) ON DELETE CASCADE,
    title      VARCHAR(255) NOT NULL,
    start      TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    finish     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    status     VARCHAR(255) NOT NULL,
    reason     VARCHAR(255) NOT NULL,

    created    TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated    TIMESTAMP WITHOUT TIME ZONE
);
CREATE INDEX room_booking_room_id_start_idx ON room_booking (room_id, start);
CREATE INDEX room_booking_series_id_idx ON room_booking (series_id);

CREATE SEQUENCE room_booking_approval_seq;
CREATE TABLE room_booking_approval
(
    id         BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('room_booking_approval_seq'::regclass),
    token      VARCHAR(255) NOT NULL UNIQUE,
    booking_id BIGINT       NOT NULL REFERENCES room_booking (id) ON DELETE CASCADE,
    account_id BIGINT       NOT NULL REFERENCES account (id) ON DELETE CASCADE,

    created    TIMESTAMP WITHOUT TIME ZONE NOT NULL
);

CREATE TABLE event_venue
(
    event_id        BIGINT NOT NULL PRIMARY KEY REFERENCES event (id) ON DELETE CASCADE,
    venue_id        BIGINT NOT NULL REFERENCES venue (id) ON DELETE CASCADE,
    layout_id       BIGINT REFERENCES venue_layout (id) ON DELETE SET NULL,
    booking_id      BIGINT NOT NULL REFERENCES room_booking (id) ON DELETE CASCADE,
    booking_adopted BOOLEAN NOT NULL,

    created         TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated         TIMESTAMP WITHOUT TIME ZONE
);
CREATE INDEX event_venue_venue_id_idx ON event_venue (venue_id);
CREATE INDEX event_venue_booking_id_idx ON event_venue (booking_id);
