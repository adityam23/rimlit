package app.rimlit.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import app.rimlit.UnlockActivity
import app.rimlit.engine.GlowCoordinator
import app.rimlit.engine.Surface
import app.rimlit.engine.SurfaceInstance
import app.rimlit.glowCoordinator
import app.rimlit.isKeyguardLocked
import app.rimlit.ui.glow.BriefPillHost
import app.rimlit.ui.glow.GlowHost
import app.rimlit.ui.glow.PillMetrics
import app.rimlit.ui.glow.PillPlacement
import app.rimlit.ui.glow.drawIntoCutout
import app.rimlit.ui.glow.pillPlacement

class EdgeOverlayController(private val context: Context, private val surface: Surface) {

    private val windowType = when (surface) {
        Surface.APP_OVERLAY -> WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        Surface.ACCESSIBILITY_OVERLAY -> WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        Surface.LOCK_SCREEN -> throw IllegalArgumentException("The lock screen is an activity, not an overlay")
    }

    private val windowManager = context.getSystemService(WindowManager::class.java)

    private val coordinator: GlowCoordinator get() = context.glowCoordinator

    private var window: Overlay? = null

    fun open(): SurfaceInstance? {
        window?.close()
        val created = Overlay()
        if (!created.edge.add(edgeParams())) return null
        window = created
        created.addPill()
        return created
    }

    fun release() {
        window?.let { coordinator.surfaceGone(surface, it) }
    }

    private fun edgeParams() = layoutParams(
        size = WindowManager.LayoutParams.MATCH_PARENT,
        flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
    )

    @SuppressLint("RtlHardcoded")
    private fun pillParams(placement: PillPlacement?) = layoutParams(
        size = WindowManager.LayoutParams.WRAP_CONTENT,
        flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
    ).apply {
        gravity = Gravity.TOP or if (placement?.centred == true) Gravity.CENTER_HORIZONTAL else Gravity.LEFT
        x = placement?.x ?: 0
        y = placement?.y ?: 0
    }

    private fun layoutParams(size: Int, flags: Int) = WindowManager.LayoutParams(
        size,
        size,
        windowType,
        flags or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        drawIntoCutout()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) fitInsetsTypes = 0
    }

    private inner class Overlay : SurfaceInstance {
        private val metrics = PillMetrics.at(context.resources.displayMetrics.density)

        private var placement by mutableStateOf<PillPlacement?>(null)

        val edge = OverlayWindow { GlowHost(coordinator.state, surface, Modifier.fillMaxSize()) }

        private val pill = OverlayWindow {
            BriefPillHost(
                state = coordinator.state,
                surface = surface,
                placement = placement,
                metrics = metrics,
                onOpen = { coordinator.openRequested(surface, this@Overlay) },
                onDismiss = { coordinator.dismissRequested(surface, this@Overlay) },
            )
        }

        fun addPill() {
            if (!pill.add(pillParams(placement))) return
            edge.view.addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ -> place(view) }
        }

        private fun place(edgeView: View) {
            val next = edgeView.pillPlacement(coordinator.state.value?.settings, metrics)
            if (next == placement || window !== this) return
            placement = next
            runCatching { windowManager.updateViewLayout(pill.view, pillParams(next)) }
                .onFailure { Log.w(TAG, "Failed to move the pill", it) }
        }

        override fun close() {
            if (window !== this) return
            window = null
            pill.remove()
            edge.remove()
        }

        override fun runUnlocked(action: () -> Unit) {
            if (context.isKeyguardLocked) {
                UnlockActivity.runUnlocked(context, action)
            } else {
                action()
            }
            close()
        }
    }

    private inner class OverlayWindow(content: @Composable () -> Unit) {
        private val owner = OverlayLifecycleOwner()
        private var added = false

        val view = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool)
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent(content)
        }

        fun add(params: WindowManager.LayoutParams): Boolean {
            runCatching { windowManager.addView(view, params) }.onFailure {
                Log.w(TAG, "Failed to add overlay (permission revoked?)", it)
                return false
            }
            added = true
            owner.lifecycle.currentState = Lifecycle.State.RESUMED
            return true
        }

        fun remove() {
            if (!added) return
            added = false
            owner.lifecycle.currentState = Lifecycle.State.DESTROYED
            runCatching { windowManager.removeView(view) }
                .onFailure { Log.w(TAG, "Failed to remove overlay", it) }
        }
    }

    private companion object {
        const val TAG = "EdgeOverlayController"
    }
}

private class OverlayLifecycleOwner : SavedStateRegistryOwner {

    override val lifecycle = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    init {
        savedStateRegistryController.performRestore(null as Bundle?)
    }
}
