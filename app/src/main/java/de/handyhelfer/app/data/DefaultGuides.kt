package de.handyhelfer.app.data

import de.handyhelfer.app.model.Guide
import de.handyhelfer.app.model.GuideStep

object DefaultGuides {
    private const val WHATSAPP_PACKAGE = "com.whatsapp"

    fun createStarterGuides(): List<Guide> = listOf(
        Guide(
            title = "Foto schicken",
            iconKey = "camera",
            colorKey = "green",
            steps = listOf(
                GuideStep(
                    text = "Öffne WhatsApp: Tippe auf das grüne WhatsApp-Symbol.",
                    appPackage = WHATSAPP_PACKAGE,
                    appLabel = "WhatsApp"
                ),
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
                GuideStep(
                    text = "Selbst anrufen: Öffne WhatsApp und tippe auf den Namen der Person.",
                    appPackage = WHATSAPP_PACKAGE,
                    appLabel = "WhatsApp"
                ),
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

    /** Zusätzliche Vorlagen, die im Bearbeitungsmodus einzeln hinzugefügt werden können. */
    private fun createExtraTemplates(): List<Guide> = listOf(
        Guide(
            title = "Betrugsanruf erkennen",
            iconKey = "shield",
            colorKey = "orange",
            steps = listOf(
                GuideStep(text = "Jemand ruft an und will Geld, Schmuck oder eine PIN? Das ist fast immer Betrug."),
                GuideStep(text = "Auch wenn die Person sagt, sie sei von der Polizei, der Bank oder aus der Familie: Die echte Polizei fragt am Telefon nie nach Geld."),
                GuideStep(text = "Lege einfach auf. Das ist nicht unhöflich. Du musst nichts erklären."),
                GuideStep(text = "Rufe danach selbst jemanden aus der Familie an. Nimm die Nummer, die du schon kennst, und nicht die Rückruf-Taste."),
                GuideStep(text = "Gib niemals Geld oder Wertsachen an fremde Menschen an der Haustür. Bist du unsicher, wähle die 110.")
            )
        ),
        Guide(
            title = "Falsche Nachricht",
            iconKey = "shield",
            colorKey = "purple",
            steps = listOf(
                GuideStep(text = "Schreibt dir eine fremde Nummer „Hallo Mama“ oder „Hallo Oma, das ist meine neue Nummer“? Sei vorsichtig."),
                GuideStep(text = "Antworte nicht und tippe auf keinen Link in der Nachricht."),
                GuideStep(text = "Rufe dein Kind oder Enkelkind unter der alten Nummer an und frage nach."),
                GuideStep(text = "Überweise kein Geld, nur weil es in einer Nachricht steht, auch wenn es sehr eilig klingt.")
            )
        ),
        Guide(
            title = "Schrift größer stellen",
            iconKey = "text",
            colorKey = "blue",
            steps = listOf(
                GuideStep(
                    text = "Öffne die Einstellungen vom Handy. Das Symbol sieht aus wie ein Zahnrad.",
                    appPackage = "com.android.settings",
                    appLabel = "Einstellungen"
                ),
                GuideStep(text = "Tippe auf „Display“. Bei manchen Handys heißt es „Anzeige“."),
                GuideStep(text = "Tippe auf „Schriftgröße“ oder „Anzeigegröße und Text“."),
                GuideStep(text = "Schiebe den Punkt auf der Linie nach rechts, bis du die Schrift gut lesen kannst.")
            )
        ),
        Guide(
            title = "Taschenlampe",
            iconKey = "light",
            colorKey = "amber",
            steps = listOf(
                GuideStep(text = "Streiche mit dem Finger ganz oben vom Bildschirmrand nach unten."),
                GuideStep(text = "Tippe auf das Feld „Taschenlampe“. Siehst du es nicht, streiche noch einmal nach unten."),
                GuideStep(text = "Zum Ausschalten tippst du noch einmal auf „Taschenlampe“.")
            )
        )
    )

    /** Alle Vorlagen: zuerst die zusätzlichen, danach die sechs Startbeispiele. */
    fun createAllTemplates(): List<Guide> = createExtraTemplates() + createStarterGuides()
}
