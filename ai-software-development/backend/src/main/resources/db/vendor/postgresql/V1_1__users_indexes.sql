CREATE UNIQUE INDEX ux_users_email        ON users (LOWER(email));
CREATE UNIQUE INDEX ux_users_display_name ON users (LOWER(display_name));
