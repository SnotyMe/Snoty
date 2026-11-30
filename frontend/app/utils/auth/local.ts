import type { AuthenticationProvider, ExchangeCodeRequest, LoginRequest, RegisterRequest } from "~/utils/auth/auth.ts"
import {
	AuthApi,
	type LocalAuthenticationMetadata,
	type LocalAuthRegisterRequest,
	ResponseError,
} from "~/api/backend/generated"
import { useApi } from "~/api/backend/api-clients.ts"
import { decodeState, encodeState } from "~/utils/auth/oauth.ts"

// backlink is not used because not all OAuth servers support it
// instead, the backlink is encoded into the state, which is a requirement in the spec
const getRedirectUrl = (_backlink: string | undefined, provider: string | undefined = undefined) => {
	const url = useRequestURL()

	const route = useRoute()
	const redirectUrl = new URL(`${url.protocol}//${url.host}/auth/callback/${provider ?? route.params.provider}`)

	return redirectUrl.toString()
}

const getProviders = (
	metadata: LocalAuthenticationMetadata,
	backlink: string | undefined,
) => {
	const state = encodeState({ backlink })
	return metadata.providers
		.map(provider => ({
			label: provider.displayName ?? provider.id,
			icon: `i-${provider.icon}`,
			to: `${provider.authorizationUrl}&state=${state}&redirect_uri=${getRedirectUrl(backlink, provider.id)}`,
		}))
}

const register = async (data: RegisterRequest) => {
	const authApi = useApi(AuthApi)

	const localAuthRegisterRequest: LocalAuthRegisterRequest = {
		email: data.email,
		displayName: data.displayName,
		password: data.password!,
	}

	const { response, value } = await authApi.authLocalRegisterPostRaw({ localAuthRegisterRequest })
		.then(async it => ({ response: it.raw, value: await it.value() }))
		.catch((it: ResponseError) => ({ response: it.response, value: null }))

	if (!response.ok || !value) return response

	useAuth().setCookies({
		accessToken: value.accessToken,
		refreshToken: value.refreshToken,
	})

	return response
}

const login = async (data: LoginRequest) => {
	const authApi = useApi(AuthApi)
	const { response, value } = await authApi.authLocalLoginPostRaw({ localAuthLoginRequest: data })
		.then(async it => ({ response: it.raw, value: await it.value() }))
		.catch((it: ResponseError) => ({ response: it.response, value: null }))

	if (!response.ok || !value) throw new ResponseError(response)

	useAuth().setCookies({
		accessToken: value.accessToken,
		refreshToken: value.refreshToken,
	})
}

const exchangeCode = async (data: ExchangeCodeRequest) => {
	const authStore = useAuth()

	const authApi = useApi(AuthApi)

	const route = useRoute()
	const providerId = route.params.provider as string

	const response = await authApi.authLocalProvidersProviderIdCallbackPost({
		providerId,
		localAuthProviderCallbackRequest: data,
	})
	authStore.setCookies({
		accessToken: response.accessToken,
		refreshToken: response.refreshToken ?? undefined,
	})

	return decodeState(route.query.state as string)?.backlink
}

const refresh = async () => {
	const authStore = useAuth()
	const refreshToken = authStore.refreshToken
	if (!refreshToken) return

	const authApi = useApi(AuthApi)
	const { response, value } = await authApi.authLocalRefreshPostRaw({ localAuthRefreshRequest: { refreshToken } })
		.then(async it => ({ response: it.raw, value: await it.value() }))
		.catch((it: ResponseError) => ({ response: it.response, value: null }))

	if (!response.ok || !value) throw new ResponseError(response)

	authStore.setCookies({
		accessToken: value.accessToken,
		refreshToken: value.refreshToken,
	})
}

export const localProvider = (metadata: LocalAuthenticationMetadata): AuthenticationProvider => ({
	hasBasicAuth: metadata.basic?.enabled,
	hasSelfRegistration: metadata.basic?.selfRegistration?.enabled,
	onboardingMode: "instant",
	getProviders: backlink => getProviders(metadata, backlink),
	getRedirectUrl,
	register,
	exchangeCode,
	refresh,
	login,
})
