<script setup lang="ts">
import AppLogo from "#layers/base/app/components/framework/AppLogo.vue"
import AppGridBackground from "#layers/base/app/components/framework/AppGridBackground.vue"

defineProps<{
	ui?: {
		wrapper?: string
	}
}>()
</script>

<template>
	<UPageCard
		class="w-4xl max-w-9/10 min-h-145"
		:ui="{
			container: 'grid grid-cols-1 md:grid-cols-2',
			leading: 'size-full relative',
			wrapper: 'not-md:hidden',
		}"
	>
		<div class="relative" :class="ui?.wrapper ?? ''">
			<slot/>
		</div>

		<template #leading>
			<div class="size-full absolute flex justify-center items-center">
				<AppLogo class="size-32 bg-default z-1"/>
			</div>

			<AppGridBackground/>
		</template>
	</UPageCard>
</template>
