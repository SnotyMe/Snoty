package me.snoty.backend.observability

import io.opentelemetry.api.OpenTelemetry
import io.opentelemetry.api.common.AttributeKey
import io.opentelemetry.api.trace.Span
import io.opentelemetry.api.trace.SpanBuilder
import io.opentelemetry.api.trace.StatusCode
import io.opentelemetry.api.trace.Tracer
import io.opentelemetry.context.Context
import me.snoty.core.node.NodeType
import kotlin.reflect.KClass
import kotlin.reflect.jvm.jvmName
import kotlin.uuid.Uuid

fun OpenTelemetry.getTracer(clazz: KClass<*>): Tracer
	= getTracer(clazz.qualifiedName ?: clazz.jvmName)

fun Span.subspan(tracer: Tracer, name: String, builder: SpanBuilder.() -> Unit): Span
	= tracer.spanBuilder(name)
		.also(builder)
		.apply {
			setParent(Context.current().with(this@subspan))
		}
		.startSpan()


fun SpanBuilder.setAttribute(key: AttributeKey<String>, value: Uuid) = this.setAttribute(key, value.toString())
fun SpanBuilder.setAttribute(key: String, value: NodeType) = this.setAttribute("$key.type", value.value)

fun Span.setException(e: Throwable) {
	this.setStatus(StatusCode.ERROR)
	this.recordException(e)
}
