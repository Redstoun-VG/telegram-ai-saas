CREATE TABLE token_usage (
                             id BIGSERIAL PRIMARY KEY,
                             user_id BIGINT NOT NULL,
                             prompt_tokens INT NOT NULL,
                             completion_tokens INT NOT NULL,
                             total_tokens INT NOT NULL,
                             model VARCHAR(100) NOT NULL,
                             created_at TIMESTAMP NOT NULL DEFAULT NOW(),

                             CONSTRAINT fk_token_usage_user
                                 FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE INDEX idx_token_usage_user_id ON token_usage(user_id);
CREATE INDEX idx_token_usage_created_at ON token_usage(created_at);