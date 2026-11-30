<i18n lang="yaml">
en:
  description: The login is in progress...
  registerDisabled: Self Registration is disabled.
de:
  description: Der Login läuft...
  registerDisabled: Selbstregistrierung ist deaktiviert.
</i18n>

<script lang="ts" setup>
import { definePageMeta } from "#imports"
import ShinyText from "~/components/vue-bits/ShinyText.vue"
import { useAuth } from "~/stores/auth"
import { useAsyncData } from "#app"
import LoadingTexts from "~/components/ui/LoadingTexts.vue"
import type { ResponseError } from "~/api/backend/generated"

const { t } = useI18n({ useScope: "local" })

definePageMeta({
	layout: "center",
})

const route = useRoute()
const code = route.query.code as string
const backlink = route.query.to as string | undefined

const authStore = useAuth()
const { authProvider } = storeToRefs(authStore)
const { error } = useAsyncData("login", async () => {
	const authenticationProvider = await until(authProvider).not.toBeUndefined()
	if (authenticationProvider.getRedirectUrl == undefined || authenticationProvider.exchangeCode == undefined) {
		throw new Error("Authentication provider does not support redirect URL or exchanging code")
	}

	const actualBacklink = await authenticationProvider.exchangeCode({
		code,
		redirectUrl: authenticationProvider.getRedirectUrl(backlink),
	})

	await authStore.safeNavigateTo(actualBacklink ?? backlink)
}, { server: false })
</script>

<template>
	<div class="flex flex-col items-center text-center space-y-2">
		<ShinyText
			:text="t('description')"
			:disabled="false"
			:speed="3"
			class-name="text-xl"
		/>
		<p class="absolute mt-8">
			<span v-if="error" class="text-error">
				<template v-if="(error.cause as ResponseError)?.response?.status == 501">{{ t('registerDisabled') }}</template>
				<template v-else>{{ error }}</template>
			</span>
			<LoadingTexts v-show="!error"/>
		</p>
	</div>
</template>
