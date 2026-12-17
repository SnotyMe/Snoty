import { type Dimensions, type Edge as VueEdge, type Node as VueNode, useVueFlow, useVueFlowStore, type XYPosition } from "@xyflow/vue"
import { findFreePosition, snotyNodeToVueFlowNode, toRect } from "~/utils/vueFlow.ts"
import type { StandaloneNode } from "~/api/backend/generated"
import { NODE_SPACING } from "~/utils/flow.ts"
import type { SnotyVueFlowNode } from "~/types/node.ts"
import { createFlowDebugState } from "~/composables/flow/useFlowDebugState.ts"
import { createFlowTriggerState } from "~/composables/flow/useFlowTriggerState.ts"

export type FlowState = ReturnType<typeof createFlowState>

/**
 * Handles the synchronization of Nodes and Edges of a singular Flow with VueFlow.
 * Does NOT communicate with the Backend!
 */
const createFlowState = () => {
	const { removeNodes, setCenter, getViewport, removeSelectedNodes, getSelectedNodes } = useVueFlow()
	const store = useVueFlowStore()

	const nodes = shallowRef<SnotyVueFlowNode[]>([])
	const edges = shallowRef<VueEdge[]>([])
	const debugState = createFlowDebugState()
	const triggerState = createFlowTriggerState(edges)

	const createNode = async (created: StandaloneNode) => {
		removeSelectedNodes(getSelectedNodes.value as never)
		const vueFlowNode = snotyNodeToVueFlowNode(created, { highlight: true }, { selected: true })
		nodes.value = [
			...nodes.value,
			vueFlowNode,
		]
		await setCenter(
			vueFlowNode.position.x + (vueFlowNode.width ?? created.position.width) / 2,
			vueFlowNode.position.y + (vueFlowNode.height ?? created.position.height) / 2,
			{ zoom: 1, duration: 500 },
		)
	}

	const findNewNodePosition = (size: Dimensions, selected?: VueNode): XYPosition => {
		const occupied = nodes.value.map(toRect)

		let anchor: XYPosition
		if (selected) {
			const rect = toRect(selected)
			anchor = { x: rect.x + rect.width + NODE_SPACING, y: rect.y }
		} else {
			const { x, y, zoom } = getViewport()
			const { width, height } = store.dimensions
			anchor = {
				x: (width / 2 - x) / zoom - size.width / 2,
				y: (height / 2 - y) / zoom - size.height / 2,
			}
		}

		return findFreePosition(anchor, size, occupied, NODE_SPACING)
	}

	const deleteNode = (nodeId: string) => {
		nodes.value = nodes.value.filter(it => it.id !== nodeId)
		removeNodes(nodeId)
	}

	return {
		nodes,
		edges,
		debugState,
		triggerState,
		createNode,
		deleteNode,
		findNewNodePosition,
	}
}

const flowStateKey = Symbol("flowState") as InjectionKey<FlowState>

export const provideFlowState = () => {
	const flowState = createFlowState()
	provide(flowStateKey, flowState)

	return flowState
}
export const useFlowState = (): FlowState => {
	const composable = inject(flowStateKey)
	if (!composable) throw Error("No Flow State in context")

	return composable
}
