package me.snoty.backend.wiring.flow

import me.snoty.extension.credential.CredentialService
import me.snoty.extension.data.IntermediateDataMapperRegistry
import me.snoty.extension.flow.FlowHandleContext
import org.koin.core.Koin
import org.slf4j.Logger

data class FlowHandleContextImpl(
    override val koin: Koin,
    override val intermediateDataMapperRegistry: IntermediateDataMapperRegistry,
    override val credentialService: CredentialService,
    override val logger: Logger
) : FlowHandleContext
