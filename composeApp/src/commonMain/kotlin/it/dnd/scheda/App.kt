package it.dnd.scheda

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import it.dnd.scheda.data.compendium.BuiltInCharacterCompendium
import it.dnd.scheda.data.compendium.BuiltInEquipmentCompendium
import it.dnd.scheda.data.compendium.BuiltInSpellCompendium
import it.dnd.scheda.data.serialization.AppBackupPayload
import it.dnd.scheda.data.serialization.CharacterCompendiumSerializer
import it.dnd.scheda.data.serialization.EquipmentCompendiumSerializer
import it.dnd.scheda.data.serialization.FullBackupSerializer
import it.dnd.scheda.data.serialization.SpellCompendiumSerializer
import it.dnd.scheda.data.serialization.UnifiedCompendiumImporter
import it.dnd.scheda.domain.model.AppSettings
import it.dnd.scheda.domain.model.CharacterCompendium
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.EquipmentCompendium
import it.dnd.scheda.domain.model.SpellCompendium
import it.dnd.scheda.domain.rules.CharacterCompendiumSync
import it.dnd.scheda.platform.rememberPlatformBridge
import it.dnd.scheda.ui.i18n.AppStrings
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.i18n.StringsEn
import it.dnd.scheda.ui.i18n.stringsFor
import it.dnd.scheda.ui.screens.CharacterListScreen
import it.dnd.scheda.ui.screens.CharacterSheetScreen
import it.dnd.scheda.ui.screens.OptionsScreen
import it.dnd.scheda.ui.theme.AppColors
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun DnDSchedaApp() {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val stringsRef = remember { object { var value: AppStrings = StringsEn } }
    val bridge = rememberPlatformBridge { stringsRef.value }
    var settings by remember { mutableStateOf(bridge.loadSettings()) }
    val activeStrings = remember(settings.language) { stringsFor(settings.language) }
    stringsRef.value = activeStrings

    var characters by remember { mutableStateOf(bridge.loadCharacters()) }
    val currentCharacters by rememberUpdatedState(characters)
    var customCompendiums by remember { mutableStateOf(bridge.loadCustomSpellCompendiums()) }
    var builtInCompendium by remember { mutableStateOf<SpellCompendium?>(null) }
    var customCharCompendiums by remember { mutableStateOf(bridge.loadCustomCharacterCompendiums()) }
    var builtInCharCompendium by remember { mutableStateOf<CharacterCompendium?>(null) }
    var customEquipCompendiums by remember { mutableStateOf(bridge.loadCustomEquipmentCompendiums()) }
    var builtInEquipCompendium by remember { mutableStateOf<EquipmentCompendium?>(null) }
    var activeCharacterId by remember { mutableStateOf<String?>(null) }
    var showOptions by remember { mutableStateOf(false) }

    fun persist(updatedList: List<CharacterSheet>) {
        characters = updatedList
        bridge.saveCharacters(updatedList)
    }

    val localizedCustomCompendiums = remember(customCompendiums, settings.language) {
        customCompendiums.map { it.forLanguage(settings.language) }
    }
    val localizedCustomCharCompendiums = remember(customCharCompendiums, settings.language) {
        customCharCompendiums.map { it.forLanguage(settings.language) }
    }
    val localizedCustomEquipCompendiums = remember(customEquipCompendiums, settings.language) {
        customEquipCompendiums.map { it.forLanguage(settings.language) }
    }

    LaunchedEffect(
        settings.language,
        settings.compendiumsEnabled,
        customCompendiums,
        customCharCompendiums,
        customEquipCompendiums
    ) {
        if (!settings.compendiumsEnabled) return@LaunchedEffect
        val targetSpellComp = BuiltInSpellCompendium.load(settings.language)
        val allBuiltInSpellComps = BuiltInSpellCompendium.loadAll()
        val targetCharComp = BuiltInCharacterCompendium.load(settings.language)
        val allBuiltInCharComps = BuiltInCharacterCompendium.loadAll()
        val targetEquipComp = BuiltInEquipmentCompendium.load(settings.language)
        val allBuiltInEquipComps = BuiltInEquipmentCompendium.loadAll()

        builtInCompendium = targetSpellComp
        builtInCharCompendium = targetCharComp
        builtInEquipCompendium = targetEquipComp

        val targetCharList = listOfNotNull(targetCharComp) + customCharCompendiums.map { it.forLanguage(settings.language) }
        val refCharList = allBuiltInCharComps + customCharCompendiums.flatMap { it.allLanguageVariants() }
        val targetEquipList = listOfNotNull(targetEquipComp) + customEquipCompendiums.map { it.forLanguage(settings.language) }
        val refEquipList = allBuiltInEquipComps + customEquipCompendiums.flatMap { it.allLanguageVariants() }
        val targetSpellList = listOfNotNull(targetSpellComp) + customCompendiums.map { it.forLanguage(settings.language) }
        val refSpellList = allBuiltInSpellComps + customCompendiums.flatMap { it.allLanguageVariants() }
        val targetCharCatalog = if (targetCharList.isNotEmpty()) {
            CharacterCompendiumSync.mergeCatalog(targetCharList)
        } else {
            null
        }

        val localized = currentCharacters.map { sheet ->
            var next = sheet
            if (targetCharList.isNotEmpty() && refCharList.isNotEmpty()) {
                next = CharacterCompendiumSync.localizeSheet(
                    sheet = next,
                    targetCompendiums = targetCharList,
                    referenceCompendiums = refCharList,
                    targetLanguage = settings.language
                )
            }
            if (targetEquipList.isNotEmpty()) {
                next = CharacterCompendiumSync.localizeEquipment(
                    sheet = next,
                    targetCompendiums = targetEquipList,
                    referenceCompendiums = refEquipList
                )
            }
            if (targetSpellList.isNotEmpty()) {
                next = CharacterCompendiumSync.localizeSpells(
                    sheet = next,
                    targetCompendiums = targetSpellList,
                    referenceCompendiums = refSpellList
                )
            }
            if (targetCharCatalog != null) {
                next = CharacterCompendiumSync.syncComputedSpeeds(next, targetCharCatalog)
            }
            next
        }
        if (localized != currentCharacters) {
            persist(localized)
        }
    }

    val allSpellCompendiums = remember(settings.compendiumsEnabled, builtInCompendium, localizedCustomCompendiums) {
        if (settings.compendiumsEnabled) listOfNotNull(builtInCompendium) + localizedCustomCompendiums else emptyList()
    }
    val allCharacterCompendiums = remember(settings.compendiumsEnabled, builtInCharCompendium, localizedCustomCharCompendiums) {
        if (settings.compendiumsEnabled) listOfNotNull(builtInCharCompendium) + localizedCustomCharCompendiums else emptyList()
    }
    val allCharacterCatalog = remember(allCharacterCompendiums) {
        CharacterCompendiumSync.mergeCatalog(allCharacterCompendiums)
    }
    val allEquipmentCompendiums = remember(settings.compendiumsEnabled, builtInEquipCompendium, localizedCustomEquipCompendiums) {
        if (settings.compendiumsEnabled) listOfNotNull(builtInEquipCompendium) + localizedCustomEquipCompendiums else emptyList()
    }

    fun showMessage(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    fun persistSettings(updatedSettings: AppSettings) {
        settings = updatedSettings
        bridge.saveSettings(updatedSettings)
    }

    fun persistCustomCompendiums(updatedList: List<SpellCompendium>) {
        customCompendiums = updatedList
        bridge.saveCustomSpellCompendiums(updatedList)
    }

    fun deleteCustomCompendium(compendium: SpellCompendium) {
        persistCustomCompendiums(customCompendiums.filterNot { it.id == compendium.id })
        showMessage(activeStrings.compendiumDeletedMessage(compendium.name))
    }

    fun exportCompendiumTemplate() {
        val fileName = if (settings.language == it.dnd.scheda.domain.model.AppLanguage.ITALIAN) {
            "modello_compendio_incantesimi.json"
        } else {
            "spell_compendium_template.json"
        }
        bridge.exportJsonFile(
            suggestedFileName = fileName,
            jsonContent = SpellCompendiumSerializer.sampleTemplateJson(settings.language),
            onResult = ::showMessage
        )
    }

    fun persistCustomCharCompendiums(updatedList: List<CharacterCompendium>) {
        customCharCompendiums = updatedList
        bridge.saveCustomCharacterCompendiums(updatedList)
    }

    fun deleteCustomCharCompendium(compendium: CharacterCompendium) {
        persistCustomCharCompendiums(customCharCompendiums.filterNot { it.id == compendium.id })
        showMessage(activeStrings.compendiumDeletedMessage(compendium.name))
    }

    fun exportCharCompendiumTemplate() {
        val fileName = if (settings.language == it.dnd.scheda.domain.model.AppLanguage.ITALIAN) {
            "modello_compendio_personaggio.json"
        } else {
            "character_compendium_template.json"
        }
        bridge.exportJsonFile(
            suggestedFileName = fileName,
            jsonContent = CharacterCompendiumSerializer.sampleTemplateJson(settings.language),
            onResult = ::showMessage
        )
    }

    fun persistCustomEquipCompendiums(updatedList: List<EquipmentCompendium>) {
        customEquipCompendiums = updatedList
        bridge.saveCustomEquipmentCompendiums(updatedList)
    }

    fun deleteCustomEquipCompendium(compendium: EquipmentCompendium) {
        persistCustomEquipCompendiums(customEquipCompendiums.filterNot { it.id == compendium.id })
        showMessage(activeStrings.compendiumDeletedMessage(compendium.name))
    }

    fun exportEquipCompendiumTemplate() {
        val fileName = if (settings.language == it.dnd.scheda.domain.model.AppLanguage.ITALIAN) {
            "modello_compendio_equipaggiamento.json"
        } else {
            "equipment_compendium_template.json"
        }
        bridge.exportJsonFile(
            suggestedFileName = fileName,
            jsonContent = EquipmentCompendiumSerializer.sampleTemplateJson(settings.language),
            onResult = ::showMessage
        )
    }

    fun importAnyCompendium() {
        bridge.importJsonFiles(
            onLoaded = { rawFiles ->
                val batch = UnifiedCompendiumImporter.decodeBatch(
                    rawFiles = rawFiles,
                    fallbackSpellName = activeStrings.compendiumDefaultCustomName,
                    fallbackCharacterName = activeStrings.characterCompendiumDefaultCustomName,
                    fallbackEquipmentName = activeStrings.equipmentCompendiumDefaultCustomName
                )
                if (batch.totalImported == 0) {
                    showMessage(activeStrings.unifiedCompendiumInvalidMessage)
                    return@importJsonFiles
                }
                if (batch.spellCompendiums.isNotEmpty()) {
                    persistCustomCompendiums(customCompendiums + batch.spellCompendiums)
                }
                if (batch.characterCompendiums.isNotEmpty()) {
                    persistCustomCharCompendiums(customCharCompendiums + batch.characterCompendiums)
                }
                if (batch.equipmentCompendiums.isNotEmpty()) {
                    persistCustomEquipCompendiums(customEquipCompendiums + batch.equipmentCompendiums)
                }
                val msg = if (batch.totalImported == 1 && batch.failedFiles == 0) {
                    when {
                        batch.spellCompendiums.isNotEmpty() -> {
                            val resolved = batch.spellCompendiums.first().forLanguage(settings.language)
                            activeStrings.compendiumImportedMessage(resolved.name, resolved.spells.size)
                        }
                        batch.characterCompendiums.isNotEmpty() -> {
                            val resolved = batch.characterCompendiums.first().forLanguage(settings.language)
                            activeStrings.characterCompendiumImportedMessage(resolved.name, resolved.totalEntries)
                        }
                        else -> {
                            val resolved = batch.equipmentCompendiums.first().forLanguage(settings.language)
                            activeStrings.equipmentCompendiumImportedMessage(resolved.name, resolved.items.size)
                        }
                    }
                } else {
                    activeStrings.unifiedCompendiumBatchImportedMessage(
                        spells = batch.spellCompendiums.size,
                        characters = batch.characterCompendiums.size,
                        equipment = batch.equipmentCompendiums.size,
                        failed = batch.failedFiles
                    )
                }
                showMessage(msg)
            },
            onError = ::showMessage
        )
    }

    fun exportFullBackup() {
        val exportedChars = currentCharacters.map { sheet ->
            val b64 = if (sheet.portraitUri.isNotBlank()) {
                bridge.encodePortraitToBase64(sheet.portraitUri).orEmpty()
            } else {
                ""
            }
            sheet.copy(portraitUri = "", portraitBase64 = b64)
        }
        val payload = AppBackupPayload(
            settings = settings,
            characters = exportedChars,
            customSpellCompendiums = customCompendiums,
            customCharacterCompendiums = customCharCompendiums,
            customEquipmentCompendiums = customEquipCompendiums
        )
        bridge.exportJsonFile(
            suggestedFileName = "adventure5e_backup.json",
            jsonContent = FullBackupSerializer.encode(payload),
            onResult = ::showMessage
        )
    }

    fun importFullBackup() {
        bridge.importJsonFile(
            onLoaded = { rawJson ->
                val payload = FullBackupSerializer.decode(rawJson)
                if (payload == null) {
                    showMessage(activeStrings.backupInvalidMessage)
                } else {
                    val restoredChars = payload.characters.map { sheet ->
                        val savedPortrait = if (sheet.portraitBase64.isNotBlank()) {
                            bridge.saveBase64Portrait(sheet.portraitBase64).orEmpty()
                        } else {
                            sheet.portraitUri
                        }
                        sheet.copy(
                            id = sheet.id.ifBlank { UUID.randomUUID().toString() },
                            portraitUri = savedPortrait,
                            portraitBase64 = ""
                        )
                    }
                    persistSettings(payload.settings)
                    persist(restoredChars)
                    persistCustomCompendiums(payload.customSpellCompendiums)
                    persistCustomCharCompendiums(payload.customCharacterCompendiums)
                    persistCustomEquipCompendiums(payload.customEquipmentCompendiums)
                    activeCharacterId = null
                    val totalCompendiums = payload.customSpellCompendiums.size +
                        payload.customCharacterCompendiums.size +
                        payload.customEquipmentCompendiums.size
                    showMessage(activeStrings.backupRestoredMessage(restoredChars.size, totalCompendiums))
                }
            },
            onError = ::showMessage
        )
    }

    val colorScheme = darkColorScheme(
        primary = AppColors.Teal,
        secondary = AppColors.Gold,
        background = AppColors.Bg,
        surface = AppColors.Card,
        onPrimary = AppColors.Bg,
        onSecondary = AppColors.Bg,
        onBackground = AppColors.Text,
        onSurface = AppColors.Text
    )

    val appTypography = remember {
        val defaultTypography = Typography()
        val centeredLineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.Both
        )
        fun TextStyle.centered(): TextStyle = copy(
            lineHeight = TextUnit.Unspecified,
            lineHeightStyle = centeredLineHeightStyle
        )
        Typography(
            displayLarge = defaultTypography.displayLarge.centered(),
            displayMedium = defaultTypography.displayMedium.centered(),
            displaySmall = defaultTypography.displaySmall.centered(),
            headlineLarge = defaultTypography.headlineLarge.centered(),
            headlineMedium = defaultTypography.headlineMedium.centered(),
            headlineSmall = defaultTypography.headlineSmall.centered(),
            titleLarge = defaultTypography.titleLarge.centered(),
            titleMedium = defaultTypography.titleMedium.centered(),
            titleSmall = defaultTypography.titleSmall.centered(),
            bodyLarge = defaultTypography.bodyLarge.centered(),
            bodyMedium = defaultTypography.bodyMedium.centered(),
            bodySmall = defaultTypography.bodySmall.centered(),
            labelLarge = defaultTypography.labelLarge.centered(),
            labelMedium = defaultTypography.labelMedium.centered(),
            labelSmall = defaultTypography.labelSmall.centered()
        )
    }

    CompositionLocalProvider(LocalStrings provides activeStrings) {
        MaterialTheme(colorScheme = colorScheme, typography = appTypography) {
            Box(modifier = Modifier.fillMaxSize()) {
                val activeSheet = characters.find { it.id == activeCharacterId }

                when {
                    showOptions -> {
                        OptionsScreen(
                            settings = settings,
                            builtInCompendium = builtInCompendium,
                            customCompendiums = localizedCustomCompendiums,
                            builtInCharacterCompendium = builtInCharCompendium,
                            customCharacterCompendiums = localizedCustomCharCompendiums,
                            builtInEquipmentCompendium = builtInEquipCompendium,
                            customEquipmentCompendiums = localizedCustomEquipCompendiums,
                            onUpdateSettings = ::persistSettings,
                            onImportCompendium = ::importAnyCompendium,
                            onDeleteCompendium = ::deleteCustomCompendium,
                            onExportCompendiumTemplate = ::exportCompendiumTemplate,
                            onDeleteCharacterCompendium = ::deleteCustomCharCompendium,
                            onExportCharacterCompendiumTemplate = ::exportCharCompendiumTemplate,
                            onDeleteEquipmentCompendium = ::deleteCustomEquipCompendium,
                            onExportEquipmentCompendiumTemplate = ::exportEquipCompendiumTemplate,
                            characterCount = characters.size,
                            customCompendiumsCount = customCompendiums.size + customCharCompendiums.size + customEquipCompendiums.size,
                            onExportFullBackup = ::exportFullBackup,
                            onImportFullBackup = ::importFullBackup,
                            onBack = { showOptions = false }
                        )
                    }
                    activeSheet != null -> {
                        CharacterSheetScreen(
                            sheet = activeSheet,
                            bridge = bridge,
                            distanceUnit = settings.distanceUnit,
                            weightUnit = settings.weightUnit,
                            spellCompendiums = allSpellCompendiums,
                            characterCompendiums = allCharacterCompendiums,
                            equipmentCompendiums = allEquipmentCompendiums,
                            onImportCompendium = ::importAnyCompendium,
                            onImportEquipmentCompendium = ::importAnyCompendium,
                            onUpdateSheet = { updated ->
                                val synced = if (settings.compendiumsEnabled && allCharacterCompendiums.isNotEmpty()) {
                                    CharacterCompendiumSync.syncComputedSpeeds(updated, allCharacterCatalog)
                                } else {
                                    updated
                                }
                                persist(characters.map { if (it.id == synced.id) synced else it })
                            },
                            onBackToRoster = { activeCharacterId = null }
                        )
                    }
                    else -> {
                        CharacterListScreen(
                            characters = characters,
                            bridge = bridge,
                            characterCatalog = allCharacterCatalog,
                            distanceUnit = settings.distanceUnit,
                            onCreateCharacter = {
                                val created = CharacterSheet(name = activeStrings.defaultNewCharacterName)
                                persist(characters + created)
                                activeCharacterId = created.id
                            },
                            onOpenCharacter = { sheet -> activeCharacterId = sheet.id },
                            onOpenOptions = { showOptions = true },
                            onImportCharacter = { imported ->
                                persist(characters + imported)
                            },
                            onDuplicateCharacter = { original ->
                                val baseName = original.name.ifBlank { activeStrings.defaultCharacterFallbackName }
                                val duplicated = original.copy(
                                    id = UUID.randomUUID().toString(),
                                    name = activeStrings.duplicatedCharacterName(baseName)
                                )
                                persist(characters + duplicated)
                                showMessage(activeStrings.characterDuplicatedMessage)
                            },
                            onDeleteCharacter = { id ->
                                persist(characters.filterNot { it.id == id })
                            },
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = AppColors.CardLight,
                        contentColor = AppColors.Text
                    )
                }
            }
        }
    }
}
