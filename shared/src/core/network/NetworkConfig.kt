package ink.qingshuige.tangyuan.core.network

data class NetworkConfig(
    val connectTimeoutMillis: Long = 10_000L,
    val requestTimeoutMillis: Long = 30_000L,
    val socketTimeoutMillis: Long = 30_000L,
    val uploadRequestTimeoutMillis: Long = 90_000L,
    val isDebugLogging: Boolean = false,
)
