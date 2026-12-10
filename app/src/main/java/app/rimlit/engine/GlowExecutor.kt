package app.rimlit.engine

import java.util.EnumMap

internal class GlowExecutor(private val driver: GlowDriver, private val report: (() -> GlowEvent?) -> Unit) {

    private val slots = EnumMap<Surface, SurfaceSlot>(Surface::class.java).apply {
        Surface.entries.forEach { put(it, SurfaceSlot()) }
    }
    private val timers = EnumMap<Timer, LatestHandle>(Timer::class.java).apply {
        Timer.entries.forEach { put(it, LatestHandle()) }
    }
    private val extraction = LatestHandle()

    fun execute(effect: GlowEffect, state: GlowState) {
        when (effect) {
            is GlowEffect.Open -> {
                val glow = checkNotNull(state.glow) { "Opens only for its glow" }
                slots.getValue(effect.surface).open { driver.open(effect.surface, effect.wakeScreen, glow.spec) }
            }

            is GlowEffect.Close -> slots.getValue(effect.surface).close()

            is GlowEffect.Arm -> timers.getValue(effect.timer).replace { claim ->
                driver.schedule(effect.delayMs) { report { GlowEvent.TimerFired(effect.timer).takeIf { claim() } } }
            }

            is GlowEffect.Disarm -> timers.getValue(effect.timer).cancel()

            is GlowEffect.ExtractPalette -> extraction.replace { claim ->
                driver.extract(effect.post, effect.autoColors) { colors ->
                    report { GlowEvent.PaletteExtracted(colors).takeIf { claim() } }
                }
            }

            GlowEffect.CancelExtraction -> extraction.cancel()

            GlowEffect.WakeScreenDenied -> driver.wakeScreenDenied()

            is GlowEffect.OpenNotification -> {
                val from = slots.getValue(effect.from).release()
                driver.openNotification(effect.post, checkNotNull(from) { "Opens only from a confirmed instance" })
            }

            is GlowEffect.CancelNotification -> driver.cancelNotification(effect.post)
        }
    }

    fun openRequested(surface: Surface, instance: SurfaceInstance) =
        requested(surface, instance, GlowEvent.OpenRequested(surface))

    fun dismissRequested(surface: Surface, instance: SurfaceInstance) =
        requested(surface, instance, GlowEvent.DismissRequested(surface))

    private fun requested(surface: Surface, instance: SurfaceInstance, request: GlowEvent) {
        val isCurrent = slots.getValue(surface).requested(instance) ?: return surfaceGone(surface, instance)
        report { request.takeIf { isCurrent() } }
    }

    fun surfaceOpened(surface: Surface, instance: SurfaceInstance) {
        val isCurrent = slots.getValue(surface).opened(instance) ?: return
        report { GlowEvent.SurfaceOpened(surface).takeIf { isCurrent() } }
    }

    fun surfaceGone(surface: Surface, instance: SurfaceInstance?) {
        val isCurrent = slots.getValue(surface).gone(instance)
        instance?.close()
        isCurrent ?: return
        report { GlowEvent.SurfaceGone(surface).takeIf { isCurrent() } }
    }
}
