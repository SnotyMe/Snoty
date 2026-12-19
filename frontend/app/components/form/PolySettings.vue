<script setup lang="ts">
import type {
	SchemaField,
	SchemaFieldDetailsCollectionDetails,
	SchemaFieldDetailsMapDetails,
	SchemaFieldDetailsObjectDetails,
	SchemaFieldDetailsSealedObjectDetails,
} from "~/api/backend/generated"
import type { DynamicFormValues } from "~/types/node"
import DynamicForm from "~/components/form/DynamicForm.vue"
import CollectionSettings from "~/components/form/CollectionSettings.vue"
import MapSettings from "~/components/form/MapSettings.vue"
import PrimitiveSettingField from "~/components/form/PrimitiveSettingField.vue"
import ReshapeFieldsTreeSettings from "~/components/form/reshape/ReshapeFieldsTreeSettings.vue"
import SealedObjectSettingField from "~/components/form/SealedObjectSettingField.vue"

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
	<SealedObjectSettingField
		v-else-if="metadata.type === 'SealedObject'"
		v-model="modelValue as DynamicFormValues"
		:metadata="metadata as SchemaField & { details: SchemaFieldDetailsSealedObjectDetails }"
	/>
	<PrimitiveSettingField
		v-else
		v-model="modelValue"
		:field="metadata"
	/>
</template>
