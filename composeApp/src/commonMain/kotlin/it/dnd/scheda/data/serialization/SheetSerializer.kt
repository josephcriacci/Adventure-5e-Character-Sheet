package it.dnd.scheda.data.serialization

import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.CompanionSheet
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.EquipmentItem
import it.dnd.scheda.domain.model.ExtraDamage
import it.dnd.scheda.domain.model.FeatureItem
import it.dnd.scheda.domain.model.NoteItem
import it.dnd.scheda.domain.model.SpellItem
import it.dnd.scheda.domain.model.SpellSlot
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.DnDConstants
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

object SheetSerializer {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val ABILITY_KEY_IT_TO_EN = mapOf(
        "for" to "str",
        "des" to "dex",
        "cos" to "con",
        "int" to "int",
        "sag" to "wis",
        "car" to "cha"
    )

    private val ABILITY_NAME_IT_TO_EN = mapOf(
        "forza" to "Strength",
        "destrezza" to "Dexterity",
        "costituzione" to "Constitution",
        "intelligenza" to "Intelligence",
        "saggezza" to "Wisdom",
        "carisma" to "Charisma",
        "strength" to "Strength",
        "dexterity" to "Dexterity",
        "constitution" to "Constitution",
        "intelligence" to "Intelligence",
        "wisdom" to "Wisdom",
        "charisma" to "Charisma"
    )

    private val SIZE_IT_TO_EN = mapOf(
        "minuscola" to "Tiny",
        "piccola" to "Small",
        "media" to "Medium",
        "grande" to "Large",
        "enorme" to "Huge",
        "mastodontica" to "Gargantuan",
        "tiny" to "Tiny",
        "small" to "Small",
        "medium" to "Medium",
        "large" to "Large",
        "huge" to "Huge",
        "gargantuan" to "Gargantuan"
    )

    private val EQUIPMENT_TYPE_IT_TO_EN = mapOf(
        "arma" to "Weapon",
        "armatura" to "Armor",
        "scudo" to "Shield",
        "consumabile" to "Consumable",
        "altro" to "Other",
        "weapon" to "Weapon",
        "armor" to "Armor",
        "shield" to "Shield",
        "consumable" to "Consumable",
        "other" to "Other"
    )

    private val WEAPON_CATEGORY_IT_TO_EN = mapOf(
        "semplice" to "Simple",
        "da guerra" to "Martial",
        "simple" to "Simple",
        "martial" to "Martial"
    )

    private val ARMOR_CATEGORY_IT_TO_EN = mapOf(
        "leggera" to "Light",
        "media" to "Medium",
        "pesante" to "Heavy",
        "speciale" to "Special",
        "scudo" to "Shield",
        "scudi" to "Shields",
        "light" to "Light",
        "medium" to "Medium",
        "heavy" to "Heavy",
        "special" to "Special",
        "shield" to "Shield",
        "shields" to "Shields"
    )

    private val ATTACK_TYPE_IT_TO_EN = mapOf(
        "mischia" to "Melee",
        "distanza" to "Ranged",
        "melee" to "Melee",
        "ranged" to "Ranged"
    )

    private val DAMAGE_TYPE_IT_TO_EN = mapOf(
        "nessuno" to "None",
        "contundente" to "Bludgeoning",
        "tagliente" to "Slashing",
        "perforante" to "Piercing",
        "acido" to "Acid",
        "freddo" to "Cold",
        "fuoco" to "Fire",
        "forza" to "Force",
        "fulmine" to "Lightning",
        "necrotico" to "Necrotic",
        "veleno" to "Poison",
        "psichico" to "Psychic",
        "radiante" to "Radiant",
        "tuono" to "Thunder",
        "none" to "None",
        "bludgeoning" to "Bludgeoning",
        "slashing" to "Slashing",
        "piercing" to "Piercing",
        "acid" to "Acid",
        "cold" to "Cold",
        "fire" to "Fire",
        "force" to "Force",
        "lightning" to "Lightning",
        "necrotic" to "Necrotic",
        "poison" to "Poison",
        "psychic" to "Psychic",
        "radiant" to "Radiant",
        "thunder" to "Thunder"
    )

    private val SPELL_SCHOOL_IT_TO_EN = mapOf(
        "abiurazione" to "Abjuration",
        "ammaliamento" to "Enchantment",
        "divinazione" to "Divination",
        "evocazione" to "Conjuration",
        "illusione" to "Illusion",
        "invocazione" to "Evocation",
        "necromanzia" to "Necromancy",
        "trasmutazione" to "Transmutation",
        "abjuration" to "Abjuration",
        "enchantment" to "Enchantment",
        "divination" to "Divination",
        "conjuration" to "Conjuration",
        "illusion" to "Illusion",
        "evocation" to "Evocation",
        "necromancy" to "Necromancy",
        "transmutation" to "Transmutation"
    )

    private val FEATURE_CATEGORY_IT_TO_EN = mapOf(
        "capacità di classe" to "Class Feature",
        "capacita di classe" to "Class Feature",
        "tratto razziale" to "Racial Trait",
        "misc" to "Misc",
        "class feature" to "Class Feature",
        "racial trait" to "Racial Trait"
    )

    private val RECHARGE_IT_TO_EN = mapOf(
        "riposo breve" to "Short Rest",
        "riposo lungo" to "Long Rest",
        "mai" to "Never",
        "short rest" to "Short Rest",
        "long rest" to "Long Rest",
        "never" to "Never"
    )

    private val CONDITION_IT_TO_EN = mapOf(
        "accecato" to "Blinded",
        "affascinato" to "Charmed",
        "afferrato" to "Grappled",
        "assordato" to "Deafened",
        "avvelenato" to "Poisoned",
        "incapacitato" to "Incapacitated",
        "indebolimento" to "Exhaustion",
        "invisibile" to "Invisible",
        "paralizzato" to "Paralyzed",
        "pietrificato" to "Petrified",
        "privo di sensi" to "Unconscious",
        "prono" to "Prone",
        "spaventato" to "Frightened",
        "stordito" to "Stunned",
        "trattenuto" to "Restrained",
        "blinded" to "Blinded",
        "charmed" to "Charmed",
        "grappled" to "Grappled",
        "deafened" to "Deafened",
        "poisoned" to "Poisoned",
        "incapacitated" to "Incapacitated",
        "exhaustion" to "Exhaustion",
        "invisible" to "Invisible",
        "paralyzed" to "Paralyzed",
        "petrified" to "Petrified",
        "unconscious" to "Unconscious",
        "prone" to "Prone",
        "frightened" to "Frightened",
        "stunned" to "Stunned",
        "restrained" to "Restrained"
    )

    private val NOTE_CATEGORY_IT_TO_EN = mapOf(
        "generale" to "General",
        "missioni" to "Quests",
        "png" to "NPCs",
        "luoghi" to "Locations",
        "storia & lore" to "History & Lore",
        "indizi & oggetti" to "Clues & Items",
        "general" to "General",
        "quests" to "Quests",
        "npcs" to "NPCs",
        "locations" to "Locations",
        "history & lore" to "History & Lore",
        "clues & items" to "Clues & Items"
    )

    fun encodeRoster(characters: List<CharacterSheet>): String = json.encodeToString(characters)

    fun decodeRoster(raw: String): List<CharacterSheet> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = json.parseToJsonElement(raw).jsonArray
            array.mapNotNull { element ->
                runCatching { parseCharacterElement(element.jsonObject) }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }

    fun encodeSingle(sheet: CharacterSheet): String = json.encodeToString(sheet)

    fun decodeSingle(raw: String): CharacterSheet? {
        return runCatching {
            val obj = json.parseToJsonElement(raw).jsonObject
            parseCharacterElement(obj)
        }.getOrNull()
    }

    private fun migrateAbilityKey(raw: String): String {
        val lower = raw.trim().lowercase(Locale.ROOT)
        return ABILITY_KEY_IT_TO_EN[lower] ?: if (lower in DnDConstants.ABILITY_KEYS) lower else "int"
    }

    private fun migrateAbilityName(raw: String, fallback: String): String {
        val lower = raw.trim().lowercase(Locale.ROOT)
        return ABILITY_NAME_IT_TO_EN[lower] ?: fallback
    }

    private fun migrateStatsMap(stats: Map<String, Int>): Map<String, Int> {
        val mapped = mutableMapOf<String, Int>()
        stats.forEach { (k, v) ->
            val lower = k.trim().lowercase(Locale.ROOT)
            val enKey = ABILITY_KEY_IT_TO_EN[lower] ?: lower
            if (enKey in DnDConstants.ABILITY_KEYS) {
                mapped[enKey] = v
            }
        }
        return DnDConstants.ABILITY_KEYS.associateWith { key -> mapped[key] ?: 10 }
    }

    private fun migrateSavesMap(saves: Map<String, Boolean>): Map<String, Boolean> {
        val mapped = mutableMapOf<String, Boolean>()
        saves.forEach { (k, v) ->
            val lower = k.trim().lowercase(Locale.ROOT)
            val enKey = ABILITY_KEY_IT_TO_EN[lower] ?: lower
            if (enKey in DnDConstants.ABILITY_KEYS) {
                mapped[enKey] = v
            }
        }
        return DnDConstants.ABILITY_KEYS.associateWith { key -> mapped[key] ?: false }
    }

    private fun migrateWeaponProfMap(profs: Map<String, Boolean>): Map<String, Boolean> {
        val mapped = mutableMapOf<String, Boolean>()
        profs.forEach { (k, v) ->
            val enKey = WEAPON_CATEGORY_IT_TO_EN[k.trim().lowercase(Locale.ROOT)] ?: k.trim()
            if (enKey in DnDConstants.WEAPON_CATEGORIES) {
                mapped[enKey] = v
            }
        }
        return DnDConstants.WEAPON_CATEGORIES.associateWith { key -> mapped[key] ?: false }
    }

    private fun migrateArmorProfMap(profs: Map<String, Boolean>): Map<String, Boolean> {
        val mapped = mutableMapOf<String, Boolean>()
        profs.forEach { (k, v) ->
            val enKey = ARMOR_CATEGORY_IT_TO_EN[k.trim().lowercase(Locale.ROOT)] ?: k.trim()
            if (enKey in DnDConstants.ARMOR_PROFICIENCY_CATEGORIES) {
                mapped[enKey] = v
            }
        }
        return DnDConstants.ARMOR_PROFICIENCY_CATEGORIES.associateWith { key -> mapped[key] ?: false }
    }

    private fun migrateEquipmentItem(item: EquipmentItem): EquipmentItem {
        val enType = EQUIPMENT_TYPE_IT_TO_EN[item.type.trim().lowercase(Locale.ROOT)] ?: "Other"
        val rawCatLower = item.category.trim().lowercase(Locale.ROOT)
        val enCategory = when (enType) {
            "Weapon" -> WEAPON_CATEGORY_IT_TO_EN[rawCatLower] ?: "Simple"
            "Armor" -> ARMOR_CATEGORY_IT_TO_EN[rawCatLower]?.takeIf { it in DnDConstants.ARMOR_CATEGORIES } ?: "Light"
            "Shield" -> "Shield"
            else -> item.category
        }
        return item.copy(
            type = enType,
            category = enCategory,
            attackType = ATTACK_TYPE_IT_TO_EN[item.attackType.trim().lowercase(Locale.ROOT)] ?: "Melee",
            attackAbility = migrateAbilityName(item.attackAbility, "Strength"),
            damageAbility = migrateAbilityName(item.damageAbility, "Strength"),
            armorAbility = migrateAbilityName(item.armorAbility, "Constitution"),
            damageType = DAMAGE_TYPE_IT_TO_EN[item.damageType.trim().lowercase(Locale.ROOT)] ?: DnDConstants.DAMAGE_TYPE_NONE,
            extraDamage = item.extraDamage.map { extra ->
                extra.copy(
                    damageType = DAMAGE_TYPE_IT_TO_EN[extra.damageType.trim().lowercase(Locale.ROOT)]
                        ?: DnDConstants.DAMAGE_TYPE_NONE
                )
            }
        )
    }

    private fun migrateFeatureItem(feature: FeatureItem): FeatureItem {
        val enCat = FEATURE_CATEGORY_IT_TO_EN[feature.category.trim().lowercase(Locale.ROOT)] ?: "Misc"
        val scalingLower = feature.useScaling.trim().lowercase(Locale.ROOT)
        val enScaling = ABILITY_KEY_IT_TO_EN[scalingLower] ?: if (scalingLower in DnDConstants.FEATURE_USE_SCALING_KEYS) {
            scalingLower
        } else {
            "none"
        }
        val enRecharge = RECHARGE_IT_TO_EN[feature.recharge.trim().lowercase(Locale.ROOT)] ?: "Long Rest"
        return feature.copy(
            category = enCat,
            useScaling = enScaling,
            recharge = enRecharge
        )
    }

    private fun migrateSpellItem(spell: SpellItem): SpellItem {
        val enSchool = SPELL_SCHOOL_IT_TO_EN[spell.school.trim().lowercase(Locale.ROOT)] ?: DnDConstants.SPELL_SCHOOLS[0]
        return spell.copy(school = enSchool)
    }

    private fun migrateNoteItem(note: NoteItem): NoteItem {
        val clean = note.category.trim()
        val enCat = NOTE_CATEGORY_IT_TO_EN[clean.lowercase(Locale.ROOT)] ?: clean.ifBlank { "General" }
        return note.copy(category = enCat)
    }

    private fun migrateConditions(conditions: List<String>): List<String> {
        return conditions.mapNotNull { raw ->
            CONDITION_IT_TO_EN[raw.trim().lowercase(Locale.ROOT)]
        }.distinct()
    }

    private fun migrateCompanion(comp: CompanionSheet): CompanionSheet {
        return comp.copy(
            stats = migrateStatsMap(comp.stats),
            saves = migrateSavesMap(comp.saves),
            weaponProficiencies = migrateWeaponProfMap(comp.weaponProficiencies),
            armorProficiencies = migrateArmorProfMap(comp.armorProficiencies),
            conditions = migrateConditions(comp.conditions),
            equipment = comp.equipment.map(::migrateEquipmentItem),
            features = comp.features.map(::migrateFeatureItem)
        )
    }

    private fun migrateSchema12To13(sheet: CharacterSheet): CharacterSheet {
        return sheet.copy(
            id = sheet.id.ifBlank { UUID.randomUUID().toString() },
            schemaVersion = DnDConstants.CURRENT_SCHEMA_VERSION,
            size = SIZE_IT_TO_EN[sheet.size.trim().lowercase(Locale.ROOT)] ?: "Medium",
            castingAbility = migrateAbilityKey(sheet.castingAbility),
            hitDice = sheet.hitDice.map { entry ->
                entry.copy(castingAbility = migrateAbilityKey(entry.castingAbility))
            },
            stats = migrateStatsMap(sheet.stats),
            saves = migrateSavesMap(sheet.saves),
            weaponProficiencies = migrateWeaponProfMap(sheet.weaponProficiencies),
            armorProficiencies = migrateArmorProfMap(sheet.armorProficiencies),
            spells = sheet.spells.map(::migrateSpellItem),
            equipment = sheet.equipment.map(::migrateEquipmentItem),
            features = sheet.features.map(::migrateFeatureItem),
            companions = sheet.companions.map(::migrateCompanion),
            conditions = migrateConditions(sheet.conditions),
            notes = sheet.notes.map(::migrateNoteItem)
        )
    }

    /**
     * Converts free-text reach/range from legacy schemas (<= 11) into cell counts.
     */
    private fun migrateLegacyDistanceTextToCells(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val lower = trimmed.lowercase(Locale.ROOT)
        val unit = when {
            lower.contains("cell") -> DistanceUnit.CELLS
            Regex("\\bm\\b|metr|meter").containsMatchIn(lower) && !lower.contains("ft") -> DistanceUnit.METERS
            else -> DistanceUnit.FEET
        }
        return unit.parseRangeStringToCells(trimmed)
    }

    private fun feetToCells(feet: Int): Int {
        if (feet <= 0) return 0
        return (feet / 5.0).roundToInt()
    }

    /**
     * Reads modern English schema 13 JSON, schema 12/11 Kotlin JSON, and legacy Java JSON (schema 1..10).
     */
    private fun parseCharacterElement(obj: JsonObject): CharacterSheet {
        val version = obj.intOrDefault("schemaVersion", 1)

        if (version >= DnDConstants.CURRENT_SCHEMA_VERSION) {
            val decoded = json.decodeFromJsonElement(CharacterSheet.serializer(), obj)
            return if (decoded.id.isBlank()) decoded.copy(id = UUID.randomUUID().toString()) else decoded
        }

        if (version == 12) {
            val decoded = json.decodeFromJsonElement(CharacterSheet.serializer(), obj)
            return migrateSchema12To13(decoded)
        }

        if (version == 11) {
            val decoded = json.decodeFromJsonElement(CharacterSheet.serializer(), obj)
            val migrated12 = decoded.copy(
                id = decoded.id.ifBlank { UUID.randomUUID().toString() },
                schemaVersion = 12,
                speed = feetToCells(decoded.speed),
                swimSpeed = feetToCells(decoded.swimSpeed),
                flySpeed = feetToCells(decoded.flySpeed),
                equipment = decoded.equipment.map { item ->
                    val isWeapon = item.type.equals("Arma", ignoreCase = true) ||
                        item.type.equals("Weapon", ignoreCase = true)
                    if (isWeapon) {
                        item.copy(
                            reach = migrateLegacyDistanceTextToCells(item.reach),
                            range = migrateLegacyDistanceTextToCells(item.range)
                        )
                    } else item
                }
            )
            return migrateSchema12To13(migrated12)
        }

        // Legacy Java JSON migration (schema 1..10)
        val legacyAbilityKeys = listOf("for", "des", "cos", "int", "sag", "car")
        val statsObj = obj["stats"] as? JsonObject
        val statsMap = legacyAbilityKeys.associateWith { key ->
            statsObj.intOrDefault(key, 10)
        }

        val savesObj = obj["saves"] as? JsonObject
        val savesMap = legacyAbilityKeys.associateWith { key ->
            savesObj.boolOrDefault(key, false)
        }

        val skillsObj = obj["skills"] as? JsonObject
        val skillsMap = (0 until DnDConstants.SKILL_NAMES.size).associate { idx ->
            val rawVal = skillsObj?.get(idx.toString()) as? JsonPrimitive
            val level = when {
                rawVal == null -> 0
                rawVal.booleanOrNull != null -> if (rawVal.booleanOrNull == true) 2 else 0
                rawVal.intOrNull != null -> rawVal.intOrNull!!.coerceIn(0, 3)
                else -> 0
            }
            idx.toString() to level
        }

        val legacyWeaponCats = listOf("Semplice", "Da guerra")
        val wProfObj = obj["weaponProficiencies"] as? JsonObject
        val weaponProfMap = legacyWeaponCats.associateWith { cat ->
            wProfObj.boolOrDefault(cat, false)
        }

        val legacyArmorCats = listOf("Leggera", "Media", "Pesante", "Scudi")
        val aProfObj = obj["armorProficiencies"] as? JsonObject
        val armorProfMap = legacyArmorCats.associateWith { cat ->
            aProfObj.boolOrDefault(cat, false)
        }

        val slotsObj = obj["slots"] as? JsonObject
        val slotsMap = (1..9).associate { lvl ->
            val sObj = slotsObj?.get(lvl.toString()) as? JsonObject
            lvl.toString() to SpellSlot(
                max = sObj.intOrDefault("max", 0),
                used = sObj.intOrDefault("used", 0)
            )
        }

        val spellsList = (obj["spells"] as? JsonArray)?.mapNotNull { el ->
            val s = el as? JsonObject ?: return@mapNotNull null
            val lvl = s.intOrDefault("level", 0).coerceIn(0, 9)
            val prep = s.boolOrDefault("prepared", false)
            val alwaysPrep = s.boolOrDefault("alwaysPrepared", false)
            SpellItem(
                id = s.stringOrDefault("id", UUID.randomUUID().toString()),
                name = s.stringOrDefault("name", "Spell"),
                level = lvl,
                school = s.stringOrDefault("school", "Abjuration"),
                concentration = s.boolOrDefault("concentration", false),
                ritual = s.boolOrDefault("ritual", false),
                description = s.stringOrDefault("description", ""),
                prepared = lvl > 0 && prep && !alwaysPrep,
                alwaysPrepared = alwaysPrep,
                cantripKnown = lvl == 0 && !alwaysPrep && s.boolOrDefault("cantripKnown", prep)
            )
        } ?: emptyList()

        val equipmentList = (obj["equipment"] as? JsonArray)?.mapNotNull { el ->
            val e = el as? JsonObject ?: return@mapNotNull null
            val type = e.stringOrDefault("type", "Altro")
            val category = e.stringOrDefault(
                "category",
                if (type == "Scudo") "Scudo"
                else if (type == "Armatura") "Leggera"
                else "Semplice"
            )
            val enCategoryForDefault = ARMOR_CATEGORY_IT_TO_EN[category.trim().lowercase(Locale.ROOT)] ?: category
            val extraDmg = (e["extraDamage"] as? JsonArray)?.mapNotNull { ex ->
                val exObj = ex as? JsonObject ?: return@mapNotNull null
                ExtraDamage(
                    dice = exObj.stringOrDefault("dice", ""),
                    damageType = exObj.stringOrDefault("damageType", "Nessuno")
                )
            } ?: emptyList()

            val rawReach = e.stringOrDefault("reach", "")
            val rawRange = e.stringOrDefault("range", rawReach)

            EquipmentItem(
                id = e.stringOrDefault("id", UUID.randomUUID().toString()),
                name = e.stringOrDefault("name", "Item"),
                type = type,
                category = category,
                attackType = e.stringOrDefault("attackType", "Mischia"),
                twoHanded = e.boolOrDefault("twoHanded", false),
                properties = e.stringOrDefault("properties", ""),
                reach = if (type == "Arma") migrateLegacyDistanceTextToCells(rawReach) else rawReach,
                range = if (type == "Arma") migrateLegacyDistanceTextToCells(rawRange) else rawRange,
                dice = e.stringOrDefault("dice", ""),
                damageAbility = e.stringOrDefault("damageAbility", e.stringOrDefault("ability", "Forza")),
                attackAbility = e.stringOrDefault("attackAbility", e.stringOrDefault("ability", "Forza")),
                damageType = e.stringOrDefault("damageType", "Nessuno"),
                attackBonus = e.intOrDefault("attackBonus", e.intOrDefault("bonus", 0)),
                damageBonus = e.intOrDefault("damageBonus", e.intOrDefault("bonus", 0)),
                extraDamage = extraDmg,
                maxDexBonus = e.intOrDefault("maxDexBonus", CharacterRules.defaultDexterityCap(enCategoryForDefault)),
                armorBase = e.intOrDefault("armorBase", CharacterRules.defaultArmorBase(enCategoryForDefault)),
                armorClass = e.intOrDefault("armorClass", 0) + e.intOrDefault("bonus", 0),
                equipped = e.boolOrDefault("equipped", false),
                manualProficient = e.boolOrDefault("manualProficient", e.boolOrDefault("proficient", false)),
                weight = e.intOrDefault("weight", 0),
                quantity = e.intOrDefault("quantity", 1),
                usesPerUnit = maxOf(1, e.intOrDefault("usesPerUnit", 1)),
                currentUnitUsed = maxOf(0, e.intOrDefault("currentUnitUsed", 0)),
                description = e.stringOrDefault("description", "")
            )
        } ?: emptyList()

        val featuresList = (obj["features"] as? JsonArray)?.mapNotNull { el ->
            val f = el as? JsonObject ?: return@mapNotNull null
            val legacyMax = f.intOrDefault("maxUses", 0)
            val savedCat = f.stringOrDefault("category", "")
            FeatureItem(
                id = f.stringOrDefault("id", UUID.randomUUID().toString()),
                name = f.stringOrDefault("name", "Feature"),
                category = savedCat.ifBlank { "Misc" },
                description = f.stringOrDefault("description", ""),
                isPassive = f.boolOrDefault("isPassive", false),
                unlimitedUses = if (f.containsKey("unlimitedUses")) {
                    f.boolOrDefault("unlimitedUses", true)
                } else {
                    legacyMax <= 0
                },
                baseUses = if (f.containsKey("baseUses")) {
                    f.intOrDefault("baseUses", 1)
                } else {
                    maxOf(1, legacyMax)
                },
                useScaling = f.stringOrDefault("useScaling", "none"),
                maxUses = legacyMax,
                used = f.intOrDefault("used", 0),
                recharge = f.stringOrDefault("recharge", "Riposo lungo")
            )
        } ?: emptyList()

        val legacySheet = CharacterSheet(
            id = obj.stringOrDefault("id", "").ifBlank { UUID.randomUUID().toString() },
            schemaVersion = 12,
            name = obj.stringOrDefault("name", "Character"),
            className = obj.stringOrDefault("className", ""),
            level = obj.intOrDefault("level", 1).coerceIn(1, 20),
            proficiency = obj.intOrDefault("proficiency", 2),
            speed = feetToCells(obj.intOrDefault("speed", 30)),
            swimSpeed = feetToCells(obj.intOrDefault("swimSpeed", 0)),
            climbSpeed = feetToCells(obj.intOrDefault("climbSpeed", 0)),
            flySpeed = feetToCells(obj.intOrDefault("flySpeed", 0)),
            initiativeBonus = obj.intOrDefault("initiativeBonus", 0),
            portraitUri = obj.stringOrDefault("portraitUri", ""),
            portraitBase64 = obj.stringOrDefault("portraitBase64", ""),
            isSpellcaster = obj.boolOrDefault("isSpellcaster", false),
            castingAbility = obj.stringOrDefault("castingAbility", "int"),
            preparedSpellLimit = obj.intOrDefault("preparedSpellLimit", 0),
            cantripLimit = obj.intOrDefault("cantripLimit", 0),
            hpMax = obj.intOrDefault("hpMax", 10),
            hpCurrent = obj.intOrDefault("hpCurrent", 10),
            hitDie = obj.intOrDefault("hitDie", 8),
            hitDiceUsed = obj.intOrDefault("hitDiceUsed", 0),
            bronze = obj.intOrDefault("bronze", 0),
            silver = obj.intOrDefault("silver", 0),
            electrum = obj.intOrDefault("electrum", 0),
            gold = obj.intOrDefault("gold", 0),
            platinum = obj.intOrDefault("platinum", 0),
            stats = statsMap,
            saves = savesMap,
            skills = skillsMap,
            weaponProficiencies = weaponProfMap,
            armorProficiencies = armorProfMap,
            slots = slotsMap,
            spells = spellsList,
            equipment = equipmentList,
            features = featuresList
        )
        return migrateSchema12To13(legacySheet)
    }

    private fun JsonObject?.intOrDefault(key: String, default: Int): Int {
        val p = this?.get(key) as? JsonPrimitive ?: return default
        return p.intOrNull ?: default
    }

    private fun JsonObject?.boolOrDefault(key: String, default: Boolean): Boolean {
        val p = this?.get(key) as? JsonPrimitive ?: return default
        return p.booleanOrNull ?: default
    }

    private fun JsonObject?.stringOrDefault(key: String, default: String): String {
        val p = this?.get(key) as? JsonPrimitive ?: return default
        return p.contentOrNull ?: default
    }
}
