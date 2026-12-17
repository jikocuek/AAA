package id.openmotion.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

val Bg = Color(0xFF10121D)
val Panel = Color(0xFF1A1D2D)
val Panel2 = Color(0xFF202437)
val Line = Color(0xFF30364C)
val TextMain = Color(0xFFF2F4FB)
val Muted = Color(0xFF9BA3B8)
val Accent = Color(0xFF00D7A7)
val Purple = Color(0xFF8374FF)
val Cyan = Color(0xFF43CBE8)
val Orange = Color(0xFFFFC04A)
val Pink = Color(0xFFFF6DA9)
val Danger = Color(0xFFFF667C)

private val Scheme = darkColorScheme(
    primary = Accent, onPrimary = Bg,
    secondary = Purple, onSecondary = Color.White,
    background = Bg, onBackground = TextMain,
    surface = Panel, onSurface = TextMain,
    surfaceVariant = Panel2, onSurfaceVariant = Muted,
    outline = Line, error = Danger
)

private val Type = Typography(
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun OpenMotionTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = Type, shapes = AppShapes, content = content)
}
