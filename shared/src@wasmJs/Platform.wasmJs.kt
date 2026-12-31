package ink.qingshuige.tangyuan

class WasmPlatform : Platform {
    override val name: String = "Web (Kotlin/Wasm)"
    override val isWeb: Boolean = true
    override val buildCode: Long = DEFAULT_BUILD_CODE
    override val buildName: String = DEFAULT_BUILD_NAME
}

actual fun getPlatform(): Platform = WasmPlatform()
