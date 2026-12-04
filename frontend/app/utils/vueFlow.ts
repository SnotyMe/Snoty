import type { FlowNode } from "~/api/backend/generated"
import type { Node as VueNode, VueFlowProps } from "@xyflow/vue"

export const snotyNodeToVueFlowNode = (node: FlowNode, additionalData?: Record<string, unknown>) => ({
	id: node.id,
	position: node.position,
	width: node.position.width,
	height: node.position.height,
	data: {
		...node,
		...additionalData,
	},
	type: "default",
}) satisfies VueNode

export const vueFlowDefaults: Partial<VueFlowProps> = {
	panOnDrag: true,
	zoomOnScroll: true,
	zoomOnPinch: true,
	zoomOnDoubleClick: true,
	preventScrolling: true,
	nodesDraggable: true,
	nodesConnectable: true,
	nodesFocusable: true,
	edgesFocusable: true,
	edgesReconnectable: true,
	elementsSelectable: true,
	selectNodesOnDrag: true,
	connectOnClick: true,
	elevateNodesOnSelect: true,
	elevateEdgesOnSelect: true,
	autoPanOnConnect: true,
	autoPanOnNodeDrag: true,
	autoPanOnNodeFocus: true,
	autoPanOnSelection: true,

	proOptions: {
		// unfortunately, as an open source project with a painfully negative monthly revenue, there's no money to buy xyflow's pro yet
		// to prevent seeming unprofessional, attribution is disabled for now.
		// Once Snoty makes enough money to afford it, I am really looking forward to supporting a major part of Snoty's success!
		hideAttribution: true,
	},
} as const
