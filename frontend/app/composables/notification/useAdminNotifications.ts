import { useApi } from "~/api/backend/api-clients.ts"
import { AdminNotificationsApi } from "~/api/backend/generated"

export const useAdminNotifications = () => {
	const notificationApi = useApi(AdminNotificationsApi)

	const getCount = () => notificationApi.adminNotificationsCountGet()

	const getList = () => notificationApi.adminNotificationsListGet()

	const resolveNotification = (notificationId: string) =>
		notificationApi.adminNotificationsIdResolvePut({ id: notificationId })

	const deleteNotification = (notificationId: string) =>
		notificationApi.adminNotificationsIdDelete({ id: notificationId })

	return {
		getCount,
		getList,
		resolveNotification,
		deleteNotification,
	}
}
