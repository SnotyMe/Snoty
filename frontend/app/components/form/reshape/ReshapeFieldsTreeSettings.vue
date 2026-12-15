<script setup lang="ts">
import type { ReshapeFieldObject } from "~/types/reshapeField.ts"
import type { TreeItem } from "#ui/components/Tree.vue"
import ReshapeFieldsTreeItem from "~/components/form/reshape/ReshapeFieldsTreeItem.vue"

const modelValue = defineModel<ReshapeFieldObject>({ required: true })

export type FieldTreeItem = TreeItem & {
	id: string
	entry: ReshapeFieldEntry
	field: ReshapeField
	parent: ReshapeField
	index: number
	children?: FieldTreeItem[]
}

function toItem(node: ReshapeFieldEntry, index: number, parent: ReshapeField): FieldTreeItem {
	return {
		id: node.id,
		type: node.field.type,
		defaultExpanded: true,
		get label() { return node.type === "ObjectEntry" ? node.name : String(index) },
		entry: node,
		field: node.field,
		parent,
		index,
		children: node.field.type != "Value" ? toItems(node.field.fields, node.field) : undefined,
	}
}

function toItems(fields: ReshapeFieldEntry[], parent: ReshapeField): FieldTreeItem[] {
	return fields.map((node, index) => toItem(node, index, parent))
}
const treeItems = computed(() => toItems(modelValue.value.fields, { ...modelValue.value, type: "Object" }))

function onTreeKeydown(e: KeyboardEvent) {
	const target = e.target as HTMLElement

	// focus is on nested content (UInput, CodeMirror, buttons, ...):
	// let the target handle the key, then stop it at the target so no
	// TreeItem/TreeRoot ancestor sees it (arrows, Enter/Space, typeahead)
	target.addEventListener("keydown", ev => ev.stopPropagation(), { once: true })
}
</script>

<template>
	<div @keydown.capture="onTreeKeydown">
		<UTree
			:items="treeItems"
			:get-key="it => it.id"
			@toggle="($event.target as any | undefined)?.['data-toggle'] || $event.preventDefault()"
		>
			<template #item-wrapper="{ item, expanded: isExpanded, handleToggle }">
				<ReshapeFieldsTreeItem
					v-model="item.field"
					v-model:entry="item.entry"
					v-model:parent="item.parent"
					:is-expanded="isExpanded"
					:handle-toggle="handleToggle"
				/>
			</template>
		</UTree>
	</div>

	<UDropdownMenu :items="addDropdownItems({ ...modelValue, type: 'Object' })">
		<UButton
			label="Add field"
			icon="i-lucide-plus"
			size="xs"
			color="neutral"
			variant="ghost"
		/>
	</UDropdownMenu>
</template>
