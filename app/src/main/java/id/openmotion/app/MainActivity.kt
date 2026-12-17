package id.openmotion.app

import android.graphics.Color
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import id.openmotion.app.ui.home.ImportScreen
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import id.openmotion.app.ui.editor.EditorScreen
import id.openmotion.app.ui.home.HomeScreen
import id.openmotion.app.ui.home.HomeViewModel
import id.openmotion.app.ui.theme.Accent
import id.openmotion.app.ui.theme.Bg
import id.openmotion.app.ui.theme.Muted
import id.openmotion.app.ui.theme.OpenMotionTheme

class MainActivity : ComponentActivity() {
    private val vm: HomeViewModel by viewModels()

    private val incoming = mutableStateOf<Uri?>(null)

    @Suppress("DEPRECATION")
    private fun uriOf(i: Intent): Uri? = when (i.action) {
        Intent.ACTION_VIEW -> i.data
        Intent.ACTION_SEND -> i.getParcelableExtra(Intent.EXTRA_STREAM)
        else -> null
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        incoming.value = uriOf(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { !vm.loaded.value }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        if (savedInstanceState == null) incoming.value = uriOf(intent)
        setContent { OpenMotionTheme { OpenMotionApp(vm, incoming.value) { incoming.value = null } } }
    }
}

@Composable
private fun OpenMotionApp(vm: HomeViewModel, incoming: Uri?, onHandled: () -> Unit) {
    val nav = rememberNavController()
    val ctx = LocalContext.current
    val ready by vm.loaded.collectAsStateWithLifecycle()
    LaunchedEffect(incoming, ready) {
        if (incoming != null && ready) {
            vm.importXml(incoming, { nav.navigate("editor/$it") }) { Toast.makeText(ctx, it, Toast.LENGTH_LONG).show() }
            onHandled()
        }
    }
    NavHost(
        navController = nav,
        startDestination = "home",
        modifier = Modifier.fillMaxSize().background(Bg),
        enterTransition = { slideInHorizontally { it / 5 } + fadeIn() },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { slideOutHorizontally { it / 5 } + fadeOut() }
    ) {
        composable("home") {
            HomeScreen(vm, { nav.navigate("import") }) { id -> nav.navigate("editor/$id") }
        }
        composable("import") {
            ImportScreen(vm, { nav.popBackStack() }) { id -> nav.navigate("editor/$id") { popUpTo("home") } }
        }
        composable("editor/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
            val id = entry.arguments?.getString("id").orEmpty()
            val projects by vm.all.collectAsStateWithLifecycle()
            val loaded by vm.loaded.collectAsStateWithLifecycle()
            val project = projects.firstOrNull { it.id == id }
            LaunchedEffect(id, project != null) { if (project != null) vm.touch(id) }
            when {
                project != null -> EditorScreen(project) { nav.popBackStack() }
                !loaded -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator(color = Accent) }
                else -> Box(Modifier.fillMaxSize(), Alignment.Center) { Text("Proyek tidak ditemukan", color = Muted) }
            }
        }
    }
}
