<script setup lang="ts">
import type { DashboardSidebarProps } from "@nuxt/ui"

defineProps<{
	ui?: DashboardSidebarProps["ui"]
}>()

const emit = defineEmits<{
	(e: "close"): void
}>()
</script>

<template>
	<UDashboardSidebar
		collapsible
		resizable
		unit="vw"
		:min-size="20"
		:default-size="50"
		:max-size="80"
		side="right"
		toggle-side="left"
		:ui="mergeUi(ui ?? {}, { root: 'border-s border-s-default', body: 'px-1 py-0' })"
		@update:collapsed="emit('close')"
	>
		<template
			v-for="(_, slot) of $slots"
			#[slot]="scope"
		>
			<div v-if="slot === 'default'" :key="`sidebar-${slot}`" class="absolute h-full flex -ml-5 items-center">
				<UButton
					icon="i-lucide-x"
					variant="subtle"
					class="z-5 rounded-full"
					size="sm"
					@click="scope.collapse(true)"
				/>
			</div>

			<slot :name="slot" v-bind="scope"/>
		</template>
	</UDashboardSidebar>
</template>

<style>
[data-dragging=true] iframe {
	pointer-events: none;
}
</style>
