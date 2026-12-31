package ink.qingshuige.tangyuan

import android.os.Build

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
    override val isWeb: Boolean = false
    override val buildCode: Long = DEFAULT_BUILD_CODE
    override val buildName: String = DEFAULT_BUILD_NAME
}

actual fun getPlatform(): Platform = AndroidPlatform()
