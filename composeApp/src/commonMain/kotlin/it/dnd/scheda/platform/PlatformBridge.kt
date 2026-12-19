package it.dnd.scheda.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import it.dnd.scheda.domain.model.AppSettings
import it.dnd.scheda.domain.model.CharacterCompendium
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.EquipmentCompendium
import it.dnd.scheda.domain.model.SpellCompendium
import it.dnd.scheda.domain.rules.MergedCharacterCatalog
import it.dnd.scheda.ui.i18n.AppStrings
import it.dnd.scheda.ui.i18n.StringsEn

interface PlatformBridge {
    fun loadCharacters(): List<CharacterSheet>
    fun saveCharacters(characters: List<CharacterSheet>)
    fun pickPortraitImage(onSelected: (uriOrPath: String) -> Unit)
    fun decodePortrait(uriOrPath: String): ImageBitmap?
    fun encodePortraitToBase64(uriOrPath: String): String?
    fun saveBase64Portrait(base64Data: String): String?
    fun exportJsonFile(suggestedFileName: String, jsonContent: String, onResult: (String) -> Unit)
    fun importJsonFile(onLoaded: (jsonContent: String) -> Unit, onError: (String) -> Unit)
    fun importJsonFiles(onLoaded: (List<String>) -> Unit, onError: (String) -> Unit) {
        importJsonFile(onLoaded = { onLoaded(listOf(it)) }, onError = onError)
    }

    fun loadSettings(): AppSettings = AppSettings()
    fun saveSettings(settings: AppSettings) {}
    fun loadCustomSpellCompendiums(): List<SpellCompendium> = emptyList()
    fun saveCustomSpellCompendiums(compendiums: List<SpellCompendium>) {}
    fun loadCustomCharacterCompendiums(): List<CharacterCompendium> = emptyList()
    fun saveCustomCharacterCompendiums(compendiums: List<CharacterCompendium>) {}
    fun loadCustomEquipmentCompendiums(): List<EquipmentCompendium> = emptyList()
    fun saveCustomEquipmentCompendiums(compendiums: List<EquipmentCompendium>) {}
    fun exportPdfFile(
        suggestedFileName: String,
        sheet: CharacterSheet,
        characterCatalog: MergedCharacterCatalog = MergedCharacterCatalog(),
        distanceUnit: DistanceUnit = DistanceUnit.FEET,
        onResult: (String) -> Unit
    )
}

@Composable
expect fun rememberPlatformBridge(stringsProvider: () -> AppStrings = { StringsEn }): PlatformBridge
