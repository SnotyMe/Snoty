interface IReshapeField<Type extends ReshapeFieldType> {
	type: Type
}
export type ReshapeFieldValue = IReshapeField<"Value"> & { template: string }
export type ReshapeFieldArray = IReshapeField<"Array"> & { fields: ArrayReshapeFieldEntry[] }
export type ReshapeFieldObject = IReshapeField<"Object"> & { fields: ObjectReshapeFieldEntry[] }
export type ReshapeField = ReshapeFieldValue | ReshapeFieldArray | ReshapeFieldObject
export type ReshapeFieldType = ReshapeField["type"]

export interface IFieldEntry<Type extends ReshapeFieldEntryType> {
	id: string
	type: Type
	field: ReshapeField
}
export type ArrayReshapeFieldEntry = IFieldEntry<"ArrayEntry">
export type ObjectReshapeFieldEntry = IFieldEntry<"ObjectEntry"> & { name: string }
export type ReshapeFieldEntry = ArrayReshapeFieldEntry | ObjectReshapeFieldEntry
export type ReshapeFieldEntryType = ReshapeFieldEntry["type"]
