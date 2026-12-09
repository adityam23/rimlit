package app.rimlit.data

import app.rimlit.model.GlowSettings
import app.rimlit.model.Look
import app.rimlit.model.LookSave
import app.rimlit.model.MAX_LOOKS
import app.rimlit.model.ParticleSpec
import app.rimlit.model.UseFor
import app.rimlit.model.newParticleImageId
import app.rimlit.model.particleImageIds
import app.rimlit.model.lookDrawing
import app.rimlit.model.settingsWithLooks
import kotlinx.coroutines.runBlocking
import org.junit.Test
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

/**
 * An import adds what fits, and deletes at once every image it imported that no added look draws; a save says what it
 * came to, and writes nothing when refused.
 */
class LookLibraryTest {

    private val store = FakeStore()
    private val repository = SettingsRepository(store)
    private val images = FakeImageFiles()
    private val library = LookLibrary(repository, images)

    /** An image another look draws, or a draft's still in its grace: never this import's to delete. */
    private val earlier = newParticleImageId().also { images.stored += it }

    private val imageA = newParticleImageId()
    private val imageB = newParticleImageId()

    private val looks = listOf(lookDrawing("a", "A", listOf(imageA)), lookDrawing("b", "B", listOf(imageA, imageB)))

    /** A look file of [looks], whose second image's bytes are [imageB]. */
    private fun archive(imageB: ByteArray = byteArrayOf(2)) =
        LookArchive(looks, mapOf(imageA to byteArrayOf(1), this.imageB to imageB))

    @Test
    fun anImageThatDoesNotDecodeDeletesTheOnesThisImportAdded() = runBlocking {
        val failed = assertFailsWith<LookArchiveException> { library.add(archive(imageB = FakeImageFiles.UNDECODABLE), looks) }
        assertEquals(LookArchiveException.Problem.INVALID, failed.problem)
        assertEquals(setOf(earlier), images.stored, "the image imported before it is gone, the earlier one kept")
        assertEquals(GlowSettings(), repository.stored(), "no look added")
    }

    @Test
    fun aFailedWriteDeletesEveryImageThisImportAdded() = runBlocking {
        store.failing = true
        assertFailsWith<IOException> { library.add(archive(), looks) }
        assertEquals(setOf(earlier), images.stored)
        store.failing = false
        assertEquals(GlowSettings(), repository.stored(), "no look added")
    }

    @Test
    fun theImagesOfLooksThatDoNotFitAreDeletedAndTheAddedOnesKept() = runBlocking {
        repository.update { settingsWithLooks(MAX_LOOKS - 1) }
        assertEquals(1, library.add(archive(), looks), "only room for one")
        val added = repository.stored().looks.last()
        assertEquals("A", added.name)
        assertEquals(1, added.particles.particleImageIds.size)
        assertEquals(added.particles.particleImageIds + earlier, images.stored, "B's own image is gone, A's kept")
        assertEquals(0, library.room())
        assertEquals(0, library.add(archive(), looks), "the library is full")
        assertEquals(added.particles.particleImageIds + earlier, images.stored, "an import that adds none keeps none")
    }

    @Test
    fun aSaveSaysWhyItWasRefusedAndWritesNothingThen() = runBlocking {
        val gone = library.saveLook(lookDrawing("x", "X", listOf(earlier)), UseFor(isDefault = false, apps = setOf("a")), false)
        assertEquals(LookSave.Refused.LOOK_DELETED, gone)
        assertEquals(GlowSettings(), repository.stored(), "nothing written")
        val saved = library.saveLook(lookDrawing("x", "X", listOf(earlier, imageA)), UseFor(false, setOf("a")), isNew = true)
        assertIs<LookSave.Saved>(saved)
        val look = repository.stored().look("x")
        assertEquals(setOf(earlier), look?.particles.particleImageIds, "an image that is gone is left out")
        assertEquals(LookSave.Refused.NAME_TAKEN, library.saveLook(Look(id = "y", name = "x"), UseFor(false, emptySet()), true))
    }

    private val used = List(2) { newParticleImageId() }
    private val unused = newParticleImageId()

    private fun drawingUsed() = runBlocking {
        repository.update { it.copy(looks = it.looks + lookDrawing("used", "Used", used)) }
        images.stored += used + unused
    }

    @Test
    fun aCleanUpDeletesOnlyTheImagesNoStoredLookDraws() = runBlocking {
        drawingUsed()
        library.deleteUnusedImages()
        assertEquals(used.toSet(), images.stored)
    }

    @Test
    fun aCleanUpByUnreadableSettingsDeletesNothing() = runBlocking {
        drawingUsed()
        store.failing = true
        assertFailsWith<IOException> { library.deleteUnusedImages() }
        assertFailsWith<IOException> { repository.stored() }
        assertEquals(used.toSet() + unused + earlier, images.stored, "defaults are not what is stored")

        store.failing = false
        library.deleteUnusedImages()
        assertEquals(used.toSet(), images.stored, "once the settings read again, by what they hold")
    }

    @Test
    fun aFailedWriteLeavesTheCleanUpToTheStoredLooks() = runBlocking {
        drawingUsed()
        store.failing = true
        assertFailsWith<IOException> { repository.update { GlowSettings() } }
        store.failing = false
        library.deleteUnusedImages()
        assertEquals(used.toSet(), images.stored)
    }

    @Test
    fun aCleanUpGoesByTheSettingsLastWritten() = runBlocking {
        drawingUsed()
        val written = repository.update { it.copy(looks = listOf(Look())) }
        assertEquals(emptySet(), written.particleImageIds)
        assertEquals(written, repository.stored())
        library.deleteUnusedImages()
        assertEquals(emptySet(), images.stored, "no look draws any image now")
    }

    private val ParticleSpec?.particleImageIds: Set<String>
        get() = listOf(Look(particles = this)).particleImageIds
}
