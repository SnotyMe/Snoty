<script setup lang="ts">
import JsonEditorVue from "json-editor-vue"
import Sidebar from "~/components/ui/Sidebar.vue"
import { useFlowDebugState } from "~/composables/flow/useFlowDebugState.ts"
import type { JsonEditorProps } from "~/types/jsonEditor.ts"

const { inspectedNodeData } = useFlowDebugState()

const options = {
	readOnly: true,
} satisfies JsonEditorProps
</script>

<template>
	<Sidebar
		v-if="inspectedNodeData"
		:ui="{ body: 'px-0' }"
		@close="inspectedNodeData = undefined"
	>
		<JsonEditorVue
			v-for="nodeData of inspectedNodeData"
			v-bind="options"
			:key="`${nodeData.node}-${nodeData.timestamp.getTime()}`"
			:model-value="nodeData.data"
		/>
	</Sidebar>
</template>
