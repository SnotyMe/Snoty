<script setup lang="ts">
import { type Notification, NotificationAttribute } from "~/api/backend/generated"
import CodeBlock from "~/components/primitives/CodeBlock.vue"

const props = defineProps<{
	notification: Notification
}>()

const expanded = ref(false)

const descriptionElement = useTemplateRef("description")

const debugDetails = computed(() => {
	let content = props.notification.attributes[NotificationAttribute.DebugDetailsContent]
	if (!content) return undefined

	const lang = props.notification.attributes[NotificationAttribute.DebugDetailsLanguage]
	if (lang === "json") {
		try {
			content = JSON.stringify(JSON.parse(content), null, 2)
		} catch (e) {
			console.error("Couldn't re-format debug details JSON", e)
		}
	}

	return {
		content,
		lang,
	}
})

const canExpand = computed(() => {
	const descriptionElementValue = descriptionElement.value
	if (!descriptionElementValue) return debugDetails.value != undefined

	return descriptionElementValue.offsetWidth < descriptionElementValue.scrollWidth
		|| debugDetails.value != undefined
})
</script>

<template>
	<div class="flex items-center gap-2">
		<NotificationActions :notification="notification"/>

		<h5 class="overflow-x-hidden text-ellipsis text-default text-bold text-lg" :class="{ 'text-highlighted': notification.resolvedAt == null }">
			{{ notification.title }}
		</h5>
	</div>
	<p
		ref="description"
		class="overflow-x-hidden"
		:class="{
			'text-default': notification.resolvedAt == null,
			'text-wrap cursor-n-resize': canExpand && expanded,
			'cursor-s-resize': canExpand && !expanded,
			'text-ellipsis': !expanded,
		}"
		@click="expanded = !expanded"
	>
		<UIcon v-if="debugDetails" name="i-lucide-menu" class="align-[central]"/>
		{{ notification.description }}
	</p>

	<ClientOnly v-if="expanded && debugDetails">
		<CodeBlock
			:value="debugDetails.content"
			:lang="debugDetails.lang"
			class="p-2!"
		/>
	</ClientOnly>
</template>
