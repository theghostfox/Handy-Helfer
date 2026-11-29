package de.handyhelfer.app.data

import de.handyhelfer.app.model.Guide
import de.handyhelfer.app.model.GuideStep

object DefaultGuides {
    fun createStarterGuides(): List<Guide> = listOf(
        Guide(
            title = "Foto schicken",
            iconKey = "camera",
            colorKey = "green",
            steps = listOf(
                GuideStep(text = "Tippe auf dem Startbildschirm auf das grüne WhatsApp-Symbol."),
                GuideStep(text = "Tippe auf den Namen der Person, der du das Foto schicken möchtest."),
                GuideStep(text = "Tippe ganz unten rechts neben dem Schreibfeld auf das kleine Kamera-Symbol."),
                GuideStep(text = "Wähle das gewünschte Foto aus und tippe unten rechts auf den grünen Pfeil.")
            )
        ),
        Guide(
            title = "Lautstärke & Ton",
            iconKey = "volume",
            colorKey = "blue",
            steps = listOf(
                GuideStep(text = "Am rechten Rand vom Handy sind zwei Tasten unter der Ein/Aus-Taste: das ist die Lautstärke."),
                GuideStep(text = "Drücke oben auf die lange Taste, um es lauter zu machen. Auf dem Bildschirm erscheint ein Balken."),
                GuideStep(text = "Tippe auf das kleine Glockensymbol über dem Balken, bis es NICHT mehr durchgestrichen ist.")
            )
        ),
        Guide(
            title = "Videoanruf",
            iconKey = "video",
            colorKey = "purple",
            steps = listOf(
                GuideStep(text = "Wenn es klingelt: Wische den grünen Hörer nach oben oder tippe auf „Annehmen“."),
                GuideStep(text = "Selbst anrufen: Öffne WhatsApp und tippe auf den Namen der Person."),
                GuideStep(text = "Tippe ganz oben rechts auf das kleine Kamera-Symbol. Halte das Handy beim Sprechen mit etwas Abstand.")
            )
        ),
        Guide(
            title = "WLAN prüfen",
            iconKey = "wifi",
            colorKey = "teal",
            steps = listOf(
                GuideStep(text = "Streiche mit dem Finger ganz oben vom Bildschirmrand einmal nach unten."),
                GuideStep(text = "Tippe oben links auf das Feld „Internet“."),
                GuideStep(text = "Schau, ob bei „WLAN“ der Schalter eingeschaltet ist und darunter der Name vom Heim-WLAN steht.")
            )
        ),
        Guide(
            title = "Sprachnachricht",
            iconKey = "mic",
            colorKey = "orange",
            steps = listOf(
                GuideStep(text = "Anhören: Tippe im WhatsApp-Chat auf das kleine Dreieck (Abspielen) neben der Sprachnachricht."),
                GuideStep(text = "Aufnehmen: Halte unten rechts das grüne Mikrofon gedrückt und sprich deutlich."),
                GuideStep(text = "Wenn du fertig bist, lass den Finger einfach los – dann wird die Nachricht verschickt.")
            )
        ),
        Guide(
            title = "Handy neu starten",
            iconKey = "power",
            colorKey = "amber",
            steps = listOf(
                GuideStep(text = "Wenn etwas hängt: Drücke rechts am Handy gleichzeitig die Ein/Aus-Taste UND die Lauter-Taste."),
                GuideStep(text = "Tippe auf dem Bildschirm auf „Neu starten“."),
                GuideStep(text = "Warte kurz, bis der Bildschirm wieder hell wird, und gib dann deine PIN ein.")
            )
        )
    )
}
