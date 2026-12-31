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

CREATE TABLE site_visit_code
(
    site_id BIGINT       NOT NULL PRIMARY KEY REFERENCES site (id) ON DELETE CASCADE,
    token   VARCHAR(255) NOT NULL UNIQUE,

    created TIMESTAMP WITHOUT TIME ZONE NOT NULL
);

CREATE SEQUENCE site_visit_seq;
CREATE TABLE site_visit
(
    id         BIGINT NOT NULL PRIMARY KEY DEFAULT nextval('site_visit_seq'::regclass),
    site_id    BIGINT NOT NULL REFERENCES site (id) ON DELETE CASCADE,
    account_id BIGINT NOT NULL REFERENCES account (id) ON DELETE CASCADE,
    visited    TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    UNIQUE (site_id, account_id)
);
CREATE INDEX site_visit_account_id_idx ON site_visit (account_id);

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

CREATE TABLE group_site
(
    group_id        BIGINT  NOT NULL PRIMARY KEY REFERENCES groups (id) ON DELETE CASCADE,
    site_id         BIGINT  NOT NULL REFERENCES site (id),
    visible_for_all BOOLEAN NOT NULL
);
CREATE INDEX group_site_site_id_idx ON group_site (site_id);

CREATE TABLE group_invitation
(
    group_id   BIGINT       NOT NULL PRIMARY KEY REFERENCES groups (id) ON DELETE CASCADE,
    token      VARCHAR(255) NOT NULL UNIQUE,
    account_id BIGINT       NOT NULL REFERENCES account (id) ON DELETE CASCADE,

    created    TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    expires    TIMESTAMP WITHOUT TIME ZONE NOT NULL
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
    width      INTEGER,
    height     INTEGER,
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

CREATE SEQUENCE appointment_seq;
CREATE TABLE appointment
(
    id            BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('appointment_seq'::regclass),
    account_id    BIGINT       NOT NULL REFERENCES account (id),
    title         VARCHAR(255) NOT NULL,
    message       TEXT         NOT NULL,
    start         TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    finish        TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    location      VARCHAR(255) NOT NULL,
    needed        INTEGER,
    respond_until DATE,
    maybe_allowed BOOLEAN      NOT NULL,
    ask_again     BOOLEAN      NOT NULL,
    reminder      VARCHAR(255) NOT NULL,
    status        VARCHAR(255) NOT NULL,

    created       TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated       TIMESTAMP WITHOUT TIME ZONE
);

CREATE TABLE appointment_invitation
(
    appointment_id BIGINT       NOT NULL REFERENCES appointment (id) ON DELETE CASCADE,
    account_id     BIGINT       NOT NULL REFERENCES account (id) ON DELETE CASCADE,
    answer         VARCHAR(255) NOT NULL,
    answered       TIMESTAMP WITHOUT TIME ZONE,
    reminder       VARCHAR(255) NOT NULL,
    asked_again    TIMESTAMP WITHOUT TIME ZONE,
    reminded       TIMESTAMP WITHOUT TIME ZONE,
    token          VARCHAR(255) NOT NULL UNIQUE,
    PRIMARY KEY (appointment_id, account_id)
);
CREATE INDEX appointment_invitation_account_id_idx ON appointment_invitation (account_id);

CREATE SEQUENCE account_absence_seq;
CREATE TABLE account_absence
(
    id         BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('account_absence_seq'::regclass),
    account_id BIGINT       NOT NULL REFERENCES account (id) ON DELETE CASCADE,
    start      DATE         NOT NULL,
    finish     DATE         NOT NULL,
    note       VARCHAR(255) NOT NULL
);
CREATE INDEX account_absence_account_id_idx ON account_absence (account_id);

CREATE SEQUENCE worship_service_seq;
CREATE TABLE worship_service
(
    id       BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('worship_service_seq'::regclass),
    site_id  BIGINT       NOT NULL REFERENCES site (id),
    title    VARCHAR(255) NOT NULL,
    theme    VARCHAR(255) NOT NULL,
    special  VARCHAR(255) NOT NULL,
    offering VARCHAR(255) NOT NULL,
    start    TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    status   VARCHAR(255) NOT NULL,
    changed  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    sent     TIMESTAMP WITHOUT TIME ZONE,
    created  TIMESTAMP WITHOUT TIME ZONE NOT NULL
);
CREATE INDEX worship_service_site_id_start_idx ON worship_service (site_id, start);

CREATE SEQUENCE worship_service_person_seq;
CREATE TABLE worship_service_person
(
    id         BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('worship_service_person_seq'::regclass),
    service_id BIGINT       NOT NULL REFERENCES worship_service (id) ON DELETE CASCADE,
    position   INTEGER      NOT NULL,
    task       VARCHAR(255) NOT NULL,
    account_id BIGINT REFERENCES account (id) ON DELETE SET NULL,
    name       VARCHAR(255) NOT NULL
);
CREATE INDEX worship_service_person_service_id_idx ON worship_service_person (service_id);

CREATE TABLE worship_service_settings
(
    site_id   BIGINT NOT NULL PRIMARY KEY REFERENCES site (id) ON DELETE CASCADE,
    send_days INTEGER,
    send_time TIME WITHOUT TIME ZONE NOT NULL
);

CREATE TABLE worship_service_recipient
(
    site_id BIGINT       NOT NULL REFERENCES site (id) ON DELETE CASCADE,
    email   VARCHAR(255) NOT NULL,
    name    VARCHAR(255) NOT NULL,
    PRIMARY KEY (site_id, email)
);

CREATE TABLE group_appointment
(
    appointment_id  BIGINT  NOT NULL PRIMARY KEY REFERENCES appointment (id) ON DELETE CASCADE,
    group_id        BIGINT  NOT NULL REFERENCES groups (id) ON DELETE CASCADE,
    type            VARCHAR(255) NOT NULL,
    all_members     BOOLEAN NOT NULL,
    room_booking_id BIGINT REFERENCES room_booking (id) ON DELETE SET NULL,
    service_id      BIGINT REFERENCES worship_service (id) ON DELETE SET NULL
);
CREATE INDEX group_appointment_group_id_idx ON group_appointment (group_id);

CREATE TABLE group_task
(
    group_id          BIGINT  NOT NULL REFERENCES groups (id) ON DELETE CASCADE,
    responsibility_id BIGINT  NOT NULL REFERENCES responsibility (id) ON DELETE CASCADE,
    needed            INTEGER NOT NULL,
    position          INTEGER NOT NULL,
    PRIMARY KEY (group_id, responsibility_id)
);

CREATE TABLE group_assignment
(
    appointment_id    BIGINT NOT NULL REFERENCES group_appointment (appointment_id) ON DELETE CASCADE,
    account_id        BIGINT NOT NULL REFERENCES account (id) ON DELETE CASCADE,
    responsibility_id BIGINT NOT NULL REFERENCES responsibility (id) ON DELETE CASCADE,
    PRIMARY KEY (appointment_id, account_id, responsibility_id)
);

CREATE TABLE kids_group
(
    group_id BIGINT  NOT NULL PRIMARY KEY REFERENCES groups (id) ON DELETE CASCADE,
    min_age  INTEGER NOT NULL,
    max_age  INTEGER NOT NULL,
    room_id  BIGINT REFERENCES room (id) ON DELETE SET NULL
);

CREATE SEQUENCE kids_day_seq;
CREATE TABLE kids_day
(
    id       BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('kids_day_seq'::regclass),
    group_id BIGINT       NOT NULL REFERENCES kids_group (group_id) ON DELETE CASCADE,
    date     DATE         NOT NULL,
    theme    VARCHAR(255) NOT NULL,
    program  VARCHAR(255) NOT NULL,
    note     TEXT         NOT NULL,
    canceled BOOLEAN      NOT NULL,
    UNIQUE (group_id, date)
);

CREATE TABLE kids_day_reference
(
    day_id       BIGINT  NOT NULL REFERENCES kids_day (id) ON DELETE CASCADE,
    reference_id BIGINT  NOT NULL REFERENCES reference (id) ON DELETE CASCADE,
    position     INTEGER NOT NULL,
    PRIMARY KEY (day_id, reference_id)
);

CREATE TABLE kids_appointment
(
    appointment_id BIGINT NOT NULL PRIMARY KEY REFERENCES appointment (id) ON DELETE CASCADE,
    day_id         BIGINT NOT NULL REFERENCES kids_day (id) ON DELETE CASCADE,
    children       INTEGER
);
CREATE INDEX kids_appointment_day_id_idx ON kids_appointment (day_id);

CREATE SEQUENCE kids_assignment_seq;
CREATE TABLE kids_assignment
(
    id                BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('kids_assignment_seq'::regclass),
    appointment_id    BIGINT       NOT NULL REFERENCES kids_appointment (appointment_id) ON DELETE CASCADE,
    responsibility_id BIGINT REFERENCES responsibility (id) ON DELETE SET NULL,
    account_id        BIGINT REFERENCES account (id) ON DELETE CASCADE,
    name              VARCHAR(255) NOT NULL,
    amount            INTEGER      NOT NULL,
    notified          TIMESTAMP WITHOUT TIME ZONE,
    reminded          TIMESTAMP WITHOUT TIME ZONE
);
CREATE INDEX kids_assignment_appointment_id_idx ON kids_assignment (appointment_id);

CREATE SEQUENCE song_seq;
CREATE TABLE song
(
    id       BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('song_seq'::regclass),
    site_id  BIGINT       NOT NULL REFERENCES site (id),
    title    VARCHAR(255) NOT NULL,
    author   VARCHAR(255) NOT NULL,
    song_key VARCHAR(255),
    meter    VARCHAR(255),
    tempo    INTEGER,
    duration INTEGER,

    created  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated  TIMESTAMP WITHOUT TIME ZONE
);
CREATE INDEX song_site_id_idx ON song (site_id);

CREATE TABLE song_tag
(
    song_id BIGINT       NOT NULL REFERENCES song (id) ON DELETE CASCADE,
    name    VARCHAR(255) NOT NULL,
    PRIMARY KEY (song_id, name)
);

CREATE TABLE song_reference
(
    song_id      BIGINT  NOT NULL REFERENCES song (id) ON DELETE CASCADE,
    reference_id BIGINT  NOT NULL REFERENCES reference (id) ON DELETE CASCADE,
    position     INTEGER NOT NULL,
    PRIMARY KEY (song_id, reference_id)
);

CREATE TABLE song_folder
(
    site_id      BIGINT  NOT NULL REFERENCES site (id) ON DELETE CASCADE,
    reference_id BIGINT  NOT NULL REFERENCES reference (id) ON DELETE CASCADE,
    position     INTEGER NOT NULL,
    PRIMARY KEY (site_id, reference_id)
);

CREATE TABLE kids_music
(
    site_id   BIGINT NOT NULL PRIMARY KEY REFERENCES site (id) ON DELETE CASCADE,
    group_id  BIGINT REFERENCES groups (id) ON DELETE SET NULL,
    send_days INTEGER,
    send_time TIME WITHOUT TIME ZONE NOT NULL,
    processed DATE
);

CREATE TABLE kids_song
(
    site_id  BIGINT  NOT NULL REFERENCES site (id) ON DELETE CASCADE,
    date     DATE    NOT NULL,
    song_id  BIGINT  NOT NULL REFERENCES song (id),
    position INTEGER NOT NULL,
    PRIMARY KEY (site_id, date, song_id)
);
CREATE INDEX kids_song_song_id_idx ON kids_song (song_id);

CREATE SEQUENCE program_item_seq;
CREATE TABLE program_item
(
    id         BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('program_item_seq'::regclass),
    service_id BIGINT       NOT NULL REFERENCES worship_service (id) ON DELETE CASCADE,
    position   INTEGER      NOT NULL,
    song_id    BIGINT REFERENCES song (id),
    title      VARCHAR(255) NOT NULL,
    song_key   VARCHAR(255),
    start      TIME WITHOUT TIME ZONE,
    minutes    INTEGER,
    person_id  BIGINT REFERENCES worship_service_person (id) ON DELETE SET NULL,
    who        VARCHAR(255) NOT NULL,
    note       VARCHAR(255) NOT NULL,
    technique  VARCHAR(255) NOT NULL
);
CREATE INDEX program_item_service_id_idx ON program_item (service_id);
CREATE INDEX program_item_song_id_idx ON program_item (song_id);

CREATE TABLE event_venue
(
    event_id        BIGINT NOT NULL PRIMARY KEY REFERENCES event (id) ON DELETE CASCADE,
    venue_id        BIGINT NOT NULL REFERENCES venue (id) ON DELETE CASCADE,
    layout_id       BIGINT REFERENCES venue_layout (id) ON DELETE SET NULL,
    booking_id      BIGINT NOT NULL REFERENCES room_booking (id) ON DELETE CASCADE,
    booking_adopted BOOLEAN NOT NULL,
    seat_selection  VARCHAR(255) NOT NULL,
    setup_minutes    INTEGER NOT NULL,
    teardown_minutes INTEGER NOT NULL,

    created         TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated         TIMESTAMP WITHOUT TIME ZONE
);
CREATE INDEX event_venue_venue_id_idx ON event_venue (venue_id);
CREATE INDEX event_venue_booking_id_idx ON event_venue (booking_id);

CREATE TABLE ticket_settings
(
    registration_id      BIGINT  NOT NULL PRIMARY KEY REFERENCES registration (id) ON DELETE CASCADE,
    waiting_list         BOOLEAN NOT NULL,
    cancel_minutes       INTEGER,
    admission_minutes    INTEGER,
    max_per_registration INTEGER,

    created              TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated              TIMESTAMP WITHOUT TIME ZONE
);

CREATE SEQUENCE ticket_seq;
CREATE TABLE ticket
(
    id              BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('ticket_seq'::regclass),
    registration_id BIGINT       NOT NULL REFERENCES registration (id) ON DELETE CASCADE,
    participant_id  BIGINT REFERENCES participant (id) ON DELETE SET NULL,
    number          INTEGER      NOT NULL,
    token           VARCHAR(255) NOT NULL UNIQUE,
    name            VARCHAR(255) NOT NULL,
    status          VARCHAR(255) NOT NULL,
    checked_in      TIMESTAMP WITHOUT TIME ZONE,
    checked_in_by   BIGINT REFERENCES account (id),
    entrance        VARCHAR(255) NOT NULL,

    created         TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated         TIMESTAMP WITHOUT TIME ZONE,
    UNIQUE (registration_id, number)
);
CREATE INDEX ticket_participant_id_idx ON ticket (participant_id);

CREATE SEQUENCE seat_reservation_seq;
CREATE TABLE seat_reservation
(
    id       BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('seat_reservation_seq'::regclass),
    event_id BIGINT       NOT NULL REFERENCES event (id) ON DELETE CASCADE,
    name     VARCHAR(255) NOT NULL,
    amount   INTEGER      NOT NULL,

    created  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated  TIMESTAMP WITHOUT TIME ZONE
);
CREATE INDEX seat_reservation_event_id_idx ON seat_reservation (event_id);

CREATE SEQUENCE seat_hold_seq;
CREATE TABLE seat_hold
(
    id       BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('seat_hold_seq'::regclass),
    event_id BIGINT       NOT NULL REFERENCES event (id) ON DELETE CASCADE,
    token    VARCHAR(255) NOT NULL UNIQUE,
    expires  TIMESTAMP WITHOUT TIME ZONE NOT NULL,

    created  TIMESTAMP WITHOUT TIME ZONE NOT NULL
);
CREATE INDEX seat_hold_expires_idx ON seat_hold (expires);

CREATE SEQUENCE event_place_seq;
CREATE TABLE event_place
(
    id             BIGINT NOT NULL PRIMARY KEY DEFAULT nextval('event_place_seq'::regclass),
    event_id       BIGINT NOT NULL REFERENCES event (id) ON DELETE CASCADE,
    block_id       BIGINT NOT NULL REFERENCES venue_layout_block (id) ON DELETE CASCADE,
    seat_id        BIGINT REFERENCES venue_layout_seat (id) ON DELETE CASCADE,
    ticket_id      BIGINT UNIQUE REFERENCES ticket (id) ON DELETE CASCADE,
    hold_id        BIGINT REFERENCES seat_hold (id) ON DELETE CASCADE,
    reservation_id BIGINT REFERENCES seat_reservation (id) ON DELETE CASCADE,

    created        TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated        TIMESTAMP WITHOUT TIME ZONE,
    UNIQUE (event_id, seat_id)
);
CREATE INDEX event_place_block_id_idx ON event_place (block_id);
CREATE INDEX event_place_hold_id_idx ON event_place (hold_id);
CREATE INDEX event_place_reservation_id_idx ON event_place (reservation_id);

CREATE SEQUENCE notice_seq;
CREATE TABLE notice
(
    id          BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('notice_seq'::regclass),
    account_id  BIGINT       NOT NULL REFERENCES account (id),
    site_id     BIGINT       NOT NULL REFERENCES site (id) ON DELETE CASCADE,
    kind        VARCHAR(255) NOT NULL,
    category    VARCHAR(255) NOT NULL,
    title       VARCHAR(255) NOT NULL,
    description TEXT         NOT NULL,
    price_type  VARCHAR(255),
    price       INTEGER,
    place       VARCHAR(255) NOT NULL,
    phone       VARCHAR(255) NOT NULL,
    status      VARCHAR(255) NOT NULL,
    reason      VARCHAR(255) NOT NULL,
    published   TIMESTAMP WITHOUT TIME ZONE,
    expires     TIMESTAMP WITHOUT TIME ZONE,

    created     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated     TIMESTAMP WITHOUT TIME ZONE
);
CREATE INDEX notice_status_idx ON notice (status);
CREATE INDEX notice_account_id_idx ON notice (account_id);
CREATE INDEX notice_site_id_idx ON notice (site_id);

CREATE TABLE notice_report
(
    notice_id  BIGINT       NOT NULL REFERENCES notice (id) ON DELETE CASCADE,
    account_id BIGINT       NOT NULL REFERENCES account (id) ON DELETE CASCADE,
    reason     VARCHAR(255) NOT NULL,

    created    TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    PRIMARY KEY (notice_id, account_id)
);
