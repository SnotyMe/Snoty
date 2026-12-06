import type { Node as VueNode } from "@xyflow/vue"
import { type FlowNode, NodePropertiesLogLevelEnum } from "~/api/backend/generated"

export type NodeType = string

export type DynamicFormValues = Record<string, never>

export type LogLevel = NodePropertiesLogLevelEnum
export const LogLevels = NodePropertiesLogLevelEnum

export type SnotyNodeData = Record<string, unknown> & {
	highlight?: boolean
	settings: DynamicFormValues
} & FlowNode

export type SnotyVueFlowNode = {
	data: SnotyNodeData
} & Omit<VueNode, "data">
