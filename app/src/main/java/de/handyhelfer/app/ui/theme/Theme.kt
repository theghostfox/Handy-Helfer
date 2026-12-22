package de.handyhelfer.app.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Help
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

object AppColors {
    val Background = Color(0xFFFAF9F6)
    val Surface = Color(0xFFFFFFFF)
    val TextPrimary = Color(0xFF111827)
    val TextSecondary = Color(0xFF4B5563)
    val Border = Color(0xFFD1D5DB)
    val PrimaryBlue = Color(0xFF155EEF)
    val CallGreen = Color(0xFF157F3D)
    val MarkerRed = Color(0xFFDC2626)
    val EditHeaderBg = Color(0xFF1E293B)
}

data class TilePalette(
    val key: String,
    val label: String,
    val accent: Color,
    val tintBg: Color
)

val TilePalettes = listOf(
    TilePalette("blue", "Blau", Color(0xFF155EEF), Color(0xFFEFF4FF)),
    TilePalette("green", "Grün", Color(0xFF157F3D), Color(0xFFECFDF3)),
    TilePalette("purple", "Lila", Color(0xFF6D28D9), Color(0xFFF5F3FF)),
    TilePalette("teal", "Türkis", Color(0xFF0F766E), Color(0xFFF0FDFA)),
    TilePalette("orange", "Orange", Color(0xFFC2410C), Color(0xFFFFF7ED)),
    TilePalette("amber", "Braun", Color(0xFFB45309), Color(0xFFFFFBEB))
)

fun paletteForKey(key: String): TilePalette {
    return TilePalettes.firstOrNull { it.key == key } ?: TilePalettes.first()
}

data class IconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

val IconOptions = listOf(
    IconOption("camera", "Foto", Icons.Rounded.PhotoCamera),
    IconOption("chat", "Nachricht", Icons.AutoMirrored.Rounded.Chat),
    IconOption("phone", "Telefon", Icons.Rounded.Phone),
    IconOption("volume", "Ton", Icons.AutoMirrored.Rounded.VolumeUp),
    IconOption("video", "Video", Icons.Rounded.Videocam),
    IconOption("wifi", "WLAN", Icons.Rounded.Wifi),
    IconOption("mic", "Mikrofon", Icons.Rounded.Mic),
    IconOption("power", "Neustart", Icons.Rounded.PowerSettingsNew),
    IconOption("image", "Galerie", Icons.Rounded.Image),
    IconOption("calendar", "Kalender", Icons.Rounded.CalendarMonth),
    IconOption("meds", "Tabletten", Icons.Rounded.Medication),
    IconOption("email", "E-Mail", Icons.Rounded.Email),
    IconOption("web", "Internet", Icons.Rounded.Public),
    IconOption("light", "Lampe", Icons.Rounded.FlashlightOn),
    IconOption("shield", "Schutz", Icons.Rounded.Security),
    IconOption("text", "Schrift", Icons.Rounded.TextFields),
    IconOption("settings", "Einst.", Icons.Rounded.Settings),
    IconOption("help", "Hilfe", Icons.AutoMirrored.Rounded.Help)
)

fun iconForKey(key: String): ImageVector {
    return IconOptions.firstOrNull { it.key == key }?.icon ?: Icons.AutoMirrored.Rounded.Help
}

private val LightColors = lightColorScheme(
    primary = AppColors.PrimaryBlue,
    onPrimary = Color.White,
    background = AppColors.Background,
    onBackground = AppColors.TextPrimary,
    surface = AppColors.Surface,
    onSurface = AppColors.TextPrimary,
    outline = AppColors.Border
)

@Composable
fun HandyHelferTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
