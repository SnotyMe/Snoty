<script setup lang="ts">
import { type BundledLanguage, codeToTokens } from "shiki"

const props = defineProps<{ value: string, lang?: string }>()

const { data } = await useAsyncData(useId(), () => codeToTokens(props.value, {
	lang: (props.lang ?? "text") as BundledLanguage,
	themes: { light: "github-light", dark: "dracula" },
}))
</script>

<template>
	<pre class="code-block bg-muted border border-muted rounded-md p-4 text-sm font-mono overflow-x-auto"><code><template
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
