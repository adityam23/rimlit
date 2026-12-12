package app.rimlit

internal class PendingUnlockActions(private val limit: Int = DEFAULT_LIMIT) {

    private val actions = LinkedHashMap<String, () -> Unit>()

    fun add(id: String, action: () -> Unit) {
        if (actions.size >= limit) {
            val oldest = actions.iterator()
            if (oldest.hasNext()) {
                oldest.next()
                oldest.remove()
            }
        }
        actions[id] = action
    }

    fun take(id: String): (() -> Unit)? = actions.remove(id)

    private companion object {
        const val DEFAULT_LIMIT = 4
    }
}
