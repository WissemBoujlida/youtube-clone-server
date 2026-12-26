CREATE TABLE category
(
    id          VARCHAR(255)                NOT NULL,
    name        VARCHAR(128)                NOT NULL,
    description VARCHAR(512),
    created_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITHOUT TIME ZONE,
    CONSTRAINT pk_category PRIMARY KEY (id)
);

ALTER TABLE category
    ADD CONSTRAINT uc_category_name UNIQUE (name);

CREATE UNIQUE INDEX idx_category_name ON category (name);