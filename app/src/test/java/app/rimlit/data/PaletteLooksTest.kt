package app.rimlit.data

import app.rimlit.model.ColorMode
import app.rimlit.model.GlowPalette
import app.rimlit.model.GlowSettings
import app.rimlit.model.GlowStyle
import app.rimlit.model.Look
import app.rimlit.model.MAX_LOOKS
import app.rimlit.model.ParticlePreset
import app.rimlit.model.bluePalette
import app.rimlit.model.greenPalette
import app.rimlit.model.redPalette
import app.rimlit.model.settingsWithLooks
import org.junit.Test
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNull
import kotlin.test.assertSame

/** Older per-app palettes become looks: one per app while they fit, then shared by palette, then the default. */
class PaletteLooksTest {


    /** Settings holding the default look and enough others to leave [room] free. */
    private fun withRoom(room: Int) = settingsWithLooks(MAX_LOOKS - room)

    /** Packages `p0`, `p1`… labelled `App 00`, `App 01`… so they sort by number. */
    private val names = FakePaletteLookNames((0..30).associate { "p$it" to "App %02d".format(it) })

    private fun migrated(room: Int, palettes: Map<String, GlowPalette.Colors>, names: PaletteLookNames) =
        withRoom(room).withPaletteLooks(palettes, names)

    private fun GlowSettings.lookNameOf(packageName: String) = appLook(packageName)?.name

    private fun GlowSettings.lookNamesOf(vararg packageNames: String) = packageNames.associateWith { lookNameOf(it) }

    @Test
    fun eachAppGetsALookWhenTheyFit() {
        val migrated = migrated(2, mapOf("p0" to redPalette, "p1" to redPalette), names)
        assertEquals(
            mapOf("p0" to "App 00 colors", "p1" to "App 01 colors"),
            migrated.lookNamesOf("p0", "p1"),
            "same colours, still its own look",
        )
        val look = migrated.look("colours:p0")!!
        assertEquals(ColorMode.CUSTOM, look.colorMode)
        assertEquals(redPalette, look.customColors)
    }

    @Test
    fun pastTheLimitTheAppsLastByNameShareOneLookPerPalette() {
        // Five apps, three free looks: the first two get their own, and the rest share one per palette they need.
        val palettes =
            mapOf("p0" to redPalette, "p1" to bluePalette, "p2" to bluePalette, "p3" to greenPalette, "p4" to greenPalette)
        val migrated = migrated(3, palettes, names)
        assertEquals(MAX_LOOKS, migrated.looks.size)
        val shared = mapOf(
            "p0" to "App 00 colors",
            "p1" to "App 01 colors",
            "p2" to "App 01 colors",
            "p3" to "App 03 + 1 colors",
            "p4" to "App 03 + 1 colors",
        )
        assertEquals(
            shared,
            migrated.lookNamesOf("p0", "p1", "p2", "p3", "p4"),
            "p2 joins the own look already in its colours",
        )
    }

    @Test
    fun appsThatCantEvenShareKeepTheDefaultLook() {
        val migrated = migrated(1, mapOf("p0" to redPalette, "p1" to bluePalette, "p2" to bluePalette), names)
        assertEquals("App 00 colors", migrated.lookNameOf("p0"))
        assertNull(migrated.appRules["p1"])
        assertNull(migrated.appRules["p2"])
        assertEquals(MAX_LOOKS, migrated.looks.size)
    }

    @Test
    fun aTakenNameIsNumbered() {
        val settings = GlowSettings(looks = listOf(Look(), Look(id = "x", name = "App 00 colors")))
        assertEquals("App 00 colors (2)", settings.withPaletteLooks(mapOf("p0" to redPalette), names).lookNameOf("p0"))
    }

    @Test
    fun appsSortByNameRegardlessOfCaseThenByPackage() {
        val names = FakePaletteLookNames(mapOf("b" to "zed", "a" to "Zed", "c" to "apple"))
        val migrated = migrated(3, mapOf("a" to redPalette, "b" to bluePalette, "c" to greenPalette), names)
        // Added in that order, so the second "zed" (names clash regardless of case) is the one numbered.
        assertEquals(listOf("apple colors", "Zed colors", "zed colors (2)"), migrated.looks.drop(MAX_LOOKS - 3).map { it.name })
        assertEquals("zed colors (2)", migrated.lookNameOf("b"))
    }

    @Test
    fun anAppWhoseLookIdIsTakenKeepsTheDefaultLook() {
        val settings = GlowSettings(looks = listOf(Look(), Look(id = "colours:p0", name = "Mine")))
        val migrated = settings.withPaletteLooks(mapOf("p0" to redPalette), names)
        assertNull(migrated.appRules["p0"])
        assertEquals("Mine", migrated.look("colours:p0")?.name, "the user's look is untouched")
    }

    @Test
    fun aLookCopiesTheDefaultLookParticlesAndAll() {
        val hearts = Look(style = GlowStyle.BLADE, particles = ParticlePreset.HEARTS.spec)
        val migrated = GlowSettings(looks = listOf(hearts)).withPaletteLooks(mapOf("p0" to redPalette), names)
        assertEquals(
            hearts.copy(id = "colours:p0", name = "App 00 colors", colorMode = ColorMode.CUSTOM, customColors = redPalette),
            migrated.appLook("p0"),
        )
    }

    @Test
    fun aLabelThatCantNameALookNamesItByThePackageName() {
        val names = FakePaletteLookNames(mapOf("p0" to "X\uD800", "p1" to "Fine", "p2" to "\uDC00Y"))
        val migrated = migrated(2, mapOf("p0" to redPalette, "p1" to bluePalette, "p2" to bluePalette), names)
        assertEquals("p0 colors", migrated.lookNameOf("p0"), "an unpaired surrogate: its colours kept all the same")
        assertEquals("Fine colors", migrated.lookNameOf("p1"))
        assertEquals("Fine colors", migrated.lookNameOf("p2"))
    }

    @Test
    fun aSharedLookWhoseFirstLabelCantNameItIsNamedByItsPackageName() {
        // As in the test past the limit: the two green apps last by name share a look.
        val names = FakePaletteLookNames(names.labels + mapOf("q" to "X\uD800", "r" to "\uDC00Y"))
        val palettes =
            mapOf("p0" to redPalette, "p1" to bluePalette, "p2" to bluePalette, "q" to greenPalette, "r" to greenPalette)
        val migrated = migrated(3, palettes, names)
        assertEquals("q + 1 colors", migrated.lookNameOf("q"))
        assertEquals("q + 1 colors", migrated.lookNameOf("r"))
    }

    @Test
    fun aLabelThatCantBeLookedUpNamesItByThePackageNameReported() {
        val dying = RuntimeException("DeadSystemException")
        val names = FakePaletteLookNames(mapOf("p1" to "Fine"), throwing = mapOf("p0" to dying))
        val migrated = migrated(2, mapOf("p0" to redPalette, "p1" to bluePalette), names)
        assertEquals("p0 colors", migrated.lookNameOf("p0"))
        assertEquals("Fine colors", migrated.lookNameOf("p1"))
        assertEquals(listOf<Pair<String, Exception>>("p0" to dying), names.failures)
    }

    @Test
    fun cancellationAndErrorsStillPropagateFromALabelLookup() {
        for (failure in listOf(CancellationException("cancelled"), OutOfMemoryError())) {
            val names = FakePaletteLookNames(throwing = mapOf("p0" to failure))
            val thrown = assertFails { migrated(1, mapOf("p0" to redPalette), names) }
            assertSame(failure, thrown)
            assertEquals(emptyList(), names.failures)
        }
    }

    @Test
    fun theLabelIsCutSoTheRestOfTheNameFits() {
        val long = "x".repeat(40)
        assertEquals("x".repeat(23) + " colors", names.fittedLookName(long, others = 0))
        assertEquals("x".repeat(19) + " + 2 colors", names.fittedLookName(long, others = 2))
        assertEquals("Short colors", names.fittedLookName("Short", others = 0))
        // The rocket's pair would end at the cut: it is left out whole rather than split.
        val rocket = "🚀"
        assertEquals("x".repeat(22) + " colors", names.fittedLookName("x".repeat(22) + rocket, others = 0))
        assertEquals("x".repeat(21) + rocket + " colors", names.fittedLookName("x".repeat(21) + rocket, others = 0))
        assertNull(names.fittedLookName("X\uD800", others = 0), "never a broken name")
    }

    @Test
    fun aTranslationTooLongForAnyLabelIsCutWhole() {
        val wordy = object : PaletteLookNames {
            override fun label(packageName: String) = packageName

            override fun labelFailed(packageName: String, failure: Exception) = Unit

            override fun lookName(label: String, others: Int) = "$label " + "y".repeat(40)
        }
        assertEquals("A " + "y".repeat(28), wordy.fittedLookName("Alpha", others = 0), "a character of the label at least")
    }

    @Test
    fun nothingToMigrateChangesNothing() {
        val settings = withRoom(0)
        assertEquals(settings, settings.withPaletteLooks(emptyMap(), names))
    }
}
