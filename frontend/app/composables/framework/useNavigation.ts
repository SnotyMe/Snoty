import type { NavigationMenuItem } from "@nuxt/ui"
import { devBadge } from "~/utils/dev.ts"
import { useNotificationStore } from "~/stores/notifications.ts"
import type { BadgeProps } from "#ui/components/Badge.vue"

export const useNavigation = () => {
	const { t } = useI18n({ useScope: "global" })
	const route = useRoute()

	const { isAdmin } = storeToRefs(useAuth())

	const notificationStore = useNotificationStore()
	const { count: notificationCount, adminCount: adminNotificationCount } = storeToRefs(notificationStore)

	const getNotificationBadge = (count: number | null): BadgeProps | undefined =>
		count
			? ({
					color: "error",
					variant: "solid",
					label: `${count}`,
				})
			: undefined

	const links = computed<[NavigationMenuItem[], NavigationMenuItem[]]>(() => [
		[
			{
				label: t("navigation.page.flows"),
				icon: "i-lucide-workflow",
				to: "/flows",
				active: route.path.startsWith("/flows"),
			},
			{
				label: t("navigation.page.credentials"),
				icon: "i-lucide-key-round",
				to: "/credentials",
			},
			{
				label: t("navigation.page.notifications"),
				icon: "i-lucide-bell",
				to: "/notifications",
				badge: getNotificationBadge(notificationCount.value),
			},
			...((isAdmin.value || import.meta.dev)
				? [
						{
							type: "label" as const,
							label: t("navigation.page.admin._"),
						},
						{
							label: t("navigation.page.admin.apiDocs"),
							icon: "i-lucide-webhook",
							to: "/admin/api-docs",
							badge: isAdmin.value ? undefined : devBadge,
						},
					]
				: []),
			...(isAdmin.value
				? [
						{
							label: t("navigation.page.admin.notifications"),
							icon: "i-lucide-mailbox",
							to: "/admin/notifications",
							badge: getNotificationBadge(adminNotificationCount.value),
						},
						{
							label: t("navigation.page.admin.tasks"),
							icon: "i-lucide-list",
							to: "/admin/tasks",
						},
					]
				: []),
		],
		[
			{
				label: t("navigation.page.reportIssue"),
				icon: "i-lucide-bug",
				to: "https://github.com/SnotyMe/Snoty/issues/new?template=bug_report.md",
				target: "_blank",
			},
			{
				label: t("navigation.page.documentation"),
				icon: "i-lucide-book-open",
				to: "https://docs.snoty.me",
				target: "_blank",
			},
			{
				label: t("navigation.page.settings._"),
				icon: "i-lucide-settings",
				to: "/settings",
			},
		],
	])

	return {
		links,
	}
}
