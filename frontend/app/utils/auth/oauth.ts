interface AuthorizationFlowState {
	backlink: string | undefined
}

export const encodeState = (state: AuthorizationFlowState) => {
	const stateJson = JSON.stringify(state)
	return btoa(stateJson)
}

export const decodeState = (state: string): AuthorizationFlowState => {
	const stateJson = atob(state)
	return JSON.parse(stateJson)
}
