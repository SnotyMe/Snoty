import type { AuthenticationProvider, ExchangeCodeRequest } from "~/utils/auth/auth.ts"
import { AuthApi, type OAuth2TokenResponse, type OidcAuthenticationMetadata } from "~/api/backend/generated"
import { useApi } from "~/api/backend/api-clients.ts"
import { encodeState } from "~/utils/auth/oauth.ts"

export const tokenResponseToCookies = (data: OAuth2TokenResponse) => {
	const authStore = useAuth()
	authStore.setCookies({
		accessToken: data.access_token,
		refreshToken: data.refresh_token ?? undefined,
		idToken: data.id_token ?? undefined,
	})
}

const getRedirectUrl = () => {
	const url = useRequestURL()
	return `${url.protocol}//${url.host}/auth/callback`
}

const getAuthUrl = (metadata: OidcAuthenticationMetadata, backlink: string | undefined) => {
	const authUrl = new URL(metadata.authUrl)
	authUrl.searchParams.append("client_id", metadata.clientId)
	authUrl.searchParams.append("response_type", "code")
	authUrl.searchParams.append("scope", "openid offline_access profile email")
	authUrl.searchParams.append("state", encodeState({ backlink }))
	authUrl.searchParams.append("redirect_uri", getRedirectUrl())

	return authUrl.toString()
}

const exchangeCode = async (data: ExchangeCodeRequest) => {
	const authApi = useApi(AuthApi)
	const response = await authApi.authTokenPost(data)
	tokenResponseToCookies(response)
}

export const oidcProvider = (metadata: OidcAuthenticationMetadata): AuthenticationProvider => ({
	hasBasicAuth: false,
	hasSelfRegistration: false,
	onboardingMode: "instant",

	getProviders: backlink => [{
		label: "OIDC",
		icon: "i-simple-icons-openid",
		to: getAuthUrl(metadata, backlink),
	}],
	getRedirectUrl,
	exchangeCode,
})
