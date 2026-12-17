package id.openmotion.app.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.withFrameMillis
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.drawscope.withTransform
import id.openmotion.app.data.*
import java.io.File
import id.openmotion.app.ui.theme.Accent
import id.openmotion.app.ui.theme.Bg
import id.openmotion.app.ui.theme.Cyan
import id.openmotion.app.ui.theme.Line
import id.openmotion.app.ui.theme.Muted
import id.openmotion.app.ui.theme.Orange
import id.openmotion.app.ui.theme.Panel
import id.openmotion.app.ui.theme.Panel2
import id.openmotion.app.ui.theme.Purple
import id.openmotion.app.ui.theme.TextMain
import kotlinx.coroutines.launch

@Composable
fun EditorScreen(project: Project, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val dir = remember { File(ctx.filesDir, "scenes").apply { mkdirs() } }
    var scene by remember {
        val f = listOf("${project.id}.xml", "${project.id}.orig.xml").map { File(dir, it) }.firstOrNull { it.exists() }
        val loaded = f?.let { runCatching { it.inputStream().buffered().use(SceneXml::parse) }.getOrNull() }
        mutableStateOf(loaded ?: Scene(project.name, project.width, project.height, project.fps, project.durationMs, emptyList()))
    }
    var sel by remember { mutableIntStateOf(-1) }
    var playing by remember { mutableStateOf(false) }
    var timeMs by remember { mutableFloatStateOf(0f) }
    val duration = scene.durationMs.toFloat()
    val measurer = rememberTextMeasurer()
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/xml")) { uri ->
        if (uri != null) {
            val ok = runCatching { ctx.contentResolver.openOutputStream(uri)!!.use { it.write(SceneXml.write(scene).toByteArray()) } }.isSuccess
            Toast.makeText(ctx, if (ok) "XML tersimpan" else "Gagal ekspor", Toast.LENGTH_SHORT).show()
        }
    }
    var dirty by remember { mutableStateOf(false) }
    fun change(s: Scene) { scene = s; dirty = true }
    fun save() { if (dirty) { File(dir, "${project.id}.xml").writeText(SceneXml.write(scene)); dirty = false } }
    LaunchedEffect(scene) {
        if (!dirty) return@LaunchedEffect
        kotlinx.coroutines.delay(500)
        val s = scene
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { File(dir, "${project.id}.xml").writeText(SceneXml.write(s)) }
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { save() } }
    fun add(type: String) {
        val l = Layer(type, if (type == "text") "Teks" else "Bentuk", 0, scene.durationMs,
            color = if (type == "text") 0xFFFFFFFF else 0xFF57E6C1, text = if (type == "text") "Teks baru" else "")
        change(scene.copy(layers = scene.layers + l)); sel = scene.layers.lastIndex
    }

    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        var last = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            timeMs = (timeMs + (now - last)) % duration
            last = now
        }
    }

    Column(Modifier.fillMaxSize().background(Bg)) {
        Row(Modifier.fillMaxWidth().background(Panel).statusBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", tint = TextMain) }
            Text(project.name, Modifier.weight(1f), fontWeight = FontWeight.Bold, maxLines = 1)
            TextButton(onClick = { export.launch("${project.name}.xml") }) { Text("Ekspor XML", color = Accent) }
        }

        Canvas(Modifier.weight(1f).fillMaxWidth().padding(12.dp)) {
            val k = minOf(size.width / scene.width, size.height / scene.height)
            val tl = Offset((size.width - scene.width * k) / 2, (size.height - scene.height * k) / 2)
            val frame = Size(scene.width * k, scene.height * k)
            drawRect(Color.Black, tl, frame)
            clipRect(tl.x, tl.y, tl.x + frame.width, tl.y + frame.height) {
                scene.layers.filter { timeMs >= it.start && timeMs <= it.end && (it.type == "shape" || it.type == "text") }.forEach { l ->
                    val pos = l.value("location", timeMs, listOf(scene.width / 2f, scene.height / 2f))
                    val sc = l.value("scale", timeMs, listOf(1f, 1f))
                    val rot = l.value("rotation", timeMs, listOf(0f))[0]
                    val alpha = l.value("opacity", timeMs, listOf(1f))[0].coerceIn(0f, 1f)
                    val c = Offset(tl.x + pos[0] * k, tl.y + pos.getOrElse(1) { 0f } * k)
                    val color = Color(l.color.toInt()).let { it.copy(alpha = it.alpha * alpha) }
                    withTransform({ rotate(rot, c); scale(sc[0], sc.getOrElse(1) { sc[0] }, c) }) {
                        if (l.type == "text") {
                            val t = measurer.measure(l.text, TextStyle(color = color, fontSize = (80 * k).toSp()))
                            drawText(t, topLeft = Offset(c.x - t.size.width / 2, c.y - t.size.height / 2))
                        } else {
                            val d = l.value("size", timeMs, listOf(300f, 300f))
                            val s = Size(d[0] * k, d.getOrElse(1) { d[0] } * k)
                            drawRect(color, Offset(c.x - s.width / 2, c.y - s.height / 2), s)
                        }
                    }
                }
            }
        }

        Transport(playing, duration, { timeMs }, { playing = !playing }) { timeMs = it }

        Column(Modifier.fillMaxWidth().height(120.dp).verticalScroll(rememberScrollState())) {
            scene.layers.forEachIndexed { i, l ->
                Row(Modifier.fillMaxWidth().background(if (i == sel) Panel2 else Bg).clickable { sel = i }.padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Text(l.label, Modifier.width(96.dp), color = TextMain, maxLines = 1, fontSize = 12.sp)
                    Canvas(Modifier.weight(1f).height(18.dp).pointerInput(duration) {
                        detectTapGestures { sel = i; timeMs = (it.x / size.width * duration).coerceIn(0f, duration) }
                    }) {
                        val x = size.width * (l.start / duration).coerceIn(0f, 1f)
                        val end = size.width * (l.end / duration).coerceIn(0f, 1f)
                        drawRoundRect(Accent.copy(alpha = 0.6f), Offset(x, 0f), Size((end - x).coerceAtLeast(0f), size.height), CornerRadius(8f))
                        val px = size.width * timeMs / duration
                        drawLine(Color.White, Offset(px, 0f), Offset(px, size.height), 3f)
                    }
                }
            }
        }

        Column(Modifier.fillMaxWidth().background(Panel).navigationBarsPadding().padding(horizontal = 12.dp)) {
            scene.layers.getOrNull(sel)?.let { l ->
                @Composable
                fun prop(name: String, key: String, def: List<Float>, range: ClosedFloatingPointRange<Float>, axis: Int = 0) {
                    val cur = l.value(key, if (playing) l.start.toFloat() else timeMs, def)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(name, Modifier.width(64.dp), color = Muted, fontSize = 12.sp)
                        // Mengubah nilai mengganti keyframe properti ini dengan nilai tetap
                        Slider(value = cur.getOrElse(axis) { def[0] }.coerceIn(range), valueRange = range, modifier = Modifier.height(30.dp),
                            onValueChange = { v ->
                                val next = cur.toMutableList()
                                while (next.size <= axis) next.add(def.getOrElse(next.size) { 0f })
                                next[axis] = v
                                if (key == "scale") { next.clear(); next.add(v); next.add(v) }
                                change(scene.copy(layers = scene.layers.mapIndexed { i, o -> if (i == sel) o.copy(props = o.props + (key to listOf(Kf(0f, next)))) else o }))
                            })
                    }
                }
                val center = listOf(scene.width / 2f, scene.height / 2f)
                prop("X", "location", center, 0f..scene.width.toFloat())
                prop("Y", "location", center, 0f..scene.height.toFloat(), 1)
                prop("Skala", "scale", listOf(1f, 1f), 0.05f..5f)
                prop("Rotasi", "rotation", listOf(0f), -180f..180f)
                prop("Opasitas", "opacity", listOf(1f), 0f..1f)
                if (l.type == "text") OutlinedTextField(l.text, { t ->
                    change(scene.copy(layers = scene.layers.mapIndexed { i, o -> if (i == sel) o.copy(text = t) else o }))
                }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            Row {
                TextButton(onClick = { add("shape") }) { Text("+ Bentuk") }
                TextButton(onClick = { add("text") }) { Text("+ Teks") }
                if (sel in scene.layers.indices) TextButton(onClick = {
                    change(scene.copy(layers = scene.layers.filterIndexed { i, _ -> i != sel })); sel = -1
                }) { Text("Hapus layer") }
            }
        }
    }
}

@Composable
private fun Transport(playing: Boolean, duration: Float, time: () -> Float, onPlay: () -> Unit, onSeek: (Float) -> Unit) {
    Row(Modifier.fillMaxWidth().background(Panel).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPlay) { Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Putar", tint = Accent) }
        Text(fmt(time()), color = TextMain, fontSize = 12.sp)
        Slider(value = time().coerceIn(0f, duration), onValueChange = onSeek, valueRange = 0f..duration, modifier = Modifier.weight(1f))
    }
}

private fun fmt(ms: Float): String {
    val total = (ms / 10f).toInt()
    val cs = total % 100
    val s = (total / 100) % 60
    val m = total / 6000
    return "%02d:%02d.%02d".format(m, s, cs)
}
