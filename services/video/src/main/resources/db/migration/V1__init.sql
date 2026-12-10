CREATE SEQUENCE IF NOT EXISTS revinfo_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE revchanges
(
    rev        BIGINT NOT NULL,
    entityname VARCHAR(255)
);

CREATE TABLE revinfo
(
    rev      BIGINT NOT NULL,
    revtstmp BIGINT,
    CONSTRAINT pk_revinfo PRIMARY KEY (rev)
);

CREATE TABLE video
(
    id           VARCHAR(255) NOT NULL,
    title        VARCHAR(100) NOT NULL,
    description  VARCHAR(5000),
    duration     BIGINT,
    content_type VARCHAR(255),
    size         BIGINT,
    status       VARCHAR(255) NOT NULL,
    s3_key       VARCHAR(255) NOT NULL,
    s3_bucket    VARCHAR(255) NOT NULL,
    e_tag        VARCHAR(255),
    upload_id    VARCHAR(255),
    CONSTRAINT pk_video PRIMARY KEY (id)
);

ALTER TABLE revchanges
    ADD CONSTRAINT fk_revchanges_on_default_tracking_modified_entities_changelog FOREIGN KEY (rev) REFERENCES revinfo (rev);