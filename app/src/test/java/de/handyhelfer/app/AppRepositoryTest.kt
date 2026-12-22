package de.handyhelfer.app

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import de.handyhelfer.app.data.AppRepository
import de.handyhelfer.app.data.DefaultGuides
import de.handyhelfer.app.data.LoadNotice
import de.handyhelfer.app.model.AppSettings
import de.handyhelfer.app.model.Guide
import de.handyhelfer.app.model.GuideStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.UUID
import java.util.zip.ZipFile

@RunWith(RobolectricTestRunner::class)
class AppRepositoryTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val repository = AppRepository(context)
    private val guidesFile = File(context.filesDir, "guides.json")
    private val backupCopy = File(context.filesDir, "guides.json.bak")

    private fun newImage(content: String = "bild", ageDays: Int = 0): String {
        val name = "step_${UUID.randomUUID()}.jpg"
        File(repository.imagesDir, name).apply {
            writeText(content)
            setLastModified(System.currentTimeMillis() - ageDays * 24L * 60 * 60 * 1000)
        }
        return name
    }

    private fun guide(title: String, image: String? = null) =
        Guide(title = title, steps = listOf(GuideStep(text = "Schritt", imageFileName = image)))

    private fun export(guides: List<Guide>, settings: AppSettings = AppSettings()): Uri {
        val uri = Uri.fromFile(File(context.cacheDir, "backup.zip"))
        repository.exportBackupZip(uri, guides, settings).getOrThrow()
        return uri
    }

    @Test
    fun `erster Start legt die sechs Beispiele an`() {
        assertEquals(6, repository.loadGuides().size)
        assertNull(repository.loadNotice)
        assertTrue(guidesFile.exists())
    }

    @Test
    fun `Speichern und Laden behaelt alle Felder inklusive App-Knopf`() {
        val step = GuideStep(text = "Öffnen", appPackage = "com.whatsapp", appLabel = "WhatsApp")
        val original = listOf(Guide(title = "Test", steps = listOf(step)))
        repository.saveGuides(original)
        assertEquals(original, repository.loadGuides())
    }

    @Test
    fun `beschaedigte Datei wird aus der Sicherheitskopie wiederhergestellt und Bilder bleiben`() {
        val image = newImage(ageDays = 30)
        repository.saveGuides(listOf(guide("Alt", image)))
        repository.saveGuides(listOf(guide("Neu", image)))
        guidesFile.writeText("[{\"title\": \"Ne")

        val loaded = repository.loadGuides()

        assertEquals("Alt", loaded.single().title)
        assertEquals(LoadNotice.RESTORED_FROM_BACKUP_COPY, repository.loadNotice)
        repository.saveGuides(loaded)
        assertTrue(File(repository.imagesDir, image).exists())
    }

    @Test
    fun `ohne Sicherheitskopie bleiben die Bilder der beschaedigten Datei erhalten`() {
        val image = newImage(ageDays = 30)
        repository.saveGuides(listOf(guide("Alt", image)))
        backupCopy.delete()
        guidesFile.writeText(guidesFile.readText().dropLast(5))

        val loaded = repository.loadGuides()
        repository.saveGuides(loaded + guide("Danach"))
        repository.saveGuides(loaded)

        assertEquals(LoadNotice.RESET_TO_STARTERS, repository.loadNotice)
        assertTrue(File(repository.imagesDir, image).exists())
    }

    @Test
    fun `nur alte unbenutzte Bilder werden geloescht`() {
        val old = newImage(ageDays = 3)
        val fresh = newImage()
        val used = newImage(ageDays = 3)
        repository.saveGuides(listOf(guide("A", used)))
        assertFalse(File(repository.imagesDir, old).exists())
        assertTrue(File(repository.imagesDir, fresh).exists())
        assertTrue(File(repository.imagesDir, used).exists())
    }

    @Test
    fun `Backup ersetzen uebernimmt Anleitungen, Bilder und Einstellungen`() {
        val image = newImage("inhalt")
        val uri = export(listOf(guide("Aus Backup", image)), AppSettings(helperName = "Enkel", editPin = "1234"))
        repository.saveGuides(listOf(guide("Wird ersetzt")))

        val content = repository.readBackupZip(uri).getOrThrow()
        assertEquals("Wird ersetzt", repository.loadGuides().single().title) // Lesen allein ändert nichts
        val replaced = repository.replaceAllWith(content).getOrThrow()

        assertEquals("Aus Backup", replaced.single().title)
        val restored = replaced.single().steps.single().imageFileName
        assertEquals("inhalt", File(repository.imagesDir, restored!!).readText())
        assertEquals("1234", repository.loadSettings().editPin)
    }

    @Test
    fun `Hinzufuegen behaelt vorhandene Anleitungen und Einstellungen`() {
        val image = newImage("eigenes")
        val mine = guide("Meine", image)
        val uri = export(listOf(guide("Neue", newImage("fremd"))), AppSettings(editPin = "9999"))
        repository.saveGuides(listOf(mine))

        val merged = repository.mergeInto(listOf(mine), repository.readBackupZip(uri).getOrThrow()).getOrThrow()

        assertEquals(listOf("Meine", "Neue"), merged.guides.map { it.title })
        assertEquals(1, merged.added)
        assertEquals("eigenes", File(repository.imagesDir, image).readText())
        assertEquals("", repository.loadSettings().editPin)
    }

    @Test
    fun `erneut geschickte Anleitung wird aktualisiert statt verdoppelt`() {
        val first = guide("Version 1")
        val other = guide("Andere")
        val uri = export(listOf(first.copy(title = "Version 2")))
        val merged = repository.mergeInto(listOf(first, other), repository.readBackupZip(uri).getOrThrow()).getOrThrow()
        assertEquals(listOf("Version 2", "Andere"), merged.guides.map { it.title })
        assertEquals(1, merged.updated)
    }

    @Test
    fun `geteilte Datei enthaelt keine Einstellungen`() {
        repository.saveSettings(AppSettings(helperPhone = "0171 123", editPin = "1234"))
        val file = repository.createShareFile(guide("Größe & Töne", newImage())).getOrThrow()
        assertEquals("Handy-Helfer_Groesse-Toene.zip", file.name)
        val names = ZipFile(file).use { zip -> zip.entries().toList().map { it.name } }
        assertEquals(2, names.size)
        assertFalse("settings.json" in names)
    }

    @Test
    fun `fremde oder kaputte Datei wird abgelehnt`() {
        val file = File(context.cacheDir, "kaputt.zip").apply { writeText("kein zip") }
        assertTrue(repository.readBackupZip(Uri.fromFile(file)).isFailure)
    }

    @Test
    fun `doppelte und leere IDs werden eindeutig gemacht`() {
        guidesFile.writeText("""[{"id":"a","title":"1"},{"id":"a","title":"2"},{"id":"","title":"3"}]""")
        val ids = repository.loadGuides().map { it.id }
        assertEquals(3, ids.toSet().size)
        assertFalse("" in ids)
    }

    @Test
    fun `Vorlagen haben Text und bei jedem Aufruf neue IDs`() {
        val templates = DefaultGuides.createAllTemplates()
        assertTrue(templates.all { g -> g.steps.isNotEmpty() && g.steps.all { it.text.isNotBlank() } })
        assertEquals(templates.size, templates.map { it.title }.toSet().size)
        assertNotEquals(templates.first().id, DefaultGuides.createAllTemplates().first().id)
    }
}
