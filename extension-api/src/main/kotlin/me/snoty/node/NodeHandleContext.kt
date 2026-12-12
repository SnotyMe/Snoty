package me.snoty.node

import me.snoty.extension.credential.CredentialService
import me.snoty.extension.data.IntermediateDataMapperRegistry
import org.koin.core.Koin
import org.slf4j.Logger

interface NodeHandleContext {
	val koin: Koin
	val intermediateDataMapperRegistry: IntermediateDataMapperRegistry
	val credentialService: CredentialService
	val logger: Logger
}

context(ctx: NodeHandleContext)
inline val logger get() = ctx.logger
