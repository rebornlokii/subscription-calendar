package org.example.subscriptioncalendar.ui.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * Neutral ink, paper and secondary labels. Keep the printed page separate
 * from the canvas so its edges remain visible in dark appearance.
 * Port of Palette.swift. Light/dark pairs are the `UIColor(white:)` values
 * from the Swift source; the increased-contrast pairs are kept in the Swift
 * file and apply there through the system contrast setting (Android has no
 * equivalent, so the standard pair is used).
 */
data class CalendarColors(
    val canvas: Color,
    val paper: Color,
    val ink: Color,
    val detail: Color,
    val control: Color,
    val muted: Color,
    val outside: Color,
    val edge: Color,
    val menuText: Color,
    val menu: Color,
    val remove: Color,
    val check: Color,
    val separator: Color,
    val grabber: Color,
)

val LightCalendarColors = CalendarColors(
    canvas = Color(0xFFFDFDFD),
    paper = Color(0xFFFFFFFF),
    ink = Color(0xFF101010),
    detail = Color(0xFF5E5E5E),
    control = Color(0xFF646464),
    muted = Color(0xFF6C6C6C),
    outside = Color(0xFF737373),
    edge = Color(0xFFE1E1E1),
    menuText = Color(0xFF606060),
    menu = Color(0xFFF2F2F5),
    remove = Color(0xFFBF1A24),
    check = Color(0xFF00AB7A),
    separator = Color.Black.copy(alpha = 0.22f),
    grabber = Color.Black.copy(alpha = 0.32f),
)

val DarkCalendarColors = CalendarColors(
    canvas = Color(0xFF111111),
    paper = Color(0xFF232323),
    ink = Color(0xFFF7F7F7),
    detail = Color(0xFFBCBCBC),
    control = Color(0xFFB5B5B5),
    muted = Color(0xFFA8A8A8),
    outside = Color(0xFF989898),
    edge = Color(0xFF404040),
    menuText = Color(0xFFC9C9C9),
    menu = Color(0xFF2E2E2E),
    remove = Color(0xFFFF8C8C),
    check = Color(0xFF00AB7A),
    separator = Color.White.copy(alpha = 0.28f),
    grabber = Color.White.copy(alpha = 0.35f),
)

/** Only used for custom services without an illustrated mark (Swift `iconColors`). */
val IconPalette: List<Color> = listOf(
    Color(0xFFC85A4B), Color(0xFFD47B4A), Color(0xFFC99A3E), Color(0xFF5E8C6A),
    Color(0xFF3F8880), Color(0xFF4A789C), Color(0xFF5B669E), Color(0xFF7E6096),
    Color(0xFFB55D7A), Color(0xFF7A6352), Color(0xFF59656F), Color(0xFF443E36),
)

val LocalCalendarColors = staticCompositionLocalOf { LightCalendarColors }

/** Port of `@Environment(\.accessibilityReduceMotion)`: animations disabled at system level. */
val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun CalendarTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = if (dark) DarkCalendarColors else LightCalendarColors
    val reduceMotion = rememberReduceMotion()

    MaterialTheme(
        colorScheme = if (dark) {
            darkColorScheme(
                primary = colors.ink,
                onPrimary = colors.paper,
                background = colors.canvas,
                surface = colors.paper,
                onSurface = colors.ink,
                surfaceVariant = colors.menu,
                onSurfaceVariant = colors.detail,
                outline = colors.edge,
                error = colors.remove,
            )
        } else {
            lightColorScheme(
                primary = colors.ink,
                onPrimary = colors.paper,
                background = colors.canvas,
                surface = colors.paper,
                onSurface = colors.ink,
                surfaceVariant = colors.menu,
                onSurfaceVariant = colors.detail,
                outline = colors.edge,
                error = colors.remove,
            )
        },
    ) {
        CompositionLocalProvider(
            LocalCalendarColors provides colors,
            LocalReduceMotion provides reduceMotion,
        ) {
            content()
        }
    }
}

@Composable
fun rememberReduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}
