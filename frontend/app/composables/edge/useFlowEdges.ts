import { useVueFlow } from "@xyflow/vue"
import { useApi } from "~/api/backend/api-clients.ts"
import { NodeApi } from "~/api/backend/generated"

export const useFlowEdges = () => {
	const nodeApi = useApi(NodeApi)

	const { onConnect, onEdgesChange, addEdges, getEdge } = useVueFlow()

	onConnect(addEdges)

	onEdgesChange((changes) => {
		for (const change of changes.toArray()) {
			switch (change.type) {
				case "add":
					void nodeApi.wiringNodeConnectPut({
						connectionRequest: {
							from: change.item.source,
							to: change.item.target,
						},
					})
					break
				case "remove": {
					const edge = getEdge(change.id)
					if (edge == null) {
						console.error(`Couldn't find Edge #${change.id} of remove event`)
						continue
					}

					void nodeApi.wiringNodeDisconnectPut({
						connectionRequest: {
							from: edge.source,
							to: edge.target,
						},
					})
					break
				}
			}
		}
	})
}
