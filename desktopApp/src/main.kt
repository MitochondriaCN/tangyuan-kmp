package ink.qingshuige.tangyuan

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import ink.qingshuige.tangyuan.presentation.App
import ink.qingshuige.tangyuan.resources.Res
import ink.qingshuige.tangyuan.resources.app_icon
import org.jetbrains.compose.resources.painterResource

fun main() = application {
    val windowState = rememberWindowState(width = 1120.dp, height = 780.dp)
    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = "糖原社区 · Tangyuan",
        icon = painterResource(Res.drawable.app_icon),
    ) {
        App()
    }
}
