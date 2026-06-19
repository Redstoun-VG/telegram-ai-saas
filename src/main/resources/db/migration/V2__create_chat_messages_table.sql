CREATE TABLE chat_messages
(
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT    NOT NULL REFERENCES users (id),
    role        VARCHAR(20) NOT NULL,
    content     TEXT      NOT NULL,
    created_at  TIMESTAMP NOT NULL
);

CREATE INDEX idx_chat_messages_user_id_created_at
    ON chat_messages (user_id, created_at DESC);