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
import id.openmotion.app.data.Project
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

private data class Tool(val icon: ImageVector, val label: String)

private val Tools = listOf(
    Tool(Icons.Rounded.Layers, "Layer"),
    Tool(Icons.Rounded.AutoAwesome, "Efek"),
    Tool(Icons.Rounded.OpenWith, "Transform"),
    Tool(Icons.Rounded.TextFields, "Teks"),
    Tool(Icons.Rounded.MusicNote, "Audio"),
    Tool(Icons.Rounded.ShowChart, "Kurva")
)

/**
 * Kerangka editor native. Preview (Canvas) dan timeline di sini adalah placeholder
 * yang nanti diganti renderer OpenGL ES + model layer/keyframe sungguhan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(project: Project, onBack: () -> Unit) {
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var playing by remember { mutableStateOf(false) }
    var timeMs by remember { mutableFloatStateOf(0f) }
    val duration = project.durationMs.toFloat()

    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        var last = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            timeMs += (now - last)
            last = now
            if (timeMs >= duration) timeMs = 0f
        }
    }

    fun soon(what: String) = scope.launch {
        snack.currentSnackbarData?.dismiss()
        snack.showSnackbar("$what: segera hadir di tahap berikutnya")
    }

    Scaffold(
        containerColor = Bg,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snack, Modifier.navigationBarsPadding().padding(bottom = 72.dp)) }
    ) { _ ->
        Column(Modifier.fillMaxSize()) {
            // top bar
            Row(Modifier.fillMaxWidth().background(Panel).statusBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", tint = TextMain) }
                Column(Modifier.weight(1f)) {
                    Text(project.name, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text("${project.width}×${project.height} · ${project.fps}fps", color = Muted, style = MaterialTheme.typography.bodySmall)
                }
                Box(
                    Modifier.padding(end = 8.dp).clip(RoundedCornerShape(12.dp)).background(Accent)
                        .clickable { soon("Export") }.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.IosShare, null, Modifier.size(18.dp), tint = Bg)
                        Text("  Export", color = Bg, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // preview
            Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF0A0C14))) {
                Canvas(Modifier.fillMaxSize().padding(14.dp)) {
                    val ar = project.width.toFloat() / project.height
                    var w = size.width
                    var h = w / ar
                    if (h > size.height) { h = size.height; w = h * ar }
                    val tl = Offset((size.width - w) / 2, (size.height - h) / 2)
                    val center = Offset(tl.x + w / 2, tl.y + h / 2)
                    val t = timeMs / 1000f
                    clipRect(tl.x, tl.y, tl.x + w, tl.y + h) {
                        drawRect(Brush.linearGradient(listOf(Color(0xFF1B2040), Color(0xFF0E1224)), start = tl, end = tl + Offset(w, h)), tl, Size(w, h))
                        drawLine(Line, Offset(center.x, tl.y), Offset(center.x, tl.y + h), 1.dp.toPx())
                        drawLine(Line, Offset(tl.x, center.y), Offset(tl.x + w, center.y), 1.dp.toPx())
                        val s = minOf(w, h) * 0.28f
                        rotate(t * 90f, pivot = center) {
                            drawRoundRect(Accent, Offset(center.x - s / 2, center.y - s / 2), Size(s, s), CornerRadius(s * 0.18f), style = Stroke(3.dp.toPx()))
                        }
                        val px = tl.x + (t * 1000f / duration) * w
                        drawCircle(Purple, 8.dp.toPx(), Offset(px, tl.y + h * 0.82f))
                    }
                    drawRect(Accent.copy(alpha = 0.7f), tl, Size(w, h), style = Stroke(1.dp.toPx()))
                }
                Text("Preview native · renderer OpenGL menyusul", color = Muted, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp))
            }

            // transport
            Row(Modifier.fillMaxWidth().background(Panel).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { playing = !playing }) {
                    Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playing) "Jeda" else "Putar", tint = Accent, modifier = Modifier.size(30.dp))
                }
                Text(fmt(timeMs) + " / " + fmt(duration), color = TextMain, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(112.dp))
                Slider(
                    value = timeMs, onValueChange = { timeMs = it }, valueRange = 0f..duration,
                    colors = SliderDefaults.colors(thumbColor = Accent, activeTrackColor = Accent, inactiveTrackColor = Line),
                    modifier = Modifier.weight(1f)
                )
            }

            Timeline(duration, timeMs) { timeMs = it }

            // toolbar
            LazyRow(
                Modifier.fillMaxWidth().background(Panel).navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(Tools) { tool ->
                    Column(
                        Modifier.clip(RoundedCornerShape(12.dp)).clickable { soon(tool.label) }.padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(tool.icon, tool.label, tint = TextMain)
                        Text(tool.label, color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun Timeline(durationMs: Float, timeMs: Float, onSeek: (Float) -> Unit) {
    val density = LocalDensity.current
    val pxPerSec = with(density) { 72.dp.toPx() }
    val totalWidth = ((durationMs / 1000f) * 72).dp + 56.dp
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = Muted, fontSize = 10.sp)
    val clipStyle = TextStyle(color = Bg, fontSize = 11.sp, fontWeight = FontWeight.Bold)

    Box(Modifier.fillMaxWidth().height(148.dp).background(Color(0xFF0D0F19)).horizontalScroll(rememberScrollState())) {
        Canvas(
            Modifier.width(totalWidth).height(148.dp).pointerInput(durationMs) {
                detectTapGestures { off -> onSeek((off.x / pxPerSec * 1000f).coerceIn(0f, durationMs)) }
            }
        ) {
            val secs = (durationMs / 1000f).toInt()
            // ruler
            for (s in 0..secs) {
                val x = s * pxPerSec
                drawLine(Line, Offset(x, 14.dp.toPx()), Offset(x, 22.dp.toPx()), 1.dp.toPx())
                drawText(measurer, "${s}s", Offset(x + 3.dp.toPx(), 0f), labelStyle)
                if (s < secs) drawLine(Line.copy(alpha = 0.5f), Offset(x + pxPerSec / 2, 18.dp.toPx()), Offset(x + pxPerSec / 2, 22.dp.toPx()), 1.dp.toPx())
            }
            // contoh klip (placeholder)
            val rowH = 30.dp.toPx()
            val top = 30.dp.toPx()
            val gap = 8.dp.toPx()
            data class C(val row: Int, val from: Float, val to: Float, val color: Color, val label: String)
            val clips = listOf(
                C(0, 0f, 0.45f, Accent, "Video 1"), C(0, 0.5f, 1f, Purple, "Video 2"),
                C(1, 0.1f, 0.7f, Cyan, "Teks"), C(2, 0f, 1f, Orange.copy(alpha = 0.85f), "Audio")
            )
            clips.forEach { c ->
                val x1 = c.from * secs * pxPerSec
                val x2 = c.to * secs * pxPerSec
                val y = top + c.row * (rowH + gap)
                drawRoundRect(c.color, Offset(x1, y), Size(x2 - x1 - 2.dp.toPx(), rowH), CornerRadius(8.dp.toPx()))
                drawText(measurer, c.label, Offset(x1 + 8.dp.toPx(), y + 8.dp.toPx()), clipStyle)
            }
            // playhead
            val px = timeMs / 1000f * pxPerSec
            drawLine(Color.White, Offset(px, 0f), Offset(px, size.height), 2.dp.toPx())
            val head = Path().apply {
                moveTo(px - 6.dp.toPx(), 0f); lineTo(px + 6.dp.toPx(), 0f); lineTo(px, 9.dp.toPx()); close()
            }
            drawPath(head, Color.White)
        }
    }
}

private fun fmt(ms: Float): String {
    val total = (ms / 10f).toInt()
    val cs = total % 100
    val s = (total / 100) % 60
    val m = total / 6000
    return "%02d:%02d.%02d".format(m, s, cs)
}
