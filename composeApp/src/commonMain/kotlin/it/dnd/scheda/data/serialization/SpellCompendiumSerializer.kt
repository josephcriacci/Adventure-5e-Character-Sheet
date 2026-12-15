package it.dnd.scheda.data.serialization

import it.dnd.scheda.domain.model.AppLanguage
import it.dnd.scheda.domain.model.CompendiumSpell
import it.dnd.scheda.domain.model.SpellCompendium
import it.dnd.scheda.domain.model.SpellCompendiumLocale
import it.dnd.scheda.domain.rules.DnDConstants
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import java.util.Locale
import java.util.UUID

object SpellCompendiumSerializer {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private val prettyJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val SCHOOL_ALIASES = mapOf(
        "abjuration" to "Abjuration",
        "abiurazione" to "Abjuration",
        "conjuration" to "Conjuration",
        "evocazione" to "Conjuration",
        "divination" to "Divination",
        "divinazione" to "Divination",
        "enchantment" to "Enchantment",
        "ammaliamento" to "Enchantment",
        "evocation" to "Evocation",
        "invocazione" to "Evocation",
        "illusion" to "Illusion",
        "illusione" to "Illusion",
        "necromancy" to "Necromancy",
        "necromanzia" to "Necromancy",
        "transmutation" to "Transmutation",
        "trasmutazione" to "Transmutation"
    )

    private val CLASS_ALIASES = mapOf(
        "bard" to "Bard",
        "bardo" to "Bard",
        "cleric" to "Cleric",
        "chierico" to "Cleric",
        "druid" to "Druid",
        "druido" to "Druid",
        "paladin" to "Paladin",
        "paladino" to "Paladin",
        "ranger" to "Ranger",
        "sorcerer" to "Sorcerer",
        "stregone" to "Sorcerer",
        "warlock" to "Warlock",
        "wizard" to "Wizard",
        "mago" to "Wizard",
        "artificer" to "Artificer",
        "artefice" to "Artificer"
    )

    fun encodeList(compendiums: List<SpellCompendium>): String = json.encodeToString(compendiums)

    fun decodeList(raw: String): List<SpellCompendium> {
        return runCatching {
            json.decodeFromString<List<SpellCompendium>>(raw)
                .map { comp ->
                    val normalizedLangs = comp.languages
                        .mapNotNull { (code, loc) ->
                            val cleanCode = code.trim().lowercase(Locale.ROOT)
                            val validSpells = loc.spells.filter { it.name.isNotBlank() }
                            if (cleanCode.isEmpty() || validSpells.isEmpty()) null
                            else cleanCode to loc.copy(
                                name = loc.name.trim(),
                                source = loc.source.trim(),
                                spells = validSpells
                            )
                        }
                        .toMap()
                    comp.copy(
                        id = comp.id.ifBlank { UUID.randomUUID().toString() },
                        isBuiltIn = false,
                        spells = if (normalizedLangs.isNotEmpty()) emptyList() else comp.spells.filter { it.name.isNotBlank() },
                        languages = normalizedLangs
                    )
                }
                .filter { it.hasContent }
        }.getOrDefault(emptyList())
    }

    fun decodeBuiltIn(raw: String, id: String, defaultName: String): SpellCompendium? {
        return runCatching {
            val parsed = json.decodeFromString<SpellCompendium>(raw)
            parsed.copy(
                id = id,
                name = parsed.name.ifBlank { defaultName },
                isBuiltIn = true,
                spells = parsed.spells.filter { it.name.isNotBlank() }
            )
        }.getOrNull()
    }

    fun decodeImportedCompendium(raw: String, fallbackName: String): SpellCompendium? {
        return runCatching {
            val root = json.parseToJsonElement(raw)
            val name: String
            val source: String

            when (root) {
                is JsonObject -> {
                    name = root.str("name", "title").ifBlank { fallbackName }
                    source = root.str("source", "author")

                    val languagesObj = (root["languages"] as? JsonObject) ?: (root["locales"] as? JsonObject)
                    if (languagesObj != null) {
                        val parsedLanguages = linkedMapOf<String, SpellCompendiumLocale>()
                        languagesObj.forEach { (rawCode, el) ->
                            val code = rawCode.trim().lowercase(Locale.ROOT)
                            val locObj = el as? JsonObject ?: return@forEach
                            val locSpellsArr = (locObj["spells"] as? JsonArray)
                                ?: (locObj["items"] as? JsonArray)
                                ?: return@forEach
                            val locSpells = locSpellsArr.mapNotNull { spEl ->
                                (spEl as? JsonObject)?.let(::parseSpellObject)
                            }
                            if (code.isNotEmpty() && locSpells.isNotEmpty()) {
                                parsedLanguages[code] = SpellCompendiumLocale(
                                    name = locObj.str("name", "title").trim().ifBlank { name.trim() },
                                    source = locObj.str("source", "author").trim().ifBlank { source.trim() },
                                    spells = locSpells
                                )
                            }
                        }
                        if (parsedLanguages.isNotEmpty()) {
                            return@runCatching SpellCompendium(
                                id = UUID.randomUUID().toString(),
                                name = name.trim().ifBlank { fallbackName },
                                source = source.trim(),
                                isBuiltIn = false,
                                spells = emptyList(),
                                languages = parsedLanguages
                            )
                        }
                    }

                    val spellsArray = (root["spells"] as? JsonArray)
                        ?: (root["items"] as? JsonArray)
                        ?: return null
                    val parsedSpells = spellsArray.mapNotNull { el ->
                        (el as? JsonObject)?.let(::parseSpellObject)
                    }
                    if (parsedSpells.isEmpty()) return null

                    SpellCompendium(
                        id = UUID.randomUUID().toString(),
                        name = name.trim().ifBlank { fallbackName },
                        source = source.trim(),
                        isBuiltIn = false,
                        spells = parsedSpells
                    )
                }
                is JsonArray -> {
                    val parsedSpells = root.mapNotNull { el ->
                        (el as? JsonObject)?.let(::parseSpellObject)
                    }
                    if (parsedSpells.isEmpty()) return null
                    SpellCompendium(
                        id = UUID.randomUUID().toString(),
                        name = fallbackName,
                        source = "",
                        isBuiltIn = false,
                        spells = parsedSpells
                    )
                }
                else -> null
            }
        }.getOrNull()
    }

    fun sampleTemplateJson(language: AppLanguage): String {
        val sample = if (language == AppLanguage.ITALIAN) {
            SpellCompendium(
                id = "custom-template",
                name = "Il mio compendio incantesimi",
                source = "Homebrew",
                isBuiltIn = false,
                spells = listOf(
                    CompendiumSpell(
                        name = "Dardo Arcano Esempio",
                        level = 1,
                        school = "Evocation",
                        concentration = false,
                        ritual = false,
                        classes = listOf("Sorcerer", "Wizard"),
                        description = "Tempo di lancio: 1 azione\nGittata: 36 metri\nComponenti: V, S\nDurata: Istantanea\n\nDescrizione dell'incantesimo di esempio."
                    )
                )
            )
        } else {
            SpellCompendium(
                id = "custom-template",
                name = "My Custom Spell Compendium",
                source = "Homebrew",
                isBuiltIn = false,
                spells = listOf(
                    CompendiumSpell(
                        name = "Example Arcane Bolt",
                        level = 1,
                        school = "Evocation",
                        concentration = false,
                        ritual = false,
                        classes = listOf("Sorcerer", "Wizard"),
                        description = "Casting Time: 1 action\nRange: 120 feet\nComponents: V, S\nDuration: Instantaneous\n\nExample custom spell description."
                    )
                )
            )
        }
        return prettyJson.encodeToString(sample)
    }

    private fun parseSpellObject(obj: JsonObject): CompendiumSpell? {
        val name = obj.str("name", "title").trim()
        if (name.isEmpty()) return null

        val level = parseLevel(obj["level"]).coerceIn(0, 9)
        val rawSchool = obj.str("school").trim()
        val school = SCHOOL_ALIASES[rawSchool.lowercase(Locale.ROOT)]
            ?: DnDConstants.SPELL_SCHOOLS.firstOrNull { it.equals(rawSchool, ignoreCase = true) }
            ?: DnDConstants.SPELL_SCHOOLS.first()

        val castingTime = obj.str("castingTime", "casting_time")
        val range = obj.str("range")
        val components = obj.str("components")
        val duration = obj.str("duration")
        val higherLevels = obj.str("higherLevels", "higher_level", "atHigherLevels", "at_higher_levels")
        val rawDesc = obj.str("description", "desc")

        val concentration = obj.bool("concentration")
            ?: duration.contains("concentration", ignoreCase = true)
            || duration.contains("concentrazione", ignoreCase = true)
        val ritual = obj.bool("ritual") ?: false

        val classes = parseClasses(obj["classes"])

        val description = buildString {
            val meta = buildList {
                if (castingTime.isNotBlank() && !rawDesc.contains(castingTime, ignoreCase = true)) {
                    add("Casting Time: $castingTime")
                }
                if (range.isNotBlank() && !rawDesc.contains("Range:", ignoreCase = true) && !rawDesc.contains("Gittata:", ignoreCase = true)) {
                    add("Range: $range")
                }
                if (components.isNotBlank() && !rawDesc.contains("Components:", ignoreCase = true) && !rawDesc.contains("Componenti:", ignoreCase = true)) {
                    add("Components: $components")
                }
                if (duration.isNotBlank() && !rawDesc.contains("Duration:", ignoreCase = true) && !rawDesc.contains("Durata:", ignoreCase = true)) {
                    add("Duration: $duration")
                }
            }
            if (meta.isNotEmpty()) {
                append(meta.joinToString("\n"))
                if (rawDesc.isNotBlank()) append("\n\n")
            }
            append(rawDesc.trim())
            if (higherLevels.isNotBlank() && !rawDesc.contains(higherLevels, ignoreCase = true)) {
                if (isNotEmpty()) append("\n\n")
                append(higherLevels.trim())
            }
        }.trim()

        val id = obj.str("id").trim()
        return CompendiumSpell(
            id = id,
            name = name,
            level = level,
            school = school,
            concentration = concentration,
            ritual = ritual,
            classes = classes,
            description = description
        )
    }

    private fun parseLevel(el: JsonElement?): Int {
        val prim = el as? JsonPrimitive ?: return 0
        prim.intOrNull?.let { return it }
        val text = prim.contentOrNull?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (text.contains("cantrip") || text.contains("trucchetto")) return 0
        val digits = Regex("\\d+").find(text)?.value?.toIntOrNull()
        return digits ?: 0
    }

    private fun parseClasses(el: JsonElement?): List<String> {
        val rawNames = when (el) {
            is JsonArray -> el.mapNotNull { item ->
                when (item) {
                    is JsonPrimitive -> item.contentOrNull
                    is JsonObject -> item.str("name")
                    else -> null
                }
            }
            is JsonPrimitive -> el.contentOrNull.orEmpty().split(",")
            else -> emptyList()
        }
        return rawNames.mapNotNull { raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) {
                null
            } else {
                CLASS_ALIASES[trimmed.lowercase(Locale.ROOT)] ?: trimmed
            }
        }.distinct().sorted()
    }

    private fun JsonObject.str(vararg keys: String): String {
        for (key in keys) {
            val value = (this[key] as? JsonPrimitive)?.contentOrNull
            if (!value.isNullOrBlank()) return value
        }
        return ""
    }

    private fun JsonObject.bool(vararg keys: String): Boolean? {
        for (key in keys) {
            val prim = this[key] as? JsonPrimitive ?: continue
            prim.booleanOrNull?.let { return it }
            val txt = prim.contentOrNull?.trim()?.lowercase(Locale.ROOT)
            if (txt == "true" || txt == "yes" || txt == "sì" || txt == "si") return true
            if (txt == "false" || txt == "no") return false
        }
        return null
    }
}
