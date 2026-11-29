package de.handyhelfer.app.model

import java.util.UUID

enum class MarkerStyle {
    CIRCLE,
    CIRCLE_WITH_ARROW
}

data class HighlightMarker(
    val x: Float,
    val y: Float,
    val radius: Float = 0.09f,
    val style: MarkerStyle = MarkerStyle.CIRCLE
)

data class GuideStep(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val imageFileName: String? = null,
    val marker: HighlightMarker? = null
)

data class Guide(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val iconKey: String = "help",
    val colorKey: String = "blue",
    val steps: List<GuideStep> = emptyList()
)

data class AppSettings(
    val helperName: String = "",
    val helperPhone: String = "",
    val extraLargeText: Boolean = false,
    val slowSpeech: Boolean = true
)
