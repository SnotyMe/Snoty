<script setup lang="ts">
import type { SchemaField, SchemaFieldDetailsSealedObjectDetails } from "~/api/backend/generated"
import DynamicForm from "~/components/form/DynamicForm.vue"
import type { AcceptableValue, SelectItem } from "@nuxt/ui"
import { defaultRecordFromSchema } from "~/utils/node.ts"

const TYPE = "type"

const props = defineProps<{
	metadata: SchemaField & { details: SchemaFieldDetailsSealedObjectDetails }
}>()

const typeItems = props.metadata.details.schemas.map(it => ({
	label: it.displayName,
	value: it.serialName,
})) satisfies SelectItem[]

const modelValue = defineModel<DynamicFormValues>({ required: true })

const subtypeMetadata = computed(() => {
	const type = modelValue.value[TYPE]
	if (!type) return undefined

	const subtype = props.metadata.details.schemas.find(it => it.serialName === type)
	if (!subtype) return undefined

	return {
		...subtype,
		schema: subtype.schema.filter(it => it.name != TYPE),
	}
})

const switchSubtype = (type: AcceptableValue) => {
	const details = props.metadata.details.schemas.find(it => it.serialName === type)
	if (!details) return
	const defaultValue = defaultRecordFromSchema(details?.schema)
	modelValue.value = defaultValue as DynamicFormValues
}
</script>

<template>
	<USelect
		:model-value="modelValue[TYPE]"
		:items="typeItems"
		:ui="{ base: 'bg-transparent absolute right-1 top-2' }"
		variant="outline"
		class="min-w-32"
		@update:model-value="switchSubtype"
	/>

	<DynamicForm
		v-if="subtypeMetadata"
		v-model="modelValue"
		:fields="subtypeMetadata.schema"
		class="mt-4"
	/>
</template>
