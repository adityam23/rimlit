package app.rimlit.engine

import android.app.NotificationManager
import app.rimlit.model.AutoColorSource
import app.rimlit.model.AutoColors
import app.rimlit.model.ColorMode
import app.rimlit.model.GlowSettings
import app.rimlit.model.Look
import app.rimlit.model.QuietHours
import app.rimlit.model.QuietScope
import app.rimlit.model.Rule

internal object Fixtures {

    const val OTHER_APP = "com.example.chat"
    const val OWN_APP = "app.rimlit"

    fun post(
        key: String,
        fullScreenIntent: Boolean = false,
        updatesSilently: Boolean = false,
        importance: Int? = NotificationManager.IMPORTANCE_DEFAULT,
        ongoing: Boolean = fullScreenIntent,
        own: Boolean = false,
        test: Boolean = false,
        hiddenOnLockScreen: Boolean = false,
    ) = Post(
        key = key,
        packageName = if (own) OWN_APP else OTHER_APP,
        isOwn = own,
        isTest = test,
        hasFullScreenIntent = fullScreenIntent,
        isOngoing = ongoing,
        group = GroupRole.NONE,
        groupAlert = GroupAlert.ALL,
        updatesSilently = updatesSilently,
        importance = importance,
        passesDnd = true,
        hiddenOnLockScreen = hiddenOnLockScreen,
    )

    val AUTO = GlowSettings(
        enabled = true,
        looks = listOf(Look(autoColors = AutoColors(AutoColorSource.NOTIFICATION_IMAGE, count = 2))),
    )

    fun GlowSettings.withDefaultLook(edit: (Look) -> Look) = updateLook(defaultLookId, edit)

    fun GlowSettings.custom() = withDefaultLook { it.copy(colorMode = ColorMode.CUSTOM) }

    val CUSTOM = AUTO.custom().copy(durationMs = GlowSettings.Ranges.durationMs.first)

    val NORMAL = CUSTOM.copy(durationMs = GlowSettings().durationMs)

    val CHAT_LOOK = Look(id = "chat", name = "Chat", autoColors = AutoColors(AutoColorSource.APP_ICON, count = 3))

    val RULED = AUTO.copy(looks = AUTO.looks + CHAT_LOOK, appRules = mapOf(OTHER_APP to Rule(CHAT_LOOK.id)))

    const val DAYTIME = 12 * 60
    const val NIGHT = 23 * 60

    fun quiet(scope: QuietScope) = AUTO.copy(quietHours = QuietHours(enabled = true, scope = scope))

    val SETTINGS = listOf(
        AUTO,
        AUTO.withDefaultLook { it.copy(autoColors = AutoColors(AutoColorSource.APP_ICON, count = 1)) },
        CUSTOM,
        RULED,
        AUTO.copy(enabled = false),
        AUTO.copy(showWhenScreenOff = false),
        AUTO.copy(showOnLockScreen = false),
        AUTO.copy(showWhenUnlocked = false),
        AUTO.copy(openOnDoubleTap = false),
        AUTO.copy(swipeClears = true),
        quiet(QuietScope.ALL),
        quiet(QuietScope.SCREEN_OFF),
    )

    val POSTS = listOf(
        post("a"),
        post("a", fullScreenIntent = true),
        post("a", updatesSilently = true),
        post("a", fullScreenIntent = true, updatesSilently = true),
        post("a", importance = NotificationManager.IMPORTANCE_LOW),
        post("a", ongoing = true),
        post("a", own = true),
        post("b"),
        post("b", fullScreenIntent = true),
        post("b", fullScreenIntent = true, ongoing = false),
        post("b", fullScreenIntent = true, ongoing = false, own = true),
        post("b", updatesSilently = true),
        post("b", own = true, test = true),
        post("b", hiddenOnLockScreen = true),
    )

    val EXTRACTED = listOf(0xFF336699.toInt())

    val PREVIEW_SPEC = CUSTOM.previewSpec()

    val ENVIRONMENTS = listOf(true, false).flatMap { screenOn ->
        listOf(true, false).flatMap { locked ->
            listOf(true, false).flatMap { granted ->
                listOf(DAYTIME, NIGHT).map { minute -> Environment(screenOn, locked, granted, minute) }
            }
        }
    }

    val UNLOCKED = Environment(screenOn = true, locked = false, canWakeScreen = true, minuteOfDay = DAYTIME)
    val LOCK_SCREEN = Environment(screenOn = true, locked = true, canWakeScreen = true, minuteOfDay = DAYTIME)
    val SCREEN_OFF = Environment(screenOn = false, locked = true, canWakeScreen = true, minuteOfDay = DAYTIME)

    fun initial(settings: GlowSettings = AUTO, environment: Environment = UNLOCKED, accessibility: Boolean = false) =
        GlowState(settings = settings, environment = environment, accessibilityOverlay = accessibility)
}
