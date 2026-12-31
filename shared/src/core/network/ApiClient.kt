package ink.qingshuige.tangyuan.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.forms.FormBuilder
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.JsonConvertException
import io.ktor.util.AttributeKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

val SkipAuthAttributeKey: AttributeKey<Boolean> = AttributeKey("TangyuanSkipAuth")

class ApiClient(
    @PublishedApi internal val httpClient: HttpClient,
    @PublishedApi internal val json: Json,
    @PublishedApi internal val baseUrlProvider: ApiBaseUrlProvider,
    @PublishedApi internal val config: NetworkConfig = NetworkConfig(),
) {
    suspend inline fun <reified T> get(
        path: String,
        noinline block: HttpRequestBuilder.() -> Unit = {},
    ): Result<T> = execute(HttpMethod.Get, path, body = null, block = block)

    suspend inline fun <reified T> post(
        path: String,
        body: Any? = null,
        noinline block: HttpRequestBuilder.() -> Unit = {},
    ): Result<T> = execute(HttpMethod.Post, path, body = body, block = block)

    suspend inline fun <reified T> put(
        path: String,
        body: Any? = null,
        noinline block: HttpRequestBuilder.() -> Unit = {},
    ): Result<T> = execute(HttpMethod.Put, path, body = body, block = block)

    suspend inline fun <reified T> delete(
        path: String,
        body: Any? = null,
        noinline block: HttpRequestBuilder.() -> Unit = {},
    ): Result<T> = execute(HttpMethod.Delete, path, body = body, block = block)

    suspend inline fun <reified T> postMultipart(
        path: String,
        noinline queryAndHeaders: HttpRequestBuilder.() -> Unit = {},
        noinline formBuilder: FormBuilder.() -> Unit,
    ): Result<T> = safeNetworkCall {
        val response = httpClient.request {
            method = HttpMethod.Post
            url(baseUrlProvider.buildUrl(path))
            timeout {
                requestTimeoutMillis = config.uploadRequestTimeoutMillis
            }
            queryAndHeaders()
            setBody(MultiPartFormDataContent(formData(formBuilder)))
        }
        decodeResponse(response)
    }

    @PublishedApi
    internal suspend inline fun <reified T> execute(
        httpMethod: HttpMethod,
        path: String,
        body: Any?,
        noinline block: HttpRequestBuilder.() -> Unit,
    ): Result<T> = safeNetworkCall {
        val response = httpClient.request {
            method = httpMethod
            url(baseUrlProvider.buildUrl(path))
            if (body != null) {
                contentType(ContentType.Application.Json)
                setBody(body)
            }
            block()
        }
        decodeResponse(response)
    }

    @PublishedApi
    internal suspend inline fun <reified T> decodeResponse(response: HttpResponse): T {
        if (!response.status.isSuccess()) {
            throw buildHttpException(response)
        }
        if (T::class == Unit::class) {
            @Suppress("UNCHECKED_CAST")
            return Unit as T
        }
        return response.body<T>()
    }

    @PublishedApi
    internal inline fun <T> safeNetworkCall(block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            Result.failure(e)
        } catch (e: HttpRequestTimeoutException) {
            Result.failure(ApiException(ApiError.Network(e)))
        } catch (e: IOException) {
            Result.failure(ApiException(ApiError.Network(e)))
        } catch (e: JsonConvertException) {
            Result.failure(ApiException(ApiError.Serialization(e)))
        } catch (e: SerializationException) {
            Result.failure(ApiException(ApiError.Serialization(e)))
        } catch (e: Throwable) {
            Result.failure(ApiException(ApiError.Unknown(e)))
        }
    }

    @PublishedApi
    internal suspend fun buildHttpException(response: HttpResponse): ApiException {
        val rawBody = runCatching { response.bodyAsText() }.onFailure {
            if (it is CancellationException) {
                currentCoroutineContext().ensureActive()
            }
        }.getOrNull()
        val problem = rawBody
            ?.takeIf { it.isNotBlank() }
            ?.let { text -> runCatching { json.decodeFromString<ProblemDetails>(text) }.getOrNull() }
        return ApiException(
            ApiError.Http(
                statusCode = response.status.value,
                problem = problem,
                rawBody = rawBody,
            )
        )
    }
}
