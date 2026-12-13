CREATE TABLE "flowexecutiondata"
(
    "id"            uuid PRIMARY KEY,
    "execution_id"  TEXT        NOT NULL
        CONSTRAINT "fk_flowexecutionlog_execution_id__id" REFERENCES "flowexecution" ("id") ON DELETE CASCADE ON UPDATE RESTRICT,
    "timestamp"     TIMESTAMPTZ NOT NULL,
    "node"          uuid        NOT NULL,
    "previous_node" uuid        NOT NULL,
    "data"          JSON        NOT NULL
);
