import type { ElkNode, LayoutOptions } from "elkjs/lib/elk-api"
import type { Edge } from "@xyflow/vue"
import { Position, useVueFlow } from "@xyflow/vue"
import { NODE_SPACING } from "~/utils/flow.ts"

const options: LayoutOptions = {
	"elk.algorithm": "layered",
	"elk.layered.spacing.nodeNodeBetweenLayers": "100",
	// fixes overlapping nodes
	"elk.spacing.edgeNode": `${NODE_SPACING}`,
	"elk.edgeRouting": "SPLINES",
}

export const useElkLayout = () => {
	const { getNode } = useVueFlow()

	async function layout(nodes: SnotyVueFlowNode[], edges: Edge[], direction: "LR" | "TB"): Promise<SnotyVueFlowNode[]> {
		if (!import.meta.client) return nodes

		const { default: ELK } = await import("elkjs/lib/elk.bundled.js")

		const elk = new ELK()

		const isHorizontal = direction === "LR"
		const elkEdges = edges.map(edge => ({
			...edge,
			sources: [edge.source],
			targets: [edge.target],
		}))
		const elkChildren: ElkNode[] = nodes.map(node => ({
			...node,
			targetPosition: isHorizontal ? Position.Left : Position.Top,
			sourcePosition: isHorizontal ? Position.Right : Position.Bottom,

			width: getNode(node.id)?.width || 850,
			height: getNode(node.id)?.height || 550,
		}))
		const graph: ElkNode = {
			id: "root",
			layoutOptions: options,
			children: elkChildren,
			edges: elkEdges,
		}

		const layoutedGraph = await elk.layout(graph)

		return layoutedGraph.children?.map(elkNode => ({
			...elkNode,
			targetPosition: isHorizontal ? Position.Left : Position.Top,
			sourcePosition: isHorizontal ? Position.Right : Position.Bottom,
			position: { x: elkNode.x ?? 0, y: elkNode.y ?? 0 },
		})) as SnotyVueFlowNode[]
	}

	return {
		layout,
	}
}
