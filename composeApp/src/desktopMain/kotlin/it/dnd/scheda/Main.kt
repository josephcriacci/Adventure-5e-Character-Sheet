package it.dnd.scheda

import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import it.dnd.scheda.platform.DesktopWindowStyler
import it.dnd.scheda.platform.WindowsTouchSupport
import it.dnd.scheda.resources.Res
import it.dnd.scheda.resources.app_icon
import it.dnd.scheda.ui.theme.AppColors
import org.jetbrains.compose.resources.painterResource

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Adventure - 5e Character Sheet",
        icon = painterResource(Res.drawable.app_icon),
        state = rememberWindowState(width = 1100.dp, height = 800.dp)
    ) {
        DisposableEffect(window) {
            val detachStyle = DesktopWindowStyler.attach(
                window = window,
                backgroundColor = AppColors.Bg,
                titleBarColor = AppColors.Card,
                titleTextColor = AppColors.Text,
                borderColor = AppColors.Bg
            )
            val detachTouch = WindowsTouchSupport.attach(window)
            onDispose {
                detachTouch()
                detachStyle()
            }
        }
        DnDSchedaApp()
    }
}