CREATE TABLE users (
    id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    email    VARCHAR(255)   NOT NULL,
    password VARCHAR(255)   NOT NULL,
    name     VARCHAR(100)   NOT NULL,
    role     VARCHAR(20)    NOT NULL,
    balance  DECIMAL(19, 2) NOT NULL DEFAULT 0,
    version  BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT uk_users_email UNIQUE (email)
);
