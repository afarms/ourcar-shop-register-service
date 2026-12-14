--liquibase formatted sql

--changeset ourcar-register:000003
ALTER TABLE account RENAME COLUMN cognito_sub TO auth_subject;
ALTER TABLE account RENAME COLUMN customer_group_assigned TO email_verified;
ALTER TABLE account RENAME CONSTRAINT uk_account_cognito_sub TO uk_account_auth_subject;

CREATE TABLE account_email_confirmation (
    account_id UUID NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    purpose VARCHAR(16) NOT NULL CHECK (purpose IN ('CONFIRM', 'RESET')),
    code_hash CHAR(64) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    sent_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (account_id, purpose)
);

--rollback DROP TABLE account_email_confirmation;
--rollback ALTER TABLE account RENAME CONSTRAINT uk_account_auth_subject TO uk_account_cognito_sub;
--rollback ALTER TABLE account RENAME COLUMN email_verified TO customer_group_assigned;
--rollback ALTER TABLE account RENAME COLUMN auth_subject TO cognito_sub;
