import { useApi } from "~/api/backend/api-clients.ts"
import { AdminTasksApi } from "~/api/backend/generated"

export const useAdminTasks = () => {
	const taskApi = useApi(AdminTasksApi)

	const { data: tasks } = useAsyncData("admin-tasks", () =>
		taskApi.adminTasksListGet(),
	)

	const triggerTask = (name: string) =>
		taskApi.adminTasksTriggerPost({ action: name })

	return {
		tasks,
		triggerTask,
	}
}
