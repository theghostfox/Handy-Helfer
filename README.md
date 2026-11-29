# Handy-Helfer

Eine kostenlose, komplett offline funktionierende Android-App für Senioren – als persönlicher Schritt-für-Schritt-Spickzettel direkt auf dem Smartphone.

Keine Werbung, kein Konto, keine Cloud und **keine Internet-Berechtigung**.

---

## Download & Installation

Die fertige App steht unter **[Releases](../../releases/latest)** zum direkten Download bereit:

1. Auf dem Android-Handy die Datei **`HandyHelfer.apk`** unter *Releases* herunterladen.
2. Die heruntergeladene Datei antippen und einmalig **„Aus dieser Quelle installieren“** erlauben.
3. App installieren und öffnen *(benötigt Android 8.0 oder neuer)*.

---

## Funktionen

### Für Senioren (Standard-Ansicht)
* **Klare Themen-Kacheln:** Große, kontrastreiche Kacheln mit eindeutigen Symbolen und Alltagssprache – ohne verschachtelte Menüs.
* **Ein Schritt pro Bildschirm:** Jeder Bildschirm zeigt genau einen kurzen Satz und optional einen echten Screenshot mit rotem Markierungskreis.
* **Große Daumen-Navigation:** Feste **Zurück**- und **Weiter**-Buttons mit ausreichend Abstand zur Android-Gestenleiste.
* **Offline-Vorlesefunktion:** Liest den aktuellen Schritt per Knopfdruck deutlich und auf Wunsch verlangsamt vor (Android-Sprachausgabe).
* **Direkter Hilfe-Button:** Optionaler großer grüner Anruf-Button auf der Startseite und am Ende jeder Anleitung (öffnet direkt die Telefon-App mit hinterlegter Nummer).
* **6 Start-Anleitungen vorinstalliert:** *Foto schicken, Lautstärke & Ton, Videoanruf, WLAN prüfen, Sprachnachricht* und *Handy neu starten* (alle frei anpass- oder löschbar).

### Für Angehörige (Versteckter Bearbeitungsmodus)
Oben rechts auf der Startseite befindet sich ein unauffälliges **`+`-Symbol**. Es reagiert bewusst **nicht** auf kurzes Antippen, sondern öffnet den Bearbeitungsmodus erst nach **1,5 Sekunden Gedrückthalten**.

* **Direkt auf dem Handy pflegen:** Neue Anleitungen, Schritte, Farben und Symbole jederzeit ohne PC anlegen, umsortieren oder löschen.
* **Screenshots markieren:** Bilder über den Android Photo Picker auswählen und per Finger direkt einen **roten Kreis (optional mit Pfeil)** auf die richtige Stelle setzen.
* **Optionen:** Hilfe-Name & Telefonnummer hinterlegen, extra große Schrift aktivieren und Vorlesetempo anpassen.
* **ZIP-Backup:** Alle Anleitungen, Screenshots und Einstellungen als eine ZIP-Datei exportieren und bei einem Handywechsel wieder importieren.

---

## Datenschutz

Die App speichert alle Texte, Bilder und Einstellungen ausschließlich lokal im privaten App-Speicher des Geräts. Sie fordert **keinen Internetzugriff** und **keine breiten Speicher- oder Telefon-Berechtigungen** an.

---

## Selbst bauen (optional)

Das Projekt basiert auf **Kotlin** und **Jetpack Compose** (Gradle 8.9, JDK 17) und enthält einen fertigen GitHub-Actions-Workflow (`.github/workflows/build-apk.yml`), der bei jedem Push automatisch eine APK unter *Releases* erstellt.
