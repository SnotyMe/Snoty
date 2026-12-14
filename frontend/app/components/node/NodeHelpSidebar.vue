<script setup lang="ts">
import { useNodeHelpStore } from "~/stores/nodeHelp.ts"
import Sidebar from "~/components/ui/Sidebar.vue"

const nodeHelpStore = useNodeHelpStore()
const { selectedMetadata } = storeToRefs(nodeHelpStore)
const { clearHelp, getDocsUrl } = nodeHelpStore
</script>

<template>
	<Sidebar v-if="selectedMetadata" @close="clearHelp">
		<iframe
			:src="getDocsUrl(selectedMetadata)"
			class="size-full bg-default"
		/>
	</Sidebar>
</template>
