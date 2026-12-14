<script setup lang="ts">
import DateTimeFormat from "~/components/primitives/DateTimeFormat.vue"
import { useFlowDebugState } from "~/composables/flow/useFlowDebugState.ts"

const { debuggedExecution, stopDebugging } = useFlowDebugState()
</script>

<template v-if="debuggedExecution">
	<UBadge
		v-if="debuggedExecution"
		icon="i-lucide-bug"
		color="warning"
		class="separated gap-0"
		:ui="{ leadingIcon: 'mr-1' }"
		style="--separated-margin: 0.3rem; padding: var(--flow-control-padding)"
	>
		<span class="font-bold no-separator">
			Debugging
		</span>
		<span>{{ debuggedExecution.triggeredBy }}</span>
		<DateTimeFormat :date="debuggedExecution.timestamp"/>

		<template #trailing>
			<UButton
				icon="i-lucide-x"
				variant="link"
				color="neutral"
				size="xs"
				class="no-separator ml-2 p-0 text-inverted hover:text-inverted/70"
				@click="stopDebugging"
			/>
		</template>
	</UBadge>
</template>
