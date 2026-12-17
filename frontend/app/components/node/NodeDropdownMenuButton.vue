<i18n lang="yaml">
en:
  triggerManually: Trigger manually
de:
  triggerManually: Manuell ausführen
</i18n>

<script setup lang="ts">
import type { DropdownMenuItem } from "@nuxt/ui"
import type { StandaloneNode } from "~/api/backend/generated"
import { useFlowTriggerState } from "~/composables/flow/useFlowTriggerState.ts"

const { t } = useI18n({ useScope: "local" })

const props = defineProps<{
	node: StandaloneNode
}>()

const { targetNode } = useFlowTriggerState()

const items = computed<DropdownMenuItem[]>(() => [
	{
		label: t("triggerManually"),
		icon: "i-lucide-play",
		color: "primary",
		onSelect: () => targetNode.value = props.node,
	},
	{
		type: "separator",
	},
	{
		label: $t("ui.copyId"),
		icon: "i-lucide-copy",
		onSelect: () => navigator.clipboard.writeText(props.node.id),
	},
])
</script>

<template>
	<UDropdownMenu :items="items">
		<UButton icon="i-lucide-ellipsis-vertical" color="neutral" variant="link"/>
	</UDropdownMenu>
</template>
