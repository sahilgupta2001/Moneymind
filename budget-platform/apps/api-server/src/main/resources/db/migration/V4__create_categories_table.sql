CREATE TABLE IF NOT EXISTS categories
(
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT       NOT NULL REFERENCES users (id),
    parent_id     BIGINT       REFERENCES categories (id),
    name          VARCHAR(100) NOT NULL,
    type          VARCHAR(20)  NOT NULL,
    color         VARCHAR(20),
    icon          VARCHAR(50),
    archived      BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_categories_user_id ON categories (user_id);
CREATE INDEX idx_categories_parent_id ON categories (parent_id);
