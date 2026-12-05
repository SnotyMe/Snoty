<i18n lang="yaml">
en:
  unpaused: Click to pause this Node.
  paused: This Node is paused. This Flow cannot be triggered by this Node.
de:
  unpaused: Klicke, um diesen Node zu pausieren.
  paused: Dieser Node ist pausiert. Dieser Flow kann nicht durch diesen Node ausgelöst werden.
</i18n>

<script setup lang="ts">
import type { NodeProperties } from "~/api/backend/generated"

const { t } = useI18n({ useScope: "local" })

const properties = defineModel<NodeProperties>("properties", { required: true })

const toggleSuspend = () => {
	properties.value.suspended = !properties.value.suspended
}
</script>

<template>
	<UPopover
		arrow
		mode="hover"
		:content="{ sideOffset: 0 }"
		:ui="{ content: 'p-2' }"
	>
		<UButton
			icon="i-lucide-pause"
			:variant="properties.suspended ? 'subtle' : 'ghost'"
			:color="properties.suspended ? 'error' : 'neutral'"
			class="nodrag"
			@click="toggleSuspend"
		/>

		<template #content>
			{{ t(properties.suspended ? 'paused' : 'unpaused') }}
		</template>
	</UPopover>
</template>
