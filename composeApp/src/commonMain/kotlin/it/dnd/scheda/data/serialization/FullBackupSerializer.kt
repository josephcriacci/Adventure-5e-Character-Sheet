package it.dnd.scheda.data.serialization

import it.dnd.scheda.domain.model.AppSettings
import it.dnd.scheda.domain.model.CharacterCompendium
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.EquipmentCompendium
import it.dnd.scheda.domain.model.SpellCompendium
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Serializable
data class AppBackupPayload(
    val backupFormat: String = FullBackupSerializer.FORMAT_ID,
    val backupVersion: Int = 1,
    val settings: AppSettings = AppSettings(),
    val characters: List<CharacterSheet> = emptyList(),
    val customSpellCompendiums: List<SpellCompendium> = emptyList(),
    val customCharacterCompendiums: List<CharacterCompendium> = emptyList(),
    val customEquipmentCompendiums: List<EquipmentCompendium> = emptyList()
)

object FullBackupSerializer {
    const val FORMAT_ID = "adventure_5e_full_backup"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    fun encode(payload: AppBackupPayload): String = json.encodeToString(payload)

    fun decode(raw: String): AppBackupPayload? {
        if (raw.isBlank()) return null
        return runCatching {
            val root = json.parseToJsonElement(raw) as? JsonObject ?: return null
            val format = (root["backupFormat"] as? JsonPrimitive)?.contentOrNull
            if (format != FORMAT_ID) return null

            val settings = root["settings"]?.let {
                runCatching { json.decodeFromJsonElement(AppSettings.serializer(), it) }.getOrNull()
            } ?: AppSettings()

            val characters = (root["characters"] as? JsonArray)?.let { arr ->
                SheetSerializer.decodeRoster(arr.toString())
            }.orEmpty()

            val spellCompendiums = (root["customSpellCompendiums"] as? JsonArray)?.mapNotNull { el ->
                runCatching { json.decodeFromJsonElement(SpellCompendium.serializer(), el) }.getOrNull()
            }.orEmpty()

            val charCompendiums = (root["customCharacterCompendiums"] as? JsonArray)?.mapNotNull { el ->
                runCatching { json.decodeFromJsonElement(CharacterCompendium.serializer(), el) }.getOrNull()
            }.orEmpty()

            val equipCompendiums = (root["customEquipmentCompendiums"] as? JsonArray)?.mapNotNull { el ->
                runCatching { json.decodeFromJsonElement(EquipmentCompendium.serializer(), el) }.getOrNull()
            }.orEmpty()

            AppBackupPayload(
                backupFormat = FORMAT_ID,
                backupVersion = (root["backupVersion"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: 1,
                settings = settings,
                characters = characters,
                customSpellCompendiums = spellCompendiums,
                customCharacterCompendiums = charCompendiums,
                customEquipmentCompendiums = equipCompendiums
            )
        }.getOrNull()
    }
}
