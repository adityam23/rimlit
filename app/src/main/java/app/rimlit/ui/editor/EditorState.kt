package app.rimlit.ui.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rimlit.LookDrafts
import app.rimlit.MainViewModel
import app.rimlit.R
import app.rimlit.data.AppInfo
import app.rimlit.data.decodeLooks
import app.rimlit.data.encodeLooks
import app.rimlit.data.matching
import app.rimlit.data.toEnumOrNull
import app.rimlit.engine.PreviewTarget
import app.rimlit.lookDrafts
import app.rimlit.model.GlowSettings
import app.rimlit.model.GlowSpec
import app.rimlit.model.Look
import app.rimlit.model.LookControl
import app.rimlit.model.LookPart
import app.rimlit.model.LookSave
import app.rimlit.model.Premade
import app.rimlit.model.UiPrefs
import app.rimlit.model.UseFor
import app.rimlit.model.canAddLook
import app.rimlit.model.changedControls
import app.rimlit.model.changedParts
import app.rimlit.model.freshName
import app.rimlit.model.freshNameOrNull
import app.rimlit.model.newId
import app.rimlit.model.showingSomething
import app.rimlit.model.switchedTo
import app.rimlit.model.useFor
import app.rimlit.model.withImages
import app.rimlit.ui.titleRes
import kotlinx.coroutines.flow.StateFlow

internal enum class EditorTab(val part: LookPart?) {
    BASE(LookPart.BASE),
    COLOUR(LookPart.COLOUR),
    PARTICLES(LookPart.PARTICLES),
    TUNING(LookPart.TUNING),
    APPS(null),
}

internal sealed interface EditorDialog {
    data object Leave : EditorDialog

    data object Rename : EditorDialog

    data class Switch(val premade: Premade) : EditorDialog
}

internal class EditorSources(
    val preview: (PreviewTarget, GlowSpec) -> Unit,
    val updateUi: ((UiPrefs) -> UiPrefs) -> Unit,
    val drafts: LookDrafts,
    val settings: State<GlowSettings>,
    val uiPrefs: State<UiPrefs>,
    val apps: StateFlow<List<AppInfo>>,
)

private fun GlowSettings.copyOf(look: Look, names: EditorNames): Look =
    look.copy(id = newId(), name = freshName(names.copy(look.name)))

@Stable
internal class LookEditorState(
    private val sources: EditorSources,
    private val names: EditorNames,
    look: Look,
    isNew: Boolean,
    useFor: UseFor? = null,
) {
    var look by mutableStateOf(look)
        private set

    var isNew by mutableStateOf(isNew)
        private set

    private var useFor by mutableStateOf(useFor)

    var tickedHere by mutableStateOf(useFor?.apps.orEmpty())
        private set

    var saving by mutableStateOf(false)
        private set

    var tab by mutableStateOf(EditorTab.BASE)
    var offScreen by mutableStateOf(false)
    var dialog by mutableStateOf<EditorDialog?>(null)
    var appQuery by mutableStateOf("")

    val settings: GlowSettings get() = sources.settings.value

    val apps: StateFlow<List<AppInfo>> get() = sources.apps

    val changed: Set<LookControl> by derivedStateOf { this.look.changedControls() }

    val changedParts: Set<LookPart> by derivedStateOf { this.look.changedParts() }

    var applies: UseFor
        get() = useFor ?: if (isNew) UseFor(isDefault = false, apps = emptySet()) else settings.useFor(look.id)
        set(value) {
            useFor = value
            tickedHere += value.apps
        }

    val unsaved: Boolean
        get() = isNew || look != settings.look(look.id) || applies != settings.useFor(look.id)

    val canSave: Boolean
        get() = unsaved && !saving && (!isNew || settings.canAddLook)

    val alwaysTinker: Boolean get() = sources.uiPrefs.value.alwaysTinker

    val tinkering: Boolean get() = tab.part?.let(sources.uiPrefs.value::tinkers) == true

    fun edit(look: Look) {
        this.look = look.showingSomething()
    }

    fun addImages(ids: List<String>) {
        look = look.copy(particles = look.particles.withImages(ids))
    }

    fun pickPremade(premade: Premade) {
        if (changed.isEmpty()) look = look.switchedTo(premade) else dialog = EditorDialog.Switch(premade)
    }

    fun switchTo(premade: Premade) {
        look = look.switchedTo(premade)
        dialog = null
    }

    fun rename(name: String) {
        look = look.copy(name = name)
        dialog = null
    }

    fun duplicate() {
        look = settings.copyOf(look, names)
        isNew = true
        useFor = null
        tickedHere = emptySet()
    }

    fun tinker(on: Boolean) {
        val part = tab.part ?: return
        sources.updateUi { it.copy(tinkering = if (on) it.tinkering + part else it.tinkering - part) }
    }

    fun sendTest(spec: GlowSpec) {
        sources.preview(if (offScreen) PreviewTarget.LOCK_SCREEN else PreviewTarget.ON_SCREEN, spec)
    }

    fun save(onDone: (LookSave) -> Unit) {
        if (saving) return
        dialog = null
        saving = true
        sources.drafts.save(look, applies, isNew) { result ->
            saving = false
            onDone(result)
        }
    }

    fun leave(onLeave: () -> Unit) {
        if (saving) return
        if (unsaved) dialog = EditorDialog.Leave else onLeave()
    }

    fun discard(onLeave: () -> Unit) {
        if (saving) return
        dialog = null
        onLeave()
    }

    companion object {
        fun saver(sources: EditorSources, names: EditorNames): Saver<Held, Any> = Saver(
            save = { held ->
                held.editor?.run {
                    arrayListOf(
                        encodeLooks(listOf(look)),
                        isNew,
                        useFor?.let { arrayListOf(it.isDefault) + it.apps },
                        tab.ordinal,
                        offScreen,
                        dialog?.let(::saved),
                        appQuery,
                        ArrayList(tickedHere),
                    )
                }
            },
            restore = { saved ->
                val fields = saved as List<*>
                val look = decodeLooks(fields[0] as String)?.singleOrNull() ?: return@Saver null
                val editor = LookEditorState(sources, names, look, isNew = fields[1] as Boolean).apply {
                    (fields[2] as List<*>?)?.let { applied ->
                        applies = UseFor(applied.first() as Boolean, applied.drop(1).map(Any?::toString).toSet())
                    }
                    tab = EditorTab.entries[fields[3] as Int]
                    offScreen = fields[4] as Boolean
                    dialog = (fields[5] as String?)?.let(::restored)
                    appQuery = fields[6] as String
                    tickedHere = (fields[7] as List<*>).map(Any?::toString).toSet()
                }
                Held(editor)
            },
        )

        fun held(sources: EditorSources, names: EditorNames, target: EditorTarget): Held {
            val saved = sources.settings.value
            val look = when (target) {
                is EditorTarget.Edit -> saved.look(target.lookId)

                is EditorTarget.Copy -> saved.look(target.lookId)?.let { saved.copyOf(it, names) }

                is EditorTarget.New -> target.premade.let { premade ->
                    val name = target.app?.label?.let(
                        saved::freshNameOrNull,
                    ) ?: saved.freshName(names.premade(premade))
                    premade.look(id = newId(), name = name)
                }
            }
            val useFor = (target as? EditorTarget.New)?.app?.let {
                UseFor(isDefault = false, apps = setOf(it.packageName))
            }
            val isNew = target !is EditorTarget.Edit
            return Held(look?.let { LookEditorState(sources, names, it, isNew, useFor) })
        }

        private const val LEAVE = "leave"
        private const val RENAME = "rename"

        private fun saved(dialog: EditorDialog): String = when (dialog) {
            EditorDialog.Leave -> LEAVE
            EditorDialog.Rename -> RENAME
            is EditorDialog.Switch -> dialog.premade.name
        }

        private fun restored(saved: String): EditorDialog? = when (saved) {
            LEAVE -> EditorDialog.Leave
            RENAME -> EditorDialog.Rename
            else -> saved.toEnumOrNull<Premade>()?.let(EditorDialog::Switch)
        }
    }
}

internal class EditorNames(val premade: (Premade) -> String, val copy: (String) -> String)

@Composable
internal fun rememberLookEditorState(
    viewModel: MainViewModel,
    stored: GlowSettings,
    target: EditorTarget,
): LookEditorState? {
    val settings = rememberUpdatedState(stored)
    val uiPrefs = viewModel.uiPrefs.collectAsStateWithLifecycle()
    val drafts = LocalContext.current.lookDrafts
    val resources = LocalResources.current
    val sources = remember(viewModel) {
        EditorSources(viewModel::preview, { viewModel.updateUi(it) }, drafts, settings, uiPrefs, viewModel.apps)
    }
    val names = remember(resources) {
        EditorNames(
            premade = { resources.getString(it.style.titleRes) },
            copy = { resources.getString(R.string.look_copy_name, it) },
        )
    }
    val saver = remember(sources, names) { LookEditorState.saver(sources, names) }
    return rememberSaveable(saver = saver) { LookEditorState.held(sources, names, target) }.editor
}

@Composable
internal fun LookEditorState.rememberShownApps(): List<AppInfo> {
    val listed by apps.collectAsStateWithLifecycle()
    val appsTab = tab == EditorTab.APPS
    return remember(listed, appQuery, appsTab) { if (appsTab) listed.matching(appQuery) else emptyList() }
}

internal class Held(val editor: LookEditorState?)
