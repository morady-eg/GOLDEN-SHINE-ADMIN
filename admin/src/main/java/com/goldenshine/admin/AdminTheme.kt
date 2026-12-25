package com.goldenshine.admin

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * The admin palette, taken from the Flutter theme the admin app ships today (`theme.dart`, the
 * non-employee branch): navy and gold on white, brand blue for actions. The technician app
 * deliberately uses a different, lighter palette; this one is the admin look and does not change.
 */
object GsAdmin {
    val Navy = Color(0xFF0D2B45)
    val NavyDark = Color(0xFF081E31)
    val Blue = Color(0xFF1E88E5)
    val BlueDark = Color(0xFF1565C0)
    val Gold = Color(0xFFD4AF37)
    val Silver = Color(0xFFC0C8D2)
    val Bg = Color(0xFFF3F6FA)
    val Card = Color(0xFFFFFFFF)
    val Success = Color(0xFF2E7D32)
    val Warning = Color(0xFFEF6C00)
    val Danger = Color(0xFFC62828)
    val Ink = Color(0xFF0D2B45)
    val Muted = Color(0xFF5B6675)
    val Line = Color(0xFFE8EDF4)
    val Field = Color(0xFFF5F8FC)
    /** Disabled controls: a navy-tinted grey, so a disabled button still reads as part of the palette. */
    val Disabled = Color(0xFF8FA3B8)
}

val CairoFamily = FontFamily(
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_semibold, FontWeight.SemiBold),
    Font(R.font.cairo_bold, FontWeight.Bold),
)

private val AdminTypography = Typography(
    titleLarge = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Bold, fontSize = 19.sp),
    titleMedium = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Medium, fontSize = 13.5.sp),
    bodySmall = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelLarge = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp),
)

@Composable
fun AdminTheme(content: @Composable () -> Unit) {
    // The admin app is light-only on purpose: it is a work tool and the current app is light.
    isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = GsAdmin.Navy,
            onPrimary = Color.White,
            secondary = GsAdmin.Gold,
            onSecondary = GsAdmin.Navy,
            background = GsAdmin.Bg,
            onBackground = GsAdmin.Ink,
            surface = GsAdmin.Card,
            onSurface = GsAdmin.Ink,
            error = GsAdmin.Danger,
        ),
        typography = AdminTypography,
        content = content,
    )
}
