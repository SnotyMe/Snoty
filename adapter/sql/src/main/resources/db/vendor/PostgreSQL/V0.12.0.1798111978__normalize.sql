-- normalizes existing DBs to schema expected by v1 Baseline

ALTER TABLE "localauth_account"
    ALTER COLUMN "created_at" DROP DEFAULT,
    ALTER COLUMN "updated_at" DROP DEFAULT;

ALTER TABLE "localauth_identity"
    ALTER COLUMN "created_at" DROP DEFAULT;

-- unique constraints -> unique indexes
ALTER TABLE "localauth_account"
    DROP CONSTRAINT "localauth_account_email_key";
CREATE UNIQUE INDEX "localauth_account_email"
    ON "localauth_account" ("email");

ALTER TABLE "notification"
    DROP CONSTRAINT "notification_user_id_attributes_open_unique";
CREATE UNIQUE INDEX "notification_user_id_attributes_open_unique"
    ON "notification" ("user_id", "attributes", "open");
