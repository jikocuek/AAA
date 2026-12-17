package id.openmotion.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.openmotion.app.data.Preset
import id.openmotion.app.data.Project
import id.openmotion.app.data.ProjectRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import java.io.File
import android.net.Uri
import id.openmotion.app.data.SceneXml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class SortMode(val label: String) { RECENT("Terbaru"), NAME("Nama"), CREATED("Dibuat") }

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ProjectRepository(app)

    private val _all = MutableStateFlow<List<Project>>(emptyList())
    private val _loaded = MutableStateFlow(false)
    private val _query = MutableStateFlow("")
    private val _sort = MutableStateFlow(SortMode.RECENT)

    val all: StateFlow<List<Project>> = _all.asStateFlow()
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()
    val query: StateFlow<String> = _query.asStateFlow()
    val sort: StateFlow<SortMode> = _sort.asStateFlow()

    val projects: StateFlow<List<Project>> = combine(_all, _query, _sort) { list, q, s ->
        val f = if (q.isBlank()) list else list.filter { it.name.contains(q.trim(), ignoreCase = true) }
        when (s) {
            SortMode.RECENT -> f.sortedByDescending { it.updatedAt }
            SortMode.NAME -> f.sortedBy { it.name.lowercase() }
            SortMode.CREATED -> f.sortedByDescending { it.createdAt }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            _all.value = repo.load()
            _loaded.value = true
        }
    }

    fun setQuery(q: String) { _query.value = q }
    fun setSort(s: SortMode) { _sort.value = s }

    fun nextDefaultName(): String = "Proyek ${_all.value.size + 1}"

    fun create(name: String, preset: Preset, fps: Int): String {
        val now = System.currentTimeMillis()
        val p = Project(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { nextDefaultName() },
            width = preset.width, height = preset.height, fps = fps,
            durationMs = 10_000L, createdAt = now, updatedAt = now
        )
        _all.value = _all.value + p
        persist()
        return p.id
    }

    fun rename(id: String, name: String) {
        if (name.isBlank()) return
        _all.value = _all.value.map { if (it.id == id) it.copy(name = name.trim(), updatedAt = System.currentTimeMillis()) else it }
        persist()
    }

    fun duplicate(id: String) {
        val src = _all.value.firstOrNull { it.id == id } ?: return
        val now = System.currentTimeMillis()
        val newId = UUID.randomUUID().toString()
        val dir = File(getApplication<Application>().filesDir, "scenes")
        listOf(".xml", ".orig.xml").forEach { x -> File(dir, id + x).takeIf { it.exists() }?.copyTo(File(dir, newId + x)) }
        _all.value = _all.value + src.copy(id = newId, name = src.name + " (salinan)", createdAt = now, updatedAt = now)
        persist()
    }

    fun delete(id: String) {
        val dir = File(getApplication<Application>().filesDir, "scenes")
        File(dir, "$id.xml").delete(); File(dir, "$id.orig.xml").delete()
        _all.value = _all.value.filterNot { it.id == id }
        persist()
    }

    fun touch(id: String) {
        _all.value = _all.value.map { if (it.id == id) it.copy(updatedAt = System.currentTimeMillis()) else it }
        persist()
    }

    /** Impor XML: hasil = id proyek, atau pesan gagal. */
    fun importXml(uri: Uri, onDone: (String) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val app = getApplication<Application>()
                val id = UUID.randomUUID().toString()
                val scene = withContext(Dispatchers.IO) {
                    val dir = File(app.filesDir, "scenes").apply { mkdirs() }
                    val orig = File(dir, "$id.orig.xml")
                    app.contentResolver.openInputStream(uri)!!.use { i -> orig.outputStream().use { i.copyTo(it) } }
                    try {
                        orig.inputStream().buffered().use { SceneXml.parse(it) }
                    } catch (e: Exception) {
                        orig.delete()
                        throw e
                    }
                }
                val now = System.currentTimeMillis()
                _all.value = _all.value + Project(id, scene.title, scene.width, scene.height, scene.fps, scene.durationMs, now, now)
                persist()
                onDone(id)
            } catch (e: Exception) {
                onError("Gagal impor: ${e.message}")
            }
        }
    }

    private fun persist() {
        val snapshot = _all.value
        viewModelScope.launch { repo.save(snapshot) }
    }
}
