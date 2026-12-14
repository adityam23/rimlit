package app.rimlit

import android.app.Application
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.StrictMode
import app.rimlit.data.AppIcons
import app.rimlit.data.LookFiles
import app.rimlit.data.LookLibrary
import app.rimlit.data.ParticleImageStore
import app.rimlit.data.SettingsRepository
import app.rimlit.data.clearSharedLookFiles
import app.rimlit.engine.GlowCoordinator
import app.rimlit.runtime.AndroidGlowDriver
import app.rimlit.runtime.ScreenStateReceiver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class RimlitApp(private val io: CoroutineDispatcher = Dispatchers.IO) : Application() {

    lateinit var coordinator: GlowCoordinator
        private set
    lateinit var settings: SettingsRepository
        private set
    lateinit var particleImages: ParticleImageStore
        private set
    lateinit var lookFiles: LookFiles
        private set
    lateinit var library: LookLibrary
        private set
    lateinit var drafts: LookDrafts
        private set
    lateinit var appIcons: AppIcons
        private set

    private val scope = MainScope()

    override fun onCreate() {
        super.onCreate()
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) enableStrictMode()
        settings = SettingsRepository(this)
        particleImages = ParticleImageStore(this, io)
        lookFiles = LookFiles(this, particleImages, io)
        library = LookLibrary(settings, particleImages)
        drafts = LookDrafts(library, scope)
        appIcons = AppIcons(packageManager, io)
        coordinator = GlowCoordinator { AndroidGlowDriver(this, it, scope) }
        ScreenStateReceiver(coordinator).register(this)
        settings.settings.onEach(coordinator::settingsChanged).launchIn(scope)
        scope.launch { library.deleteUnusedImagesOnChange() }
        scope.launch(io) { clearSharedLookFiles(this@RimlitApp) }
    }
}

private fun enableStrictMode() {
    StrictMode.setThreadPolicy(StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().build())
    StrictMode.setVmPolicy(StrictMode.VmPolicy.Builder().detectAll().penaltyLog().build())
}

private val Context.app get() = applicationContext as RimlitApp

val Context.glowCoordinator: GlowCoordinator get() = app.coordinator

val Context.settingsRepository: SettingsRepository get() = app.settings

val Context.particleImages: ParticleImageStore get() = app.particleImages

val Context.lookFiles: LookFiles get() = app.lookFiles

val Context.lookLibrary: LookLibrary get() = app.library

val Context.lookDrafts: LookDrafts get() = app.drafts

val Context.appIcons: AppIcons get() = app.appIcons
