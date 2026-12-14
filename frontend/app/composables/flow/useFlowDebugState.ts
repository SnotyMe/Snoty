import type { FlowExecution, NodeDataEntryDto } from "~/api/backend/generated"
import { useFlowExecutions } from "~/composables/flow/useFlowExecutions.ts"
import { useFlowState } from "~/composables/flow/useFlowState.ts"

export const createFlowDebugState = () => {
	const debuggedExecution = ref<FlowExecution>()

	const nodeData = computedAsync(async () => {
		const exe = debuggedExecution.value
		if (!exe) return undefined
		return useFlowExecutions(exe.flowId).getFlowExecutionData(exe.jobId)
	})
	const inspectedNodeData = ref<NodeDataEntryDto[]>()

	const stopDebugging = () => {
		debuggedExecution.value = undefined
		inspectedNodeData.value = undefined
	}

	const toggleDebugging = (exe: FlowExecution) => {
		if (debuggedExecution.value?.jobId === exe.jobId) {
			stopDebugging()
			return
		}

		debuggedExecution.value = exe
	}

	return {
		debuggedExecution,
		nodeData,
		inspectedNodeData,
		stopDebugging,
		toggleDebugging,
	}
}

export const useFlowDebugState = () => useFlowState().debugState
