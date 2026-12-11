package me.snoty.extension.credential

import me.snoty.core.user.UserId
import me.snoty.extension.errors.NodeFailureException
import me.snoty.node.NodeHandleContext

class CredentialMissingException(credentialType: String) :
    NodeFailureException(type = "credential.missing", title = "Missing credential of type '$credentialType'")

context(context: NodeHandleContext)
suspend inline fun <reified T : Credential> CredentialRef<T>?.resolve(userId: UserId) = resolveOrNull(userId)
	?: throw missingCredential<T>()

context(context: NodeHandleContext)
suspend inline fun <reified T : Credential> CredentialRef<T>?.resolveOrNull(userId: UserId): T? =
    this?.let {
        context.credentialService.resolve(userId, this.credentialId, T::class)?.data
            ?: throw missingCredential<T>()
    }

context(context: NodeHandleContext)
inline fun <reified T : Credential> missingCredential() = CredentialMissingException(
    credentialType = context.koin.get<CredentialDefinitionRegistry>().lookupByClass(T::class.java).type,
)
