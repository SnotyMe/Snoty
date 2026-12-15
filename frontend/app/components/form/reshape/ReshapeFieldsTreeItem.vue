<script setup lang="ts">
import { typeMeta } from "~/utils/reshape.ts"
import type { DropdownMenuItem } from "@nuxt/ui"
import ReshapeFieldsTreeValue from "~/components/form/reshape/ReshapeFieldsTreeValue.vue"

const field = defineModel<ReshapeField>({ required: true })
const parent = defineModel<ReshapeField>("parent", { required: true })
const entry = defineModel<ReshapeFieldEntry>("entry", { required: true })

defineProps<{
	isExpanded: boolean
	handleToggle: () => void
}>()

const dropdownMenuItems = computed<DropdownMenuItem[]>(() => [
	...(parent.value.type != "Value"
		? [{
				icon: "i-lucide-plus",
				label: "Add sibling below",
				children: addDropdownItems(parent.value),
			}]
		: []),
	{
		icon: "i-lucide-trash-2",
		label: "Remove",
		color: "error",
		onClick: () => {
			if (parent.value.type == "Value") return

			parent.value.fields.splice(parent.value.fields.findIndex(it => it.id === entry.value.id), 1)
		},
	},
])
</script>

<template>
	<div class="grid grid-cols-[auto_minmax(0,1fr)_auto] gap-1 pl-1 p-0.5 rounded hover:bg-elevated/50 data-selected:bg-elevated">
		<div class="flex items-center gap-1">
			<UButton
				:icon="isExpanded ? 'i-lucide-chevron-down' : 'i-lucide-chevron-right'"
				size="xs"
				variant="link"
				color="neutral"
				data-toggle
				class="p-0"
				:class="{ invisible: (field.type != 'Value' ? field.fields.length : -1) <= 0 }"
				@click="handleToggle"
			/>
			<UIcon :name="typeMeta[field.type].icon"/>
			<UInput
				v-if="parent.type === 'Object' && entry.type == 'ObjectEntry'"
				v-model="entry.name"
				size="xs"
				variant="ghost"
				placeholder="key"
				:ui="{ base: 'field-sizing-content min-w-10 px-1 py-0.5 font-mono text-default' }"
			/>
			<span v-if="field.type == 'Value' && parent.type != 'Array'" class="text-dimmed font-mono -mx-1">
				:
			</span>
			<p v-else-if="field.type != 'Value'" class="text-xs text-dimmed">
				{{ field.fields.length }} items
			</p>
		</div>
		<div class="flex items-center min-w-0">
			<ReshapeFieldsTreeValue v-if="field.type === 'Value'" v-model="field"/>
		</div>

		<div class="flex items-center">
			<UDropdownMenu v-if="field.type != 'Value'" :items="addDropdownItems(field, () => !isExpanded && handleToggle())">
				<UButton
					icon="i-lucide-plus"
					size="xs"
					color="neutral"
					variant="ghost"
					class="p-1"
				/>
			</UDropdownMenu>
			<UDropdownMenu :items="dropdownMenuItems">
				<UButton
					icon="i-lucide-ellipsis-vertical"
					size="xs"
					color="neutral"
					variant="ghost"
					class="p-1"
				/>
			</UDropdownMenu>
		</div>
	</div>
</template>
