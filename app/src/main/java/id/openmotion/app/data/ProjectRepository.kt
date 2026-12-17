package id.openmotion.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Penyimpanan proyek lokal (JSON di filesDir). Akan diganti format proyek penuh di tahap berikutnya. */
class ProjectRepository(context: Context) {
    private val file = File(context.filesDir, "projects.json")
    private val lock = Mutex()

    suspend fun load(): List<Project> = withContext(Dispatchers.IO) {
        lock.withLock {
            if (!file.exists()) return@withLock emptyList()
            try {
                val arr = JSONArray(file.readText())
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    Project(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        width = o.getInt("width"),
                        height = o.getInt("height"),
                        fps = o.getInt("fps"),
                        durationMs = o.optLong("durationMs", 10_000L),
                        createdAt = o.getLong("createdAt"),
                        updatedAt = o.getLong("updatedAt")
                    )
                }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    suspend fun save(list: List<Project>) = withContext(Dispatchers.IO) {
        lock.withLock {
            val arr = JSONArray()
            list.forEach { p ->
                arr.put(JSONObject().apply {
                    put("id", p.id); put("name", p.name)
                    put("width", p.width); put("height", p.height); put("fps", p.fps)
                    put("durationMs", p.durationMs)
                    put("createdAt", p.createdAt); put("updatedAt", p.updatedAt)
                })
            }
            val tmp = File(file.parentFile, "projects.json.tmp")
            tmp.writeText(arr.toString())
            if (!tmp.renameTo(file)) { file.writeText(arr.toString()); tmp.delete() }
        }
    }
}
