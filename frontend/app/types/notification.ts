import type { AdminNotification, Notification } from "~/api/backend/generated"
import type { Common } from "~/types/utils.ts"

export type NotificationLike = Common<
	Notification,
	AdminNotification
>
