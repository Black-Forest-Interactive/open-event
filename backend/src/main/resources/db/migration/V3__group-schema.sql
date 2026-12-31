CREATE SEQUENCE area_seq;
CREATE TABLE area
(
    id      BIGINT           NOT NULL PRIMARY KEY DEFAULT nextval('area_seq'::regclass),
    name    VARCHAR(255)     NOT NULL,
    lat     DOUBLE PRECISION NOT NULL,
    lon     DOUBLE PRECISION NOT NULL,
    radius  INT              NOT NULL,

    created TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated TIMESTAMP WITHOUT TIME ZONE
);

CREATE SEQUENCE schedule_seq;
CREATE TABLE schedule
(
    id        BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('schedule_seq'::regclass),
    start     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    finish    TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    frequency VARCHAR(255) NOT NULL,

    created   TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated   TIMESTAMP WITHOUT TIME ZONE
);

CREATE SEQUENCE groups_seq;
CREATE TABLE groups
(
    id                BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('groups_seq'::regclass),
    type              VARCHAR(255) NOT NULL,
    title             VARCHAR(255) NOT NULL,
    short_text        VARCHAR(255) NOT NULL,
    long_text         TEXT         NOT NULL,
    status            VARCHAR(255) NOT NULL,
    area_id           BIGINT       NOT NULL REFERENCES area (id),
    open_for_requests BOOLEAN      NOT NULL,
    max_members       INT,

    created           TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated           TIMESTAMP WITHOUT TIME ZONE
);

CREATE TABLE group_schedule
(
    group_id    BIGINT NOT NULL REFERENCES groups (id),
    schedule_id BIGINT NOT NULL REFERENCES schedule (id) ON DELETE CASCADE,
    PRIMARY KEY (group_id, schedule_id)
);

CREATE TABLE group_category
(
    group_id    BIGINT NOT NULL REFERENCES groups (id),
    category_id BIGINT NOT NULL REFERENCES category (id),
    PRIMARY KEY (group_id, category_id)
);

CREATE TABLE group_audience
(
    group_id    BIGINT NOT NULL REFERENCES groups (id),
    audience_id BIGINT NOT NULL REFERENCES audience (id),
    PRIMARY KEY (group_id, audience_id)
);

CREATE TABLE group_announcement
(
    group_id        BIGINT NOT NULL REFERENCES groups (id),
    announcement_id BIGINT NOT NULL REFERENCES announcement (id) ON DELETE CASCADE,
    PRIMARY KEY (group_id, announcement_id)
);

CREATE SEQUENCE reference_seq;
CREATE TABLE reference
(
    id          BIGINT        NOT NULL PRIMARY KEY DEFAULT nextval('reference_seq'::regclass),
    title       VARCHAR(255)  NOT NULL,
    url         VARCHAR(2000) NOT NULL,
    section     VARCHAR(255)  NOT NULL,
    description VARCHAR(255)  NOT NULL,

    created     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated     TIMESTAMP WITHOUT TIME ZONE
);

CREATE TABLE group_reference
(
    group_id     BIGINT  NOT NULL REFERENCES groups (id),
    reference_id BIGINT  NOT NULL REFERENCES reference (id) ON DELETE CASCADE,
    position     INTEGER NOT NULL,
    published    BOOLEAN NOT NULL,
    PRIMARY KEY (group_id, reference_id)
);

CREATE TABLE group_event
(
    event_id BIGINT NOT NULL PRIMARY KEY REFERENCES event (id) ON DELETE CASCADE,
    group_id BIGINT NOT NULL REFERENCES groups (id) ON DELETE CASCADE
);
CREATE INDEX group_event_group_id_idx ON group_event (group_id);

CREATE SEQUENCE channel_seq;
CREATE TABLE channel
(
    id       BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('channel_seq'::regclass),
    owner_id BIGINT       NOT NULL REFERENCES account (id),
    type     VARCHAR(255) NOT NULL,
    name     VARCHAR(255) NOT NULL,
    url      VARCHAR(255) NOT NULL,

    created  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated  TIMESTAMP WITHOUT TIME ZONE
);

CREATE TABLE group_channel
(
    group_id   BIGINT NOT NULL REFERENCES groups (id),
    channel_id BIGINT NOT NULL REFERENCES channel (id) ON DELETE CASCADE,
    PRIMARY KEY (group_id, channel_id)
);

CREATE SEQUENCE property_seq;
CREATE TABLE property
(
    id          BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('property_seq'::regclass),
    name        VARCHAR(255) NOT NULL,
    type        VARCHAR(255) NOT NULL,
    min_value   INT,
    max_value   INT,
    description TEXT         NOT NULL,

    created     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated     TIMESTAMP WITHOUT TIME ZONE
);

CREATE TABLE group_property
(
    group_id    BIGINT       NOT NULL REFERENCES groups (id),
    property_id BIGINT       NOT NULL REFERENCES property (id) ON DELETE CASCADE,
    value       VARCHAR(255) NOT NULL,
    PRIMARY KEY (group_id, property_id)
);

CREATE SEQUENCE responsibility_seq;
CREATE TABLE responsibility
(
    id      BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('responsibility_seq'::regclass),
    name    VARCHAR(255) NOT NULL,

    created TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated TIMESTAMP WITHOUT TIME ZONE
);

CREATE SEQUENCE member_seq;
CREATE TABLE member
(
    id             BIGINT       NOT NULL PRIMARY KEY DEFAULT nextval('member_seq'::regclass),
    account_id     BIGINT       NOT NULL REFERENCES account (id),
    group_id       BIGINT       NOT NULL REFERENCES groups (id),
    role           VARCHAR(255) NOT NULL,
    status         VARCHAR(255) NOT NULL,
    note           TEXT         NOT NULL,
    share_phone    BOOLEAN      NOT NULL,
    share_email    BOOLEAN      NOT NULL,
    share_birthday BOOLEAN      NOT NULL,
    address_id     BIGINT REFERENCES address (id) ON DELETE SET NULL,

    created        TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated        TIMESTAMP WITHOUT TIME ZONE,

    UNIQUE (group_id, account_id)
);

CREATE TABLE member_responsibility
(
    member_id         BIGINT NOT NULL REFERENCES member (id) ON DELETE CASCADE,
    responsibility_id BIGINT NOT NULL REFERENCES responsibility (id) ON DELETE CASCADE,
    PRIMARY KEY (member_id, responsibility_id)
);
