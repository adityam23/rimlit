package app.rimlit.ui.setup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.rimlit.MainViewModel
import app.rimlit.R
import app.rimlit.engine.PreviewTarget
import app.rimlit.engine.fadesFor
import app.rimlit.model.GlowSpec
import app.rimlit.permissions.OverlayFallback
import app.rimlit.permissions.PermissionStatus
import app.rimlit.permissions.canSendTest
import app.rimlit.ui.ScreenGlow
import app.rimlit.ui.components.NoteText
import kotlinx.coroutines.delay

internal enum class TestPlay {
    NOTIFICATION,

    ON_SCREEN,

    IN_WINDOW,
}

internal fun previewPlay(statuses: List<PermissionStatus>, overlayFallback: OverlayFallback?): TestPlay =
    if (overlayFallback == OverlayFallback.NO_OVERLAY || !SetupStep.ON_SCREEN.granted(statuses)) {
        TestPlay.IN_WINDOW
    } else {
        TestPlay.ON_SCREEN
    }

internal fun testPlay(
    statuses: List<PermissionStatus>,
    testPostable: Boolean,
    overlayFallback: OverlayFallback?,
): TestPlay {
    val preview = previewPlay(statuses, overlayFallback)
    return if (preview == TestPlay.ON_SCREEN && statuses.canSendTest(testPostable)) TestPlay.NOTIFICATION else preview
}

internal data class WindowPlay(val spec: GlowSpec, val count: Int)

@Stable
internal class GlowPlayer(private val viewModel: MainViewModel) {
    var inWindow: WindowPlay? by mutableStateOf(null)
        private set

    fun play(play: TestPlay, spec: GlowSpec) {
        when (play) {
            TestPlay.NOTIFICATION -> viewModel.sendTestNotification()
            TestPlay.ON_SCREEN -> viewModel.preview(PreviewTarget.ON_SCREEN, spec)
            TestPlay.IN_WINDOW -> inWindow = WindowPlay(spec, (inWindow?.count ?: 0) + 1)
        }
    }
}

@Composable
internal fun rememberGlowPlayer(viewModel: MainViewModel): GlowPlayer = remember(viewModel) { GlowPlayer(viewModel) }

internal fun LazyListScope.testItems(play: TestPlay, onTest: () -> Unit) {
    item(key = "test") {
        Button(onClick = onTest, modifier = Modifier.fillMaxWidth()) {
            Text(play.label())
        }
    }
    val note = when (play) {
        TestPlay.NOTIFICATION -> null
        TestPlay.ON_SCREEN -> R.string.setup_test_preview_note
        TestPlay.IN_WINDOW -> R.string.setup_test_window_note
    }
    if (note != null) {
        item(key = "test_note") {
            NoteText(stringResource(note))
        }
    }
}

@Composable
internal fun WindowTestGlow(player: GlowPlayer, durationMs: Long, modifier: Modifier = Modifier) {
    val shown = player.inWindow
    var glowing by remember { mutableStateOf(false) }
    LaunchedEffect(shown) {
        if (shown != null) {
            glowing = true
            delay(durationMs)
            glowing = false
        }
    }
    val fades = fadesFor(durationMs)
    AnimatedVisibility(
        visible = glowing,
        modifier = modifier,
        enter = fadeIn(tween(fades.inMs.toInt())),
        exit = fadeOut(tween(fades.outMs.toInt())),
    ) {
        if (shown != null) key(shown.count) { ScreenGlow(shown.spec, lockScreen = false) }
    }
}

@Composable
@ReadOnlyComposable
private fun TestPlay.label(): String = stringResource(
    when (this) {
        TestPlay.NOTIFICATION -> R.string.test_notification_button
        TestPlay.ON_SCREEN, TestPlay.IN_WINDOW -> R.string.setup_test_preview
    },
)
