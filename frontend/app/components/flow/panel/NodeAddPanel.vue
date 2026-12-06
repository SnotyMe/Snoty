<i18n lang="yaml">
en:
  settings: Settings
  input: Input
  output: Output
  query:
    placeholder: Search Node...
de:
  settings: Einstellungen
  input: Eingabe
  output: Ausgabe
  query:
    placeholder: Node suchen...
</i18n>

<script setup lang="ts">
import NodeFieldRow from "~/components/node/NodeFieldRow.vue"
import { type NodeMetadata, NodeMetadataStereotypeEnum } from "~/api/backend/generated"
import { defaultRecordFromSchema } from "~/utils/node.ts"
import { useFlowNodes } from "~/composables/node/useFlowNodes.ts"
import { useFlowState } from "~/composables/flow/useFlowState.ts"
import PillFilter from "~/components/ui/PillFilter.vue"
import FlowMenuPanel from "~/components/flow/panel/FlowMenuPanel.vue"
import { useFlowPanelStore } from "~/stores/flowPanel.ts"
import { useVueFlow } from "@xyflow/vue"

const { t } = useI18n({ useScope: "local" })
const { createNode } = useFlowNodes()
const flowState = useFlowState()
const { getSelectedNodes } = useVueFlow()

const query = ref("")

const FILTER_ALL = "all"

const explicitStereotypeFilter = ref()
const stereotypeFilter = computed({
	get: () => explicitStereotypeFilter.value
		?? (flowState.nodes.value.length > 0 ? FILTER_ALL : NodeMetadataStereotypeEnum.Trigger),
	set: it => explicitStereotypeFilter.value = it,
})
const stereotypeItems = [
	{ label: "All", value: FILTER_ALL },
	...Object.entries(NodeMetadataStereotypeEnum)
	// eslint-disable-next-line array-element-newline
		.map(([label, value]) => ({ label, value })),
]

const { metadata } = storeToRefs(useNodeMetadataStore())
const items = computed(() => metadata.value
	?.filter(({ metadata }) => {
		const requiredStereotype = stereotypeFilter.value

		return metadata.displayName.toLowerCase().includes(query.value.toLowerCase())
			&& (requiredStereotype == FILTER_ALL || metadata.stereotype == stereotypeFilter.value)
	})
	?.map(({ metadata }) => ({
		label: metadata.displayName,
		icon: metadata.icon,
		metadata,
	})),
)

const { close } = useFlowPanelStore()

async function addNode(metadata: NodeMetadata) {
	const settings = {
		...defaultRecordFromSchema(metadata.settings),
		name: metadata.displayName,
	}

	const selected = getSelectedNodes.value.at(-1)

	const size = { width: 350, height: 250 }
	const created = await createNode({
		type: metadata.type,
		name: metadata.displayName,
		position: {
			...flowState.findNewNodePosition(size, selected),
			...size,
		},
		settings,
	})

	flowState.createNode(created)
	close()
	query.value = ""
}
</script>

<template>
	<FlowMenuPanel
		:panel="FlowPanel.NodeAdd"
		horizontal-align="left"
		width="min(40em, 100%)"
		height="min(50em, 100%)"
		inner-class="flex flex-col gap-2"
	>
		<template #header>
			<UInput
				v-model="query"
				icon="i-lucide-search"
				variant="subtle"
				:placeholder="t('query.placeholder')"
				:ui="{ trailing: 'pe-0' }"
				class="w-full"
			>
				<template v-if="query.length" #trailing>
					<UButton
						color="neutral"
						variant="link"
						size="lg"
						icon="i-lucide-x"
						@click="query = ''"
					/>
				</template>
			</UInput>
		</template>
		<PillFilter
			v-model="stereotypeFilter"
			:items="stereotypeItems"
			class="block"
			:ui="{ trigger: 'first-of-type:max-w-min' }"
		/>
		<UAccordion
			:items="items"
			class="flex-1 overflow-y-auto"
		>
			<template #leading="{ item }">
				<UIcon
					v-if="item.icon"
					:name="`i-${item.icon.name}`"
					:style="item.icon.color ? `color: ${item.icon.color}` : ''"
					class="size-5"
				/>
			</template>
			<template #body="{ item }">
				<div class="grid grid-cols-[auto_1fr] gap-x-4 grow items-center">
					<NodeFieldRow v-if="item.metadata.input" :name="t('input')" :fields="item.metadata.input"/>
					<NodeFieldRow v-if="item.metadata.settings" :name="t('settings')" :fields="item.metadata.settings"/>
					<NodeFieldRow v-if="item.metadata.output" :name="t('output')" :fields="item.metadata.output"/>
				</div>
			</template>
			<template #trailing="{ item }">
				<span class="ms-auto">
					<UTheme :ui="{ button: { base: 'p-1' } }">
						<UButton
							icon="i-lucide-chevron-down"
							variant="link"
							color="neutral"
							size="lg"
						/>
						<UButton
							icon="i-lucide-plus"
							variant="ghost"
							size="lg"
							loading-auto
							@click.stop="addNode(item.metadata)"
						/>
					</UTheme>
				</span>
			</template>
		</UAccordion>
	</FlowMenuPanel>
</template>
