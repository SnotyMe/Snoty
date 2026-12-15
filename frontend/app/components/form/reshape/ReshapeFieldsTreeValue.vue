<script setup lang="ts">
import CodeBlock from "~/components/primitives/CodeBlock.vue"
import { dracula } from "@uiw/codemirror-theme-dracula"
import { githubLight } from "@uiw/codemirror-theme-github"
import { EditorView, keymap } from "@codemirror/view"
import { Prec } from "@codemirror/state"
import { completionStatus } from "@codemirror/autocomplete"
import { insertNewlineAndIndent } from "@codemirror/commands"
import { liquid } from "@codemirror/lang-liquid"

const field = defineModel<ReshapeFieldValue>({ required: true })
const editing = ref(false)

const colorMode = useColorMode()
const extensions = [
	EditorView.lineWrapping,
	Prec.highest(EditorView.domEventHandlers({
		keydown(event, view) {
			if (completionStatus(view.state) === "active") return false
			if (event.key === "Escape") return editing.value = false
			return false
		},
	})),
	Prec.highest(keymap.of([
		{ key: "Shift-Enter", run: insertNewlineAndIndent },
	])),
	liquid(),
]

/**
 * Moves the cursor to the end of the line
 *
 * Ideally, it would be placed at the location of the user interaction
 */
function onCreateEditor({ view }: { view: EditorView }) {
	view.dispatch({ selection: { anchor: view.state.doc.length } })
}
</script>

<template>
	<CodeBlock
		v-if="!editing"
		:value="field.template || 'empty'"
		tabindex="0"
		:class="`template-preview w-full border-transparent hover:border-accented text-start cursor-text text-sm ${field.template == '' ? 'text-muted italic' : ''}`"
		lang="liquid"
		@focus="editing = true"
		@click="editing = true"
	/>
	<div v-else class="w-full text-start whitespace-pre-wrap wrap-anywhere border border-primary rounded template-editor text-sm">
		<NuxtCodeMirror
			v-model="field.template"
			:extensions="extensions"
			:theme="colorMode.value === 'dark' ? dracula : githubLight"
			:auto-focus="true"
			:editable="true"
			:basic-setup="{ lineNumbers: false, foldGutter: false, highlightActiveLine: false, highlightActiveLineGutter: false }"
			@on-create-editor="onCreateEditor"
			@on-blur="editing = false"
		/>
	</div>
</template>

<style>
@reference "~/assets/css/main.css";

.template-preview, .template-editor .cm-editor .cm-content {
	@apply px-1 py-0.5 leading-4;
}

.template-editor .cm-editor {
	@apply rounded-md;

	& .cm-scroller {
		@apply font-mono;
	}

	& .cm-line {
		padding: 0;
	}

	&.cm-focused {
		outline: none;
	}
}
</style>
