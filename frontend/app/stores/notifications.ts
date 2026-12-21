import { useNotifications } from "~/composables/notification/useNotifications.ts"
import { useAdminNotifications } from "~/composables/notification/useAdminNotifications.ts"

export const useNotificationStore = defineStore("notifications", () => {
	const notificationsComposable = useNotifications()
	const adminNotificationsComposable = useAdminNotifications()

	const { isAdmin } = storeToRefs(useAuth())

	const { state: count, executeImmediate: refreshCount } = useAsyncState(
		() => notificationsComposable.getCount(),
		null, { immediate: true, resetOnExecute: false },
	)

	const { state: adminCount, executeImmediate: refreshAdminCount } = useAsyncState(
		() => adminNotificationsComposable.getCount(),
		null, { immediate: false, resetOnExecute: false },
	)
	watch(isAdmin, admin => admin && refreshAdminCount(), { immediate: true })

	return {
		count,
		refreshCount,
		adminCount,
		refreshAdminCount,
	}
})
