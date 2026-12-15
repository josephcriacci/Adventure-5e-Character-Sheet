package it.dnd.scheda.platform

import androidx.compose.ui.awt.ComposeWindow
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure
import com.sun.jna.WString
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import java.awt.AWTEvent
import java.awt.Toolkit
import java.awt.Window
import java.awt.event.AWTEventListener
import java.awt.event.HierarchyEvent
import java.awt.event.HierarchyListener
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.io.File
import java.util.concurrent.atomic.AtomicLong

private const val SM_DIGITIZER = 94
private const val SM_CONVERTIBLESLATEMODE = 0x2003
private const val NID_INTEGRATED_TOUCH = 0x00000001
private const val NID_EXTERNAL_TOUCH = 0x00000002
private const val NID_READY = 0x00000080

private const val GC_ALLGESTURES = 0x00000001

private const val GWL_STYLE = -16
private const val WS_VISIBLE = 0x10000000

private const val RRF_RT_REG_DWORD = 0x00000010
private const val ERROR_SUCCESS = 0
private const val SW_SHOWNORMAL = 1

@Structure.FieldOrder("dwID", "dwWant", "dwBlock")
internal open class GestureConfig : Structure() {
    @JvmField var dwID: Int = 0
    @JvmField var dwWant: Int = 0
    @JvmField var dwBlock: Int = 0
}

private interface WinEnumProc : StdCallLibrary.StdCallCallback {
    fun callback(hwnd: Pointer, lParam: Pointer?): Boolean
}

private interface User32TouchApi : StdCallLibrary {
    fun GetSystemMetrics(nIndex: Int): Int

    fun SetGestureConfig(
        hwnd: Pointer,
        dwReserved: Int,
        cIDs: Int,
        pGestureConfig: GestureConfig,
        cbSize: Int
    ): Boolean

    fun EnumChildWindows(
        hwndParent: Pointer,
        lpEnumFunc: WinEnumProc,
        lParam: Pointer?
    ): Boolean

    fun FindWindowW(lpClassName: WString?, lpWindowName: WString?): Pointer?

    fun FindWindowExW(
        hwndParent: Pointer?,
        hwndChildAfter: Pointer?,
        lpszClass: WString?,
        lpszWindow: WString?
    ): Pointer?

    fun GetWindowLongW(hwnd: Pointer, nIndex: Int): Int

    fun IsWindowVisible(hwnd: Pointer): Boolean

    companion object {
        val INSTANCE: User32TouchApi by lazy {
            Native.load("user32", User32TouchApi::class.java, W32APIOptions.UNICODE_OPTIONS)
        }
    }
}

private interface Advapi32TouchApi : StdCallLibrary {
    fun RegGetValueW(
        hkey: Pointer,
        lpSubKey: WString,
        lpValue: WString,
        dwFlags: Int,
        pdwType: IntByReference?,
        pvData: IntByReference,
        pcbData: IntByReference
    ): Int

    companion object {
        val INSTANCE: Advapi32TouchApi by lazy {
            Native.load("advapi32", Advapi32TouchApi::class.java, W32APIOptions.UNICODE_OPTIONS)
        }
    }
}

private interface Shell32TouchApi : StdCallLibrary {
    fun ShellExecuteW(
        hwnd: Pointer?,
        lpOperation: WString?,
        lpFile: WString,
        lpParameters: WString?,
        lpDirectory: WString?,
        nShowCmd: Int
    ): Pointer?

    companion object {
        val INSTANCE: Shell32TouchApi by lazy {
            Native.load("shell32", Shell32TouchApi::class.java, W32APIOptions.UNICODE_OPTIONS)
        }
    }
}

internal object WindowsTouchSupport {
    private val isWindows: Boolean =
        System.getProperty("os.name").orEmpty().lowercase().contains("windows")

    private val hkeyCurrentUser: Pointer by lazy {
        Pointer.createConstant(0x80000001.toInt())
    }

    private val lastKeyboardLaunchMs = AtomicLong(0L)

    /**
     * Disables legacy Win32 WM_GESTURE interception on the Compose window and all its child
     * HWNDs (including Skiko's heavyweight AWT canvas), so Windows forwards immediate, smooth
     * touch-to-pointer drag events to Compose without pan-gesture lag or dropped swipes.
     */
    fun attach(window: ComposeWindow): () -> Unit {
        if (!isWindows) return {}

        fun applyAll() {
            configureWindowGestures(window)
        }

        applyAll()

        val windowAdapter = object : WindowAdapter() {
            override fun windowOpened(e: WindowEvent?) = applyAll()
            override fun windowActivated(e: WindowEvent?) = applyAll()
            override fun windowStateChanged(e: WindowEvent?) = applyAll()
        }

        val hierarchyListener = HierarchyListener { event ->
            if ((event.changeFlags and HierarchyEvent.DISPLAYABILITY_CHANGED.toLong()) != 0L) {
                applyAll()
            }
        }

        // Compose Desktop dialogs (RacePickerDialog, FormDialog, SpellCompendiumDialog, etc.)
        // create separate top-level AWT Windows/JDialogs. Listen globally so every popup window
        // also disables legacy Win32 WM_GESTURE panning interception as soon as it opens.
        val awtWindowListener = AWTEventListener { event ->
            val we = event as? WindowEvent ?: return@AWTEventListener
            if (we.id == WindowEvent.WINDOW_OPENED || we.id == WindowEvent.WINDOW_ACTIVATED) {
                we.window?.let { configureWindowGestures(it) }
            }
        }

        window.addWindowListener(windowAdapter)
        window.addWindowStateListener(windowAdapter)
        window.rootPane?.addHierarchyListener(hierarchyListener)
        runCatching {
            Toolkit.getDefaultToolkit().addAWTEventListener(awtWindowListener, AWTEvent.WINDOW_EVENT_MASK)
        }

        return {
            window.removeWindowListener(windowAdapter)
            window.removeWindowStateListener(windowAdapter)
            window.rootPane?.removeHierarchyListener(hierarchyListener)
            runCatching {
                Toolkit.getDefaultToolkit().removeAWTEventListener(awtWindowListener)
            }
        }
    }

    /**
     * Opens the Windows Touch Keyboard (TabTip.exe) when a text field gains focus or is tapped
     * on a touch-capable Windows device in tablet/slate mode or when Windows' desktop-mode
     * touch keyboard auto-invoke setting is enabled.
     */
    fun showTouchKeyboardIfNeeded() {
        if (!isWindows) return

        val now = System.currentTimeMillis()
        val prev = lastKeyboardLaunchMs.get()
        if (now - prev < 450L) return
        if (!lastKeyboardLaunchMs.compareAndSet(prev, now)) return

        Thread(
            {
                runCatching {
                    if (!shouldAutoInvokeTouchKeyboard()) return@runCatching
                    if (isTouchKeyboardVisible()) return@runCatching
                    launchTabTip()
                }
            },
            "win-touch-keyboard"
        ).apply {
            isDaemon = true
            start()
        }
    }

    private fun configureWindowGestures(window: Window) {
        runCatching {
            val rootHwnd = resolveHwnd(window) ?: return
            val user32 = User32TouchApi.INSTANCE
            val config = GestureConfig().apply {
                dwID = 0
                dwWant = 0
                dwBlock = GC_ALLGESTURES
                write()
            }
            val structSize = config.size()

            user32.SetGestureConfig(rootHwnd, 0, 1, config, structSize)
            user32.EnumChildWindows(
                rootHwnd,
                object : WinEnumProc {
                    override fun callback(hwnd: Pointer, lParam: Pointer?): Boolean {
                        user32.SetGestureConfig(hwnd, 0, 1, config, structSize)
                        return true
                    }
                },
                null
            )
        }
    }

    private fun shouldAutoInvokeTouchKeyboard(): Boolean {
        val user32 = User32TouchApi.INSTANCE
        val digitizer = user32.GetSystemMetrics(SM_DIGITIZER)
        val hasTouch = (digitizer and (NID_INTEGRATED_TOUCH or NID_EXTERNAL_TOUCH)) != 0
        val touchReady = (digitizer and NID_READY) != 0
        if (!hasTouch || !touchReady) return false

        // 0 means slate/tablet mode (no attached/active hardware keyboard on a convertible PC).
        val inSlateMode = user32.GetSystemMetrics(SM_CONVERTIBLESLATEMODE) == 0
        if (inSlateMode) return true

        // Respect Windows "Show touch keyboard when not in tablet mode" setting.
        return readTabletTipAutoInvokeSetting()
    }

    private fun readTabletTipAutoInvokeSetting(): Boolean = runCatching {
        val data = IntByReference(0)
        val size = IntByReference(Int.SIZE_BYTES)
        val result = Advapi32TouchApi.INSTANCE.RegGetValueW(
            hkeyCurrentUser,
            WString("Software\\Microsoft\\TabletTip\\1.7"),
            WString("EnableDesktopModeAutoInvoke"),
            RRF_RT_REG_DWORD,
            null,
            data,
            size
        )
        result == ERROR_SUCCESS && data.value == 1
    }.getOrDefault(false)

    private fun isTouchKeyboardVisible(): Boolean = runCatching {
        val user32 = User32TouchApi.INSTANCE

        val legacyTip = user32.FindWindowW(WString("IPTIP_Main_Window"), null)
        if (legacyTip != null && user32.IsWindowVisible(legacyTip)) {
            val style = user32.GetWindowLongW(legacyTip, GWL_STYLE)
            if ((style and WS_VISIBLE) != 0) return@runCatching true
        }

        val frameClass = WString("ApplicationFrameWindow")
        val coreClass = WString("Windows.UI.Core.CoreWindow")
        val inputTitle = WString("Microsoft Text Input Application")
        var parent: Pointer? = null
        while (true) {
            parent = user32.FindWindowExW(null, parent, frameClass, null)
            if (parent == null) break
            val coreWindow = user32.FindWindowExW(parent, null, coreClass, inputTitle)
            if (coreWindow != null && user32.IsWindowVisible(coreWindow)) {
                val style = user32.GetWindowLongW(coreWindow, GWL_STYLE)
                if ((style and WS_VISIBLE) != 0) return@runCatching true
            }
        }
        false
    }.getOrDefault(false)

    private fun launchTabTip() {
        val commonProgramFiles = System.getenv("CommonProgramFiles")
            ?.takeIf { it.isNotBlank() }
            ?: "C:\\Program Files\\Common Files"
        val candidates = listOf(
            File(commonProgramFiles, "Microsoft Shared\\ink\\TabTip.exe"),
            File("C:\\Program Files\\Common Files\\Microsoft Shared\\ink\\TabTip.exe")
        )
        val tabTip = candidates.firstOrNull { it.exists() } ?: return
        Shell32TouchApi.INSTANCE.ShellExecuteW(
            hwnd = null,
            lpOperation = WString("open"),
            lpFile = WString(tabTip.absolutePath),
            lpParameters = null,
            lpDirectory = null,
            nShowCmd = SW_SHOWNORMAL
        )
    }

    private fun resolveHwnd(window: Window): Pointer? {
        if (!window.isDisplayable) return null
        if (window is ComposeWindow) {
            val handle = runCatching { window.windowHandle }.getOrDefault(0L)
            if (handle != 0L) return Pointer(handle)
        }
        return runCatching { Native.getWindowPointer(window) }.getOrNull()
    }
}
