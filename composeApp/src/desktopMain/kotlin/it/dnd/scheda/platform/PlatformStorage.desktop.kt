package it.dnd.scheda.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import it.dnd.scheda.data.serialization.CharacterCompendiumSerializer
import it.dnd.scheda.data.serialization.EquipmentCompendiumSerializer
import it.dnd.scheda.data.serialization.SettingsSerializer
import it.dnd.scheda.data.serialization.SheetSerializer
import it.dnd.scheda.data.serialization.SpellCompendiumSerializer
import it.dnd.scheda.domain.model.AppSettings
import it.dnd.scheda.domain.model.CharacterCompendium
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.EquipmentCompendium
import it.dnd.scheda.domain.model.SpellCompendium
import it.dnd.scheda.ui.i18n.AppStrings
import org.jetbrains.skia.Image
import java.awt.FileDialog
import java.awt.Frame
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.UUID
import javax.imageio.ImageIO

@Composable
actual fun rememberPlatformBridge(stringsProvider: () -> AppStrings): PlatformBridge {
    val currentStringsProvider by rememberUpdatedState(stringsProvider)

    return remember {
        val homeDir = File(System.getProperty("user.home"))
        val appDir = File(homeDir, ".dnd_sheet")
        val legacyDir = File(homeDir, ".dnd_scheda")
        if (!appDir.exists() && legacyDir.exists()) {
            runCatching { legacyDir.copyRecursively(appDir, overwrite = false) }
        }
        appDir.mkdirs()
        val portraitsDir = File(appDir, "portraits").apply { mkdirs() }
        val rosterFile = File(appDir, "characters.json")
        val settingsFile = File(appDir, "settings.json")
        val compendiumsFile = File(appDir, "custom_spell_compendiums.json")
        val charCompendiumsFile = File(appDir, "custom_character_compendiums.json")
        val equipCompendiumsFile = File(appDir, "custom_equipment_compendiums.json")

        object : PlatformBridge {
            override fun loadCharacters(): List<CharacterSheet> {
                if (!rosterFile.exists()) return emptyList()
                return runCatching {
                    SheetSerializer.decodeRoster(rosterFile.readText(StandardCharsets.UTF_8))
                }.getOrDefault(emptyList())
            }

            override fun saveCharacters(characters: List<CharacterSheet>) {
                runCatching {
                    rosterFile.writeText(
                        SheetSerializer.encodeRoster(characters),
                        StandardCharsets.UTF_8
                    )
                }
            }

            override fun loadSettings(): AppSettings {
                if (!settingsFile.exists()) return AppSettings()
                return runCatching {
                    SettingsSerializer.decode(settingsFile.readText(StandardCharsets.UTF_8))
                }.getOrDefault(AppSettings())
            }

            override fun saveSettings(settings: AppSettings) {
                runCatching {
                    settingsFile.writeText(
                        SettingsSerializer.encode(settings),
                        StandardCharsets.UTF_8
                    )
                }
            }

            override fun loadCustomSpellCompendiums(): List<SpellCompendium> {
                if (!compendiumsFile.exists()) return emptyList()
                return runCatching {
                    SpellCompendiumSerializer.decodeList(compendiumsFile.readText(StandardCharsets.UTF_8))
                }.getOrDefault(emptyList())
            }

            override fun saveCustomSpellCompendiums(compendiums: List<SpellCompendium>) {
                runCatching {
                    compendiumsFile.writeText(
                        SpellCompendiumSerializer.encodeList(compendiums),
                        StandardCharsets.UTF_8
                    )
                }
            }

            override fun loadCustomCharacterCompendiums(): List<CharacterCompendium> {
                if (!charCompendiumsFile.exists()) return emptyList()
                return runCatching {
                    CharacterCompendiumSerializer.decodeList(charCompendiumsFile.readText(StandardCharsets.UTF_8))
                }.getOrDefault(emptyList())
            }

            override fun saveCustomCharacterCompendiums(compendiums: List<CharacterCompendium>) {
                runCatching {
                    charCompendiumsFile.writeText(
                        CharacterCompendiumSerializer.encodeList(compendiums),
                        StandardCharsets.UTF_8
                    )
                }
            }

            override fun loadCustomEquipmentCompendiums(): List<EquipmentCompendium> {
                if (!equipCompendiumsFile.exists()) return emptyList()
                return runCatching {
                    EquipmentCompendiumSerializer.decodeList(equipCompendiumsFile.readText(StandardCharsets.UTF_8))
                }.getOrDefault(emptyList())
            }

            override fun saveCustomEquipmentCompendiums(compendiums: List<EquipmentCompendium>) {
                runCatching {
                    equipCompendiumsFile.writeText(
                        EquipmentCompendiumSerializer.encodeList(compendiums),
                        StandardCharsets.UTF_8
                    )
                }
            }

            override fun pickPortraitImage(onSelected: (String) -> Unit) {
                val dialog = FileDialog(null as Frame?, currentStringsProvider().pickPortraitDialogTitle, FileDialog.LOAD).apply {
                    setFilenameFilter { _, name ->
                        val lower = name.lowercase()
                        lower.endsWith(".png") || lower.endsWith(".jpg") ||
                            lower.endsWith(".jpeg") || lower.endsWith(".webp")
                    }
                    isVisible = true
                }
                val file = dialog.file
                val dir = dialog.directory
                if (file != null && dir != null) {
                    val source = File(dir, file)
                    runCatching {
                        val ext = source.extension.ifBlank { "jpg" }
                        val dest = File(portraitsDir, "portrait_${UUID.randomUUID()}.$ext")
                        source.copyTo(dest, overwrite = true)
                        onSelected(dest.absolutePath)
                    }
                }
            }

            override fun decodePortrait(uriOrPath: String): ImageBitmap? {
                if (uriOrPath.isBlank()) return null
                return runCatching {
                    val file = File(uriOrPath)
                    if (!file.exists()) return null
                    Image.makeFromEncoded(file.readBytes()).toComposeImageBitmap()
                }.getOrNull()
            }

            override fun encodePortraitToBase64(uriOrPath: String): String? {
                if (uriOrPath.isBlank()) return null
                return runCatching {
                    val file = File(uriOrPath)
                    if (!file.exists()) return null
                    val buffered = ImageIO.read(file) ?: return null
                    val out = ByteArrayOutputStream()
                    ImageIO.write(buffered, "jpg", out)
                    Base64.getEncoder().encodeToString(out.toByteArray())
                }.getOrNull()
            }

            override fun saveBase64Portrait(base64Data: String): String? {
                if (base64Data.isBlank()) return null
                return runCatching {
                    val bytes = Base64.getDecoder().decode(base64Data)
                    val dest = File(portraitsDir, "portrait_${UUID.randomUUID()}.jpg")
                    dest.writeBytes(bytes)
                    dest.absolutePath
                }.getOrNull()
            }

            override fun exportJsonFile(
                suggestedFileName: String,
                jsonContent: String,
                onResult: (String) -> Unit
            ) {
                val activeStrings = currentStringsProvider()
                val dialog = FileDialog(null as Frame?, activeStrings.exportJsonDialogTitle, FileDialog.SAVE).apply {
                    file = suggestedFileName
                    isVisible = true
                }
                val file = dialog.file
                val dir = dialog.directory
                if (file != null && dir != null) {
                    runCatching {
                        File(dir, file).writeText(jsonContent, StandardCharsets.UTF_8)
                    }.onSuccess {
                        onResult(activeStrings.jsonExportSuccess)
                    }.onFailure {
                        onResult(activeStrings.jsonExportError)
                    }
                }
            }

            override fun importJsonFile(
                onLoaded: (String) -> Unit,
                onError: (String) -> Unit
            ) {
                val activeStrings = currentStringsProvider()
                val dialog = FileDialog(null as Frame?, activeStrings.importJsonDialogTitle, FileDialog.LOAD).apply {
                    setFilenameFilter { _, name -> name.lowercase().endsWith(".json") }
                    isVisible = true
                }
                val file = dialog.file
                val dir = dialog.directory
                if (file != null && dir != null) {
                    runCatching {
                        val target = File(dir, file)
                        require(target.length() <= 50 * 1024 * 1024) { activeStrings.fileTooLargeError }
                        target.readText(StandardCharsets.UTF_8)
                    }.onSuccess { content ->
                        onLoaded(content)
                    }.onFailure {
                        onError(activeStrings.jsonImportError)
                    }
                }
            }

            override fun importJsonFiles(
                onLoaded: (List<String>) -> Unit,
                onError: (String) -> Unit
            ) {
                val activeStrings = currentStringsProvider()
                val dialog = FileDialog(null as Frame?, activeStrings.importJsonDialogTitle, FileDialog.LOAD).apply {
                    isMultipleMode = true
                    setFilenameFilter { _, name -> name.lowercase().endsWith(".json") }
                    isVisible = true
                }
                val selectedFiles = dialog.files?.toList().orEmpty().ifEmpty {
                    val file = dialog.file
                    val dir = dialog.directory
                    if (file != null && dir != null) listOf(File(dir, file)) else emptyList()
                }
                if (selectedFiles.isEmpty()) return

                val contents = mutableListOf<String>()
                var hadError = false
                selectedFiles.forEach { target ->
                    runCatching {
                        require(target.length() <= 50 * 1024 * 1024) { activeStrings.fileTooLargeError }
                        target.readText(StandardCharsets.UTF_8)
                    }.onSuccess { content ->
                        contents.add(content)
                    }.onFailure {
                        hadError = true
                    }
                }
                if (contents.isNotEmpty()) {
                    onLoaded(contents)
                } else if (hadError) {
                    onError(activeStrings.jsonImportError)
                }
            }

            override fun exportPdfFile(
                suggestedFileName: String,
                sheet: CharacterSheet,
                characterCatalog: it.dnd.scheda.domain.rules.MergedCharacterCatalog,
                distanceUnit: it.dnd.scheda.domain.model.DistanceUnit,
                onResult: (String) -> Unit
            ) {
                val activeStrings = currentStringsProvider()
                val pdfBytes = runCatching {
                    PdfSheetExporter.generateCharacterPdf(sheet, activeStrings, characterCatalog, distanceUnit)
                }.getOrElse { e ->
                    onResult(activeStrings.pdfGenerateError(e.message))
                    return
                }

                val dialog = FileDialog(null as Frame?, activeStrings.exportPdfDialogTitle, FileDialog.SAVE).apply {
                    file = suggestedFileName
                    isVisible = true
                }
                val file = dialog.file
                val dir = dialog.directory
                if (file != null && dir != null) {
                    runCatching {
                        File(dir, file).writeBytes(pdfBytes)
                    }.onSuccess {
                        onResult(activeStrings.pdfExportSuccess)
                    }.onFailure { e ->
                        onResult(activeStrings.pdfSaveError(e.message))
                    }
                }
            }
        }
    }
}
