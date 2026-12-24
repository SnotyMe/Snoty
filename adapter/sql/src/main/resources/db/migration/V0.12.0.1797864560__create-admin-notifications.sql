CREATE TABLE IF NOT EXISTS "admin_notification"
(
    "id"               uuid PRIMARY KEY,
    "attributes"       JSONB                NOT NULL,
    "extra_attributes" JSONB                NOT NULL,
    "open"             BOOLEAN     DEFAULT TRUE NULL,
    "resolved_at"      TIMESTAMPTZ DEFAULT NULL NULL,
    "count"            INT         DEFAULT 1    NOT NULL,
    "last_seen_at"     TIMESTAMPTZ              NOT NULL,
    "title"            TEXT                     NOT NULL,
    "description"      TEXT                     NULL,
    CONSTRAINT "admin_notification_open_resolved_at_consistent"
        CHECK
            (
            ("open" = TRUE AND "resolved_at" IS NULL)
                OR
            ("open" IS NULL AND "resolved_at" IS NOT NULL)
            )
);

CREATE UNIQUE INDEX "admin_notification_attributes_open_unique"
    ON "admin_notification" ("attributes", "open");
