--liquibase formatted sql

--changeset ourcar-register:000001
CREATE TABLE account (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL,
    document_type VARCHAR(20) NOT NULL,
    document_number VARCHAR(32) NOT NULL,
    password_hash TEXT NOT NULL,
    role VARCHAR(20) NOT NULL,
    CONSTRAINT uk_account_email UNIQUE (email),
    CONSTRAINT uk_account_document UNIQUE (document_type, document_number),
    CONSTRAINT ck_account_role CHECK (role IN ('BUYER', 'ADMIN'))
);

--rollback DROP TABLE account;
