package me.snoty.backend.utils.http

import com.sksamuel.hoplite.ConfigFailure
import com.sksamuel.hoplite.fp.getOrElse
import me.snoty.extension.config.ConfigException
import me.snoty.extension.config.ConfigLoader
import me.snoty.extension.config.loadConfig
import me.snoty.utils.http.ProxyConfig
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

// TODO: check why no usages are found

@Single
fun provideProxyConfig(@Provided configLoader: ConfigLoader): DefaultProxyWrapper = configLoader.loadConfig<ProxyConfig>("defaultProxy")
    .getOrElse { failure ->
        if (failure is ConfigFailure.MissingConfigValue) return@getOrElse null
        throw ConfigException(failure)
    }
    .let(::DefaultProxyWrapper)
