package io.github.kolod.bridgeszp.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import io.github.kolod.bridgeszp.StatusKind

/** Material 3 with the system's dynamic colours where available (Android 12+), as in Updater. */
@Composable
fun BridgesTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = when {
        Build.VERSION.SDK_INT >= 31 -> {
            val context = LocalContext.current
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(colorScheme = colors, content = content)
}

/** Fixed traffic-light colours: the meaning must not change with the wallpaper. */
data class StatusColors(val container: Color, val content: Color)

@Composable
fun statusColors(kind: StatusKind): StatusColors {
    val dark = isSystemInDarkTheme()
    return when (kind) {
        StatusKind.CLOSED -> if (dark) StatusColors(Color(0xFF8C1D18), Color(0xFFFFDAD6)) else StatusColors(Color(0xFFFFDAD6), Color(0xFF410002))
        StatusKind.RESTRICTED -> if (dark) StatusColors(Color(0xFF6B4E00), Color(0xFFFFDF9E)) else StatusColors(Color(0xFFFFDF9E), Color(0xFF261A00))
        StatusKind.OPEN -> if (dark) StatusColors(Color(0xFF1E5128), Color(0xFFB7F1B9)) else StatusColors(Color(0xFFB7F1B9), Color(0xFF002106))
        StatusKind.UNKNOWN -> StatusColors(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
