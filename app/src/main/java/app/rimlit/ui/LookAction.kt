package app.rimlit.ui

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

internal sealed interface LookAction {
    val lookId: String

    data class Rename(override val lookId: String) : LookAction

    data class Delete(override val lookId: String) : LookAction

    companion object {
        private const val RENAME = "rename"
        private const val DELETE = "delete"

        val Saver: Saver<LookAction?, Any> = listSaver<LookAction?, String>(
            save = { action ->
                when (action) {
                    null -> emptyList()
                    is Rename -> listOf(RENAME, action.lookId)
                    is Delete -> listOf(DELETE, action.lookId)
                }
            },
            restore = ::restore,
        )

        private fun restore(saved: List<String>): LookAction? {
            if (saved.size != 2) return null
            val (kind, id) = saved
            return when (kind) {
                RENAME -> Rename(id)
                DELETE -> Delete(id)
                else -> null
            }
        }
    }
}
