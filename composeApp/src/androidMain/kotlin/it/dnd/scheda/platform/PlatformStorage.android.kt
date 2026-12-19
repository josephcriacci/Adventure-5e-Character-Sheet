package it.dnd.scheda.platform

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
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
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.UUID

@Composable
actual fun rememberPlatformBridge(stringsProvider: () -> AppStrings): PlatformBridge {
    val context = LocalContext.current
    val currentStringsProvider by rememberUpdatedState(stringsProvider)

    var onPortraitCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var onExportCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }
    var onImportSuccess by remember { mutableStateOf<((String) -> Unit)?>(null) }
    var onImportError by remember { mutableStateOf<((String) -> Unit)?>(null) }
    var onImportMultipleSuccess by remember { mutableStateOf<((List<String>) -> Unit)?>(null) }
    var onImportMultipleError by remember { mutableStateOf<((String) -> Unit)?>(null) }
    var pendingPdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingPdfCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }

    val portraitLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onPortraitCallback?.invoke(uri.toString())
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val data = pendingExportJson
        if (uri != null && data != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(data.toByteArray(StandardCharsets.UTF_8))
                }
            }.onSuccess {
                onExportCallback?.invoke(currentStringsProvider().jsonExportSuccess)
            }.onFailure {
                onExportCallback?.invoke(currentStringsProvider().jsonExportError)
            }
        }
        pendingExportJson = null
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        val bytes = pendingPdfBytes
        val callback = pendingPdfCallback
        pendingPdfBytes = null
        pendingPdfCallback = null

        if (uri != null && bytes != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                }
            }.onSuccess {
                callback?.invoke(currentStringsProvider().pdfExportSuccess)
            }.onFailure { e ->
                callback?.invoke(currentStringsProvider().pdfSaveError(e.message))
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArrayOutputStream()
                    val chunk = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(chunk)
                        if (read == -1) break
                        total += read
                        require(total <= 50 * 1024 * 1024) { currentStringsProvider().fileTooLargeError }
                        buffer.write(chunk, 0, read)
                    }
                    buffer.toByteArray()
                } ?: error(currentStringsProvider().cannotOpenFileError)
                String(bytes, StandardCharsets.UTF_8)
            }.onSuccess { content ->
                onImportSuccess?.invoke(content)
            }.onFailure {
                onImportError?.invoke(currentStringsProvider().jsonImportError)
            }
        }
    }

    val importMultipleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val contents = mutableListOf<String>()
        var hadError = false
        uris.forEach { uri ->
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArrayOutputStream()
                    val chunk = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(chunk)
                        if (read == -1) break
                        total += read
                        require(total <= 50 * 1024 * 1024) { currentStringsProvider().fileTooLargeError }
                        buffer.write(chunk, 0, read)
                    }
                    buffer.toByteArray()
                } ?: error(currentStringsProvider().cannotOpenFileError)
                String(bytes, StandardCharsets.UTF_8)
            }.onSuccess { content ->
                contents.add(content)
            }.onFailure {
                hadError = true
            }
        }
        if (contents.isNotEmpty()) {
            onImportMultipleSuccess?.invoke(contents)
        } else if (hadError) {
            onImportMultipleError?.invoke(currentStringsProvider().jsonImportError)
        }
    }

    return remember(context) {
        object : PlatformBridge {
            override fun loadCharacters(): List<CharacterSheet> {
                val prefs = context.getSharedPreferences("character_roster", Context.MODE_PRIVATE)
                val savedRoster = prefs.getString("characters", null)
                if (savedRoster != null) {
                    return SheetSerializer.decodeRoster(savedRoster)
                }
                val legacy = context.getSharedPreferences("character_sheet", Context.MODE_PRIVATE)
                    .getString("data", null)
                if (legacy != null) {
                    val single = SheetSerializer.decodeSingle(legacy)
                    if (single != null) {
                        val list = listOf(single)
                        saveCharacters(list)
                        return list
                    }
                }
                return emptyList()
            }

            override fun saveCharacters(characters: List<CharacterSheet>) {
                val raw = SheetSerializer.encodeRoster(characters)
                context.getSharedPreferences("character_roster", Context.MODE_PRIVATE)
                    .edit()
                    .putString("characters", raw)
                    .apply()
            }

            override fun loadSettings(): AppSettings {
                val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
                val raw = prefs.getString("settings", null) ?: return AppSettings()
                return runCatching {
                    SettingsSerializer.decode(raw)
                }.getOrDefault(AppSettings())
            }

            override fun saveSettings(settings: AppSettings) {
                val raw = SettingsSerializer.encode(settings)
                context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
                    .edit()
                    .putString("settings", raw)
                    .apply()
            }

            override fun loadCustomSpellCompendiums(): List<SpellCompendium> {
                val file = File(context.filesDir, "custom_spell_compendiums.json")
                if (!file.exists()) return emptyList()
                return runCatching {
                    SpellCompendiumSerializer.decodeList(file.readText(StandardCharsets.UTF_8))
                }.getOrDefault(emptyList())
            }

            override fun saveCustomSpellCompendiums(compendiums: List<SpellCompendium>) {
                runCatching {
                    val file = File(context.filesDir, "custom_spell_compendiums.json")
                    file.writeText(
                        SpellCompendiumSerializer.encodeList(compendiums),
                        StandardCharsets.UTF_8
                    )
                }
            }

            override fun loadCustomCharacterCompendiums(): List<CharacterCompendium> {
                val file = File(context.filesDir, "custom_character_compendiums.json")
                if (!file.exists()) return emptyList()
                return runCatching {
                    CharacterCompendiumSerializer.decodeList(file.readText(StandardCharsets.UTF_8))
                }.getOrDefault(emptyList())
            }

            override fun saveCustomCharacterCompendiums(compendiums: List<CharacterCompendium>) {
                runCatching {
                    val file = File(context.filesDir, "custom_character_compendiums.json")
                    file.writeText(
                        CharacterCompendiumSerializer.encodeList(compendiums),
                        StandardCharsets.UTF_8
                    )
                }
            }

            override fun loadCustomEquipmentCompendiums(): List<EquipmentCompendium> {
                val file = File(context.filesDir, "custom_equipment_compendiums.json")
                if (!file.exists()) return emptyList()
                return runCatching {
                    EquipmentCompendiumSerializer.decodeList(file.readText(StandardCharsets.UTF_8))
                }.getOrDefault(emptyList())
            }

            override fun saveCustomEquipmentCompendiums(compendiums: List<EquipmentCompendium>) {
                runCatching {
                    val file = File(context.filesDir, "custom_equipment_compendiums.json")
                    file.writeText(
                        EquipmentCompendiumSerializer.encodeList(compendiums),
                        StandardCharsets.UTF_8
                    )
                }
            }

            override fun pickPortraitImage(onSelected: (String) -> Unit) {
                onPortraitCallback = onSelected
                portraitLauncher.launch(arrayOf("image/*"))
            }

            override fun decodePortrait(uriOrPath: String): ImageBitmap? {
                if (uriOrPath.isBlank()) return null
                return loadAndroidBitmap(context, uriOrPath)?.asImageBitmap()
            }

            override fun encodePortraitToBase64(uriOrPath: String): String? {
                if (uriOrPath.isBlank()) return null
                val bmp = loadAndroidBitmap(context, uriOrPath) ?: return null
                val out = ByteArrayOutputStream()
                if (!bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)) return null
                return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            }

            override fun saveBase64Portrait(base64Data: String): String? {
                if (base64Data.isBlank()) return null
                return runCatching {
                    val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                    val fileName = "portrait_${UUID.randomUUID()}.jpg"
                    context.openFileOutput(fileName, Context.MODE_PRIVATE).use { it.write(bytes) }
                    Uri.fromFile(File(context.filesDir, fileName)).toString()
                }.getOrNull()
            }

            override fun exportJsonFile(
                suggestedFileName: String,
                jsonContent: String,
                onResult: (String) -> Unit
            ) {
                pendingExportJson = jsonContent
                onExportCallback = onResult
                exportLauncher.launch(suggestedFileName)
            }

            override fun importJsonFile(
                onLoaded: (String) -> Unit,
                onError: (String) -> Unit
            ) {
                onImportSuccess = onLoaded
                onImportError = onError
                importLauncher.launch(arrayOf("application/json", "*/*"))
            }

            override fun importJsonFiles(
                onLoaded: (List<String>) -> Unit,
                onError: (String) -> Unit
            ) {
                onImportMultipleSuccess = onLoaded
                onImportMultipleError = onError
                importMultipleLauncher.launch(arrayOf("application/json", "*/*"))
            }

            override fun exportPdfFile(
                suggestedFileName: String,
                sheet: CharacterSheet,
                characterCatalog: it.dnd.scheda.domain.rules.MergedCharacterCatalog,
                distanceUnit: it.dnd.scheda.domain.model.DistanceUnit,
                onResult: (String) -> Unit
            ) {
                try {
                    val activeStrings = currentStringsProvider()
                    pendingPdfBytes = PdfSheetExporter.generateCharacterPdf(context, sheet, activeStrings, characterCatalog, distanceUnit)
                    pendingPdfCallback = onResult
                    exportPdfLauncher.launch(suggestedFileName)
                } catch (e: Exception) {
                    onResult(currentStringsProvider().pdfGenerateError(e.message))
                }
            }
        }
    }
}

private fun loadAndroidBitmap(context: Context, uriString: String): Bitmap? {
    return runCatching {
        val uri = Uri.parse(uriString)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 512) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
    }.getOrNull()
}
