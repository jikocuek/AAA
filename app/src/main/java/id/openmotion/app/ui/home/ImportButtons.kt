package id.openmotion.app.ui.home

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

@Composable
fun ImportButtons(vm: HomeViewModel, onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    fun toast(m: String) = Toast.makeText(ctx, m, Toast.LENGTH_LONG).show()
    var showLink by remember { mutableStateOf(false) }
    var link by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importXml(uri, onOpen, ::toast)
    }
    Button(onClick = { picker.launch(arrayOf("text/xml", "application/xml", "application/octet-stream")) }) { Text("Impor XML") }
    Button(onClick = { showLink = true }) { Text("Link preset") }
    if (showLink) AlertDialog(
        onDismissRequest = { showLink = false },
        title = { Text("Buka link preset") },
        text = {
            androidx.compose.foundation.layout.Column {
                Text("Link dibuka di Alight Motion/browser. Ekspor XML dari sana, lalu pakai Impor XML.")
                OutlinedTextField(link, { link = it }, singleLine = true, label = { Text("https://alightcreative.com/am/share/…") })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val uri = Uri.parse(link.trim())
                if (uri.scheme == "https" && uri.host == "alightcreative.com" && uri.path.orEmpty().startsWith("/am/share/")) {
                    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri)); showLink = false }
                    catch (e: Exception) { toast("Tidak ada aplikasi untuk membuka link") }
                } else toast("Link preset tidak valid")
            }) { Text("Buka") }
        },
        dismissButton = { TextButton(onClick = { showLink = false }) { Text("Batal") } }
    )
}
