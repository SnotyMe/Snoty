package me.snoty.backend.test

import io.mockk.mockk
import me.snoty.backend.wiring.node.NodeServiceInternal
import me.snoty.core.flow.Workflow
import me.snoty.core.node.NodeType
import me.snoty.core.user.UserId
import me.snoty.node.EmptyNodeSettings

suspend fun NodeServiceInternal.create(
	userId: String = "test",
	flow: Workflow,
	type: String,
) = create(
	userId = UserId(userId),
	flow = flow,
	type = NodeType(type),
	name = "test $type",
	position = mockk(),
	settings = EmptyNodeSettings(),
)
