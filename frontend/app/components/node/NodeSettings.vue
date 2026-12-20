<i18n lang="yaml">
en:
  noSettings: This Node has no settings.
de:
  noSettings: Dieser Node hat keine Einstellungen.
</i18n>

<script setup lang="ts">
import Settings from "~/components/form/Settings.vue"
import type { DynamicFormValues } from "~/types/node.ts"

const { t } = useI18n({ useScope: "local" })

const settings = defineModel<DynamicFormValues>({ required: true })
</script>

<template>
	<Settings v-model="settings" :ui="{ wrapper: 'border-y-4 border-accented' }">
		<template #noSettings>
			{{ t('noSettings') }}
		</template>
	</Settings>
</template>
