import { useApi } from "~/api/backend/api-clients"
import { NodeApi, type NodePosition, type NodeProperties } from "~/api/backend/generated"
import { LogLevels } from "~/types/node.ts"

export const useFlowNode = (nodeId: string) => {
	const nodeApi = useApi(NodeApi)

	const updateName = (name: string) =>
		nodeApi.wiringNodeIdPatch({ id: nodeId, nodePatchRequest: { name } })

	const updatePosition = (position: NodePosition) =>
		nodeApi.wiringNodeIdPatch({ id: nodeId, nodePatchRequest: { position } })

	const updateProperties = (properties: NodeProperties) =>
		nodeApi.wiringNodeIdPatch({ id: nodeId, nodePatchRequest: { properties } })

	const updateSettings = (settings: object) =>
		nodeApi.wiringNodeIdPut({ id: nodeId, body: settings })

	const trigger = (input: object[]) =>
		nodeApi.wiringNodeIdTriggerPost({
			id: nodeId, nodeTriggerRequest: {
				logLevel: LogLevels.Debug,
				input,
			},
		})

	return {
		updateName,
		updatePosition,
		updateProperties,
		updateSettings,
		trigger,
	}
}
