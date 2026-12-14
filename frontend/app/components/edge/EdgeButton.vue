<script setup lang="ts">
import { BaseEdge, EdgeLabelRenderer, type EdgeProps, getBezierPath, useVueFlow } from "@xyflow/vue"
import { useFlowDebugState } from "~/composables/flow/useFlowDebugState.ts"
import type { NodeDataEntryDto } from "~/api/backend/generated"

const props = defineProps<EdgeProps>()

const { removeEdges } = useVueFlow()

const path = computed(() => getBezierPath(props))

const matches = (it: NodeDataEntryDto) => it.node == props.source

const { nodeData, inspectedNodeData } = useFlowDebugState()
const isInspecting = computed(() => inspectedNodeData.value?.some(matches))

const executionData = computed(() => {
	const currentExecutionData = nodeData.value
	if (!currentExecutionData) return undefined

	return currentExecutionData.filter(matches)
})
const executionDataItemNumber = computed(() =>
	executionData.value?.flatMap(it => it.data.length)?.reduce((p, n) => p + n, 0),
)
</script>

<template>
	<BaseEdge
		:id="id"
		:style="style"
		:path="path[0]"
		:marker-end="markerEnd"
	/>

	<EdgeLabelRenderer>
		<div
			:style="{
				pointerEvents: 'all',
				position: 'absolute',
				transform: `translate(-50%, -50%) translate(${path[1]}px,${path[2]}px)`,
			}"
			class="nodrag nopan"
		>
			<div v-if="(executionData?.length ?? -1) > 0">
				<UButton
					leading-icon="i-lucide-menu"
					:color="isInspecting ? 'primary' : 'neutral'"
					:variant="executionDataItemNumber === 0 ? 'link' : 'outline'"
					size="xs"
					:disabled="executionDataItemNumber === 0"
					class="bg-default hover:bg-muted"
					@click="inspectedNodeData = executionData"
				>
					{{ executionDataItemNumber }} item(s)
				</UButton>
			</div>
			<UButton
				v-else-if="executionData === undefined"
				variant="subtle"
				color="neutral"
				class="rounded-full leading-0 p-1 bg-default hover:bg-muted"
				@click="removeEdges(id)"
			>
				<UIcon name="i-lucide-x"/>
			</UButton>
		</div>
	</EdgeLabelRenderer>
</template>
