package me.snoty.backend.notification

import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

abstract class AdminNotificationServiceSpec {
	abstract val notificationService: AdminNotificationServiceInternal

	@Test
	fun simpleSend() = runBlocking {
		val sent = notificationService.send(
			matchAttributes = mapOf("key" to "value"),
			title = "Test"
		)

		assertEquals(sent, notificationService.findAll().single())
	}

	@Test
	fun interferenceCountIncrease() = runBlocking {
		val key = "interferenceCountIncrease"
		suspend fun findNotification() = notificationService.findAll().filter { it.title == key }.single()

		val matchAttributes = mapOf("key" to key)

		val sent = notificationService.send(
			matchAttributes = matchAttributes,
			extraAttributes = mapOf("interfering" to "first"),
			title = key
		)

		assertEquals(sent, findNotification())

		val sent2 = notificationService.send(
			matchAttributes = matchAttributes,
			extraAttributes = mapOf("interfering" to "second"),
			title = key
		)

		assertEquals(sent.copy(count = 2, attributes = sent2.attributes, lastSeenAt = sent2.lastSeenAt), findNotification())
	}
}
