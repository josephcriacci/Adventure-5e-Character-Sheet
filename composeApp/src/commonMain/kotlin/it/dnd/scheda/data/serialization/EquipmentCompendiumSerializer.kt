package it.dnd.scheda.data.serialization

import it.dnd.scheda.domain.model.AppLanguage
import it.dnd.scheda.domain.model.CompendiumEquipment
import it.dnd.scheda.domain.model.EquipmentCompendium
import it.dnd.scheda.domain.model.EquipmentCompendiumLocale
import it.dnd.scheda.domain.rules.DnDConstants
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale
import java.util.UUID

object EquipmentCompendiumSerializer {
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

    fun encodeList(compendiums: List<EquipmentCompendium>): String = json.encodeToString(compendiums)

    fun decodeList(raw: String): List<EquipmentCompendium> {
        return runCatching {
            json.decodeFromString<List<EquipmentCompendium>>(raw)
                .map { normalize(it, isBuiltIn = false) }
                .filter { it.hasContent }
        }.getOrDefault(emptyList())
    }

    fun decodeBuiltIn(raw: String, id: String, defaultName: String): EquipmentCompendium? {
        return runCatching {
            val parsed = json.decodeFromString<EquipmentCompendium>(raw)
            normalize(
                parsed.copy(id = id, name = parsed.name.ifBlank { defaultName }),
                isBuiltIn = true
            )
        }.getOrNull()
    }

    fun decodeImported(raw: String, fallbackName: String): EquipmentCompendium? {
        val fromObject = runCatching {
            val parsed = json.decodeFromString<EquipmentCompendium>(raw)
            val normalized = normalize(
                parsed.copy(
                    id = UUID.randomUUID().toString(),
                    name = parsed.name.trim().ifBlank { fallbackName }
                ),
                isBuiltIn = false
            )
            if (!normalized.hasContent) null else normalized
        }.getOrNull()
        if (fromObject != null) return fromObject

        return runCatching {
            val list = json.decodeFromString<List<CompendiumEquipment>>(raw)
            val normalized = normalize(
                EquipmentCompendium(
                    id = UUID.randomUUID().toString(),
                    name = fallbackName,
                    items = list
                ),
                isBuiltIn = false
            )
            if (!normalized.hasContent) null else normalized
        }.getOrNull()
    }

    private fun normalize(comp: EquipmentCompendium, isBuiltIn: Boolean): EquipmentCompendium {
        val normalizedLanguages = comp.languages
            .mapNotNull { (rawCode, loc) ->
                val code = rawCode.trim().lowercase(Locale.ROOT)
                if (code.isEmpty()) return@mapNotNull null
                val cleanItems = normalizeItems(loc.items)
                if (cleanItems.isEmpty()) null
                else code to EquipmentCompendiumLocale(
                    name = loc.name.trim(),
                    source = loc.source.trim(),
                    items = cleanItems
                )
            }
            .toMap()

        return comp.copy(
            id = comp.id.ifBlank { UUID.randomUUID().toString() },
            name = comp.name.trim(),
            source = comp.source.trim(),
            isBuiltIn = isBuiltIn,
            items = if (normalizedLanguages.isNotEmpty()) emptyList() else normalizeItems(comp.items),
            languages = normalizedLanguages
        )
    }

    private fun normalizeItems(items: List<CompendiumEquipment>): List<CompendiumEquipment> {
        val validDamageTypes = setOf(DnDConstants.DAMAGE_TYPE_NONE) + DnDConstants.DAMAGE_TYPES
        return items.mapNotNull { item ->
            val cleanName = item.name.trim()
            if (cleanName.isEmpty()) return@mapNotNull null
            val cleanType = item.type.takeIf { it in DnDConstants.EQUIPMENT_TYPES } ?: "Other"
            val cleanCategory = when (cleanType) {
                "Weapon" -> item.category.takeIf { it in DnDConstants.WEAPON_CATEGORIES } ?: "Simple"
                "Armor" -> item.category.takeIf { it in DnDConstants.ARMOR_CATEGORIES } ?: "Light"
                "Shield" -> "Shield"
                "Wearable" -> item.category.takeIf { it in DnDConstants.WEARABLE_CATEGORIES } ?: "OtherWearable"
                else -> item.category.trim().ifBlank { "Gear" }
            }
            val cleanSkills = item.skillBonuses
                .filter { (k, v) -> k in DnDConstants.SKILL_NAMES.indices && v != 0 }
            val cleanAbilMins = item.abilityScoreMinimums
                .mapKeys { (k, _) -> k.trim().lowercase(Locale.ROOT) }
                .filter { (k, v) -> k in DnDConstants.ABILITY_KEYS && v in 1..30 }
            val cleanAbilBonuses = item.abilityScoreBonuses
                .mapKeys { (k, _) -> k.trim().lowercase(Locale.ROOT) }
                .filter { (k, v) -> k in DnDConstants.ABILITY_KEYS && v != 0 }
            val cleanSenses = item.senseGrants.mapNotNull { sg ->
                val sKey = sg.sense.trim().lowercase(Locale.ROOT)
                if (sKey !in DnDConstants.SENSE_KEYS || (sg.rangeCells <= 0 && sg.bonusCells <= 0)) {
                    null
                } else {
                    sg.copy(sense = sKey, rangeCells = maxOf(0, sg.rangeCells), bonusCells = maxOf(0, sg.bonusCells), label = sg.label.trim())
                }
            }
            val cleanDefenses = item.defenseGrants.mapNotNull { dg ->
                val kind = dg.kind.trim().lowercase(Locale.ROOT)
                val value = dg.value.trim()
                if (kind !in setOf("resistance", "immunity", "vulnerability", "condition_immunity") || value.isEmpty()) {
                    null
                } else {
                    dg.copy(kind = kind, value = value, label = dg.label.trim())
                }
            }
            val cleanSpeeds = item.speedModifiers.mapNotNull { sm ->
                val swim = sm.swimSpeedCells.coerceIn(-1, 50)
                val climb = sm.climbSpeedCells.coerceIn(-1, 50)
                val fly = sm.flySpeedCells.coerceIn(-1, 50)
                if (sm.walkBonusCells == 0 && sm.walkBonusByLevel.isEmpty() && swim == 0 && climb == 0 && fly == 0) {
                    null
                } else {
                    sm.copy(swimSpeedCells = swim, climbSpeedCells = climb, flySpeedCells = fly, label = sm.label.trim())
                }
            }
            item.copy(
                id = item.id.trim().ifBlank { slug(cleanName) },
                name = cleanName,
                type = cleanType,
                cost = item.cost.trim(),
                category = cleanCategory,
                attackType = item.attackType.takeIf { it in DnDConstants.WEAPON_TYPES } ?: "Melee",
                properties = item.properties.trim(),
                reach = item.reach.trim(),
                range = item.range.trim(),
                dice = item.dice.trim(),
                attackAbility = item.attackAbility.takeIf { it in DnDConstants.ABILITY_NAMES } ?: "Strength",
                damageAbility = item.damageAbility.takeIf { it in DnDConstants.ABILITY_NAMES } ?: "Strength",
                damageType = item.damageType.takeIf { it in validDamageTypes } ?: DnDConstants.DAMAGE_TYPE_NONE,
                armorBase = maxOf(0, item.armorBase),
                armorAbility = item.armorAbility.takeIf { it in DnDConstants.ABILITY_NAMES } ?: "Constitution",
                weight = maxOf(0, item.weight),
                quantity = maxOf(1, item.quantity),
                usesPerUnit = maxOf(1, item.usesPerUnit),
                maxCharges = maxOf(0, item.maxCharges),
                chargeRecharge = item.chargeRecharge.takeIf { it in DnDConstants.CHARGE_RECHARGE_OPTIONS } ?: "Dawn",
                chargeRechargeFormula = item.chargeRechargeFormula.trim(),
                requiresAttunement = item.requiresAttunement ||
                    item.description.contains("requires attunement", ignoreCase = true) ||
                    item.description.contains("richiede sintonia", ignoreCase = true),
                acBonus = item.acBonus.coerceIn(-10, 10),
                unarmoredAcBase = item.unarmoredAcBase.coerceIn(0, 30),
                allSavesBonus = item.allSavesBonus.coerceIn(-10, 10),
                allChecksBonus = item.allChecksBonus.coerceIn(-10, 10),
                skillBonuses = cleanSkills,
                abilityScoreMinimums = cleanAbilMins,
                abilityScoreBonuses = cleanAbilBonuses,
                senseGrants = cleanSenses,
                defenseGrants = cleanDefenses,
                speedModifiers = cleanSpeeds,
                description = item.description.trim()
            )
        }
    }

    private fun slug(name: String): String =
        name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { UUID.randomUUID().toString() }

    fun sampleTemplateJson(language: AppLanguage): String {
        val sample = if (language == AppLanguage.ITALIAN) {
            EquipmentCompendium(
                id = "custom-equipment-template",
                name = "Il mio compendio equipaggiamento",
                source = "Homebrew",
                isBuiltIn = false,
                items = listOf(
                    CompendiumEquipment(
                        id = "spada_fiammeggiante_esempio",
                        name = "Spada Fiammeggiante +1 (Esempio)",
                        type = "Weapon",
                        cost = "500 mo",
                        category = "Martial",
                        attackType = "Melee",
                        properties = "Versatile (1d10)",
                        reach = "1",
                        dice = "1d8",
                        attackAbility = "Strength",
                        damageAbility = "Strength",
                        damageType = "Slashing",
                        attackBonus = 1,
                        damageBonus = 1,
                        weight = 3,
                        description = "Costo: 500 mo\n\nUna spada lunga incantata che risplende di una fiamma blu."
                    ),
                    CompendiumEquipment(
                        id = "pozione_guarigione_maggiore_esempio",
                        name = "Pozione di Guarigione Maggiore (Esempio)",
                        type = "Consumable",
                        cost = "150 mo",
                        category = "Gear",
                        weight = 1,
                        quantity = 1,
                        usesPerUnit = 1,
                        description = "Costo: 150 mo\n\nQuando bevi questa pozione, recuperi 4d4 + 4 punti ferita."
                    )
                )
            )
        } else {
            EquipmentCompendium(
                id = "custom-equipment-template",
                name = "My Custom Equipment Compendium",
                source = "Homebrew",
                isBuiltIn = false,
                items = listOf(
                    CompendiumEquipment(
                        id = "flame_longsword_example",
                        name = "Flame Longsword +1 (Example)",
                        type = "Weapon",
                        cost = "500 gp",
                        category = "Martial",
                        attackType = "Melee",
                        properties = "Versatile (1d10)",
                        reach = "1",
                        dice = "1d8",
                        attackAbility = "Strength",
                        damageAbility = "Strength",
                        damageType = "Slashing",
                        attackBonus = 1,
                        damageBonus = 1,
                        weight = 3,
                        description = "Cost: 500 gp\n\nAn enchanted longsword wreathed in blue flame."
                    ),
                    CompendiumEquipment(
                        id = "greater_healing_potion_example",
                        name = "Potion of Greater Healing (Example)",
                        type = "Consumable",
                        cost = "150 gp",
                        category = "Gear",
                        weight = 1,
                        quantity = 1,
                        usesPerUnit = 1,
                        description = "Cost: 150 gp\n\nWhen you drink this potion, you regain 4d4 + 4 hit points."
                    )
                )
            )
        }
        return prettyJson.encodeToString(sample)
    }
}
