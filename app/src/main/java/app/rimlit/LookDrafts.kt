package app.rimlit

import android.net.Uri
import app.rimlit.data.LookLibrary
import app.rimlit.model.Look
import app.rimlit.model.LookSave
import app.rimlit.model.UseFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class LookDrafts internal constructor(private val library: LookLibrary, private val scope: CoroutineScope) {

    fun importImages(uris: List<Uri>, room: Int, onDone: (ids: List<String>, rejected: Int) -> Unit) {
        scope.launch {
            val ids = library.importDraftImages(uris, room)
            onDone(ids, uris.size - ids.size)
        }
    }

    fun save(look: Look, useFor: UseFor, isNew: Boolean, onDone: (LookSave) -> Unit) {
        scope.launch { onDone(library.saveLook(look, useFor, isNew)) }
    }
}
