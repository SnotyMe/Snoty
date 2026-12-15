<script setup lang="ts">
import { twMerge } from "tailwind-merge"
import { type BundledLanguage, codeToTokens } from "shiki"
import { hash } from "ohash"

const props = defineProps<{ value: string, lang?: string, class?: string }>()

const { data } = await useAsyncData(
	() => `code:${hash([props.lang,
		props.value])}`,
	() => codeToTokens(props.value, {
		lang: (props.lang ?? "text") as BundledLanguage,
		themes: { light: "github-light", dark: "dracula" },
	}),
)
</script>

<template>
	<pre :class="twMerge('code-block bg-muted border border-muted rounded-md p-4 text-sm font-mono overflow-x-auto', props.class)"><code><template
		v-for="(line, i) in data?.tokens"
		:key="i"
	><span
		v-for="(token, j) in line"
		:key="j"
		:style="token.htmlStyle"
	>{{ token.content }}</span>{{
		'\n'
	}}</template></code></pre>
</template>

<style>
.dark .code-block span {
	color: var(--shiki-dark) !important;
}
</style>
