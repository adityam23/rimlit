package app.rimlit.ui.glow

import kotlin.test.assertEquals

internal val SCREEN_EDGE = RoundRect(0f, 0f, 1080f, 1920f, floatArrayOf(100f, 100f, 60f, 60f))

internal fun assertPoint(expected: FloatArray, actual: FloatArray, message: String) {
    for (i in expected.indices) assertEquals(expected[i], actual[i], 1e-3f, "$message [$i]")
}
