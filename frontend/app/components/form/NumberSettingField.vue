<script setup lang="ts">
import type { SchemaFieldDetailsNumberDetails } from "~/api/backend/generated"

const modelValue = defineModel<number>()

defineProps<{
	details: SchemaFieldDetailsNumberDetails | undefined
}>()

const maxFractionAccuracy = 6
</script>

<template>
	<UInputNumber
		v-model="modelValue as never"
		:step="details?.floating ? 0.1 : 1"
		:step-snapping="false"
		:format-options="{ useGrouping: false, maximumFractionDigits: maxFractionAccuracy }"
		:min="details?.min ?? undefined"
		:max="details?.max ?? undefined"
		variant="outline"
		:ui="{ base: 'bg-transparent' }"
		class="w-full"
	/>
</template>
