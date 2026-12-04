package dev.v0idnetwork.netscope.ui
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Dark = darkColorScheme(primary = Color(0xFF00E5FF), secondary = Color(0xFF69F0AE), background = Color(0xFF0A0E14), surface = Color(0xFF121821), error = Color(0xFFFF5252))
private val Light = lightColorScheme(primary = Color(0xFF006C7A), secondary = Color(0xFF00794A), background = Color(0xFFF4F8FA), surface = Color.White)

@Composable fun NetScopeTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
