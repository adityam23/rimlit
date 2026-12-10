package app.rimlit.model

import org.junit.After
import org.junit.Test
import java.util.Locale
import kotlin.test.assertEquals

class AppNamesTest {

    private val original = Locale.getDefault()

    @After
    fun restoreLocale() = Locale.setDefault(original)

    @Test
    fun nameKeyIsTheSameWhateverThePhonesLanguage() {
        Locale.setDefault(Locale.forLanguageTag("tr"))
        assertEquals("instagram", appNameKey("INSTAGRAM"))
    }
}
