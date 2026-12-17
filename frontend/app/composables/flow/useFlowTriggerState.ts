import type { Edge } from "@xyflow/vue"
import type { FlowExecutionsQueryDataRequest, FlowNode } from "~/api/backend/generated"
import { useFlowExecutions } from "~/composables/flow/useFlowExecutions.ts"
import { useFlowState } from "~/composables/flow/useFlowState.ts"

export const createFlowTriggerState = (edges: Ref<Edge[]>) => {
	const targetNode = ref<FlowNode>()

	const activeState = shallowRef()
	watch(
		() => targetNode.value?.id,
		nodeId => nodeId && (activeState.value = useActiveState(targetNode.value!, edges)),
	)

	return {
		targetNode,
		activeState,
	}
}

const useActiveState = (targetNode: FlowNode, edges: Ref<Edge[]>) => {
	const nodeIds = computed(() =>
		edges.value.filter(it => it.target === targetNode.id).map(it => it.source),
	)

	const { data: previousData, status, error } = useAsyncData(
		() => `trigger-data-${targetNode.id}-${new Date().getTime()}`,
		async () => {
			const request: FlowExecutionsQueryDataRequest = {
				nodeIds: nodeIds.value,
			}

			return [await useFlowExecutions(targetNode.flowId).getNodeData(request)]
		},
		{ deep: true },
	)
	const index = ref(0)
	const hasMore = ref(false)

	const loadMore = async () => {
		const request: FlowExecutionsQueryDataRequest = {
			nodeIds: nodeIds.value,
			before: previousData.value?.at(-1)?.timestamp,
		}

		try {
			const newData = await useFlowExecutions(targetNode.flowId).getNodeData(request)
			previousData.value?.push(newData)
			hasMore.value = true
		} catch {
			hasMore.value = false
		}
	}

	// await the first data to load with the correct offset
	watchOnce(previousData, loadMore)

	const canGoOlder = computed(() =>
		index.value < (previousData.value?.length ?? -1) - 1,
	)

	const older = async () => {
		if (!canGoOlder.value) return

		index.value++

		if (index.value >= (previousData.value?.length ?? 0) - 1 && hasMore.value) {
			await loadMore()
		}
	}

	const newer = () => {
		index.value--
	}

	return {
		targetNode,
		previousData,
		status,
		error,
		index,
		canGoOlder,
		older,
		newer,
	}
}

export type FlowTriggerActiveState = ReturnType<typeof useActiveState>

export const useFlowTriggerState = () =>
	useFlowState().triggerState
