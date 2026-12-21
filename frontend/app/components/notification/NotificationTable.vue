<script setup lang="ts">
import type { TableColumn } from "@nuxt/ui"
import DateTimeFormat from "~/components/primitives/DateTimeFormat.vue"
import NotificationTableDetailsCell from "~/components/notification/NotificationTableDetailsCell.vue"
import type { NotificationLike } from "~/types/notification.ts"

const emit = defineEmits<{
	(e: "refreshCount"): Promise<void>
}>()

const notifications = defineModel<NotificationLike[] | undefined>({ required: true })

const props = defineProps<{
	loading: boolean

	onResolveNotification: (notificationId: NotificationLike["id"]) => Promise<unknown>
	onDeleteNotification: (notificationId: NotificationLike["id"]) => Promise<unknown>
}>()

const columns = computed<TableColumn<NotificationLike>[]>(() => [
	{
		id: "actions",
		header: "Actions",
		meta: {
			class: {
				td: "w-px pr-0",
			},
		},
	},
	{
		id: "details",
		header: "Details",
		meta: {
			class: {
				td: "max-w-sm lg:max-w-lg",
			},
		},
	},
	{
		id: "lastSeenAt",
		header: "Last Seen",
		meta: {
			class: {
				td: "text-right",
			},
		},
	},
])

const advanceNotification = async (notification: NotificationLike) => {
	if (notification.resolvedAt != null) {
		await props.onDeleteNotification(notification.id)

		return
	}

	await props.onResolveNotification(notification.id)

	notification.resolvedAt = new Date()

	void emit("refreshCount")
}
</script>

<template>
	<UTable
		:columns="columns"
		:data="notifications"
		:ui="{ thead: 'hidden', tr: 'hover:bg-muted' }"
	>
		<template #actions-cell="{ row: { original: notification } }">
			<UButton
				:icon="notification.resolvedAt != null ? 'i-lucide-trash-2' : 'i-lucide-bell-dot'"
				:color="notification.resolvedAt != null ? 'error' : 'primary'"
				variant="subtle"
				loading-auto
				@click="advanceNotification(notification)"
			/>
		</template>
		<template #details-cell="{ row }">
			<NotificationTableDetailsCell :notification="row.original"/>
		</template>

		<template #lastSeenAt-cell="{ row: { original: notification } }">
			<div class="flex flex-1 flex-col justify-between">
				<p class="text-md text-default"><DateTimeFormat :date="notification.lastSeenAt"/></p>
				<p class="text-sm">occurred {{ notification.count }}x</p>
			</div>
		</template>
	</UTable>
</template>
