<i18n lang="yaml">
en:
  every: every
  never: never
de:
  every: alle
  never: nie
</i18n>

<script setup lang="ts">
import type { JobSchedule } from "~/api/backend/generated"
import cronstrue from "cronstrue/i18n"

const { t } = useI18n({ useScope: "local" })
const { locale } = useI18n()

defineProps<{
	schedule: JobSchedule
}>()

const formatCron = (expression: string) => {
	const formatted = cronstrue.toString(
		expression,
		{
			locale: locale.value,
		},
	)
	return formatted.charAt(0).toLowerCase() + formatted.substring(1)
}
</script>

<template>
	<template v-if="schedule.type === 'cron'">
		{{ formatCron(schedule.expression) }}
	</template>
	<template v-else-if="schedule.type === 'recurring'">
		{{ t('every') }} {{ schedule.interval }}
	</template>
	<template v-else-if="schedule.type === 'never'">
		{{ t('never') }}
	</template>
</template>
