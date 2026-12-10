ALTER TABLE node ALTER COLUMN created_at DROP DEFAULT;
ALTER TABLE node ALTER COLUMN modified_at DROP DEFAULT;
ALTER TABLE notification ALTER COLUMN last_seen_at DROP DEFAULT;
ALTER TABLE flow ALTER COLUMN created_at DROP DEFAULT;
ALTER TABLE flow ALTER COLUMN modified_at DROP DEFAULT;

ALTER TABLE "flowexecution"      ALTER COLUMN "triggered_at" TYPE TIMESTAMPTZ USING "triggered_at" AT TIME ZONE current_setting('TimeZone');
ALTER TABLE "flowexecutionlog"   ALTER COLUMN "timestamp"    TYPE TIMESTAMPTZ USING "timestamp"    AT TIME ZONE current_setting('TimeZone');
ALTER TABLE "localauth_account"  ALTER COLUMN "created_at"   TYPE TIMESTAMPTZ USING "created_at"   AT TIME ZONE current_setting('TimeZone');
ALTER TABLE "localauth_account"  ALTER COLUMN "updated_at"   TYPE TIMESTAMPTZ USING "updated_at"   AT TIME ZONE current_setting('TimeZone');
ALTER TABLE "localauth_identity" ALTER COLUMN "created_at"   TYPE TIMESTAMPTZ USING "created_at"   AT TIME ZONE current_setting('TimeZone');
ALTER TABLE "notification"       ALTER COLUMN "resolved_at"  TYPE TIMESTAMPTZ USING "resolved_at"  AT TIME ZONE current_setting('TimeZone');
ALTER TABLE "notification"       ALTER COLUMN "last_seen_at" TYPE TIMESTAMPTZ USING "last_seen_at" AT TIME ZONE current_setting('TimeZone');
