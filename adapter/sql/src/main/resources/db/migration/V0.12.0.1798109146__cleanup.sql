ALTER TABLE "node"
    DROP COLUMN "descriptor_namespace";

ALTER TABLE "node"
    DROP COLUMN "descriptor_name";

ALTER TABLE "node"
    DROP COLUMN "log_level"; -- moved to `properties`
