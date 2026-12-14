CREATE TABLE "flowexecutiondata"
(
    "id"            uuid PRIMARY KEY,
    "execution_id"  TEXT        NOT NULL
        CONSTRAINT "fk_flowexecutiondata_execution_id__id" REFERENCES "flowexecution" ("id") ON DELETE CASCADE ON UPDATE RESTRICT,
    "timestamp"     TIMESTAMPTZ NOT NULL,
    "node"          uuid        NOT NULL
        CONSTRAINT "fk_flowexecutiondata_node__id" REFERENCES "node" ("id") ON DELETE CASCADE ON UPDATE RESTRICT,
    "previous_node" uuid
        CONSTRAINT "fk_flowexecutiondata_previous_node__id" REFERENCES "node" ("id") ON DELETE CASCADE ON UPDATE RESTRICT,
    "data"          JSON        NOT NULL
);
