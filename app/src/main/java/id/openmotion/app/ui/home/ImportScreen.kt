package id.openmotion.app.ui.home

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private class Info(val title: String, val detail: String, val thumb: ImageBitmap?)

private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 15000; readTimeout = 30000 }

/** Hanya membaca info publik (judul, keterangan, thumbnail) dari halaman share. */
private fun preview(url: String): Info {
    val html = open(url).inputStream.bufferedReader().use { it.readText() }
    fun meta(k: String) = Regex("property=\"og:$k\"\\s+content=\"([^\"]*)\"").find(html)?.groupValues?.get(1)?.replace("&amp;", "&")
    val thumb = meta("image")?.let { u -> runCatching { open(u).inputStream.use { BitmapFactory.decodeStream(it) }?.asImageBitmap() }.getOrNull() }
    return Info(meta("title") ?: "Preset", meta("description") ?: "", thumb)
}

@Composable
fun ImportScreen(vm: HomeViewModel, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var link by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var info by remember { mutableStateOf<Info?>(null) }
    fun import(uri: Uri) { busy = true; vm.importXml(uri, onOpen) { message = it; busy = false } }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(::import) }

    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("← Kembali") }
        Text("Impor preset", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Dari file XML", fontWeight = FontWeight.Bold)
                Button(onClick = { picker.launch(arrayOf("text/xml", "application/xml", "application/octet-stream")) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Pilih file XML") }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Dari link", fontWeight = FontWeight.Bold)
                OutlinedTextField(link, { link = it; info = null; message = "" }, label = { Text("Tempel link") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(enabled = !busy && link.isNotBlank(), modifier = Modifier.fillMaxWidth(), onClick = {
                    val url = link.trim()
                    if (!url.startsWith("https://")) { message = "Link harus diawali https://"; return@Button }
                    busy = true; message = ""
                    scope.launch {
                        try {
                            if (Uri.parse(url).host == "alightcreative.com") {
                                info = withContext(Dispatchers.IO) { preview(url) }
                                message = "Link Alight Motion hanya bisa dilihat infonya. Isi preset tidak tersedia untuk aplikasi lain; impor lewat file XML."
                                busy = false
                            } else {
                                val file = withContext(Dispatchers.IO) {
                                    File(ctx.cacheDir, "unduh.xml").also { f -> open(url).inputStream.use { i -> f.outputStream().use { i.copyTo(it) } } }
                                }
                                import(Uri.fromFile(file))
                            }
                        } catch (e: Exception) { message = "Gagal: ${e.message}"; busy = false }
                    }
                }) { Text("Ambil") }
            }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        info?.let { i ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    i.thumb?.let { Image(it, i.title, Modifier.fillMaxWidth().height(200.dp)) }
                    Text(i.title, fontWeight = FontWeight.Bold)
                    Text(i.detail)
                }
            }
        }
        if (message.isNotEmpty()) Text(message)
    }
}
