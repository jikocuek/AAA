package id.openmotion.app.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.openmotion.app.R
import id.openmotion.app.data.Preset
import id.openmotion.app.data.Presets
import id.openmotion.app.data.Project
import id.openmotion.app.ui.theme.Accent
import id.openmotion.app.ui.theme.Bg
import id.openmotion.app.ui.theme.Cyan
import id.openmotion.app.ui.theme.Danger
import id.openmotion.app.ui.theme.Line
import id.openmotion.app.ui.theme.Muted
import id.openmotion.app.ui.theme.Orange
import id.openmotion.app.ui.theme.Panel
import id.openmotion.app.ui.theme.Panel2
import id.openmotion.app.ui.theme.Pink
import id.openmotion.app.ui.theme.Purple
import id.openmotion.app.ui.theme.TextMain
import kotlin.math.abs

private data class Template(val name: String, val preset: Preset, val c1: Color, val c2: Color)

private val Templates = listOf(
    Template("Intro Neon", Presets[1], Color(0xFF0B1F2A), Cyan),
    Template("Reels Dinamis", Presets[0], Color(0xFF2A0B2A), Pink),
    Template("Kutipan Estetik", Presets[3], Color(0xFF2A210B), Orange),
    Template("Logo Reveal", Presets[2], Color(0xFF0B2A20), Accent),
    Template("Trailer Sinematik", Presets[4], Color(0xFF1A1440), Purple),
    Template("Slideshow Foto", Presets[1], Color(0xFF14202F), Color(0xFF5AA9FF))
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(vm: HomeViewModel, onImport: () -> Unit, onOpen: (String) -> Unit) {
    val projects by vm.projects.collectAsStateWithLifecycle()
    val loaded by vm.loaded.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val sort by vm.sort.collectAsStateWithLifecycle()
    val total by vm.all.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showNew by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<Project?>(null) }
    var renameFor by remember { mutableStateOf<Project?>(null) }
    var deleteFor by remember { mutableStateOf<Project?>(null) }
    var sortMenu by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Bg,
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
          androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.End) {
            androidx.compose.material3.Button(onClick = onImport, modifier = Modifier.padding(bottom = 8.dp)) { Text("Impor preset") }
            ExtendedFloatingActionButton(
                onClick = { showNew = true },
                containerColor = Accent, contentColor = Bg,
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text("Proyek baru", fontWeight = FontWeight.Bold) },
                modifier = Modifier.navigationBarsPadding()
            )
          }
        }
    ) { _ ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val columns = (maxWidth / 170.dp).toInt().coerceAtLeast(2)
            val navBottom = WindowInsets.navigationBars.let { with(androidx.compose.ui.platform.LocalDensity.current) { it.getBottom(this).toDp() } }

            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(bottom = navBottom + 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) { Hero(query, vm::setQuery) }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TabSwitch(tab) { tab = it }
                        if (tab == 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${projects.size} proyek", color = Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Box {
                                    TextButton(onClick = { sortMenu = true }) {
                                        Icon(Icons.Rounded.SwapVert, null, Modifier.size(18.dp), tint = Muted)
                                        Spacer(Modifier.width(4.dp))
                                        Text(sort.label, color = Muted)
                                    }
                                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                                        SortMode.entries.forEach { m ->
                                            DropdownMenuItem(text = { Text(m.label) }, onClick = { vm.setSort(m); sortMenu = false })
                                        }
                                    }
                                }
                            }
                        } else {
                            Text("Mulai cepat dari preset siap pakai", color = Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 12.dp))
                        }
                    }
                }

                if (tab == 0) {
                    if (loaded && projects.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) { EmptyState(isSearch = query.isNotBlank() && total.isNotEmpty()) { showNew = true } }
                    }
                    itemsIndexed(projects, key = { _, p -> p.id }) { i, p ->
                        ProjectCard(p, Modifier.padding(start = gridStart(i, columns), end = gridEnd(i, columns)),
                            onClick = { onOpen(p.id) }, onMore = { menuFor = p })
                    }
                } else {
                    itemsIndexed(Templates) { i, t ->
                        TemplateCard(t, Modifier.padding(start = gridStart(i, columns), end = gridEnd(i, columns))) {
                            onOpen(vm.create(t.name, t.preset, 30))
                        }
                    }
                }
            }
        }
    }

    if (showNew) {
        NewProjectSheet(
            defaultName = vm.nextDefaultName(),
            onDismiss = { showNew = false },
            onCreate = { name, preset, fps -> showNew = false; onOpen(vm.create(name, preset, fps)) }
        )
    }

    menuFor?.let { p ->
        ModalBottomSheet(onDismissRequest = { menuFor = null }, containerColor = Panel) {
            Column(Modifier.navigationBarsPadding().padding(bottom = 12.dp)) {
                Text(p.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                MenuRow(Icons.Rounded.FolderOpen, "Buka") { menuFor = null; onOpen(p.id) }
                MenuRow(Icons.Rounded.DriveFileRenameOutline, "Ganti nama") { renameFor = p; menuFor = null }
                MenuRow(Icons.Rounded.ContentCopy, "Duplikat") { vm.duplicate(p.id); menuFor = null }
                MenuRow(Icons.Rounded.Delete, "Hapus", Danger) { deleteFor = p; menuFor = null }
            }
        }
    }

    renameFor?.let { p ->
        var text by remember(p.id) { mutableStateOf(p.name) }
        AlertDialog(
            onDismissRequest = { renameFor = null },
            containerColor = Panel,
            title = { Text("Ganti nama") },
            text = { OutlinedTextField(text, { text = it }, singleLine = true) },
            confirmButton = { TextButton(onClick = { vm.rename(p.id, text); renameFor = null }) { Text("Simpan", color = Accent) } },
            dismissButton = { TextButton(onClick = { renameFor = null }) { Text("Batal") } }
        )
    }

    deleteFor?.let { p ->
        AlertDialog(
            onDismissRequest = { deleteFor = null },
            containerColor = Panel,
            title = { Text("Hapus proyek?") },
            text = { Text("\"${p.name}\" akan dihapus dari perangkat ini.") },
            confirmButton = { TextButton(onClick = { vm.delete(p.id); deleteFor = null }) { Text("Hapus", color = Danger) } },
            dismissButton = { TextButton(onClick = { deleteFor = null }) { Text("Batal") } }
        )
    }
}

private fun gridStart(i: Int, columns: Int) = if (i % columns == 0) 16.dp else 6.dp
private fun gridEnd(i: Int, columns: Int) = if (i % columns == columns - 1) 16.dp else 6.dp

@Composable
private fun Hero(query: String, onQuery: (String) -> Unit) {
    val inf = rememberInfiniteTransition(label = "hero")
    val glow by inf.animateFloat(0.5f, 1f, infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "glow")
    Column(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF1B2040), Bg)))
                val r = size.width * 0.65f
                val c1 = Offset(size.width * 0.9f, size.height * 0.05f)
                drawCircle(Brush.radialGradient(listOf(Purple.copy(alpha = 0.38f * glow), Color.Transparent), center = c1, radius = r), radius = r, center = c1)
                val c2 = Offset(size.width * 0.05f, size.height * 0.95f)
                drawCircle(Brush.radialGradient(listOf(Accent.copy(alpha = 0.22f * glow), Color.Transparent), center = c2, radius = r), radius = r, center = c2)
            }
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ic_logo), null, Modifier.size(46.dp), contentScale = ContentScale.Fit)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Open Motion", style = MaterialTheme.typography.headlineMedium)
                Text("Studio animasi di saku Anda", color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(16.dp))
        TextField(
            value = query, onValueChange = onQuery,
            placeholder = { Text("Cari proyek", color = Muted) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Muted) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Panel, unfocusedContainerColor = Panel,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                cursorColor = Accent
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun TabSwitch(selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(14.dp)).background(Panel).padding(4.dp)) {
        listOf("Proyek", "Template").forEachIndexed { i, label ->
            val bg by animateColorAsState(if (i == selected) Accent else Color.Transparent, label = "tabBg")
            val fg by animateColorAsState(if (i == selected) Bg else Muted, label = "tabFg")
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(bg)
                    .clickable { onSelect(i) }.padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) { Text(label, color = fg, fontWeight = FontWeight.Bold) }
        }
    }
}

private val Palettes = listOf(
    Color(0xFF1A1440) to Purple, Color(0xFF0B2A20) to Accent, Color(0xFF2A0B2A) to Pink,
    Color(0xFF0B1F2A) to Cyan, Color(0xFF2A210B) to Orange
)

@Composable
private fun Thumb(width: Int, height: Int, seed: String, modifier: Modifier = Modifier) {
    val (c1, c2) = Palettes[abs(seed.hashCode()) % Palettes.size]
    val ar = (width.toFloat() / height).coerceIn(0.4f, 2.4f)
    Canvas(modifier.background(Brush.linearGradient(listOf(Color(0xFF0B0E19), Color(0xFF1C2140))))) {
        val maxW = size.width * 0.62f
        val maxH = size.height * 0.74f
        var w = maxH * ar
        var h = maxH
        if (w > maxW) { w = maxW; h = w / ar }
        val tl = Offset((size.width - w) / 2, (size.height - h) / 2)
        drawRoundRect(
            Brush.linearGradient(listOf(c1, c2.copy(alpha = 0.55f)), start = tl, end = tl + Offset(w, h)),
            topLeft = tl, size = Size(w, h), cornerRadius = CornerRadius(8.dp.toPx())
        )
        val s = minOf(w, h) * 0.42f
        rotate(-12f, pivot = Offset(size.width / 2, size.height / 2)) {
            drawRoundRect(
                c2, topLeft = Offset(size.width / 2 - s / 2, size.height / 2 - s / 2), size = Size(s, s),
                cornerRadius = CornerRadius(6.dp.toPx()), style = Stroke(2.5.dp.toPx())
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectCard(p: Project, modifier: Modifier, onClick: () -> Unit, onMore: () -> Unit) {
    Card(
        onClick = onClick, modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Panel),
        border = BorderStroke(1.dp, Line.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Thumb(p.width, p.height, p.id, Modifier.fillMaxWidth().aspectRatio(16f / 10f))
        Row(Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${p.width}×${p.height} · ${p.fps}fps", color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                Text(timeAgo(p.updatedAt), color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onMore) { Icon(Icons.Rounded.MoreVert, "Menu", tint = Muted) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TemplateCard(t: Template, modifier: Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick, modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Panel),
        border = BorderStroke(1.dp, Line.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Box {
            Canvas(Modifier.fillMaxWidth().aspectRatio(16f / 10f).background(Brush.linearGradient(listOf(t.c1, Color(0xFF0B0E19))))) {
                val s = size.height * 0.5f
                rotate(-12f) {
                    drawRoundRect(t.c2, Offset(size.width / 2 - s / 2, size.height / 2 - s / 2), Size(s, s), CornerRadius(10.dp.toPx()), style = Stroke(3.dp.toPx()))
                }
            }
            Text(t.preset.ratio, color = Bg, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(8.dp).clip(RoundedCornerShape(8.dp)).background(t.c2).padding(horizontal = 8.dp, vertical = 2.dp))
        }
        Column(Modifier.padding(12.dp)) {
            Text(t.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${t.preset.width}×${t.preset.height} · Gunakan", color = Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun EmptyState(isSearch: Boolean, onNew: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(84.dp).clip(CircleShape).background(Panel2), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Movie, null, Modifier.size(40.dp), tint = Accent)
        }
        Spacer(Modifier.height(16.dp))
        Text(if (isSearch) "Tidak ada hasil" else "Belum ada proyek", style = MaterialTheme.typography.titleLarge)
        Text(if (isSearch) "Coba kata kunci lain." else "Buat proyek pertama Anda dan mulai beranimasi.", color = Muted, modifier = Modifier.padding(top = 4.dp))
        if (!isSearch) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onNew, colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) { Text("Buat proyek") }
        }
    }
}

@Composable
private fun MenuRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: Color = TextMain, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(label, color = tint) },
        leadingContent = { Icon(icon, null, tint = tint) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun NewProjectSheet(defaultName: String, onDismiss: () -> Unit, onCreate: (String, Preset, Int) -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(defaultName) }
    var preset by remember { mutableStateOf(Presets[0]) }
    var fps by remember { mutableIntStateOf(30) }
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = Accent.copy(alpha = 0.18f), selectedLabelColor = Accent
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = Panel) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Proyek baru", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(name, { name = it }, label = { Text("Nama proyek") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Thumb(preset.width, preset.height, "preview", Modifier.size(96.dp, 72.dp).clip(RoundedCornerShape(12.dp)))
                Column {
                    Text("${preset.label} ${preset.ratio}", fontWeight = FontWeight.Bold)
                    Text("${preset.width}×${preset.height} · ${fps}fps", color = Muted)
                }
            }

            Text("Rasio", color = Muted, style = MaterialTheme.typography.bodySmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Presets.forEach { pr ->
                    FilterChip(selected = pr == preset, onClick = { preset = pr }, label = { Text("${pr.label} ${pr.ratio}") }, colors = chipColors)
                }
            }
            Text("Frame rate", color = Muted, style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(24, 30, 60).forEach { f ->
                    FilterChip(selected = f == fps, onClick = { fps = f }, label = { Text("$f fps") }, colors = chipColors)
                }
            }
            Button(
                onClick = { onCreate(name, preset, fps) },
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg),
                modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)
            ) { Text("Buat proyek", fontWeight = FontWeight.Bold) }
        }
    }
}

private fun timeAgo(t: Long): String {
    val d = System.currentTimeMillis() - t
    val m = d / 60_000
    return when {
        m < 1 -> "Baru saja"
        m < 60 -> "$m mnt lalu"
        m < 60 * 24 -> "${m / 60} jam lalu"
        m < 60 * 24 * 30 -> "${m / (60 * 24)} hari lalu"
        else -> "${m / (60 * 24 * 30)} bln lalu"
    }
}
