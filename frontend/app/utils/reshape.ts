import type { IFieldEntry, ReshapeFieldType } from "~/types/reshapeField.ts"
import type { DropdownMenuItem } from "@nuxt/ui"
import { v4 as uuidV4 } from "uuid"

export type FieldOf<T extends ReshapeFieldType> = Extract<ReshapeField, { type: T }>
export type ContainerField = ReshapeFieldArray | ReshapeFieldObject

type TypeMeta = {
	[T in ReshapeFieldType]: { label: string, icon: string, create: () => FieldOf<T> }
}

export const typeMeta: TypeMeta = {
	Value: {
		label: "Value (Template)",
		icon: "i-lucide-code-xml",
		create: () => ({ type: "Value", template: "" }),
	},
	Array: {
		label: "List",
		icon: "i-lucide-list",
		create: () => ({ type: "Array", fields: [] }),
	},
	Object: {
		label: "Object",
		icon: "i-lucide-braces",
		create: () => ({ type: "Object", fields: [] }),
	},
}
export const addDropdownItems = (node: ReshapeField, postAdd?: () => void) => Object.entries(typeMeta).map(
	// eslint-disable-next-line array-element-newline
	([rawType, { label, icon }]) => ({
		label,
		icon,
		onSelect: () => {
			if (node.type == "Value") return

			addChild(node, rawType as ReshapeFieldType)

			postAdd?.()
		},
	}) satisfies DropdownMenuItem,
)

type EntryExtras = { [E in ReshapeFieldEntryType]: Omit<Extract<ReshapeFieldEntry, { type: E }>, keyof IFieldEntry<E>> }
export type EntryOf<E extends ReshapeFieldEntryType> = IFieldEntry<E> & EntryExtras[E]

const entryExtras: { [E in ReshapeFieldEntryType]: () => EntryExtras[E] } = {
	ArrayEntry: () => ({}),
	ObjectEntry: () => ({ name: "field" }),
}

export function addChild<P extends ContainerField["type"]>(
	parent: { type: P, fields: EntryOf<`${P}Entry`>[] },
	childType: ReshapeFieldType,
) {
	const type = `${parent.type}Entry` as const
	parent.fields.push({ id: uuidV4(), type, field: typeMeta[childType].create(), ...entryExtras[type]() })
}
