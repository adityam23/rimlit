package app.rimlit.model

import app.rimlit.model.GlowSettings.Ranges

fun GlowSettings.canName(name: String, exceptId: String? = null): Boolean =
    isValidLookName(name) && looks.none { it.id != exceptId && lookNameKey(it.name) == lookNameKey(name) }

fun GlowSettings.numberedName(name: String, exceptId: String? = null): String? =
    numberedNames(name).take(MAX_LOOKS + 1).firstOrNull { canName(it, exceptId) }

fun GlowSettings.freshName(base: String, exceptId: String? = null): String = numberedOrAsIs(fitLookName(base), exceptId)

fun GlowSettings.freshNameOrNull(base: String): String? =
    fitLookName(base).takeIf(::isValidLookName)?.let { numberedOrAsIs(it) }

private fun GlowSettings.numberedOrAsIs(fitted: String, exceptId: String? = null): String =
    numberedName(fitted, exceptId) ?: fitted

private fun numberedNames(name: String): Sequence<String> =
    sequenceOf(name) + generateSequence(2) { it + 1 }.map { number ->
        val suffix = " ($number)"
        fitLookName(name, Ranges.lookNameLength.last - suffix.length) + suffix
    }
