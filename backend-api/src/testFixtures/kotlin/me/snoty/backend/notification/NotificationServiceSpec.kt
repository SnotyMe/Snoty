package me.snoty.backend.notification

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import me.snoty.backend.test.randomString
import me.snoty.core.user.UserId
import me.snoty.extension.notification.NotificationAttributes
import me.snoty.extension.observability.FLOW_ID
import me.snoty.extension.observability.NODE_ID
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.assertNull
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

abstract class NotificationServiceSpec {
	abstract val notificationService: NotificationService

	data class TestScope(
		val testName: String,
		val userId: UserId = UserId(randomString()),
	) {
		suspend fun NotificationService.send(matchAttributes: NotificationAttributes, extraAttributes: NotificationAttributes, userId: UserId? = null) =
			send(userId ?: this@TestScope.userId, matchAttributes = matchAttributes, extraAttributes = extraAttributes, title =  testName, description = null)
	}

	protected fun test(block: suspend TestScope.() -> Unit) {
		val testName = block.javaClass.typeName.substringAfter("$").substringBefore("$")
		runBlocking {
			block(TestScope(testName = testName))
		}
	}

	protected fun TestScope.attributes(vararg pairs: Pair<String, String>): NotificationAttributes
		= mapOf(*pairs, "testName" to testName)

	protected val extraAttributes: NotificationAttributes = mapOf("extraKey" to "extraValue")

	@Test
	fun simpleSend() = test {
		val attributes = attributes("key" to "value")
		notificationService.send(matchAttributes = attributes, extraAttributes = extraAttributes)

		val notifications = notificationService.findByUser(userId).single()
		assertEquals(userId, notifications.userId)
		assertEquals(attributes + extraAttributes, notifications.attributes)
		assertNull(notifications.resolvedAt)
		assertNotNull(notifications.lastSeenAt)
		assertEquals(1, notifications.count)
	}

	@Test
	fun simpleSendMultipleTimes() = test {
		val attributes = attributes("key" to "value")

		repeat(5) {
			val title = "Iteration $it"
			val description = if (it % 2 == 0) "Even" else null
			notificationService.send(userId = userId, matchAttributes = attributes, extraAttributes = extraAttributes, title = title, description = description)

			val notification = notificationService.findByUser(userId).single()
			assertEquals(userId, notification.userId)
			assertEquals(attributes + extraAttributes, notification.attributes)
			assertNull(notification.resolvedAt)
			assertNotNull(notification.lastSeenAt)
			assertEquals(it + 1, notification.count)
			assertEquals(title, notification.title)
			assertEquals(description, notification.description)
		}
	}

	@Test
	fun resolveBySubset() = test {
		val flowId = "flow1"
		val flowAttributes = attributes(FLOW_ID.key to flowId)
		val node1Failure = flowAttributes + mapOf(NODE_ID.key to "node1", "notificationType" to "flow.failure")
		val node2Failure = flowAttributes + mapOf(NODE_ID.key to "node2", "notificationType" to "flow.failure")
		val otherFlowFailure = attributes(FLOW_ID.key to "flow2", NODE_ID.key to "node1", "notificationType" to "flow.failure")

		notificationService.send(node1Failure, extraAttributes)
		notificationService.send(node2Failure, extraAttributes)
		notificationService.send(otherFlowFailure, extraAttributes)

		notificationService.resolve(userId, flowAttributes)

		val notifications = notificationService.findByUser(userId).toList()
		assertEquals(3, notifications.size)

		val flow1Notifications = notifications.filter { it.attributes[FLOW_ID.key] == flowId }
		assertEquals(2, flow1Notifications.size)
		flow1Notifications.forEach { assertNotNull(it.resolvedAt) }

		assertNull(notifications.single { it.attributes[FLOW_ID.key] == "flow2" }.resolvedAt)
	}

	@Test
	fun simpleResolve() = test {
		val attributes = attributes("key" to "value")

		notificationService.send(attributes, extraAttributes)
		notificationService.send(attributes, extraAttributes)
		assertNull(notificationService.findByUser(userId).single().resolvedAt)

		notificationService.resolve(userId, attributes)
		assertNotNull(notificationService.findByUser(userId).single().resolvedAt)

		val notification = notificationService.findByUser(userId).single()
		assertEquals(userId, notification.userId)
		assertEquals(attributes + extraAttributes, notification.attributes)
		assertEquals(2, notification.count)
		assertNotNull(notification.lastSeenAt)
		assertNotNull(notification.resolvedAt)
		assertTrue(notification.lastSeenAt <= notification.resolvedAt!!)
	}

	@Test
	fun interference() = test {
		val userId = UserId("userId")
		val attributes1 = attributes("key" to "value")
		val attributes2 = attributes("key" to "value2")

		notificationService.send(attributes1, extraAttributes, userId)
		notificationService.send(attributes1, extraAttributes, userId)
		notificationService.send(attributes2, extraAttributes, userId)
		assertEquals(2, notificationService.findByUser(userId).toList().size)

		notificationService.resolve(userId, attributes1)

		val notifications = notificationService.findByUser(userId).toList()
		assertEquals(2, notifications.size)

		val notification1 = notifications.first { it.attributes == attributes1 + extraAttributes }
		val notification2 = notifications.first { it.attributes == attributes2 + extraAttributes }

		assertEquals(userId, notification1.userId)
		assertEquals(attributes1 + extraAttributes, notification1.attributes)
		assertNotNull(notification1.resolvedAt)
		assertNotNull(notification1.lastSeenAt)
		assertTrue(notification1.lastSeenAt <= notification1.resolvedAt!!)
		assertEquals(2, notification1.count)

		assertEquals(userId, notification2.userId)
		assertEquals(attributes2 + extraAttributes, notification2.attributes)
		assertNull(notification2.resolvedAt)
		assertNotNull(notification2.lastSeenAt)
		assertEquals(1, notification2.count)
	}

	@Test
	fun resolvedIsRecreated() = test {
		val attributes = attributes("key" to "value")

		notificationService.send(attributes, extraAttributes)
		notificationService.resolve(userId, attributes)

		val notification = notificationService.findByUser(userId).toList()
		assertEquals(1, notification.size)

		val notification1 = notification.first { it.attributes == attributes + extraAttributes }
		assertEquals(userId, notification1.userId)
		assertEquals(attributes + extraAttributes, notification1.attributes)
		assertNotNull(notification1.resolvedAt)
		assertNotNull(notification1.lastSeenAt)

		// already resolved with these attributes, should be recreated, sent twice without resolving => count = 2
		notificationService.send(attributes, extraAttributes)
		val notification2WithCount1 = notificationService.findByUser(userId).toList().single { it != notification1 }
		assertEquals(1, notification2WithCount1.count)

		// some artificial delay
		delay(100.milliseconds)

		notificationService.send(attributes, extraAttributes)
		val notifications = notificationService.findByUser(userId).toList()
		assertEquals(2, notifications.size)

		val notification2 = notifications.single { it != notification1 }
		assertEquals(userId, notification2.userId)
		assertEquals(attributes + extraAttributes, notification2.attributes)
		assertNull(notification2.resolvedAt)
		assertNotNull(notification2.lastSeenAt)
		assertEquals(2, notification2.count)

		assertNotEquals(notification2WithCount1.lastSeenAt, notification2.lastSeenAt)
	}

	@Test
	fun multipleResolved() = test {
		val attributes = attributes("key" to "value")

		repeat(5) {
			notificationService.send(attributes, extraAttributes)
			notificationService.resolve(userId, attributes)

			val notifications = notificationService.findByUser(userId).toList()
			assertEquals(it + 1, notifications.size)
		}
	}

	@Test
	fun deleteMatch() = test {
		val attributes = attributes("key" to "value")
		notificationService.send(attributes, extraAttributes)

		val notification = notificationService.findByUser(userId).single()
		assertEquals(userId, notification.userId)
		assertEquals(attributes + extraAttributes, notification.attributes)

		val deleted = notificationService.delete(userId, notification.id)
		assertTrue(deleted)

		val notifications = notificationService.findByUser(userId).toList()
		assertTrue(notifications.isEmpty())
	}

	@Test
	fun deleteInvalidUser() = test {
		val attributes = attributes("key" to "value")
		notificationService.send(attributes, extraAttributes)

		val notification = notificationService.findByUser(userId).single()
		assertEquals(userId, notification.userId)
		assertEquals(attributes + extraAttributes, notification.attributes)

		val deleted = notificationService.delete(UserId("invalidUser"), notification.id)
		assertFalse(deleted)

		val notifications = notificationService.findByUser(userId).toList()
		assertEquals(1, notifications.size)
		assertEquals(notification, notifications.single())
	}
}
