<script setup lang="ts">
import JsonEditorVue from "json-editor-vue"
import type { FlowTriggerActiveState } from "~/composables/flow/useFlowTriggerState.ts"
import { useFlowNode } from "~/composables/node/useFlowNode.ts"
import type { FlowNode } from "~/api/backend/generated"
import { useFlowState } from "~/composables/flow/useFlowState.ts"
import DateTimeFormat from "~/components/primitives/DateTimeFormat.vue"

const { metadata } = useNodeMetadataStore()

const props = defineProps<{
	state: FlowTriggerActiveState
	targetNode: FlowNode
	footerElement: HTMLElement | null
}>()

const { previousData, canGoOlder, older, index, newer } = props.state

const nodeData = computed(() => previousData?.value?.[index.value])

const { nodes } = useFlowState()
const sourceNode = computed(() =>
	nodes.value.find(it => it.id === nodeData.value?.node)?.data,
)

const draft = ref<object[] | string | undefined>(undefined)
watch(nodeData, newNodeData => draft.value = newNodeData?.data, { immediate: true })

const trigger = () => {
	const draftValue = draft.value
	if (!draftValue) return

	// when switching the JSON Editor into "text" mode, it converts the model to a string for some reason
	const data = typeof draftValue === "string" ? JSON.parse(draftValue) : draftValue

	useFlowNode(props.targetNode.id).trigger(data)
}
</script>

<template>
	<div class="p-2 flex justify-between">
		<UButton
			icon="i-lucide-arrow-left"
			:disabled="!canGoOlder"
			variant="subtle"
			loading-auto
			@click="older"
		/>
		<div v-if="nodeData" class="flex items-center separated">
			<p class="flex items-center gap-1"><NodeIcon :icon="metadata?.find(it => it.type === sourceNode?.type)?.metadata?.icon"/> {{ sourceNode?.name }}</p>
			<DateTimeFormat v-if="nodeData" :date="nodeData.timestamp"/>
		</div>
		<div v-else/>
		<UButton
			trailing-icon="i-lucide-arrow-right"
			:disabled="index == 0"
			variant="subtle"
			@click="newer"
		/>
	</div>

	<JsonEditorVue
		v-if="nodeData"
		:key="`${nodeData.node}-${nodeData.timestamp.getTime()}`"
		v-model="draft"
	/>

	<Teleport v-if="footerElement" :to="footerElement">
		<div class="flex justify-end">
			<UButton
				icon="i-lucide-play"
				label="Trigger"
				loading-auto
				@click="trigger"
			/>
		</div>
	</Teleport>
</template>
