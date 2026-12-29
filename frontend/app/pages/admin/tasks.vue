<i18n lang="yaml">
en:
  page:
    description: Trigger administrative tasks to maintain your instance
de:
  page:
    description: Führe administrative Aufgaben aus, um deine Instanz zu verwalten
</i18n>

<script setup lang="ts">
import { useAdminTasks } from "~/composables/admin/useAdminTasks.ts"

const { t } = useI18n({ useScope: "local" })

const { tasks, triggerTask } = useAdminTasks()

useHead({
	title: () => $t("navigation.page.admin.tasks"),
})
</script>

<template>
	<UDashboardPanel id="admin-tasks" :ui="{ body: 'lg:py-12 mx-auto md:max-w-2xl xl:max-w-3xl w-full' }">
		<template #header>
			<UDashboardNavbar :title="$t('navigation.page.admin.tasks')">
				<template #trailing>
					{{ t('page.description') }}
				</template>
			</UDashboardNavbar>
		</template>

		<template #body>
			<UScrollArea
				:items="tasks"
				class="bg-muted border border-accented rounded"
				:ui="{ viewport: 'divide-y divide-default' }"
			>
				<template #default="{ item }">
					<TaskItem :item="item" @trigger="async () => await triggerTask(item.name)"/>
				</template>
			</UScrollArea>
		</template>
	</UDashboardPanel>
</template>
