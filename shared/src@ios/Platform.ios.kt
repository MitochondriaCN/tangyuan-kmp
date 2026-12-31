package ink.qingshuige.tangyuan

import platform.UIKit.UIDevice

class IosPlatform : Platform {
    override val name: String = UIDevice.currentDevice.systemName() + " " + UIDevice.currentDevice.systemVersion
    override val isWeb: Boolean = false
    override val buildCode: Long = DEFAULT_BUILD_CODE
    override val buildName: String = DEFAULT_BUILD_NAME
}

actual fun getPlatform(): Platform = IosPlatform()
