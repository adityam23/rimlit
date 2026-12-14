package app.rimlit.ui.glow.particles

import app.rimlit.engine.fadesFor
import app.rimlit.ui.glow.MILLIS_PER_SECOND
import app.rimlit.ui.glow.wrap
import kotlin.math.min

internal class ParticleTimeline(holdMs: Long, private val preview: Boolean) {

    private val fades = fadesFor(holdMs)
    private val fadeInSeconds = fades.inMs / MILLIS_PER_SECOND
    private val fadeOutSeconds = fades.outMs / MILLIS_PER_SECOND

    val spawnEnd: Float = fadeInSeconds + holdMs / MILLIS_PER_SECOND

    val cycle: Float = spawnEnd + fadeOutSeconds

    fun local(t: Float): Float = t.wrap(cycle)

    fun opacity(t: Float): Float = if (preview || t >= cycle) envelope(local(t)) else 1f

    private fun envelope(local: Float): Float {
        val fadingIn = local / fadeInSeconds
        val fadingOut = (cycle - local) / fadeOutSeconds
        return min(fadingIn, fadingOut).coerceIn(0f, 1f)
    }
}
