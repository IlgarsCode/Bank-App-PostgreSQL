-- Bank App database schema (PostgreSQL)
--
-- Usage:
--   createdb BankApp
--   psql -d BankApp -f db/schema.sql

CREATE TABLE IF NOT EXISTS accounts (
    account_number     VARCHAR(20)    PRIMARY KEY,
    balance            NUMERIC(15, 2) NOT NULL CHECK (balance >= 0),
    account_type       VARCHAR(10)    NOT NULL CHECK (account_type IN ('saving', 'checking')),
    last_interest_date DATE,
    version            BIGINT         NOT NULL DEFAULT 0
);
