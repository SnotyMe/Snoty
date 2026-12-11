package me.snoty.backend.wiring.node.template

import me.snoty.core.node.NodeType
import me.snoty.node.template.NodeTemplate

interface NodeTemplateRegistry {
	fun getAllTemplates(): Map<NodeType, List<NodeTemplate>>
}
