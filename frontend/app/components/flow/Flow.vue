<script setup lang="ts">
import { Background, ConnectionMode, useVueFlow, VueFlow } from "@xyflow/vue"
import { provideFlowState } from "~/composables/flow/useFlowState.ts"
import type { WorkflowWithNodes } from "~/api/backend/generated"
import { useOnce } from "~/composables/utils/useOnce.ts"
import type { UseAsyncStateReturn } from "@vueuse/core"
import { useNodeMetadataStore } from "~/stores/nodeMetadata.ts"
import { useFlowEdges } from "~/composables/edge/useFlowEdges.ts"
import { vueFlowDefaults } from "~/utils/vueFlow.ts"
import type { SnotyVueFlowNode } from "~/types/node.ts"
import ExecutionDataSidebar from "~/components/flow/execution/ExecutionDataSidebar.vue"
import ExecutionTriggerSidebar from "~/components/flow/execution/ExecutionTriggerSidebar.vue"

const props = defineProps<{
	flowState: UseAsyncStateReturn<WorkflowWithNodes | null, [], false>
}>()

const flow = defineModel<WorkflowWithNodes | null>({ required: true })

const { execute: loadNodeMetadata } = useNodeMetadataStore()
const { onNodesInitialized, fitView } = useVueFlow()
const fitViewOnce = useOnce(() => fitView({ padding: "10%" }))

const { nodes, edges } = provideFlowState()

useFlowEdges()

const progress = computed(() => {
	const steps = [
		props.flowState.isReady,
		nodesDone,
	]

	return (steps
		.map(it => it.value)
		.reduce((acc, done) => acc + (done ? 1 : 0), 0) + 1) * 100 / (steps.length + 1)
})

const nodesDone = ref(false)
onMounted(async () => {
	const [flow] = await Promise.all([
		props.flowState.executeImmediate().then(it => it!),
		loadNodeMetadata(),
	])

	nodes.value = flow.nodes.map(it => snotyNodeToVueFlowNode(it))
	edges.value = flow.nodes.flatMap(node =>
		(node.next ?? []).map(next => ({
			id: `${node.id}:${next}`,
			source: node.id,
			target: next,
		})),
	)
	nodesDone.value = true
	onNodesInitialized(fitViewOnce)
})
</script>

<template>
	<VueFlow
		v-bind="vueFlowDefaults"
		v-model:nodes="nodes"
		v-model:edges="edges"
		:default-edge-options="{ animated: true }"
		:connection-mode="ConnectionMode.Strict"
	>
		<FlowControls v-if="flow" v-model="flow"/>
		<template #edge-default="edge">
			<EdgeButton v-bind="edge"/>
		</template>
		<template #node-default="brokenNode">
			<template v-for="node in [brokenNode as unknown as SnotyVueFlowNode]" :key="node.id">
				<Node
					:type="node.data.type"
					:highlight="node.data.highlight"
					:data="node.data"
				/>
			</template>
		</template>
		<Transition leave-active-class="duration-500 ease-out" leave-from-class="opacity-100" leave-to-class="opacity-0">
			<div v-show="progress < 100" class="absolute z-6 size-full flex justify-center items-center">
				<UProgress v-model="progress" class="w-lg"/>
			</div>
		</Transition>
		<Background
			:class="{ 'bg-default z-5': progress < 100 }"
			:gap="40"
			:size="2"
		/>
	</VueFlow>

	<ExecutionDataSidebar/>
	<ExecutionTriggerSidebar/>
</template>
