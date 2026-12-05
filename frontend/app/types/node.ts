import { NodePropertiesLogLevelEnum } from "~/api/backend/generated"

export type NodeType = string

export type DynamicFormValues = Record<string, never>

export type LogLevel = NodePropertiesLogLevelEnum
export const LogLevels = NodePropertiesLogLevelEnum
