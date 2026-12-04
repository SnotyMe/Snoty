<script setup lang="ts">
import { VueFlowProvider } from "@xyflow/vue"
import { useFlow } from "~/composables/flow/useFlow"
import { FLOW_ID } from "~/utils/flowContext"
import NodeHelpSidebar from "~/components/node/NodeHelpSidebar.vue"
import { provideFlowExecutionSse } from "~/composables/flow/useFlowExecutionSse"

const route = useRoute()
const id = route.params.id as string
provide(FLOW_ID, id)

const { getFlow } = useFlow(id)
const flowState = useAsyncState(getFlow, null, { shallow: false })
const { state } = flowState

useHead({
	title: () => state.value?.name,
})

const { connect, disconnect } = provideFlowExecutionSse(id)

onMounted(async () => {
	void connect()
})

onUnmounted(async () => {
	disconnect()
})
</script>

<template>
	<VueFlowProvider>
		<Flow v-model="state" :flow-state="flowState"/>
	</VueFlowProvider>
	<FlowExecutionToast/>
	<NodeHelpSidebar/>
</template>
