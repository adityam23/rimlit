package app.rimlit.engine

internal class LatestHandle {

    private var handle: Cancellable? = null

    fun replace(start: (claim: () -> Boolean) -> Cancellable) {
        cancel()
        lateinit var started: Cancellable
        started = start { (handle === started).also { if (it) handle = null } }
        handle = started
    }

    fun cancel() {
        handle?.cancel()
        handle = null
    }
}
