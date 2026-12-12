package app.rimlit.engine

import app.rimlit.model.GlowSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GlowCoordinator(driver: (GlowCoordinator) -> GlowDriver) {

    private val driver = driver(this)
    private val executor = GlowExecutor(this.driver) { take -> enqueue(Input.Report(take)) }

    private val machine = MutableStateFlow<GlowState?>(null)

    val state: StateFlow<GlowState?> = machine.asStateFlow()

    private val queue = ArrayDeque<Input>()
    private var draining = false

    fun settingsChanged(settings: GlowSettings) {
        if (machine.value == null) {
            machine.value = GlowState(settings, driver.environment(), accessibilityOverlay = false)
            drain()
        } else {
            enqueue(Input.Event(GlowEvent.SettingsChanged(settings)))
        }
    }

    fun send(event: GlowEvent.External) = enqueue(Input.Event(event))

    fun environmentChanged() = enqueue(Input.Sample)

    fun surfaceOpened(surface: Surface, instance: SurfaceInstance) = executor.surfaceOpened(surface, instance)

    fun surfaceGone(surface: Surface, instance: SurfaceInstance?) = executor.surfaceGone(surface, instance)

    fun openRequested(surface: Surface, instance: SurfaceInstance) = executor.openRequested(surface, instance)

    fun dismissRequested(surface: Surface, instance: SurfaceInstance) = executor.dismissRequested(surface, instance)

    private fun enqueue(input: Input) {
        queue.addLast(input)
        drain()
    }

    private fun drain() {
        if (draining || machine.value == null) return
        draining = true
        try {
            while (queue.isNotEmpty()) dispatch(queue.removeFirst())
        } finally {
            draining = false
        }
    }

    private fun dispatch(input: Input) {
        val event = when (input) {
            Input.Sample -> null
            is Input.Event -> input.event
            is Input.Report -> input.take() ?: return
        }
        if (event == null || event.routes) {
            val environment = driver.environment()
            if (environment != checkNotNull(machine.value).environment) step(GlowEvent.EnvironmentChanged(environment))
        }
        event?.let(::step)
    }

    private val GlowEvent.routes: Boolean
        get() = this is GlowEvent.Posted || this is GlowEvent.Preview || this is GlowEvent.PaletteExtracted

    private fun step(event: GlowEvent) {
        val next = checkNotNull(machine.value).on(event)
        machine.value = next.state
        next.effects.forEach { executor.execute(it, next.state) }
    }

    private sealed interface Input {
        data object Sample : Input

        data class Event(val event: GlowEvent) : Input

        class Report(val take: () -> GlowEvent?) : Input
    }
}
