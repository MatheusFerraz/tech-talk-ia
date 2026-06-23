CREATE TABLE users (
    id                    UUID         NOT NULL,
    email                 VARCHAR(254) NOT NULL,
    display_name          VARCHAR(30)  NOT NULL,
    password_hash         VARCHAR(60)  NOT NULL,
    failed_attempt_count  INTEGER      NOT NULL DEFAULT 0,
    last_failed_at        TIMESTAMP WITH TIME ZONE,
    locked_until          TIMESTAMP WITH TIME ZONE,
    created_at            TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT ck_users_failed_attempt_count CHECK (failed_attempt_count >= 0)
);

CREATE INDEX ix_users_locked_until ON users (locked_until);
