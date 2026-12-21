ALTER TABLE "notification"
    ADD COLUMN "extra_attributes" JSONB;

UPDATE "notification" SET "extra_attributes" = '{}';

ALTER TABLE "notification"
    ALTER COLUMN "extra_attributes" SET NOT NULL;
