package ink.qingshuige.tangyuan

interface Platform {
    val name: String
    val isWeb: Boolean
    val buildCode: Long
    val buildName: String
}

expect fun getPlatform(): Platform
