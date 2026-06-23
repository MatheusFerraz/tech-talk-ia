CREATE TABLE password_reset_tokens (
    id          UUID     NOT NULL,
    user_id     UUID     NOT NULL,
    token_hash  VARCHAR(64) NOT NULL,
    expires_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    used_at     TIMESTAMP WITH TIME ZONE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_password_reset_tokens PRIMARY KEY (id),
    CONSTRAINT fk_prt_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE UNIQUE INDEX ux_prt_token_hash ON password_reset_tokens (token_hash);
CREATE INDEX        ix_prt_user_id    ON password_reset_tokens (user_id);
CREATE INDEX        ix_prt_expires_at ON password_reset_tokens (expires_at);
