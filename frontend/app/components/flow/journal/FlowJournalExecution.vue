<script setup lang="ts">
import type { EnumeratedFlowExecutionStatusEnum, FlowExecution, NodeLogEntryDto } from "~/api/backend/generated"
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
	if (isBeingDebugged.value) {
		debugState.stopDebugging()
		return
	}

	debugState.toggleDebugging(props.execution)
	close()
}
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

	<LogTable
		v-if="execution.logs"
		:logs="execution.logs.filter((log: NodeLogEntryDto) => filterLogLevel.includes(log.level))"
	/>
</template>
