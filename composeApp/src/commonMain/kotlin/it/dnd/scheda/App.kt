package it.dnd.scheda

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.dnd.scheda.data.compendium.BuiltInCharacterCompendium
import it.dnd.scheda.data.compendium.BuiltInEquipmentCompendium
import it.dnd.scheda.data.compendium.BuiltInSpellCompendium
import it.dnd.scheda.data.serialization.CharacterCompendiumSerializer
import it.dnd.scheda.data.serialization.EquipmentCompendiumSerializer
import it.dnd.scheda.data.serialization.SpellCompendiumSerializer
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

    LaunchedEffect(settings.language, settings.compendiumsEnabled) {
        if (!settings.compendiumsEnabled) return@LaunchedEffect
        builtInCompendium = BuiltInSpellCompendium.load(settings.language)
        val targetCharComp = BuiltInCharacterCompendium.load(settings.language)
        val allBuiltInCharComps = BuiltInCharacterCompendium.loadAll()
        val targetEquipComp = BuiltInEquipmentCompendium.load(settings.language)
        builtInCharCompendium = targetCharComp
        builtInEquipCompendium = targetEquipComp

        val localized = currentCharacters.map { sheet ->
            var next = sheet
            if (targetCharComp != null && allBuiltInCharComps.isNotEmpty()) {
                next = CharacterCompendiumSync.localizeSheet(
                    sheet = next,
                    targetBuiltIn = targetCharComp,
                    referenceBuiltIns = allBuiltInCharComps,
                    targetLanguage = settings.language
                )
            }
            if (targetEquipComp != null) {
                next = CharacterCompendiumSync.localizeEquipment(next, targetEquipComp)
            }
            next
        }
        if (localized != currentCharacters) {
            persist(localized)
        }
    }

    val allSpellCompendiums = remember(settings.compendiumsEnabled, builtInCompendium, customCompendiums) {
        if (settings.compendiumsEnabled) listOfNotNull(builtInCompendium) + customCompendiums else emptyList()
    }
    val allCharacterCompendiums = remember(settings.compendiumsEnabled, builtInCharCompendium, customCharCompendiums) {
        if (settings.compendiumsEnabled) listOfNotNull(builtInCharCompendium) + customCharCompendiums else emptyList()
    }
    val allEquipmentCompendiums = remember(settings.compendiumsEnabled, builtInEquipCompendium, customEquipCompendiums) {
        if (settings.compendiumsEnabled) listOfNotNull(builtInEquipCompendium) + customEquipCompendiums else emptyList()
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

    fun importCustomCompendium() {
        bridge.importJsonFile(
            onLoaded = { rawJson ->
                val imported = SpellCompendiumSerializer.decodeImportedCompendium(
                    raw = rawJson,
                    fallbackName = activeStrings.compendiumDefaultCustomName
                )
                if (imported == null) {
                    showMessage(activeStrings.compendiumInvalidJsonMessage)
                } else {
                    persistCustomCompendiums(customCompendiums + imported)
                    showMessage(activeStrings.compendiumImportedMessage(imported.name, imported.spells.size))
                }
            },
            onError = ::showMessage
        )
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

    fun importCustomCharCompendium() {
        bridge.importJsonFile(
            onLoaded = { rawJson ->
                val imported = CharacterCompendiumSerializer.decodeImported(
                    raw = rawJson,
                    fallbackName = activeStrings.characterCompendiumDefaultCustomName
                )
                if (imported == null) {
                    showMessage(activeStrings.characterCompendiumInvalidJsonMessage)
                } else {
                    persistCustomCharCompendiums(customCharCompendiums + imported)
                    showMessage(activeStrings.characterCompendiumImportedMessage(imported.name, imported.totalEntries))
                }
            },
            onError = ::showMessage
        )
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

    fun importCustomEquipCompendium() {
        bridge.importJsonFile(
            onLoaded = { rawJson ->
                val imported = EquipmentCompendiumSerializer.decodeImported(
                    raw = rawJson,
                    fallbackName = activeStrings.equipmentCompendiumDefaultCustomName
                )
                if (imported == null) {
                    showMessage(activeStrings.equipmentCompendiumInvalidJsonMessage)
                } else {
                    persistCustomEquipCompendiums(customEquipCompendiums + imported)
                    showMessage(activeStrings.equipmentCompendiumImportedMessage(imported.name, imported.items.size))
                }
            },
            onError = ::showMessage
        )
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

    CompositionLocalProvider(LocalStrings provides activeStrings) {
        MaterialTheme(colorScheme = colorScheme) {
            Box(modifier = Modifier.fillMaxSize()) {
                val activeSheet = characters.find { it.id == activeCharacterId }

                when {
                    showOptions -> {
                        OptionsScreen(
                            settings = settings,
                            builtInCompendium = builtInCompendium,
                            customCompendiums = customCompendiums,
                            builtInCharacterCompendium = builtInCharCompendium,
                            customCharacterCompendiums = customCharCompendiums,
                            builtInEquipmentCompendium = builtInEquipCompendium,
                            customEquipmentCompendiums = customEquipCompendiums,
                            onUpdateSettings = ::persistSettings,
                            onImportCompendium = ::importCustomCompendium,
                            onDeleteCompendium = ::deleteCustomCompendium,
                            onExportCompendiumTemplate = ::exportCompendiumTemplate,
                            onImportCharacterCompendium = ::importCustomCharCompendium,
                            onDeleteCharacterCompendium = ::deleteCustomCharCompendium,
                            onExportCharacterCompendiumTemplate = ::exportCharCompendiumTemplate,
                            onImportEquipmentCompendium = ::importCustomEquipCompendium,
                            onDeleteEquipmentCompendium = ::deleteCustomEquipCompendium,
                            onExportEquipmentCompendiumTemplate = ::exportEquipCompendiumTemplate,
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
                            onImportCompendium = ::importCustomCompendium,
                            onImportEquipmentCompendium = ::importCustomEquipCompendium,
                            onUpdateSheet = { updated ->
                                persist(characters.map { if (it.id == updated.id) updated else it })
                            },
                            onBackToRoster = { activeCharacterId = null }
                        )
                    }
                    else -> {
                        CharacterListScreen(
                            characters = characters,
                            bridge = bridge,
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
