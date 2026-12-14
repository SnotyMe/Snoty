import type { FlowExecution, NodeDataEntryDto } from "~/api/backend/generated"

export interface ExecutionState {
	execution: FlowExecution
	data: NodeDataEntryDto[]
}
