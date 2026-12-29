<i18n lang="yaml">
en:
  runs: Runs
de:
  runs: Läuft
</i18n>

<script setup lang="ts">
import type { AdminTaskDto } from "~/api/backend/generated"
import ScheduleDisplay from "~/components/ui/ScheduleDisplay.vue"
import type { ButtonProps } from "@nuxt/ui"

const { t } = useI18n({ useScope: "local" })

const props = defineProps<{
	item: AdminTaskDto
	onTrigger: () => Promise<void>
}>()

const lastStatus = ref<"success" | "error" | undefined>()
const { ready, start: startCooldown } = useTimeout(1000, { immediate: false, controls: true })

const doTrigger = async () => {
	try {
		lastStatus.value = undefined
		await props.onTrigger()
		lastStatus.value = "success"
	} catch {
		lastStatus.value = "error"
	} finally {
		startCooldown()
	}
}

const button = computed<Partial<ButtonProps>>(() => {
	switch (lastStatus.value) {
		case "success":
			return {
				icon: "i-lucide-check",
				color: "success",
			}
		case "error":
			return {
				icon: "i-lucide-x",
				color: "error",
			}
		default:
			return {
				icon: "i-lucide-play",
			}
	}
})
</script>

<template>
	<div class="p-4 task-item items-center hover:bg-default/50">
		<p style="grid-area: title">{{ item.displayName }}</p>
		<p style="grid-area: description" class="text-sm text-muted">
			{{ t('runs') }}
			<ScheduleDisplay v-if="item.schedule" :schedule="item.schedule"/>
		</p>
		<UButton
			style="grid-area: button"
			v-bind="button"
			:disabled="!ready"
			loading-auto
			@click="doTrigger"
		>
			Trigger
		</UButton>
	</div>
</template>

<style>
.task-item {
	display: grid;
	grid-template-areas:
	"title       button"
	"description button"
;
	grid-template-columns: 1fr auto;
}
</style>
