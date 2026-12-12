package app.rimlit

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.rimlit.data.AppInfo
import app.rimlit.data.AppListRepository
import app.rimlit.data.LookArchive
import app.rimlit.data.LookArchiveException
import app.rimlit.data.LookFileResult
import app.rimlit.data.LookFileResult.Exported
import app.rimlit.data.LookFileResult.Failed
import app.rimlit.data.LookFileResult.Imported
import app.rimlit.data.LookFileResult.NoRoom
import app.rimlit.data.LookFileResult.Shareable
import app.rimlit.engine.GlowEvent
import app.rimlit.engine.PreviewTarget
import app.rimlit.engine.onScreenOverlay
import app.rimlit.model.GlowSettings
import app.rimlit.model.GlowSpec
import app.rimlit.model.UiPrefs
import app.rimlit.notify.GlowNotifications
import app.rimlit.permissions.OverlayFallback
import app.rimlit.permissions.PermissionKind
import app.rimlit.permissions.PermissionStatus
import app.rimlit.permissions.Permissions
import app.rimlit.permissions.overlayFallback
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

private const val TAG = "MainViewModel"

private suspend fun lookFileResult(block: suspend () -> LookFileResult?): LookFileResult? = try {
    block()
} catch (e: IOException) {
    Log.w(TAG, "A look file failed", e)
    Failed((e as? LookArchiveException)?.problem)
} catch (e: SecurityException) {
    Log.w(TAG, "A look file Rimlit may no longer use", e)
    Failed(null)
}

private fun imported(added: Int): LookFileResult = if (added == 0) NoRoom else Imported(added)

class MainViewModel(application: Application, ioDispatcher: CoroutineDispatcher = Dispatchers.IO) :
    AndroidViewModel(application) {

    private val repository = application.settingsRepository
    private val appListRepository = AppListRepository(application)
    private val lookFiles = application.lookFiles
    private val library = application.lookLibrary

    private val _pendingImport = MutableStateFlow<LookArchive?>(null)

    val pendingImport: StateFlow<LookArchive?> = _pendingImport.asStateFlow()

    val storedUiPrefs: StateFlow<UiPrefs?> =
        repository.uiPrefs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    val uiPrefs: StateFlow<UiPrefs> = storedUiPrefs.map { it ?: UiPrefs() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = UiPrefs())

    val storedSettings: StateFlow<GlowSettings?> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    val settings: StateFlow<GlowSettings> = storedSettings.map { it ?: GlowSettings() }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GlowSettings(),
    )

    private val _permissions = MutableStateFlow(Permissions.statuses(application))
    val permissions: StateFlow<List<PermissionStatus>> = _permissions.asStateFlow()

    private val _testPostable = MutableStateFlow(GlowNotifications.canPostTest(application))

    val testPostable: StateFlow<Boolean> = _testPostable.asStateFlow()

    val overlayFallback: StateFlow<OverlayFallback?> = combine(
        _permissions,
        application.glowCoordinator.state.map { it?.onScreenOverlay }.distinctUntilChanged(),
        ::overlayFallback,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    val glowFallback: StateFlow<OverlayFallback?> = combine(overlayFallback, settings) { fallback, settings ->
        fallback.takeIf { settings.enabled && settings.showWhenUnlocked }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue = null)

    val apps: StateFlow<List<AppInfo>> = flow { emit(appListRepository.launchableApps()) }
        .flowOn(ioDispatcher)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun refreshPermissions() {
        _permissions.value = Permissions.statuses(getApplication())
        _testPostable.value = GlowNotifications.canPostTest(getApplication())
    }

    fun update(transform: (GlowSettings) -> GlowSettings): Job = viewModelScope.launch { repository.update(transform) }

    fun updateUi(transform: (UiPrefs) -> UiPrefs): Job = viewModelScope.launch { repository.updateUi(transform) }

    fun exportLooks(ids: Set<String>, uri: Uri, onDone: (LookFileResult) -> Unit) {
        viewModelScope.launch {
            lookFileResult {
                library.writing(ids) { looks ->
                    lookFiles.export(looks, uri)
                    Exported(looks.size)
                }
            }?.let(onDone)
        }
    }

    fun shareLooks(ids: Set<String>, onDone: (LookFileResult) -> Unit) {
        viewModelScope.launch {
            lookFileResult { library.writing(ids) { Shareable(lookFiles.shareable(it)) } }?.let(onDone)
        }
    }

    fun importLooks(uri: Uri, onDone: (LookFileResult) -> Unit) {
        viewModelScope.launch {
            lookFileResult {
                val archive = lookFiles.read(uri)
                val room = library.room()
                when {
                    room <= 0 -> NoRoom
                    archive.looks.size <= room -> imported(library.add(archive, archive.looks))
                    else -> null.also { _pendingImport.value = archive }
                }
            }?.let(onDone)
        }
    }

    fun importPicked(ids: Set<String>, onDone: (LookFileResult) -> Unit) {
        val archive = _pendingImport.value ?: return
        _pendingImport.value = null
        viewModelScope.launch {
            lookFileResult { imported(library.add(archive, archive.looks.filter { it.id in ids })) }?.let(onDone)
        }
    }

    fun cancelImport() {
        _pendingImport.value = null
    }

    fun openPermission(kind: PermissionKind) {
        Permissions.open(getApplication(), kind)
    }

    fun preview(target: PreviewTarget, spec: GlowSpec) {
        getApplication<Application>().glowCoordinator.send(GlowEvent.Preview(target, spec))
    }

    fun sendTestNotification() {
        GlowNotifications.postTest(getApplication(), settings.value.durationMs)
    }
    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] ?: error("Application not available")
                MainViewModel(app)
            }
        }
    }
}
