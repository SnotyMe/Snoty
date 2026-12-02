package me.snoty.backend.server.resources

import io.ktor.http.*
import io.ktor.http.auth.HttpAuthHeader
import io.ktor.openapi.*
import io.ktor.server.auth.authenticate
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.*
import me.snoty.backend.authentication.AuthenticationMetadata
import me.snoty.backend.authentication.AuthenticationProvider
import me.snoty.backend.authentication.Role
import me.snoty.backend.injection.getFromAllScopes
import me.snoty.backend.server.routing.Resource
import me.snoty.backend.utils.UnauthorizedException
import me.snoty.backend.utils.getUser
import me.snoty.backend.utils.getUserRoles
import me.snoty.backend.utils.parseAuthHeader
import org.koin.core.Koin
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

@Single
@Named("auth")
fun AuthResource(provider: AuthenticationProvider, koin: Koin) = Resource {
    route("auth") {
        get("metadata") {
            val metadata: AuthenticationMetadata = koin.get()
            call.respond(metadata)
        }.describe {
            responses {
                HttpStatusCode.OK {
                    schema = JsonSchema(
                        title = AuthenticationMetadata::class.simpleName!!,
                        oneOf = koin.getFromAllScopes<JsonSchema>()
                            .filter {
                                it.discriminator?.propertyName == AuthenticationMetadata::class.simpleName
                            }
                            .map { ReferenceOr.Value(it) }
                    )
                }
            }
        }

        authenticate("jwt-auth") {
            get("/user") {
                val user = call.getUser()

                val token = call.request.parseAuthHeader()
                    as? HttpAuthHeader.Single
                    ?: throw UnauthorizedException("Invalid token")
                val userDetails = provider.getUserDetails(user.id, token.blob)

                call.respond(userDetails)
            }

            get("/roles") {
                val roles = call.getUserRoles()

                call.respond(roles)
            }
        }
    }.describe {
        tag("auth")
    }
}
