package me.snoty.extension.credential

import me.snoty.extension.error.NodeFailureException
import me.snoty.extension.notification.AdminNotificationService
import me.snoty.extension.notification.NotificationAttributes
import me.snoty.extension.observability.USER_ID
import me.snoty.node.NodeHandleContext

class CredentialMissingException(credentialType: String) :
    NodeFailureException(type = "credential.missing", title = "Missing credential of type '$credentialType'")

context(context: NodeHandleContext)
suspend inline fun <reified T : Credential> CredentialRef<T>?.resolve() = resolveOrNull()
    ?: throw missingCredential<T>()

context(context: NodeHandleContext)
suspend inline fun <reified T : Credential> CredentialRef<T>?.resolveOrNull(): T? {
    if (this == null) return null

	val userId = context.node.userId
    return context.credentialService.resolve(userId, this.credentialId, T::class)?.data
        ?: run {
            context.koin.get<AdminNotificationService>()
                .send(
                    NotificationAttributes(
                        "credential.invalidAccess",
                        USER_ID.key to userId.value
                    ),
                    title = "User tried to access missing or invalid credential",
                    description = "userId=${userId.value} credentialId=${this.credentialId} credentialType=${T::class.simpleName}"
                )
            throw missingCredential<T>()
        }
}

context(context: NodeHandleContext)
inline fun <reified T : Credential> missingCredential() = CredentialMissingException(
    credentialType = context.koin.get<CredentialDefinitionRegistry>().lookupByClass(T::class.java).type,
)
