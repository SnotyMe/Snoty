package me.snoty.node.moodle

import me.snoty.extension.credential.resolve
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.data.iterableStructOutput
import me.snoty.node.Icon
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeHandler
import me.snoty.node.NodeWithSettings
import me.snoty.node.RegisterNode
import me.snoty.node.getSettings
import me.snoty.node.logger
import me.snoty.node.metadata.NodeStereotype
import me.snoty.node.moodle.model.MoodleAssignment
import me.snoty.node.moodle.model.MoodleAssignmentState
import me.snoty.node.moodle.request.getCalendarUpcoming
import me.snoty.utils.filterIfNot
import org.koin.core.annotation.Single
import org.slf4j.event.Level

@RegisterNode(
	name = "moodle_assignments",
	displayName = "Moodle",
	icon = Icon(name = "devicon-moodle"),
	stereotype = NodeStereotype.START,
	settingsType = MoodleSettings::class,
	outputType = MoodleAssignment::class,
)
@Single
class MoodleAssignmentsNodeHandler(
	private val moodleAPI: MoodleAPI,
) : NodeHandler {
	context(ctx: NodeHandleContext)
	override suspend fun process(
		node: NodeWithSettings,
		input: NodeInput,
	): NodeOutput {
		val moodleSettings = node.getSettings<MoodleSettings>()
		val credentials = moodleSettings.credentials.resolve()

		val assignments = moodleAPI.getCalendarUpcoming(credentials)

		logger.atLevel(
			if (assignments.isEmpty()) Level.WARN
			else Level.INFO,
		).log("Fetched ${assignments.size} assignments for ${credentials.username}")

		return iterableStructOutput(
			assignments
				.filterIfNot(moodleSettings.emitClosedAssignments) { it.state != MoodleAssignmentState.CLOSED }
				.filterIfNot(moodleSettings.emitDoneAssignments) { it.state != MoodleAssignmentState.DONE }
				.filterIfNot(moodleSettings.emitPastAssignments) { it.state != MoodleAssignmentState.PAST },
		)
	}
}
