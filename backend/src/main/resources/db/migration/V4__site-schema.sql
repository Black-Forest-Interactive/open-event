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
