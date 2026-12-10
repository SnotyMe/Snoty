ALTER TABLE "flowexecutionlog"
    RENAME CONSTRAINT "fk_flowexecution_flow_id__id"
    TO "fk_flowexecutionlog_execution_id__id";
