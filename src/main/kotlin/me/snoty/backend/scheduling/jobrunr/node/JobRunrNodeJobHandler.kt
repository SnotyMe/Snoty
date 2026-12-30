package me.snoty.backend.scheduling.jobrunr.node

import ch.qos.logback.classic.Level
import kotlinx.coroutines.runBlocking
import me.snoty.backend.logging.NodeLogAppender
import me.snoty.backend.scheduling.JobRequestHandler
import me.snoty.backend.wiring.flow.FlowDispatcher
import me.snoty.backend.wiring.flow.execution.FlowExecutionEventService
import me.snoty.backend.wiring.flow.execution.FlowExecutionService
import org.jobrunr.jobs.context.JobRunrDashboardLogger
import org.jobrunr.server.runner.ThreadLocalJobContext
import org.koin.core.annotation.Single
import org.slf4j.LoggerFactory
import ch.qos.logback.classic.Logger as LogbackLogger

@Single
class JobRunrNodeJobHandler(
	private val flowDispatcher: FlowDispatcher,
	flowExecutionService: FlowExecutionService,
	flowExecutionEventService: FlowExecutionEventService,
) : JobRequestHandler<JobRunrNodeJobRequest> {
	private val rootLogger = LoggerFactory.getLogger(JobRunrNodeJobHandler::class.java) as LogbackLogger

	init {
		val nodeLogAppender = NodeLogAppender(flowExecutionService, flowExecutionEventService)
		nodeLogAppender.start()
		rootLogger.addAppender(nodeLogAppender)
		// Set to debug to allow filtering in the appender.
		// Otherwise, the application log level would be inherited and block debug logs during node execution
		rootLogger.level = Level.DEBUG
	}

	override fun run(jobRequest: JobRunrNodeJobRequest) {
		val jobContext = ThreadLocalJobContext.getJobContext()
		val logger = JobRunrDashboardLogger(this.rootLogger)

		runBlocking {
			flowDispatcher.execute(
				jobId = jobContext.jobId.toString(),
				triggeredBy = jobRequest.triggeredBy,
				logger = logger,
				logLevel = jobRequest.logLevel,
				flowId = jobRequest.flowId,
				startNodeId = jobRequest.nodeId,
				input = jobRequest.input,
			)
		}
	}
}
