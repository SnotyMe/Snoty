<script setup lang="ts">
import type { TabsItem } from "@nuxt/ui"
import LoadingTexts from "~/components/ui/LoadingTexts.vue"
import { useAdminNotifications } from "~/composables/notification/useAdminNotifications.ts"

const { getList, resolveNotification, deleteNotification } = useAdminNotifications()
const { refreshAdminCount } = useNotificationStore()
const { data: notifications, pending: loading } = useAsyncData(getList, { deep: true, lazy: true })

const tabs = computed<TabsItem[]>(() => [
	{
		label: "All",
		value: "all",
	},
	{
		label: "Unread",
		value: "unread",
	},
])
const readFilter = ref("all")

const filteredNotifications = computed(() => {
	const allNotifications = notifications.value
	if (!allNotifications) return []

	return allNotifications.filter(it =>
		readFilter.value == "all" || it.resolvedAt == null,
	)
})

const onDeleteNotification = async (id: NotificationLike["id"]) => {
	await deleteNotification(id)
	notifications.value = notifications.value?.filter(it => it.id !== id)
}
</script>

<template>
	<UDashboardPanel id="notifications">
		<template #header>
			<UDashboardNavbar :title="$t('navigation.page.admin.notifications')">
				<template #right>
					<UTabs
						v-model="readFilter"
						:items="tabs"
						size="sm"
						:content="false"
					/>
				</template>
			</UDashboardNavbar>
		</template>

		<template #body>
			<template v-if="loading">
				<UProgress size="xs"/>
				<LoadingTexts class="text-center"/>
			</template>
			<NotificationTable
				v-else
				v-model="filteredNotifications"
				:loading="loading"
				@resolve-notification="resolveNotification"
				@delete-notification="onDeleteNotification"
				@refresh-count="refreshAdminCount"
			/>
		</template>
	</UDashboardPanel>
</template>
