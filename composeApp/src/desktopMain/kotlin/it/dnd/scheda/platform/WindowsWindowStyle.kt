package it.dnd.scheda.platform

import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.graphics.Color
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import java.awt.Component
import java.awt.Container
import java.awt.event.HierarchyEvent
import java.awt.event.HierarchyListener
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.awt.Color as AwtColor

private const val DWMWA_USE_IMMERSIVE_DARK_MODE_BEFORE_20H1 = 19
private const val DWMWA_USE_IMMERSIVE_DARK_MODE = 20
private const val DWMWA_BORDER_COLOR = 34
private const val DWMWA_CAPTION_COLOR = 35
private const val DWMWA_TEXT_COLOR = 36

private interface DwmApi : StdCallLibrary {
    fun DwmSetWindowAttribute(
        hwnd: Pointer,
        dwAttribute: Int,
        pvAttribute: IntByReference,
        cbAttribute: Int
    ): Int

    companion object {
        val INSTANCE: DwmApi by lazy {
            Native.load("dwmapi", DwmApi::class.java, W32APIOptions.DEFAULT_OPTIONS)
        }
    }
}

internal object DesktopWindowStyler {
    private val isWindows: Boolean =
        System.getProperty("os.name").orEmpty().lowercase().contains("windows")

    fun attach(
        window: ComposeWindow,
        backgroundColor: Color,
        titleBarColor: Color,
        titleTextColor: Color,
        borderColor: Color = backgroundColor
    ): () -> Unit {
        val awtBg = backgroundColor.toAwtColor()

        fun applyAll() {
            applyDarkSwingBackground(window, awtBg)
            if (isWindows) {
                applyWindowsDwmStyle(
                    window = window,
                    captionColor = titleBarColor,
                    textColor = titleTextColor,
                    borderColor = borderColor
                )
            }
        }

        applyAll()

        val windowAdapter = object : WindowAdapter() {
            override fun windowOpened(e: WindowEvent?) {
                applyAll()
            }

            override fun windowStateChanged(e: WindowEvent?) {
                applyAll()
            }
        }

        val hierarchyListener = HierarchyListener { event ->
            if ((event.changeFlags and HierarchyEvent.DISPLAYABILITY_CHANGED.toLong()) != 0L) {
                applyAll()
            }
        }

        window.addWindowListener(windowAdapter)
        window.addWindowStateListener(windowAdapter)
        window.rootPane?.addHierarchyListener(hierarchyListener)

        return {
            window.removeWindowListener(windowAdapter)
            window.removeWindowStateListener(windowAdapter)
            window.rootPane?.removeHierarchyListener(hierarchyListener)
        }
    }

    private fun applyDarkSwingBackground(window: ComposeWindow, color: AwtColor) {
        runCatching {
            window.background = color
            window.rootPane?.background = color
            window.layeredPane?.background = color
            window.contentPane?.let { content ->
                content.background = color
                applyBackgroundRecursively(content, color)
            }
        }
    }

    private fun applyBackgroundRecursively(component: Component, color: AwtColor) {
        component.background = color
        if (component is Container) {
            for (child in component.components) {
                applyBackgroundRecursively(child, color)
            }
        }
    }

    private fun applyWindowsDwmStyle(
        window: ComposeWindow,
        captionColor: Color,
        textColor: Color,
        borderColor: Color
    ) {
        runCatching {
            val hwnd = resolveHwnd(window) ?: return
            val dwm = DwmApi.INSTANCE

            val darkMode = IntByReference(1)
            val darkHr = dwm.DwmSetWindowAttribute(
                hwnd,
                DWMWA_USE_IMMERSIVE_DARK_MODE,
                darkMode,
                Int.SIZE_BYTES
            )
            if (darkHr != 0) {
                dwm.DwmSetWindowAttribute(
                    hwnd,
                    DWMWA_USE_IMMERSIVE_DARK_MODE_BEFORE_20H1,
                    darkMode,
                    Int.SIZE_BYTES
                )
            }

            dwm.DwmSetWindowAttribute(
                hwnd,
                DWMWA_CAPTION_COLOR,
                IntByReference(captionColor.toWin32ColorRef()),
                Int.SIZE_BYTES
            )

            dwm.DwmSetWindowAttribute(
                hwnd,
                DWMWA_TEXT_COLOR,
                IntByReference(textColor.toWin32ColorRef()),
                Int.SIZE_BYTES
            )

            dwm.DwmSetWindowAttribute(
                hwnd,
                DWMWA_BORDER_COLOR,
                IntByReference(borderColor.toWin32ColorRef()),
                Int.SIZE_BYTES
            )
        }
    }

    private fun resolveHwnd(window: ComposeWindow): Pointer? {
        if (!window.isDisplayable) return null
        val handle = runCatching { window.windowHandle }.getOrDefault(0L)
        if (handle != 0L) return Pointer(handle)
        return runCatching { Native.getWindowPointer(window) }.getOrNull()
    }

    private fun Color.toAwtColor(): AwtColor {
        val r = (red * 255f + 0.5f).toInt().coerceIn(0, 255)
        val g = (green * 255f + 0.5f).toInt().coerceIn(0, 255)
        val b = (blue * 255f + 0.5f).toInt().coerceIn(0, 255)
        return AwtColor(r, g, b)
    }

    private fun Color.toWin32ColorRef(): Int {
        val r = (red * 255f + 0.5f).toInt().coerceIn(0, 255)
        val g = (green * 255f + 0.5f).toInt().coerceIn(0, 255)
        val b = (blue * 255f + 0.5f).toInt().coerceIn(0, 255)
        return (b shl 16) or (g shl 8) or r
    }
}
