package me.snoty.backend.wiring.node

import me.snoty.extension.credential.CredentialService
import me.snoty.extension.data.IntermediateDataMapperRegistry
import me.snoty.node.NodeHandleContext
import org.koin.core.Koin
import org.slf4j.Logger

data class NodeHandleContextImpl(
    override val koin: Koin,
    override val intermediateDataMapperRegistry: IntermediateDataMapperRegistry,
    override val credentialService: CredentialService,
    override val logger: Logger,
) : NodeHandleContext
