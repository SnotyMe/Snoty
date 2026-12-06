import type { FlowNode } from "~/api/backend/generated"
import {
	type Dimensions,
	type Node as VueNode,
	type Rect,
	SelectionMode,
	type VueFlowProps,
	type XYPosition,
} from "@xyflow/vue"
import type { SnotyVueFlowNode } from "~/types/node.ts"

export const snotyNodeToVueFlowNode = (
	node: FlowNode,
	additionalData?: Partial<SnotyNodeData>,
	additionalNode?: Partial<SnotyVueFlowNode>,
): SnotyVueFlowNode => {
	const data = {
		...node,
		...additionalData,
	}
	return ({
		id: node.id,
		position: node.position,
		width: node.position.width,
		height: node.position.height,
		data: {
			...data,
			settings: data.settings as DynamicFormValues,
		},
		type: "default",
		...additionalNode,
	})
}

export const vueFlowDefaults = {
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

	multiSelectionKeyCode: "Control",

	selectionKeyCode: "Shift",
	selectionMode: SelectionMode.Partial,

	proOptions: {
		// unfortunately, as an open source project with a painfully negative monthly revenue, there's no money to buy xyflow's pro yet
		// to prevent seeming unprofessional, attribution is disabled for now.
		// Once Snoty makes enough money to afford it, I am really looking forward to supporting a major part of Snoty's success!
		hideAttribution: true,
	},
} as const satisfies Partial<VueFlowProps>

export const toRect = (node: VueNode): Rect => ({
	x: node.position.x,
	y: node.position.y,
	width: node.width!,
	height: node.height!,
})

const overlaps = (a: Rect, b: Rect, gap: number) =>
	a.x < b.x + b.width + gap
	&& b.x < a.x + a.width + gap
	&& a.y < b.y + b.height + gap
	&& b.y < a.y + a.height + gap

/**
 * Extremely complex logic - AI made
 *
 * Searches outward from `anchor` (ring by ring on a grid of node-sized cells) for the closest position
 * where a rect of `size` doesn't overlap any of the `occupied` rects (keeping at least `gap` distance).
 */
export const findFreePosition = (
	anchor: XYPosition,
	size: Dimensions,
	occupied: Rect[],
	gap: number,
	maxRings = 20,
): XYPosition => {
	const stepX = size.width + gap
	const stepY = size.height + gap
	const isFree = (pos: XYPosition) => !occupied.some(it => overlaps({ ...pos, ...size }, it, gap))

	for (let ring = 0; ring <= maxRings; ring++) {
		const candidates: XYPosition[] = []
		for (let dx = -ring; dx <= ring; dx++) {
			for (let dy = -ring; dy <= ring; dy++) {
				if (Math.max(Math.abs(dx), Math.abs(dy)) !== ring) continue
				candidates.push({ x: anchor.x + dx * stepX, y: anchor.y + dy * stepY })
			}
		}
		// closest to the anchor first, preferring positions to the right / below on ties
		candidates.sort((a, b) =>
			Math.hypot(a.x - anchor.x, a.y - anchor.y) - Math.hypot(b.x - anchor.x, b.y - anchor.y)
			|| b.x - a.x
			|| b.y - a.y,
		)
		const free = candidates.find(isFree)
		if (free) return { x: Math.round(free.x), y: Math.round(free.y) }
	}

	// everything around is taken, fall back to the right of all existing nodes
	const right = Math.max(...occupied.map(it => it.x + it.width), anchor.x - gap)

	return { x: Math.round(right + gap), y: Math.round(anchor.y) }
}
