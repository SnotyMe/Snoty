ALTER TABLE localauth_account ALTER COLUMN password_hash DROP NOT NULL;

CREATE TABLE localauth_identity(
    provider TEXT NOT NULL,
    subject TEXT NOT NULL,
    user_id TEXT NOT NULL
        CONSTRAINT "fk_localauth_identity_user_id__id" REFERENCES localauth_account(id) ON DELETE CASCADE ON UPDATE RESTRICT,
    email TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (provider, subject)
);
