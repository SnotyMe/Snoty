<script setup lang="ts">
import Sidebar from "~/components/ui/Sidebar.vue"
import { useFlowTriggerState } from "~/composables/flow/useFlowTriggerState.ts"
import ExecutionTriggerForm from "~/components/flow/execution/ExecutionTriggerForm.vue"

const { targetNode, activeState } = useFlowTriggerState()

const footerElement = useTemplateRef("footerElement")
</script>

<template>
	<Sidebar
		v-if="targetNode"
		:ui="{ body: 'px-0 gap-0' }"
		@close="targetNode = undefined"
	>
		<template #footer>
			<div ref="footerElement" class="w-full"/>
		</template>

		<UEmpty
			v-if="activeState?.status?.value === 'error'"
			icon="i-lucide-alert-circle"
			variant="naked"
		/>
		<UEmpty v-else-if="activeState?.status?.value !== 'success'" loading variant="naked"/>
		<ExecutionTriggerForm
			v-else
			:state="activeState"
			:target-node="targetNode"
			:footer-element="footerElement"
		/>
	</Sidebar>
</template>
