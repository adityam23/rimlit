package app.rimlit.ui.glow

internal class BuildCache<K : Any, V : Any>(private val build: (K) -> V) {
    private var key: K? = null
    private var value: V? = null

    fun get(key: K): V = value?.takeIf { this.key == key } ?: build(key).also {
        this.key = key
        value = it
    }
}
