package app.rimlit

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rimlit.engine.Surface
import app.rimlit.engine.SurfaceInstance
import app.rimlit.engine.opensOnRequest
import app.rimlit.ui.glow.GlowHost
import app.rimlit.ui.glow.drawIntoCutout

class LockScreenGlowActivity :
    ComponentActivity(),
    SurfaceInstance {

    private var handedOver = false

    private var dismissing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        window.attributes = window.attributes.apply { drawIntoCutout() }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }

        setContent {
            val state = glowCoordinator.state.collectAsStateWithLifecycle()
            val opens by remember { derivedStateOf { state.value?.opensOnRequest(Surface.LOCK_SCREEN) != null } }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .pointerInput(opens) {
                        if (opens) {
                            detectTapGestures(
                                onPress = { if (!tryAwaitRelease()) gone() },
                                onDoubleTap = { openRequested() },
                                onTap = { gone() },
                            )
                        } else {
                            awaitEachGesture {
                                awaitFirstDown()
                                gone()
                            }
                        }
                    },
            ) {
                GlowHost(glowCoordinator.state, Surface.LOCK_SCREEN, Modifier.fillMaxSize())
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (!handedOver) glowCoordinator.surfaceOpened(Surface.LOCK_SCREEN, this)
    }

    override fun onStop() {
        super.onStop()
        if (!dismissing) gone()
    }

    override fun close() {
        if (!isFinishing) finish()
    }

    override fun runUnlocked(action: () -> Unit) {
        handedOver = true
        dismissing = true
        dismissKeyguard { unlocked ->
            dismissing = false
            if (unlocked) action()
            close()
        }
    }

    private fun gone() = glowCoordinator.surfaceGone(Surface.LOCK_SCREEN, this)

    private fun openRequested() = glowCoordinator.openRequested(Surface.LOCK_SCREEN, this)

    companion object {
        fun newIntent(context: Context): Intent = context.uniqueTaskIntent(LockScreenGlowActivity::class.java)
    }
}
