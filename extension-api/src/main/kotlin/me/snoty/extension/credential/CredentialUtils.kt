package me.snoty.extension.credential

import me.snoty.extension.error.NodeFailureException
import me.snoty.extension.notification.AdminNotificationService
import me.snoty.extension.notification.NotificationAttributes
import me.snoty.extension.observability.USER_ID
import me.snoty.node.NodeHandleContext
import kotlin.reflect.KClass

class CredentialMissingException(credentialType: String) :
    NodeFailureException(
        type = "credential.missing",
        title = "Unset credential of type '$credentialType'",
        description = "Please choose a credential."
    )

class CredentialInaccessibleException(credentialType: String) :
    NodeFailureException(
        type = "credential.inaccessible",
        title = "Credential of type '$credentialType' set, but inaccessible",
        description = "Was it deleted or have you lost access?",
    )

context(context: NodeHandleContext)
suspend inline fun <reified T : Credential> CredentialRef<T>?.resolve(): T =
    resolveOrNull() ?: throw CredentialMissingException(getCredentialType(T::class))

context(context: NodeHandleContext)
suspend inline fun <reified T : Credential> CredentialRef<T>?.resolveOrNull(): T?
    = resolveCredentialOrNull(this, T::class)

@PublishedApi
context(ctx: NodeHandleContext)
internal suspend fun <T : Credential> resolveCredentialOrNull(ref: CredentialRef<T>?, clazz: KClass<T>): T? {
    if (ref == null) return null

	val userId = ctx.node.userId
    return ctx.credentialService.resolve(userId, ref.credentialId, clazz)?.data
        ?: run {
            ctx.koin.get<AdminNotificationService>()
                .send(
                    NotificationAttributes(
                        "credential.invalidAccess",
                        USER_ID.key to userId.value
                    ),
                    title = "User tried to access missing or invalid credential",
                    description = "userId=${userId.value} credentialId=${ref.credentialId} credentialType=${clazz.simpleName}"
                )
            throw CredentialInaccessibleException(getCredentialType(clazz))
        }
}

@PublishedApi
context(context: NodeHandleContext)
internal fun <T : Credential> getCredentialType(clazz: KClass<T>) =
    context.koin.get<CredentialDefinitionRegistry>().lookupByClass(clazz.java).type
