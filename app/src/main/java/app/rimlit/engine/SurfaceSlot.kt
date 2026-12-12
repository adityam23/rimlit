package app.rimlit.engine

internal class SurfaceSlot {

    private var generation = 0

    private var requested = false

    var instance: SurfaceInstance? = null
        private set

    private var withdraw: Cancellable? = null

    fun open(request: () -> Cancellable) {
        generation++
        requested = true
        instance = null
        withdraw = request()
    }

    fun close() {
        release()?.close()
    }

    fun release(): SurfaceInstance? {
        generation++
        requested = false
        withdraw?.cancel()
        withdraw = null
        return instance.also { instance = null }
    }

    fun opened(opening: SurfaceInstance): (() -> Boolean)? {
        if (!requested) {
            opening.close()
            return null
        }
        val confirmed = instance != null
        instance = opening
        return if (confirmed) null else current()
    }

    fun gone(gone: SurfaceInstance?): (() -> Boolean)? {
        if (!requested || instance !== gone) return null
        requested = false
        instance = null
        return current()
    }

    fun requested(asking: SurfaceInstance): (() -> Boolean)? {
        if (!requested || instance !== asking) return null
        val isCurrent = current()
        return { isCurrent() && instance === asking }
    }

    private fun current(): () -> Boolean {
        val reported = generation
        return { generation == reported }
    }
}
