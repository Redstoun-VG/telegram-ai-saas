CREATE TABLE users
(
    id              BIGSERIAL    PRIMARY KEY,
    telegram_id     BIGINT       UNIQUE NOT NULL,
    username        VARCHAR(255),
    first_name      VARCHAR(255),
    role            VARCHAR(20)  NOT NULL,
    created_at      TIMESTAMP    NOT NULL,
    last_active_at  TIMESTAMP
);

CREATE UNIQUE INDEX idx_users_telegram_id ON users (telegram_id);
