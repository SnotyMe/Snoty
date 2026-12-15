<script setup lang="ts">
import type { Icon } from "~/api/backend/generated"

defineProps<{
	icon: Icon | undefined
}>()
</script>

<template>
	<UIcon
		v-if="icon"
		:name="`i-${icon.name}`"
		:style="icon.color ? `color: ${icon.color}` : ''"
		class="size-5"
	/>
</template>
