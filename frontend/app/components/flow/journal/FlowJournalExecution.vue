<script setup lang="ts">
import type { EnumeratedFlowExecutionStatusEnum, FlowExecution } from "~/api/backend/generated"
import DateTimeFormat from "~/components/primitives/DateTimeFormat.vue"
import LogTable from "~/components/logs/LogTable.vue"
import { useFlowPanelStore } from "~/stores/flowPanel.ts"
import { useFlowDebugState } from "~/composables/flow/useFlowDebugState.ts"

const props = defineProps<{
	execution: FlowExecution
	filterLogLevel: LogLevel[]
}>()

const { close } = useFlowPanelStore()

const debugState = useFlowDebugState()

const isBeingDebugged = computed(() => debugState.debuggedExecution.value?.jobId == props.execution.jobId)

const debug = () => {
	debugState.toggleDebugging(props.execution)
	close()
}

const logs = computed(() => {
	if (!props.execution.logs) return undefined
	return props.execution.logs
		.filter(log => props.filterLogLevel.includes(log.level))
		.toSorted((a, b) => b.timestamp.getTime() - a.timestamp.getTime())
})
</script>

<template>
	<div class="grid grid-cols-[auto_1fr_auto] items-center gap-2">
		<FlowExecutionStatus :value="execution.status as EnumeratedFlowExecutionStatusEnum" size="xs" variant="link"/>
		<span>
			{{ execution.triggeredBy }}
			<span class="text-muted">
				•
			</span>
			<DateTimeFormat :date="execution.timestamp"/>
		</span>
		<div>
			<UButton
				icon="i-lucide-bug"
				size="sm"
				:color="isBeingDebugged ? 'primary' : 'warning'"
				:variant="isBeingDebugged ? 'solid' : 'ghost'"
				class="p-1 m-0.5"
				@click="debug"
			/>
		</div>
	</div>

	<LogTable v-if="logs" :logs="logs"/>
</template>
