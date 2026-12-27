-- Flow --
CREATE TABLE "flow"
(
    "id"          uuid PRIMARY KEY NOT NULL,
    "user_id"     TEXT             NOT NULL,
    "name"        TEXT             NOT NULL,
    "settings"    JSONB NULL,
    "created_at"  TIMESTAMPTZ      NOT NULL,
    "modified_at" TIMESTAMPTZ      NOT NULL
);

-- Node --
CREATE TABLE "node"
(
    "id"          uuid PRIMARY KEY NOT NULL,
    "flow_id"     uuid             NOT NULL
        CONSTRAINT "fk_node_flow_id__id" REFERENCES "flow" ("id") ON DELETE CASCADE ON UPDATE RESTRICT,
    "user_id"     TEXT             NOT NULL,
    "name"        TEXT             NOT NULL,
    "type"        TEXT             NOT NULL,
    "position_x"  INT              NOT NULL,
    "position_y"  INT              NOT NULL,
    "width"       INT              NOT NULL,
    "height"      INT              NOT NULL,
    "properties"  JSONB            NOT NULL DEFAULT '{}',
    "settings"    JSONB            NOT NULL,
    "created_at"  TIMESTAMPTZ      NOT NULL,
    "modified_at" TIMESTAMPTZ      NOT NULL
);

CREATE TABLE "node_connection"
(
    "from" uuid NOT NULL
        CONSTRAINT "fk_node_connection_from__id" REFERENCES "node" ("id") ON DELETE CASCADE ON UPDATE RESTRICT,
    "to"   uuid NOT NULL
        CONSTRAINT "fk_node_connection_to__id" REFERENCES "node" ("id") ON DELETE CASCADE ON UPDATE RESTRICT,
    PRIMARY KEY ("from", "to")
);

-- Execution --
CREATE TABLE "flowexecution"
(
    "id"           TEXT PRIMARY KEY NOT NULL,
    "flow_id"      uuid             NOT NULL
        CONSTRAINT "fk_flowexecution_flow_id__id" REFERENCES "flow" ("id") ON DELETE CASCADE ON UPDATE RESTRICT,
    "triggered_by" VARCHAR(10)      NOT NULL,
    "triggered_at" TIMESTAMPTZ      NOT NULL,
    "status"       VARCHAR(15)      NOT NULL
);

CREATE TABLE "flowexecutionlog"
(
    "id"           uuid PRIMARY KEY NOT NULL,
    "execution_id" TEXT             NOT NULL
        CONSTRAINT "fk_flowexecutionlog_execution_id__id" REFERENCES "flowexecution" ("id") ON DELETE CASCADE ON UPDATE RESTRICT,
    "timestamp"    TIMESTAMPTZ      NOT NULL,
    "level"        VARCHAR(10)      NOT NULL,
    "message"      TEXT             NOT NULL,
    "node"         uuid NULL
);

CREATE TABLE "flowexecutiondata"
(
    "id"           uuid PRIMARY KEY NOT NULL,
    "execution_id" TEXT             NOT NULL
        CONSTRAINT "fk_flowexecutiondata_execution_id__id" REFERENCES "flowexecution" ("id") ON DELETE CASCADE ON UPDATE RESTRICT,
    "timestamp"    TIMESTAMPTZ      NOT NULL,
    "node"         uuid             NOT NULL
        CONSTRAINT "fk_flowexecutiondata_node__id" REFERENCES "node" ("id") ON DELETE CASCADE ON UPDATE RESTRICT,
    "data"         JSON             NOT NULL
);

-- Notification --
CREATE TABLE "notification"
(
    "id"               uuid PRIMARY KEY      NOT NULL,
    "user_id"          TEXT                  NOT NULL,
    "attributes"       JSONB                 NOT NULL,
    "extra_attributes" JSONB                 NOT NULL,
    "open"             BOOLEAN     DEFAULT TRUE NULL,
    "resolved_at"      TIMESTAMPTZ DEFAULT NULL,
    "count"            INT         DEFAULT 1 NOT NULL,
    "last_seen_at"     TIMESTAMPTZ           NOT NULL,
    "title"            TEXT                  NOT NULL,
    "description"      TEXT,
    CONSTRAINT "notification_open_resolved_at_consistent"
        CHECK
            (
            ("open" = TRUE AND "resolved_at" IS NULL)
                OR
            ("open" IS NULL AND "resolved_at" IS NOT NULL)
            )
);

CREATE UNIQUE INDEX "notification_user_id_attributes_open_unique"
    ON "notification" ("user_id", "attributes", "open");

CREATE TABLE "admin_notification"
(
    "id"               uuid PRIMARY KEY      NOT NULL,
    "attributes"       JSONB                 NOT NULL,
    "extra_attributes" JSONB                 NOT NULL,
    "open"             BOOLEAN     DEFAULT TRUE NULL,
    "resolved_at"      TIMESTAMPTZ DEFAULT NULL,
    "count"            INT         DEFAULT 1 NOT NULL,
    "last_seen_at"     TIMESTAMPTZ           NOT NULL,
    "title"            TEXT                  NOT NULL,
    "description"      TEXT,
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

-- Credential --
CREATE TABLE "credential"
(
    "id"            uuid PRIMARY KEY NOT NULL,
    "scope"         VARCHAR(50)      NOT NULL,
    "owner_id"      TEXT NULL,
    "role_required" TEXT NULL,
    "type"          TEXT             NOT NULL,
    "name"          TEXT             NOT NULL,
    "data"          JSONB            NOT NULL,
    CONSTRAINT "credential_scope_owner_id_role_required_consistent"
        CHECK (
            ("scope" = 'USER' AND "owner_id" IS NOT NULL AND "role_required" IS NULL)
                OR
            ("scope" = 'ROLE' AND "role_required" IS NOT NULL) OR ("scope" = 'GLOBAL' AND "role_required" IS NULL)
            )
);

-- Local Auth --
CREATE TABLE "localauth_account"
(
    id            TEXT PRIMARY KEY NOT NULL,
    email         TEXT             NOT NULL,
    password_hash TEXT,
    display_name  TEXT             NOT NULL,

    roles         JSONB            NOT NULL DEFAULT '[]',

    created_at    TIMESTAMPTZ      NOT NULL,
    updated_at    TIMESTAMPTZ      NOT NULL
);

CREATE UNIQUE INDEX "localauth_account_email"
    ON "localauth_account" ("email");

CREATE TABLE localauth_identity
(
    provider   TEXT        NOT NULL,
    subject    TEXT        NOT NULL,
    user_id    TEXT        NOT NULL
        CONSTRAINT "fk_localauth_identity_user_id__id" REFERENCES localauth_account (id) ON DELETE CASCADE ON UPDATE RESTRICT,
    email      TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (provider, subject)
);
