package de.handyhelfer.app.model

import java.util.UUID

enum class MarkerStyle {
    CIRCLE,
    CIRCLE_WITH_ARROW,
    SWIPE_ARROW
}

data class HighlightMarker(
    val x: Float,
    val y: Float,
    val radius: Float = 0.09f,
    val style: MarkerStyle = MarkerStyle.CIRCLE,
    val endX: Float = 0.5f,
    val endY: Float = 0.3f
)

data class GuideStep(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val imageFileName: String? = null,
    val marker: HighlightMarker? = null,
    val cropTop: Float = 0f,
    val cropBottom: Float = 1f,
    /** Optional: App, die in diesem Schritt per Knopf geöffnet werden kann (z. B. "com.whatsapp"). */
    val appPackage: String? = null,
    val appLabel: String? = null
) {
    /** Ein Schritt ohne Text und ohne Bild hat für den Leser keinen Inhalt. */
    val hasContent: Boolean get() = text.isNotBlank() || imageFileName != null
}

data class Guide(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val iconKey: String = "help",
    val colorKey: String = "blue",
    val steps: List<GuideStep> = emptyList()
)

data class AppSettings(
    val homeTitle: String = "Handy-Helfer",
    val helperName: String = "",
    val helperPhone: String = "",
    val extraLargeText: Boolean = false,
    val singleColumnHome: Boolean = false,
    val keepScreenOn: Boolean = true,
    val showReadButton: Boolean = true,
    val autoReadSteps: Boolean = false,
    val speechRate: Float = 0.80f,
    val doubleTapProtection: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val unlockHoldSeconds: Float = 1.5f,
    val editPin: String = ""
)
