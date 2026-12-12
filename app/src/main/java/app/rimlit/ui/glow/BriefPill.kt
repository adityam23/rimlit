package app.rimlit.ui.glow

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Process
import android.os.UserHandle
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.rimlit.GlowListenerService
import app.rimlit.R
import app.rimlit.data.appIcon
import app.rimlit.engine.GlowState
import app.rimlit.engine.PillApp
import app.rimlit.engine.Surface
import app.rimlit.engine.opensOnRequest
import app.rimlit.launcherApps
import app.rimlit.model.GlowSettings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import kotlin.math.abs

private val SWIPE_DISMISS_DISTANCE = 24.dp

@Composable
internal fun BriefPillHost(
    state: StateFlow<GlowState?>,
    surface: Surface,
    placement: PillPlacement?,
    metrics: PillMetrics,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    loadDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    val frame by rememberSurfaceState(state, surface, FRAME)
    val opens by rememberSurfaceState(state, surface, OPENS)
    val shown = frame ?: return
    val app = shown.pill ?: return
    placement ?: return
    val context = LocalContext.current
    val loaded by produceState<Pair<PillApp, AppLabel>?>(null, app) {
        val listener = GlowListenerService.connected
        value = app to withContext(loadDispatcher) {
            val user = (app as? PillApp.Notifying)?.let { listener?.posted(it.key)?.user }
            AppLabel.load(context, app, user, metrics.icon.toInt())
        }
    }
    val label = loaded?.takeIf { it.first == app }?.second ?: return
    val alpha by rememberFrameAlpha(shown)
    val open by rememberUpdatedState(onOpen)
    val dismiss by rememberUpdatedState(onDismiss)
    val openAction = stringResource(R.string.pill_action_open)
    val description = if (opens) stringResource(R.string.pill_open_app, label.name) else label.name
    val actions = listOfNotNull(
        CustomAccessibilityAction(openAction) { handled(open) }.takeIf { opens },
        CustomAccessibilityAction(stringResource(R.string.pill_action_dismiss)) { handled(dismiss) },
    )
    BriefPill(
        label = label,
        placement = placement,
        metrics = metrics,
        modifier = modifier
            .graphicsLayer { this.alpha = alpha }
            .clearAndSetSemantics {
                contentDescription = description
                customActions = actions
                if (opens) onClick(label = openAction) { handled(open) }
            }
            .pointerInput(opens) { if (opens) detectTapGestures(onDoubleTap = { open() }) }
            .pointerInput(Unit) {
                val distance = SWIPE_DISMISS_DISTANCE.toPx()
                var travel = Offset.Zero
                detectDragGestures(
                    onDragStart = { travel = Offset.Zero },
                    onDragEnd = { if (travel.y < -distance || abs(travel.x) > distance) dismiss() },
                ) { change, drag ->
                    change.consume()
                    travel += drag
                }
            },
    )
}

private val OPENS = { state: GlowState?, surface: Surface -> state?.opensOnRequest(surface) != null }

@Composable
internal fun PreviewPill(
    settings: GlowSettings,
    modifier: Modifier = Modifier,
    loadDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val pxPerDp = LocalDensity.current.density
    val metrics = remember(pxPerDp) { PillMetrics.at(pxPerDp) }
    val label by produceState<AppLabel?>(null, metrics) {
        value = withContext(loadDispatcher) { AppLabel.load(context, PillApp.Rimlit, null, metrics.icon.toInt()) }
    }
    val shown = label ?: return
    val placement = view.pillPlacement(settings, metrics)
    Box(modifier.fillMaxSize()) {
        BriefPill(
            label = shown,
            placement = placement,
            metrics = metrics,
            modifier = Modifier
                .align(if (placement.centred) Alignment.TopCenter else AbsoluteAlignment.TopLeft)
                .absoluteOffset { IntOffset(placement.x, placement.y) },
        )
    }
}

@Composable
private fun BriefPill(label: AppLabel, placement: PillPlacement, metrics: PillMetrics, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
                .height(placement.height.px)
                .widthIn(max = placement.maxWidth.px)
                .background(Color.Black, CircleShape),
        ) {
            Spacer(Modifier.width(metrics.startPadding.px))
            label.icon?.let { Image(it, contentDescription = null, modifier = Modifier.size(metrics.icon.px)) }
                ?: Spacer(Modifier.size(metrics.icon.px))
            Spacer(Modifier.width(placement.gap.px))
            Text(
                text = label.name,
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(metrics.endPadding.px))
        }
    }
}

private fun handled(action: () -> Unit): Boolean {
    action()
    return true
}

private val Number.px: Dp
    @Composable @ReadOnlyComposable
    get() = with(LocalDensity.current) { toFloat().toDp() }

private fun PillApp.packageName(context: Context): String = when (this) {
    is PillApp.Notifying -> packageName
    PillApp.Rimlit -> context.packageName
}

private data class AppLabel(val name: String, val icon: ImageBitmap?) {
    companion object {
        private const val TAG = "BriefPill"

        fun load(context: Context, app: PillApp, user: UserHandle?, iconPx: Int): AppLabel {
            val packageName = app.packageName(context)
            val pm = context.packageManager
            val owner = user ?: Process.myUserHandle()
            val info = applicationInfo(context, packageName, owner) ?: return AppLabel(packageName, icon = null)
            val name = pm.getUserBadgedLabel(pm.getApplicationLabel(info), owner).toString()
            return AppLabel(name, pm.appIcon(info, owner, iconPx)?.asImageBitmap())
        }

        private fun applicationInfo(context: Context, packageName: String, user: UserHandle): ApplicationInfo? = try {
            if (user == Process.myUserHandle()) {
                context.packageManager.getApplicationInfo(packageName, 0)
            } else {
                context.launcherApps?.getApplicationInfo(packageName, 0, user)
            }
        } catch (e: PackageManager.NameNotFoundException) {
            Log.i(TAG, "Can't see $packageName in $user; the pill names its package", e)
            null
        } catch (e: SecurityException) {
            Log.w(TAG, "Not allowed to look up $packageName in $user; the pill names its package", e)
            null
        }
    }
}
