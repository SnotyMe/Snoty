<script setup lang="ts">
import type {
	SchemaField, SchemaFieldDetailsCollectionDetails, SchemaFieldDetailsMapDetails, SchemaFieldDetailsObjectDetails,
} from "~/api/backend/generated"
import DynamicForm from "~/components/form/DynamicForm.vue"
import CollectionSettings from "~/components/form/CollectionSettings.vue"
import MapSettings from "~/components/form/MapSettings.vue"
import PrimitiveSettingField from "~/components/form/PrimitiveSettingField.vue"
import ReshapeFieldsTreeSettings from "~/components/form/reshape/ReshapeFieldsTreeSettings.vue"
import type { DynamicFormValues } from "~/types/node"

defineProps<{
	metadata: SchemaField
}>()

const modelValue = defineModel({ required: true })
</script>

<template>
	<CollectionSettings
		v-if="metadata.type === 'Collection'"
		v-model="modelValue as never[]"
		:metadata="metadata as SchemaField & { details: SchemaFieldDetailsCollectionDetails }"
	/>
	<MapSettings
		v-else-if="metadata.type === 'Map'"
		v-model="modelValue as DynamicFormValues"
		:metadata="metadata as SchemaField & { details: SchemaFieldDetailsMapDetails }"
	/>
	<template v-else-if="metadata.type === 'Object'">
		<ReshapeFieldsTreeSettings
			v-if="(metadata.details as SchemaFieldDetailsObjectDetails)?.className?.endsWith('ReshapeField.Object')"
			v-model="modelValue as ReshapeFieldObject"
		/>
		<DynamicForm
			v-else
			v-model="modelValue as DynamicFormValues"
			:fields="(metadata.details as SchemaFieldDetailsObjectDetails)?.schema"
		/>
	</template>
	<PrimitiveSettingField
		v-else
		v-model="modelValue"
		:field="metadata"
	/>
</template>
