<i18n lang="yaml">
en:
  addNode: Add Node
de:
  addNode: Node hinzufügen
</i18n>

<script setup lang="ts">
import type { ContextMenuItem } from "@nuxt/ui"
import { FlowPanel, useFlowPanelStore } from "~/stores/flowPanel.ts"
import { useNode, useVueFlow } from "@xyflow/vue"

const { t } = useI18n({ useScope: "local" })

const flowPanelStore = useFlowPanelStore()

const node = useNode()
const { updateNode } = useVueFlow()

const items = computed<ContextMenuItem[]>(() => [
	{
		icon: "i-lucide-plus",
		label: t("addNode"),
		onSelect: () => {
			updateNode(node.id, { selected: true })
			flowPanelStore.open(FlowPanel.NodeAdd)
		},
	},
])
</script>

<template>
	<UContextMenu :items="items">
		<slot/>
	</UContextMenu>
</template>
