package ink.qingshuige.tangyuan.di

import ink.qingshuige.tangyuan.core.network.ApiBaseUrlProvider
import ink.qingshuige.tangyuan.core.network.ApiClient
import ink.qingshuige.tangyuan.core.network.NetworkConfig
import ink.qingshuige.tangyuan.core.network.PersistentTokenProvider
import ink.qingshuige.tangyuan.core.network.SkipAuthAttributeKey
import ink.qingshuige.tangyuan.core.network.TokenProvider
import ink.qingshuige.tangyuan.core.network.getOrCreateAuthKSafe
import ink.qingshuige.tangyuan.data.api.AuthApi
import ink.qingshuige.tangyuan.data.api.CategoryApi
import ink.qingshuige.tangyuan.data.api.CommentApi
import ink.qingshuige.tangyuan.data.api.HealthApi
import ink.qingshuige.tangyuan.data.api.ImageApi
import ink.qingshuige.tangyuan.data.api.NotificationApi
import ink.qingshuige.tangyuan.data.api.PostApi
import ink.qingshuige.tangyuan.data.api.SearchApi
import ink.qingshuige.tangyuan.data.api.SettingsApi
import ink.qingshuige.tangyuan.data.api.SocialApi
import ink.qingshuige.tangyuan.data.api.UserApi
import io.ktor.client.HttpClient
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.logging.SIMPLE
import io.ktor.client.plugins.plugin
import io.ktor.client.request.accept
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val networkModule = module {
    single { NetworkConfig() }
    single { ApiBaseUrlProvider() }

    single {
        Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            encodeDefaults = true
        }
    }

    single<TokenProvider> { PersistentTokenProvider(::getOrCreateAuthKSafe) }

    single {
        val config: NetworkConfig = get()
        val json: Json = get()
        val tokenProvider: TokenProvider = get()

        HttpClient {
            expectSuccess = false

            install(ContentNegotiation) {
                json(json)
            }

            install(HttpTimeout) {
                connectTimeoutMillis = config.connectTimeoutMillis
                requestTimeoutMillis = config.requestTimeoutMillis
                socketTimeoutMillis = config.socketTimeoutMillis
            }

            install(DefaultRequest) {
                accept(ContentType.Application.Json)
            }

            if (config.isDebugLogging) {
                install(Logging) {
                    logger = Logger.SIMPLE
                    level = LogLevel.INFO
                    sanitizeHeader { header -> header == HttpHeaders.Authorization }
                }
            }
        }.apply {
            plugin(HttpSend).intercept { request ->
                val skipAuth = request.attributes.getOrNull(SkipAuthAttributeKey) == true
                var sentBearerToken = false
                if (!skipAuth && !request.headers.contains(HttpHeaders.Authorization)) {
                    tokenProvider.getToken()?.let { token ->
                        request.headers.append(HttpHeaders.Authorization, "Bearer $token")
                        sentBearerToken = true
                    }
                }
                val call = execute(request)
                if (sentBearerToken && call.response.status == HttpStatusCode.Unauthorized) {
                    tokenProvider.onUnauthorized()
                }
                call
            }
        }
    }

    singleOf(::ApiClient)
    singleOf(::HealthApi)
    singleOf(::AuthApi)
    singleOf(::UserApi)
    singleOf(::CategoryApi)
    singleOf(::PostApi)
    singleOf(::CommentApi)
    singleOf(::SocialApi)
    singleOf(::NotificationApi)
    singleOf(::SearchApi)
    singleOf(::ImageApi)
    singleOf(::SettingsApi)
}
