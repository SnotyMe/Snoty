import type JsonEditorVue from "json-editor-vue"

type JsonEditor = InstanceType<typeof JsonEditorVue>["jsonEditor"]
export type JsonEditorProps = Parameters<JsonEditor["updateProps"]>[0]
