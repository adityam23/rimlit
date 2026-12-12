package app.rimlit.ui

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope

internal fun <T, S : Any> Saver<T, S>.roundTrip(value: T): T? =
    with(this) { SaverScope { true }.save(value) }?.let(::restore)
