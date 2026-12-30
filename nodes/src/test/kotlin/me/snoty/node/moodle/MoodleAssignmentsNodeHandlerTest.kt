package me.snoty.node.moodle

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import me.snoty.backend.test.IntermediateDataMapperRegistry
import me.snoty.backend.wiring.flow.FlowHandleContextImpl
import me.snoty.backend.wiring.node.NodeHandleContextImpl
import me.snoty.extension.credential.CredentialRef
import me.snoty.extension.credential.CredentialService
import me.snoty.extension.credential.ResolvedCredential
import me.snoty.extension.data.impl.BsonIntermediateData
import me.snoty.node.NodeWithSettings
import me.snoty.node.moodle.model.raw.MoodleAction
import me.snoty.node.moodle.model.raw.MoodleCourse
import me.snoty.node.moodle.model.raw.MoodleEvent
import me.snoty.node.moodle.request.CalendarUpcomingResponse
import me.snoty.utils.bson.getIdAsString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import org.koin.core.Koin
import java.util.concurrent.ThreadLocalRandom
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.uuid.Uuid

class MoodleAssignmentsNodeHandlerTest {
	fun createNodeHandler(moodleAPI: MoodleAPI) = MoodleAssignmentsNodeHandler(
		moodleAPI = moodleAPI,
	)

	fun randomLong() = ThreadLocalRandom.current().nextLong()

	fun randomString() = Uuid.random().toString()

	fun assignment(id: Long, due: Instant, overdue: Boolean, action: MoodleAction? = null): MoodleEvent =
		MoodleEvent(
			id = id,
			instance = id,
			name = "Assignment $id",
			description = "Description $id",
			timeStart = due.epochSeconds,
			overdue = overdue,
			action = action,
			course = MoodleCourse(
				id = randomLong(),
				fullname = "Course $id",
				shortname = "C$id",
			),
		)

	val credential = MoodleCredential(
		baseUrl = randomString(),
		username = randomString(),
		appSecret = randomString(),
	)
	val credentialRef = CredentialRef<MoodleCredential>(randomString())
	val credentialService = mockk<CredentialService>().also {
		coEvery {
			it.resolve(any(), credentialRef.credentialId, MoodleCredential::class)
		} returns ResolvedCredential(
			id = credentialRef.credentialId,
			type = "Moodle",
			data = credential,
		)
	}

	val baseSettings = MoodleSettings(
		credentials = credentialRef,
	)

	@TestFactory
	fun `test filters`() = listOf(
		baseSettings.copy(emitDoneAssignments = false, emitClosedAssignments = false, emitPastAssignments = false) to listOf(1, 2),
		baseSettings.copy(emitDoneAssignments = true, emitClosedAssignments = false, emitPastAssignments = false) to listOf(1, 2, 10),
		baseSettings.copy(emitDoneAssignments = false, emitClosedAssignments = true, emitPastAssignments = false) to listOf(1, 2, 11),
		baseSettings.copy(emitDoneAssignments = false, emitClosedAssignments = false, emitPastAssignments = true) to listOf(1, 2, 12),
		baseSettings.copy(emitDoneAssignments = true, emitClosedAssignments = true, emitPastAssignments = true) to listOf(1, 2, 10, 11, 12),
	).map { [settings, shouldPass] ->
		val submitAction = MoodleAction(name = "submit", url = "", actionable = true)

		val dueEvent = assignment(1, Clock.System.now().plus(1.hours), overdue = false, action = submitAction)
		// will still be emitted because it has an action
		val overdueEvent = assignment(2, Clock.System.now().minus(5.minutes), overdue = true, action = submitAction)

		val doneEvent = assignment(10, Clock.System.now().minus(5.minutes), overdue = false, action = null)
		val closedEvent = assignment(
			11,
			Clock.System.now().minus(1.hours),
			overdue = false,
			action = MoodleAction(name = "close", url = "", actionable = false),
		)
		val pastEvent = assignment(12, Clock.System.now().minus(1.hours), overdue = true, action = null)

		DynamicTest.dynamicTest("$shouldPass should pass with $settings") {
			runBlocking {
				val moodleAPI = mockk<MoodleAPI>()

				coEvery { moodleAPI.request<CalendarUpcomingResponse>(any(), any()) } returns CalendarUpcomingResponse(
					events = listOf(
						doneEvent,
						overdueEvent,
						dueEvent,
						closedEvent,
						pastEvent,
					),
				)

				val nodeHandler = createNodeHandler(moodleAPI)
				val ctx = NodeHandleContextImpl(
					FlowHandleContextImpl(
						intermediateDataMapperRegistry = IntermediateDataMapperRegistry,
						logger = mockk(relaxed = true),
						credentialService = credentialService,
						koin = Koin(),
					),
					node = mockk<NodeWithSettings>(relaxed = true),
					input = listOf(mockk()),
				)
				val output = context(ctx) {
					every { ctx.node.settings } returns settings

					nodeHandler.process(ctx.node, ctx.input)
				}
				assertEquals(
					shouldPass.sorted(),
					output.map { (it as BsonIntermediateData).value.getIdAsString()!!.toInt() }.sorted(),
				)
			}
		}
	}
}
