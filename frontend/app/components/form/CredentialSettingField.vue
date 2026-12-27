<i18n lang="yaml">
en:
  typeToCreate: Type a name to create a Credential...
  create: "Create Credential: {name}"
  createFailed: Failed to create Credential
de:
  typeToCreate: Namen eingeben, um Zugangsdaten zu erstellen...
  create: "Zugangsdaten erstellen: {name}"
  createFailed: Zugangsdaten konnten nicht erstellt werden
</i18n>

<template>
	<UPopover
		v-model:open="editModalOpen"
		:portal="false"
		:dismissible="false"
		:modal="false"
		:ui="{ content: 'w-(&#45;&#45;reka-popper-anchor-width) shadow-lg-center' }"
		class="z-10"
	>
		<template #anchor>
			<USelectMenu
				v-model="credentialId"
				v-model:open="selectModalOpen"
				v-model:search-term="searchTerm"
				:items="groupedCandidates"
				:loading="pending || creating"
				create-item
				value-key="id"
				label-key="name"
				variant="outline"
				:ui="{ base: 'bg-transparent', trailing: 'pe-1' }"
				icon="i-lucide-shield-check"
				class="w-full"
				@create="oncreate"
			>
				<template #default>
					<span>{{ credentialData?.name ?? ' ' }}</span>
				</template>

				<template #empty>
					{{ t('typeToCreate') }}
				</template>

				<template #create-item-label="{ item }">
					<i18n-t keypath="create">
						<template #name>
							<strong>{{ item.trim() }}</strong>
						</template>
					</i18n-t>
				</template>

				<template #trailing>
					<div class="flex gap-0.5">
						<UTheme :ui="{ button: { base: 'rounded-sm' } }">
							<UButton
								v-if="modelValue && credentialData?.data"
								variant="subtle"
								color="neutral"
								size="xs"
								:icon="modelValue ? 'i-lucide-square-asterisk' : 'i-lucide-icon-grid-2x2-plus'"
								@click.stop="editModalOpen = !editModalOpen"
							/>
							<UButton
								v-if="modelValue"
								variant="subtle"
								color="neutral"
								size="xs"
								icon="i-lucide-minus"
								@click.stop="modelValue = null"
							/>
							<UButton
								v-if="!modelValue"
								variant="link"
								color="neutral"
								size="xs"
								icon="i-lucide-chevron-down"
							/>
						</UTheme>
					</div>
				</template>
			</USelectMenu>
		</template>

		<template #content="{ close }">
			<StandaloneCredentialManager
				v-if="credentialData"
				v-model="credentialData"
				:details="details"
				@close="close"
			/>
		</template>
	</UPopover>
</template>

<script setup lang="ts">
import type { CredentialRef } from "~/types/credential"
import { CredentialDtoScopeEnum, type SchemaFieldDetailsCredentialDetails } from "~/api/backend/generated"
import { useCredentials } from "~/composables/credential/useCredentials"
import { defaultRecordFromSchema } from "~/utils/node"
import type { SelectMenuItem } from "#ui/components/SelectMenu.vue"
import StandaloneCredentialManager from "~/components/credential/StandaloneCredentialManager.vue"

const { t } = useI18n({ useScope: "local" })
const toast = useToast()

const { getCredential, enumerateCredentials, createCredential } = useCredentials()

const modelValue = defineModel<CredentialRef | null>({ required: true })
const credentialId = computed({
	get: () => modelValue.value?.credentialId,
	set: (value: string | null) => modelValue.value = value ? { credentialId: value } : null,
})
const { data: credentialData } = useAsyncData(refDefault(credentialId, "none"), async () => {
	const value = credentialId?.value
	if (!value) return null

	return await getCredential(value)
}, { deep: true })

const props = defineProps<{
	details: SchemaFieldDetailsCredentialDetails
}>()

const { data: candidates, pending, refresh: refreshCandidates } = useAsyncData(
	props.details.credentialType,
	() => enumerateCredentials(props.details.credentialType),
	{ lazy: true },
)
const groupedCandidates = computed<SelectMenuItem[]>(() => {
	const value = candidates.value
	if (!value) return []

	const grouped = Object.groupBy(value, it => it.scope)
	return [
		CredentialDtoScopeEnum.User,
		CredentialDtoScopeEnum.Role,
		CredentialDtoScopeEnum.Global,
	].flatMap((scope) => {
		const credentials = grouped[scope]
		if (!credentials) return []
		return [
			{ type: "label", name: scope },
			...credentials.map(cred => ({ id: cred.id, name: cred.name })),
		]
	})
})

const open = ref<undefined | "select" | "edit">(undefined)
// closing one modal must not affect the other: the select menu still reports being closed after the editor was requested
const setOpen = (modal: "select" | "edit", val: boolean) => {
	if (val) open.value = modal
	else if (open.value === modal) open.value = undefined
}
const selectModalOpen = computed({
	get: () => open.value === "select",
	set: val => setOpen("select", val),
})
const editModalOpen = computed({
	// a freshly created Credential still has to be loaded, don't show an empty editor in the meantime
	get: () => open.value === "edit" && credentialData.value != null,
	set: val => setOpen("edit", val),
})

const searchTerm = ref("")
const creating = ref(false)

async function oncreate(name: string) {
	if (creating.value) return

	creating.value = true
	try {
		const created = await createCredential({
			type: props.details.credentialType,
			name: name.trim(),
			scope: CredentialDtoScopeEnum.User,
			data: defaultRecordFromSchema(props.details.schema),
		})

		credentialId.value = created.id
		searchTerm.value = ""
		editModalOpen.value = true
	} catch (e) {
		console.error("Credential create failed", e)
		toast.add({
			color: "error",
			title: t("createFailed"),
		})
		return
	} finally {
		creating.value = false
	}

	await refreshCandidates()
}
</script>
