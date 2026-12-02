CREATE TABLE platform_admins (
                                 user_id    BIGINT      PRIMARY KEY,
                                 created_at TIMESTAMPTZ NOT NULL DEFAULT now(),

                                 CONSTRAINT fk_platform_admins_user
                                     FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT
);