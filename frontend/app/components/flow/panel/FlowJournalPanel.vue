<script setup lang="ts">
import { useInfiniteScroll } from "@vueuse/core"
import type {
	FlowExecutionEventFlowEndedEvent,
	FlowExecutionEventFlowLogEvent,
	FlowExecutionEventFlowStartedEvent,
} from "~/api/backend/generated"
import LogLevelSelect from "~/components/primitives/LogLevelSelect.vue"
import { useFlowExecutions } from "~/composables/flow/useFlowExecutions.ts"
import FlowMenuPanel from "~/components/flow/panel/FlowMenuPanel.vue"
import { type LogLevel, LogLevels } from "~/types/node"
import { useFlowDebugState } from "~/composables/flow/useFlowDebugState.ts"

const props = defineProps<{
	flowId: string
}>()

const PAGE_SIZE = 10

const scrollContainer = ref<HTMLElement | null>(null)
const filterLogLevel = ref<LogLevel[]>(Object.values(LogLevels))
const isLoadingMore = ref(false)
const hasMore = ref(true)

const { debuggedExecution } = useFlowDebugState()
const { getFlowExecutions, connect, disconnect } = useFlowExecutions(props.flowId)

const { data: executions, status } = useAsyncData(
	() => `flow-executions-${props.flowId}`,
	async () => {
		const data = await getFlowExecutions(undefined, PAGE_SIZE)
		if (data.length < PAGE_SIZE) {
			hasMore.value = false
		}
		return data
	},
	{ deep: true },
)
const filteredExecutions = computed(() => {
	const debuggedExecutionId = debuggedExecution.value?.jobId
	if (!debuggedExecutionId) return executions.value

	return executions.value?.filter(it => it.jobId == debuggedExecutionId)
})

const loadMore = async () => {
	if (isLoadingMore.value || !hasMore.value || status.value === "pending") return

	const currentExecutions = executions.value ?? []
	if (currentExecutions.length === 0) return

	const lastExecution = currentExecutions[currentExecutions.length - 1]
	if (!lastExecution?.jobId) return

	isLoadingMore.value = true
	try {
		const nextExecutions = await getFlowExecutions(lastExecution.jobId, PAGE_SIZE)
		if (!nextExecutions || nextExecutions.length === 0) {
			hasMore.value = false
			return
		}

		if (nextExecutions.length < PAGE_SIZE) {
			hasMore.value = false
		}

		executions.value = [
			...currentExecutions,
			...nextExecutions,
		]
	} catch (error) {
		console.error("Failed to load more flow executions:", error)
	} finally {
		isLoadingMore.value = false
	}
}

useInfiniteScroll(
	scrollContainer,
	loadMore,
	{
		distance: 50,
		canLoadMore: () => debuggedExecution.value == undefined && hasMore.value && !isLoadingMore.value && status.value !== "pending",
	},
)

onMounted(async () => {
	const eventSource = await connect()

	eventSource.addEventListener("FlowStarted", (event) => {
		const data: FlowExecutionEventFlowStartedEvent & Required<Pick<FlowExecutionEventFlowStartedEvent, "timestamp">> = JSON.parse(event.data)

		executions.value?.unshift(data)
	})

	eventSource.addEventListener("FlowLog", (event) => {
		const { jobId, entry }: FlowExecutionEventFlowLogEvent = JSON.parse(event.data)

		const execution = executions.value?.find(it => it.jobId === jobId)
		if (!execution) return

		entry.timestamp = new Date(entry.timestamp)

		execution.logs ??= []
		execution.logs.unshift(entry)
	})

	eventSource.addEventListener("FlowEnded", (event) => {
		const data: FlowExecutionEventFlowEndedEvent = JSON.parse(event.data)

		const execution = executions.value?.find(it => it.jobId === data.jobId)
		if (!execution) return

		execution.status = data.status
	})
})

onUnmounted(() => {
	disconnect()
})
</script>

<template>
	<FlowMenuPanel
		:panel="FlowPanel.Journal"
		horizontal-align="right"
		width="min(80em, 100%)"
		height="min(60em, 100%)"
		inner-class="flex flex-col gap-2"
	>
		<template #actions>
			<LogLevelSelect v-model="filterLogLevel" multiple class="w-52"/>
		</template>

		<div ref="scrollContainer" class="overflow-auto shrink pr-2">
			<div v-for="execution in filteredExecutions ?? []" :key="execution.jobId" class="mb-4">
				<FlowJournalExecution :execution="execution" :filter-log-level="filterLogLevel"/>
			</div>

			<div v-if="isLoadingMore" class="flex justify-center items-center py-2 text-muted">
				<UIcon name="i-lucide-loader-2" class="animate-spin text-lg"/>
			</div>
		</div>
	</FlowMenuPanel>
</template>
