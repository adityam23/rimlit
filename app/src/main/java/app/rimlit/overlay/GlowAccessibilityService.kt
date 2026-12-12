package app.rimlit.overlay

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import app.rimlit.engine.GlowEvent
import app.rimlit.engine.Surface
import app.rimlit.glowCoordinator

class GlowAccessibilityService : AccessibilityService() {

    private val glowOverlay by lazy { EdgeOverlayController(this, Surface.ACCESSIBILITY_OVERLAY) }

    override fun onServiceConnected() {
        super.onServiceConnected()
        connected = this
        glowCoordinator.send(GlowEvent.AccessibilityChanged(available = true))
    }

    override fun onUnbind(intent: Intent?): Boolean {
        disconnect()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        disconnect()
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    private fun disconnect() {
        if (connected !== this) return
        connected = null
        glowOverlay.release()
        glowCoordinator.send(GlowEvent.AccessibilityChanged(available = false))
    }

    companion object {
        private var connected: GlowAccessibilityService? = null

        val overlay: EdgeOverlayController?
            get() = connected?.glowOverlay
    }
}
