--liquibase formatted sql

--changeset ourcar-register:000004
DELETE FROM account_email_confirmation WHERE purpose = 'CONFIRM';
ALTER TABLE account_email_confirmation RENAME TO account_password_reset;
ALTER TABLE account_password_reset DROP CONSTRAINT account_email_confirmation_pkey;
ALTER TABLE account_password_reset DROP COLUMN purpose;
ALTER TABLE account_password_reset ADD PRIMARY KEY (account_id);
ALTER TABLE account DROP COLUMN email_verified;

--rollback ALTER TABLE account ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT FALSE;
--rollback ALTER TABLE account_password_reset DROP CONSTRAINT account_password_reset_pkey;
--rollback ALTER TABLE account_password_reset ADD COLUMN purpose VARCHAR(16) NOT NULL DEFAULT 'RESET' CHECK (purpose IN ('CONFIRM', 'RESET'));
--rollback ALTER TABLE account_password_reset ALTER COLUMN purpose DROP DEFAULT;
--rollback ALTER TABLE account_password_reset RENAME TO account_email_confirmation;
--rollback ALTER TABLE account_email_confirmation ADD PRIMARY KEY (account_id, purpose);
