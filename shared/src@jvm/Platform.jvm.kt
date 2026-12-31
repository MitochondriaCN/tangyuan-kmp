package ink.qingshuige.tangyuan

class JvmPlatform : Platform {
    override val name: String = "Desktop JVM (${System.getProperty("java.version")})"
    override val isWeb: Boolean = false
    override val buildCode: Long = DEFAULT_BUILD_CODE
    override val buildName: String = DEFAULT_BUILD_NAME
}

actual fun getPlatform(): Platform = JvmPlatform()
