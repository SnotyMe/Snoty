package me.snoty.backend.wiring.credential

import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.serializer
import me.snoty.extension.credential.Credential
import me.snoty.extension.credential.CredentialDefinitionContributor
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import java.util.ServiceLoader
import kotlin.reflect.KClass

@OptIn(InternalSerializationApi::class)
@Single
@Named("credentials")
fun provideCredentialSerializersModule() = SerializersModule {
    val contributors = ServiceLoader.load(CredentialDefinitionContributor::class.java)

    polymorphic(Credential::class) {
        for (contributor in contributors) {
            @Suppress("UNCHECKED_CAST")
            val subclass = contributor.clazz.kotlin as KClass<Credential>
            subclass(subclass, subclass.serializer())
        }
    }
}
