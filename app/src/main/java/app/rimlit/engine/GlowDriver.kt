package app.rimlit.engine

import app.rimlit.model.AutoColors
import app.rimlit.model.GlowSpec

interface GlowDriver {
    fun environment(): Environment

    fun open(surface: Surface, wakeScreen: Boolean, spec: GlowSpec): Cancellable

    fun schedule(delayMs: Long, action: () -> Unit): Cancellable

    fun extract(post: Post, autoColors: AutoColors, deliver: (List<Int>) -> Unit): Cancellable

    fun wakeScreenDenied()

    fun openNotification(post: Post, from: SurfaceInstance)

    fun cancelNotification(post: Post)
}

fun interface Cancellable {
    fun cancel()
}

interface SurfaceInstance {
    fun close()

    fun runUnlocked(action: () -> Unit)
}
