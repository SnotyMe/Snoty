package me.snoty.extension.flow

import me.snoty.extension.credential.CredentialService
import me.snoty.extension.data.IntermediateDataMapperRegistry
import org.koin.core.Koin
import org.slf4j.Logger

interface FlowHandleContext {
    val koin: Koin
    val intermediateDataMapperRegistry: IntermediateDataMapperRegistry
    val credentialService: CredentialService
    val logger: Logger
}
