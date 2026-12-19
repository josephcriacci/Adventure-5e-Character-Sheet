package it.dnd.scheda.data.serialization

import it.dnd.scheda.domain.model.CharacterCompendium
import it.dnd.scheda.domain.model.EquipmentCompendium
import it.dnd.scheda.domain.model.SpellCompendium
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull

data class UnifiedCompendiumImportResult(
    val spellCompendiums: List<SpellCompendium> = emptyList(),
    val characterCompendiums: List<CharacterCompendium> = emptyList(),
    val equipmentCompendiums: List<EquipmentCompendium> = emptyList()
) {
    val isEmpty: Boolean
        get() = spellCompendiums.isEmpty() && characterCompendiums.isEmpty() && equipmentCompendiums.isEmpty()
}

data class UnifiedCompendiumBatchResult(
    val spellCompendiums: List<SpellCompendium> = emptyList(),
    val characterCompendiums: List<CharacterCompendium> = emptyList(),
    val equipmentCompendiums: List<EquipmentCompendium> = emptyList(),
    val failedFiles: Int = 0
) {
    val totalImported: Int
        get() = spellCompendiums.size + characterCompendiums.size + equipmentCompendiums.size
}

object UnifiedCompendiumImporter {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private val SPELL_DEFINITE_KEYS = setOf(
        "school",
        "castingTime",
        "casting_time",
        "components",
        "ritual",
        "concentration",
        "higher_level",
        "higherLevel"
    )

    private val EQUIPMENT_DEFINITE_KEYS = setOf(
        "type",
        "armorBase",
        "armorClass",
        "weight",
        "dice",
        "attackAbility",
        "damageType"
    )

    fun decode(
        raw: String,
        fallbackSpellName: String,
        fallbackCharacterName: String,
        fallbackEquipmentName: String
    ): UnifiedCompendiumImportResult {
        if (raw.isBlank()) return UnifiedCompendiumImportResult()
        val root = runCatching { json.parseToJsonElement(raw) }.getOrNull() ?: return UnifiedCompendiumImportResult()

        when (root) {
            is JsonObject -> {
                val backupFormat = (root["backupFormat"] as? JsonPrimitive)?.contentOrNull
                if (backupFormat == FullBackupSerializer.FORMAT_ID) {
                    return UnifiedCompendiumImportResult()
                }

                // Case A: Multi-pack bundle object
                val bundleSpellsArr = root["spellCompendiums"] as? JsonArray
                val bundleCharsArr = root["characterCompendiums"] as? JsonArray
                val bundleEquipArr = root["equipmentCompendiums"] as? JsonArray
                if (bundleSpellsArr != null || bundleCharsArr != null || bundleEquipArr != null) {
                    val spells = bundleSpellsArr?.mapNotNull { el ->
                        SpellCompendiumSerializer.decodeImportedCompendium(el.toString(), fallbackSpellName)
                    }.orEmpty()
                    val chars = bundleCharsArr?.mapNotNull { el ->
                        CharacterCompendiumSerializer.decodeImported(el.toString(), fallbackCharacterName)
                    }.orEmpty()
                    val equips = bundleEquipArr?.mapNotNull { el ->
                        EquipmentCompendiumSerializer.decodeImported(el.toString(), fallbackEquipmentName)
                    }.orEmpty()
                    return UnifiedCompendiumImportResult(
                        spellCompendiums = spells,
                        characterCompendiums = chars,
                        equipmentCompendiums = equips
                    )
                }

                // Case B: Standard or combined single/bilingual compendium object
                val languagesObj = (root["languages"] as? JsonObject) ?: (root["locales"] as? JsonObject)
                val scopes = buildList {
                    add(root)
                    languagesObj?.values?.forEach { el ->
                        if (el is JsonObject) add(el)
                    }
                }

                val hasCharacter = scopes.any { s ->
                    (s["races"] as? JsonArray)?.isNotEmpty() == true ||
                        (s["backgrounds"] as? JsonArray)?.isNotEmpty() == true ||
                        (s["classes"] as? JsonArray)?.isNotEmpty() == true
                }
                val hasExplicitSpells = scopes.any { s ->
                    (s["spells"] as? JsonArray)?.isNotEmpty() == true
                }
                val hasItems = scopes.any { s ->
                    (s["items"] as? JsonArray)?.isNotEmpty() == true
                }
                val hasEquipmentKey = scopes.any { s ->
                    (s["equipment"] as? JsonArray)?.isNotEmpty() == true
                }
                val itemsAreSpells = !hasExplicitSpells &&
                    !hasCharacter &&
                    !hasEquipmentKey &&
                    hasItems &&
                    scopes.any { s ->
                        (s["items"] as? JsonArray)?.let(::looksLikeSpellArray) == true
                    }

                val hasSpells = hasExplicitSpells || itemsAreSpells
                val hasEquipment = hasEquipmentKey || (hasItems && !itemsAreSpells)

                val spellComps = if (hasSpells) {
                    listOfNotNull(SpellCompendiumSerializer.decodeImportedCompendium(raw, fallbackSpellName))
                } else {
                    emptyList()
                }
                val charComps = if (hasCharacter) {
                    listOfNotNull(CharacterCompendiumSerializer.decodeImported(raw, fallbackCharacterName))
                } else {
                    emptyList()
                }
                val equipComps = if (hasEquipment) {
                    val equipRaw = if (hasEquipmentKey && !hasItems) {
                        remapEquipmentKeyToItems(root).toString()
                    } else {
                        raw
                    }
                    listOfNotNull(EquipmentCompendiumSerializer.decodeImported(equipRaw, fallbackEquipmentName))
                } else {
                    emptyList()
                }

                return UnifiedCompendiumImportResult(
                    spellCompendiums = spellComps,
                    characterCompendiums = charComps,
                    equipmentCompendiums = equipComps
                )
            }

            is JsonArray -> {
                return if (looksLikeSpellArray(root)) {
                    UnifiedCompendiumImportResult(
                        spellCompendiums = listOfNotNull(
                            SpellCompendiumSerializer.decodeImportedCompendium(raw, fallbackSpellName)
                        )
                    )
                } else {
                    UnifiedCompendiumImportResult(
                        equipmentCompendiums = listOfNotNull(
                            EquipmentCompendiumSerializer.decodeImported(raw, fallbackEquipmentName)
                        )
                    )
                }
            }

            else -> return UnifiedCompendiumImportResult()
        }
    }

    fun decodeBatch(
        rawFiles: List<String>,
        fallbackSpellName: String,
        fallbackCharacterName: String,
        fallbackEquipmentName: String
    ): UnifiedCompendiumBatchResult {
        val spells = mutableListOf<SpellCompendium>()
        val chars = mutableListOf<CharacterCompendium>()
        val equips = mutableListOf<EquipmentCompendium>()
        var failed = 0

        rawFiles.forEach { raw ->
            val result = decode(raw, fallbackSpellName, fallbackCharacterName, fallbackEquipmentName)
            if (result.isEmpty) {
                failed += 1
            } else {
                spells.addAll(result.spellCompendiums)
                chars.addAll(result.characterCompendiums)
                equips.addAll(result.equipmentCompendiums)
            }
        }

        return UnifiedCompendiumBatchResult(
            spellCompendiums = spells,
            characterCompendiums = chars,
            equipmentCompendiums = equips,
            failedFiles = failed
        )
    }

    private fun looksLikeSpellArray(array: JsonArray): Boolean {
        val sample = array.filterIsInstance<JsonObject>().take(5)
        if (sample.isEmpty()) return false
        return sample.any { obj ->
            val hasSpellKey = obj.keys.any { it in SPELL_DEFINITE_KEYS }
            val hasLevelWithoutEquipKeys = "level" in obj.keys && obj.keys.none { it in EQUIPMENT_DEFINITE_KEYS }
            hasSpellKey || hasLevelWithoutEquipKeys
        }
    }

    private fun remapEquipmentKeyToItems(obj: JsonObject): JsonObject = buildJsonObject {
        obj.forEach { (key, value) ->
            when {
                key == "equipment" && value is JsonArray && "items" !in obj -> put("items", value)
                (key == "languages" || key == "locales") && value is JsonObject -> {
                    put(
                        key,
                        buildJsonObject {
                            value.forEach { (langCode, langEl) ->
                                if (langEl is JsonObject) {
                                    put(langCode, remapEquipmentKeyToItems(langEl))
                                } else {
                                    put(langCode, langEl)
                                }
                            }
                        }
                    )
                }
                else -> put(key, value)
            }
        }
    }
}
