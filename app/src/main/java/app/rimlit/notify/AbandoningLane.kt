package app.rimlit.notify

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withTimeoutOrNull

class AbandoningLane(private val dispatcher: CoroutineDispatcher, private val timeoutMs: Long) {

    private val scope = CoroutineScope(SupervisorJob())

    @Volatile
    private var lane = dispatcher.limitedParallelism(1)

    suspend fun <T> load(block: () -> T): T? {
        val current = lane
        val load = scope.async(current) { runInterruptible { block() } }
        try {
            val finished = withTimeoutOrNull(timeoutMs) { load.join() } != null
            if (!finished) {
                if (lane === current) lane = dispatcher.limitedParallelism(1)
                return null
            }
            return load.await()
        } finally {
            load.cancel()
        }
    }
}
