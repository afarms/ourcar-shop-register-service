--liquibase formatted sql

--changeset ourcar-register:000002
ALTER TABLE account ALTER COLUMN password_hash DROP NOT NULL;
ALTER TABLE account ADD COLUMN cognito_sub VARCHAR(128);
ALTER TABLE account ADD COLUMN buyer_profile JSONB;
ALTER TABLE account ADD COLUMN customer_group_assigned BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE account ADD CONSTRAINT uk_account_cognito_sub UNIQUE (cognito_sub);
