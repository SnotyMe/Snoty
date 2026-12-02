export const useAuthComposable: AuthComposable = () => {
	const authStore = useAuth()
	const { user } = storeToRefs(authStore)

	return {
		user,
	}
}
