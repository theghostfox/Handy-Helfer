# Handy-Helfer (Android-App für Senioren)

Eine komplett werbe-, konto- und internetfreie Schritt-für-Schritt-Spickzettel-App für Android (optimiert für Google Pixel).

## Funktionen
- **Oma-Ansicht:** Große, kontrastreiche Themen-Kacheln, genau ein Schritt pro Bildschirm, Offline-Vorlesefunktion (Android TTS), Sicherheitsabstand zur Pixel-Gestenleiste und optionaler Anruf-Button.
- **Versteckter Bearbeitungsmodus:** Das blasse `+` oben rechts **1,5 Sekunden gedrückt halten** (reagiert bewusst nicht auf kurzes Antippen).
  - Neue Anleitungen, Symbole, Farben und Schritte direkt auf dem Handy anlegen.
  - Screenshots über den Android Photo Picker auswählen und **per Finger einen roten Markierungskreis (optional mit Pfeil)** direkt auf die richtige Stelle setzen.
  - Hilfe-Telefonnummer, Schriftgröße, Vorlesetempo und **ZIP-Backup (Export/Import)** verwalten.
- **100 % Offline & ohne Berechtigungen:** Kein Internetzugriff, keine Werbung, keine Cloud.

---

## Auf GitHub einrichten & APK automatisch bauen

### 1. Repository anlegen & Dateien hochladen
1. Auf GitHub ein neues **öffentliches** Repository erstellen (z. B. `handy-helfer`).
2. Alle Dateien aus diesem Paket in das Repository hochladen (wichtig: inklusive des Ordners `.github/workflows/build-apk.yml`).

### 2. Einmalige Signatur einrichten (für saubere Updates)
Ohne die folgenden 4 Secrets baut GitHub automatisch eine installierbare Debug-APK. Mit diesen 4 Secrets wird automatisch eine sauber signierte **Release-APK** gebaut, über die du künftige Updates einfach drüberinstallieren kannst.

**A) Signatur-Schlüssel einmalig am Windows-PC erstellen (PowerShell):**
Falls `keytool` noch nicht installiert ist, zuerst einmalig `winget install EclipseAdoptium.Temurin.17.JDK` ausführen und PowerShell neu öffnen. Dann:

```powershell
keytool -genkey -v -keystore handyhelfer.jks -alias handyhelfer -keyalg RSA -keysize 2048 -validity 10000
```
*(Passwort gut merken und die Datei `handyhelfer.jks` sicher lokal aufbewahren – **niemals** ins öffentliche Repo hochladen!)*

**B) Datei für GitHub in die Zwischenablage kopieren (PowerShell):**
```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("handyhelfer.jks")) | Set-Clipboard
```

**C) Die 4 Secrets auf GitHub eintragen:**
Im Repository unter **Settings → Secrets and variables → Actions → New repository secret**:

| Secret-Name | Wert |
| :--- | :--- |
| `KEYSTORE_BASE64` | Inhalt aus der Zwischenablage einfügen |
| `KEYSTORE_PASSWORD` | Dein vergebenes Keystore-Passwort |
| `KEY_ALIAS` | `handyhelfer` |
| `KEY_PASSWORD` | Dein vergebenes Key-Passwort (meist identisch) |

### 3. APK bauen & auf dem Pixel installieren
1. Im Tab **Actions** auf **„Android APK bauen“ → Run workflow** klicken (oder passiert automatisch bei jedem Push).
2. Nach ca. 2 Minuten erscheint die fertige Datei auf der rechten Seite unter **Releases** (`HandyHelfer.apk`).
3. Diesen Release-Link direkt im Browser auf dem Google Pixel öffnen, `HandyHelfer.apk` herunterladen, einmalig *„Aus dieser Quelle installieren“* erlauben und installieren.

---

## App-Namen ändern
In `app/src/main/res/values/strings.xml` einfach `Handy-Helfer` durch deinen Wunschnamen ersetzen.
