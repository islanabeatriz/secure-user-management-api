CREATE TABLE balance_transactions (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT         NOT NULL,
    type          VARCHAR(10)    NOT NULL,
    amount        DECIMAL(19, 2) NOT NULL,
    balance_after DECIMAL(19, 2) NOT NULL,
    created_at    TIMESTAMP(6)   NOT NULL,
    CONSTRAINT fk_balance_transactions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_balance_transactions_user_created ON balance_transactions (user_id, created_at);
