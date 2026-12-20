package it.dnd.scheda.domain.rules

import it.dnd.scheda.domain.model.AppLanguage
import it.dnd.scheda.domain.model.CharacterCompendium
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.CompendiumArmorFormula
import it.dnd.scheda.domain.model.CompendiumBackground
import it.dnd.scheda.domain.model.CompendiumClass
import it.dnd.scheda.domain.model.CompendiumDefenseGrant
import it.dnd.scheda.domain.model.CompendiumFeatureOption
import it.dnd.scheda.domain.model.CompendiumFeaturePool
import it.dnd.scheda.domain.model.CompendiumFeatureTemplate
import it.dnd.scheda.domain.model.CompendiumInitiativeBonus
import it.dnd.scheda.domain.model.CompendiumRace
import it.dnd.scheda.domain.model.CompendiumSaveModifier
import it.dnd.scheda.domain.model.CompendiumSenseGrant
import it.dnd.scheda.domain.model.CompendiumSpeedModifier
import it.dnd.scheda.domain.model.CompendiumSpell
import it.dnd.scheda.domain.model.CompendiumSubclass
import it.dnd.scheda.domain.model.CompendiumSubclassSpellGrant
import it.dnd.scheda.domain.model.CompendiumSubclassVariant
import it.dnd.scheda.domain.model.EquipmentCompendium
import it.dnd.scheda.domain.model.EquipmentItem
import it.dnd.scheda.domain.model.FeatureItem
import it.dnd.scheda.domain.model.HitDieEntry
import it.dnd.scheda.domain.model.SpellCompendium
import it.dnd.scheda.domain.model.SpellItem
import it.dnd.scheda.domain.model.ToolProficiency
import java.util.Locale
import java.util.UUID

data class SpeedBreakdownEntry(
    val source: String,
    val walkDeltaCells: Int = 0,
    val baseWalkCells: Int = 0,
    val swimCells: Int = 0,
    val climbCells: Int = 0,
    val flyCells: Int = 0,
    val blockedByRestriction: String = "" // "" if active, else "unarmored" / "no_heavy" / "no_medium_heavy"
)

data class EffectiveSpeeds(
    val walkCells: Int,
    val swimCells: Int,
    val climbCells: Int,
    val flyCells: Int,
    val autoWalkCells: Int,
    val autoSwimCells: Int,
    val autoClimbCells: Int,
    val autoFlyCells: Int,
    val hasCompendiumRace: Boolean,
    val isAutoCalculated: Boolean,
    val exhaustionHalved: Boolean = false,
    val exhaustionZeroed: Boolean = false,
    val armorStrengthPenaltyCells: Int = 0,
    val breakdown: List<SpeedBreakdownEntry> = emptyList()
)

data class EffectiveInitiative(
    val total: Int,
    val autoBonus: Int,
    val breakdown: List<Pair<String, Int>> = emptyList()
)

data class EffectiveSenseEntry(
    val senseKey: String,
    val rangeCells: Int,
    val sources: List<String> = emptyList(),
    val isManual: Boolean = false
)

data class EffectiveDefenseEntry(
    val value: String,
    val sources: List<String> = emptyList(),
    val isManual: Boolean = false
)

data class EffectiveCharacterStatus(
    val senses: List<EffectiveSenseEntry> = emptyList(),
    val resistances: List<EffectiveDefenseEntry> = emptyList(),
    val immunities: List<EffectiveDefenseEntry> = emptyList(),
    val vulnerabilities: List<EffectiveDefenseEntry> = emptyList(),
    val conditionImmunities: List<EffectiveDefenseEntry> = emptyList()
) {
    val totalDefenseCount: Int
        get() = resistances.size + immunities.size + vulnerabilities.size + conditionImmunities.size
}

data class ArmorClassSourceEntry(
    val source: String,
    val formulaText: String = "",
    val value: Int = 0,
    val flatBonus: Int = 0,
    val blockedReason: String = "" // "" if active, "armor" or "shield"
)

data class EffectiveArmorClass(
    val baseAc: Int,
    val totalAc: Int,
    val activeFormulaLabel: String = "",
    val usesNaturalOrUnarmored: Boolean = false,
    val breakdown: List<ArmorClassSourceEntry> = emptyList()
)

data class EffectiveSaveModifiers(
    val grantAllProficiencies: Boolean = false,
    val allSavesBonus: Int = 0,
    val sources: List<String> = emptyList()
)

data class MergedCharacterCatalog(
    val races: List<CompendiumRace> = emptyList(),
    val backgrounds: List<CompendiumBackground> = emptyList(),
    val classes: List<CompendiumClass> = emptyList()
) {
    fun findRaceByName(name: String): CompendiumRace? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        return races.firstOrNull { it.name.equals(clean, ignoreCase = true) || it.id.equals(clean, ignoreCase = true) }
    }

    fun findBackgroundByName(name: String): CompendiumBackground? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        return backgrounds.firstOrNull { it.name.equals(clean, ignoreCase = true) || it.id.equals(clean, ignoreCase = true) }
    }

    fun findClassByName(name: String): CompendiumClass? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        return classes.firstOrNull { it.name.equals(clean, ignoreCase = true) || it.id.equals(clean, ignoreCase = true) }
    }

    fun findSubclass(compClass: CompendiumClass?, subclassName: String): CompendiumSubclass? {
        if (compClass == null) return null
        val clean = subclassName.trim()
        if (clean.isEmpty()) return null
        return compClass.subclasses.firstOrNull {
            it.name.equals(clean, ignoreCase = true) || it.id.equals(clean, ignoreCase = true)
        }
    }

    fun findSubclassVariant(compSub: CompendiumSubclass?, variantName: String): CompendiumSubclassVariant? {
        if (compSub == null) return null
        val clean = variantName.trim()
        if (clean.isEmpty()) return null
        return compSub.variants.firstOrNull {
            it.name.equals(clean, ignoreCase = true) || it.id.equals(clean, ignoreCase = true)
        }
    }
}

object CharacterCompendiumSync {
    private val STANDARD_SUBCLASS_FEATURE_LEVELS: Map<String, List<Int>> = mapOf(
        "artificer" to listOf(3, 5, 9, 15),
        "barbarian" to listOf(3, 6, 10, 14),
        "bard" to listOf(3, 6, 14),
        "cleric" to listOf(1, 2, 6, 8, 17),
        "druid" to listOf(2, 6, 10, 14),
        "fighter" to listOf(3, 7, 10, 15, 18),
        "monk" to listOf(3, 6, 11, 17),
        "paladin" to listOf(3, 7, 15, 20),
        "ranger" to listOf(3, 7, 11, 15),
        "rogue" to listOf(3, 9, 13, 17),
        "sorcerer" to listOf(1, 6, 14, 18),
        "warlock" to listOf(1, 6, 10, 14),
        "wizard" to listOf(2, 6, 10, 14)
    )

    fun defaultCastingAbilityFor(compClass: CompendiumClass, subclassName: String = ""): String {
        if (compClass.isSpellcaster && compClass.castingAbility in DnDConstants.ABILITY_KEYS) {
            return compClass.castingAbility
        }
        if (SpellcastingProgression.isThirdCasterSubclass(subclassName)) return "int"
        return ""
    }

    fun defaultIsSpellcasterFor(compClass: CompendiumClass, subclassName: String = ""): Boolean =
        compClass.isSpellcaster || SpellcastingProgression.isThirdCasterSubclass(subclassName)

    fun defaultIsPreparedCasterFor(compClass: CompendiumClass, subclassName: String = ""): Boolean =
        if (SpellcastingProgression.isThirdCasterSubclass(subclassName)) false else compClass.isPreparedCaster

    fun defaultIsHalfCasterFor(compClass: CompendiumClass, subclassName: String = ""): Boolean =
        if (SpellcastingProgression.isThirdCasterSubclass(subclassName)) false else compClass.isHalfCaster

    fun remapClassAbility(rawAbilityKey: String, compClass: CompendiumClass, entry: HitDieEntry): String {
        if (entry.isCustomClass || !entry.isSpellcaster) return rawAbilityKey
        val orig = defaultCastingAbilityFor(compClass, entry.subclassName)
        val eff = entry.castingAbility.trim().lowercase(Locale.ROOT)
        return if (orig in DnDConstants.ABILITY_KEYS && eff in DnDConstants.ABILITY_KEYS && rawAbilityKey.trim().equals(orig, ignoreCase = true)) {
            eff
        } else {
            rawAbilityKey
        }
    }

    fun subclassFeatureLevelsFor(compClass: CompendiumClass): List<Int> {
        if (compClass.subclassFeatureLevels.isNotEmpty()) {
            return compClass.subclassFeatureLevels.map { it.coerceIn(1, 20) }.distinct().sorted()
        }
        val cid = SpellcastingProgression.canonicalClassId(compClass.id.ifBlank { compClass.name })
        return STANDARD_SUBCLASS_FEATURE_LEVELS[cid] ?: listOf(compClass.subclassLevel.coerceIn(1, 20))
    }

    fun effectiveSubclassFeatureCount(
        compClass: CompendiumClass?,
        compSub: CompendiumSubclass?,
        classLevel: Int
    ): Int {
        if (compClass == null || compSub == null) return 0
        val lvl = classLevel.coerceIn(1, 20)
        return if (compSub.features.isNotEmpty()) {
            compSub.features.count { it.minLevel <= lvl }
        } else {
            subclassFeatureLevelsFor(compClass).count { it <= lvl }
        }
    }

    fun subclassPlaceholderName(subclassName: String, level: Int, language: AppLanguage): String =
        if (language == AppLanguage.ITALIAN) {
            "Abilità $subclassName di livello $level"
        } else {
            "Level $level $subclassName Feature"
        }

    fun subclassPlaceholderDescription(subclassName: String, level: Int, language: AppLanguage): String =
        if (language == AppLanguage.ITALIAN) {
            "Segnaposto per l'abilità di livello $level della sottoclasse $subclassName. Modifica questa capacità per inserire la descrizione completa dal manuale."
        } else {
            "Placeholder for the level $level $subclassName subclass feature. Edit this feature to add full details from your sourcebook."
        }

    fun mergeCatalog(compendiums: List<CharacterCompendium>): MergedCharacterCatalog {
        val racesByKey = linkedMapOf<String, CompendiumRace>()
        val backgroundsByKey = linkedMapOf<String, CompendiumBackground>()
        val classesByKey = linkedMapOf<String, CompendiumClass>()

        compendiums.forEach { comp ->
            comp.races.forEach { race ->
                val key = race.id.ifBlank { race.name }.lowercase(Locale.ROOT)
                val prev = racesByKey[key]
                racesByKey[key] = if (prev == null) {
                    race
                } else {
                    race.copy(
                        senses = if (race.senses.isNotEmpty()) race.senses else prev.senses,
                        defenses = if (race.defenses.isNotEmpty()) race.defenses else prev.defenses,
                        armorFormulas = if (race.armorFormulas.isNotEmpty()) race.armorFormulas else prev.armorFormulas,
                        powerfulBuild = race.powerfulBuild || prev.powerfulBuild
                    )
                }
            }
            comp.backgrounds.forEach { bg ->
                val key = bg.id.ifBlank { bg.name }.lowercase(Locale.ROOT)
                val prev = backgroundsByKey[key]
                backgroundsByKey[key] = if (prev == null) {
                    bg
                } else {
                    bg.copy(
                        skillProficiencies = if (bg.skillProficiencies.isNotEmpty()) bg.skillProficiencies else prev.skillProficiencies,
                        toolProficiencies = if (bg.toolProficiencies.isNotEmpty()) bg.toolProficiencies else prev.toolProficiencies,
                        startingEquipment = if (bg.startingEquipment.isNotEmpty()) bg.startingEquipment else prev.startingEquipment
                    )
                }
            }
            comp.classes.forEach { cls ->
                val existingEntry = classesByKey.entries.firstOrNull { (_, existing) ->
                    existing.id.equals(cls.id, ignoreCase = true) ||
                        existing.name.equals(cls.name, ignoreCase = true)
                }
                if (existingEntry == null) {
                    val key = cls.id.ifBlank { cls.name }.lowercase(Locale.ROOT)
                    classesByKey[key] = cls
                } else {
                    // Merge custom subclasses & extra features into existing base class
                    val existing = existingEntry.value
                    val mergedSubclasses = linkedMapOf<String, CompendiumSubclass>()
                    existing.subclasses.forEach { s ->
                        mergedSubclasses[s.id.ifBlank { s.name }.lowercase(Locale.ROOT)] = s
                    }
                    cls.subclasses.forEach { s ->
                        val skey = s.id.ifBlank { s.name }.lowercase(Locale.ROOT)
                        val prevSub = mergedSubclasses[skey]
                        if (prevSub == null) {
                            mergedSubclasses[skey] = s
                        } else {
                            // Never overwrite a subclass that already has detailed features with an empty stub,
                            // while always merging featurePools (e.g. Champion Additional Fighting Style).
                            val keptFeatures = if (s.features.isNotEmpty() || prevSub.features.isEmpty()) {
                                s.features
                            } else {
                                prevSub.features
                            }
                            mergedSubclasses[skey] = prevSub.copy(
                                name = s.name.ifBlank { prevSub.name },
                                features = keptFeatures,
                                featurePools = mergePools(prevSub.featurePools, s.featurePools),
                                alwaysPreparedSpells = if (s.alwaysPreparedSpells.isNotEmpty()) {
                                    s.alwaysPreparedSpells
                                } else {
                                    prevSub.alwaysPreparedSpells
                                },
                                expandedSpellList = (prevSub.expandedSpellList + s.expandedSpellList)
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                    .distinctBy { it.lowercase(Locale.ROOT) },
                                expandedSpellClasses = (prevSub.expandedSpellClasses + s.expandedSpellClasses)
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                    .distinctBy { it.lowercase(Locale.ROOT) },
                                speedModifiers = if (s.speedModifiers.isNotEmpty()) {
                                    s.speedModifiers
                                } else {
                                    prevSub.speedModifiers
                                },
                                variantLabel = s.variantLabel.ifBlank { prevSub.variantLabel },
                                variantLevel = if (s.variants.isNotEmpty()) s.variantLevel else prevSub.variantLevel,
                                variants = mergeSubclassVariants(prevSub.variants, s.variants),
                                initiativeBonuses = if (s.initiativeBonuses.isNotEmpty()) {
                                    s.initiativeBonuses
                                } else {
                                    prevSub.initiativeBonuses
                                },
                                saveModifiers = if (s.saveModifiers.isNotEmpty()) {
                                    s.saveModifiers
                                } else {
                                    prevSub.saveModifiers
                                },
                                senses = if (s.senses.isNotEmpty()) s.senses else prevSub.senses,
                                defenses = if (s.defenses.isNotEmpty()) s.defenses else prevSub.defenses,
                                armorFormulas = if (s.armorFormulas.isNotEmpty()) s.armorFormulas else prevSub.armorFormulas,
                                bonusProficiencies = if (s.bonusProficiencies.isNotEmpty()) {
                                    s.bonusProficiencies
                                } else {
                                    prevSub.bonusProficiencies
                                }
                            )
                        }
                    }
                    val mergedSubLevels = if (existing.subclassFeatureLevels.isNotEmpty()) {
                        existing.subclassFeatureLevels
                    } else {
                        cls.subclassFeatureLevels
                    }
                    val mergedFeatures = if (cls.features.isNotEmpty() && existing.features.isEmpty()) {
                        cls.features
                    } else if (cls.features.isNotEmpty()) {
                        val byName = linkedMapOf<String, it.dnd.scheda.domain.model.CompendiumFeatureTemplate>()
                        existing.features.forEach { byName[it.name.lowercase(Locale.ROOT)] = it }
                        cls.features.forEach { byName[it.name.lowercase(Locale.ROOT)] = it }
                        byName.values.toList()
                    } else {
                        existing.features
                    }
                    classesByKey[existingEntry.key] = existing.copy(
                        savingThrows = if (cls.savingThrows.isNotEmpty()) cls.savingThrows else existing.savingThrows,
                        armorProficiencies = if (cls.armorProficiencies.isNotEmpty()) cls.armorProficiencies else existing.armorProficiencies,
                        weaponProficiencies = if (cls.weaponProficiencies.isNotEmpty()) cls.weaponProficiencies else existing.weaponProficiencies,
                        specificWeaponProficiencies = if (cls.specificWeaponProficiencies.isNotEmpty()) {
                            cls.specificWeaponProficiencies
                        } else {
                            existing.specificWeaponProficiencies
                        },
                        toolProficiencies = if (cls.toolProficiencies.isNotEmpty()) cls.toolProficiencies else existing.toolProficiencies,
                        startingEquipment = if (cls.startingEquipment.isNotEmpty()) cls.startingEquipment else existing.startingEquipment,
                        subclassFeatureLevels = mergedSubLevels,
                        features = mergedFeatures,
                        subclasses = mergedSubclasses.values.toList(),
                        featurePools = mergePools(existing.featurePools, cls.featurePools),
                        speedModifiers = if (cls.speedModifiers.isNotEmpty()) {
                            cls.speedModifiers
                        } else {
                            existing.speedModifiers
                        },
                        initiativeBonuses = if (cls.initiativeBonuses.isNotEmpty()) {
                            cls.initiativeBonuses
                        } else {
                            existing.initiativeBonuses
                        },
                        saveModifiers = if (cls.saveModifiers.isNotEmpty()) {
                            cls.saveModifiers
                        } else {
                            existing.saveModifiers
                        },
                        senses = if (cls.senses.isNotEmpty()) cls.senses else existing.senses,
                        defenses = if (cls.defenses.isNotEmpty()) cls.defenses else existing.defenses,
                        armorFormulas = if (cls.armorFormulas.isNotEmpty()) cls.armorFormulas else existing.armorFormulas
                    )
                }
            }
        }

        return MergedCharacterCatalog(
            races = racesByKey.values.toList(),
            backgrounds = backgroundsByKey.values.toList(),
            classes = classesByKey.values.toList()
        )
    }

    /**
     * Synchronizes compendium-sourced features (race traits, background features, class & subclass
     * features up to each class's current level) without touching manually created features or
     * resetting usage counters on already-present compendium features.
     */
    fun syncFeatures(
        existingFeatures: List<FeatureItem>,
        raceName: String,
        backgroundName: String,
        classEntries: List<HitDieEntry>,
        catalog: MergedCharacterCatalog,
        language: AppLanguage = AppLanguage.ENGLISH
    ): List<FeatureItem> {
        val desired = mutableListOf<FeatureItem>()

        val totalLevel = classEntries.sumOf { it.count.coerceAtLeast(1) }.coerceAtLeast(1)

        catalog.findRaceByName(raceName)?.let { race ->
            race.traits
                .filter { it.minLevel <= totalLevel }
                .forEach { trait ->
                    val tag = "race:${race.id}:${featureKey(trait)}"
                    desired.add(
                        trait.toFeatureItem(
                            category = "Racial Trait",
                            sourceTag = tag
                        )
                    )
                }
        }

        catalog.findBackgroundByName(backgroundName)?.let { bg ->
            bg.features.forEach { feat ->
                val tag = "bg:${bg.id}:${featureKey(feat)}"
                desired.add(
                    feat.toFeatureItem(
                        category = "Misc",
                        sourceTag = tag
                    )
                )
            }
        }

        classEntries.forEach { entry ->
            if (entry.isCustomClass) return@forEach
            val level = entry.count.coerceIn(1, 20)
            val compClass = catalog.findClassByName(entry.className)
            if (compClass != null) {
                compClass.features
                    .filter { it.minLevel <= level }
                    .forEach { feat ->
                        val tag = "cls:${entry.id}:${compClass.id}:${featureKey(feat)}"
                        val baseItem = feat.toFeatureItem(
                            category = "Class Feature",
                            classId = entry.id,
                            sourceTag = tag
                        )
                        desired.add(baseItem.copy(useScaling = remapClassAbility(baseItem.useScaling, compClass, entry)))
                    }
                val compSub = catalog.findSubclass(compClass, entry.subclassName)
                if (compSub != null) {
                    if (compSub.features.isNotEmpty()) {
                        compSub.features
                            .filter { it.minLevel <= level }
                            .forEach { feat ->
                                val tag = "sub:${entry.id}:${compSub.id}:${featureKey(feat)}"
                                val baseItem = feat.toFeatureItem(
                                    category = "Class Feature",
                                    classId = entry.id,
                                    sourceTag = tag
                                )
                                desired.add(baseItem.copy(useScaling = remapClassAbility(baseItem.useScaling, compClass, entry)))
                            }
                    } else {
                        subclassFeatureLevelsFor(compClass)
                            .filter { it <= level }
                            .forEach { subLvl ->
                                val tag = "sub_ph:${entry.id}:${compSub.id}:$subLvl"
                                desired.add(
                                    FeatureItem(
                                        id = UUID.randomUUID().toString(),
                                        name = subclassPlaceholderName(compSub.name, subLvl, language),
                                        category = "Class Feature",
                                        description = subclassPlaceholderDescription(compSub.name, subLvl, language),
                                        isPassive = true,
                                        unlimitedUses = true,
                                        baseUses = 0,
                                        useScaling = "none",
                                        recharge = "Never",
                                        classId = entry.id,
                                        sourceTag = tag
                                    )
                                )
                            }
                    }
                    val compVariant = catalog.findSubclassVariant(compSub, entry.subclassVariant)
                    if (compVariant != null && level >= compSub.variantLevel) {
                        compVariant.features
                            .filter { it.minLevel <= level }
                            .forEach { feat ->
                                val tag = "subvar:${entry.id}:${compSub.id}:${compVariant.id}:${featureKey(feat)}"
                                val baseItem = feat.toFeatureItem(
                                    category = "Class Feature",
                                    classId = entry.id,
                                    sourceTag = tag
                                )
                                desired.add(baseItem.copy(useScaling = remapClassAbility(baseItem.useScaling, compClass, entry)))
                            }
                    }
                }
            }
        }

        val validPoolKeys = mutableSetOf<Pair<String, String>>()
        val optScalingByTag = mutableMapOf<String, String>()
        classEntries.forEach { entry ->
            if (entry.isCustomClass) return@forEach
            val level = entry.count.coerceIn(1, 20)
            val compClass = catalog.findClassByName(entry.className)
            if (compClass != null) {
                val compSub = catalog.findSubclass(compClass, entry.subclassName)
                val allPools = compClass.featurePools + compSub?.featurePools.orEmpty()
                allPools
                    .filter { it.maxChoicesForLevel(level) > 0 }
                    .forEach { pool ->
                        val poolIdLow = pool.id.lowercase(Locale.ROOT)
                        validPoolKeys.add(entry.id to poolIdLow)
                        pool.options.forEach { opt ->
                            val optTag = "opt:${entry.id}:$poolIdLow:${opt.id.lowercase(Locale.ROOT)}".lowercase(Locale.ROOT)
                            optScalingByTag[optTag] = remapClassAbility(opt.useScaling, compClass, entry)
                        }
                    }
            }
        }

        val desiredByTag = desired.associateBy { it.sourceTag }
        val desiredTags = desiredByTag.keys

        // Keep all manual features (blank sourceTag), still-valid auto-generated features,
        // and user-chosen pool options (opt:<entryId>:<poolId>:<optId>) whose pool is still active.
        // Backfill newly added threshold/level_x5 scaling rules and ability remaps onto unedited compendium features.
        val kept = existingFeatures.filter { feat ->
            val tag = feat.sourceTag.trim()
            if (tag.isBlank() || tag in desiredTags) {
                true
            } else if (tag.startsWith("opt:")) {
                val parts = tag.split(':')
                parts.size >= 4 && (parts[1] to parts[2].lowercase(Locale.ROOT)) in validPoolKeys
            } else {
                false
            }
        }.map { feat ->
            val target = desiredByTag[feat.sourceTag]
            if (target != null && !feat.customText) {
                val needsThresholdBackfill = target.usesByLevel.isNotEmpty() && feat.usesByLevel.isEmpty()
                val needsRechargeBackfill = target.rechargeByLevel.isNotEmpty() && feat.rechargeByLevel.isEmpty()
                val needsMultiplierBackfill = target.useScaling == "level_x5" && feat.useScaling == "none"
                val needsProfBackfill = target.useScaling in setOf("proficiency", "proficiency_x2") &&
                    feat.useScaling != target.useScaling
                val needsDailyUseBackfill = feat.isPassive && !target.isPassive && !target.unlimitedUses && target.baseUses > 0
                val needsValueBackfill = target.valueByLevel.isNotEmpty() && feat.valueByLevel != target.valueByLevel
                val needsAbilityRemap = target.useScaling in DnDConstants.ABILITY_KEYS &&
                    feat.useScaling in DnDConstants.ABILITY_KEYS &&
                    feat.useScaling != target.useScaling
                if (
                    needsThresholdBackfill ||
                    needsRechargeBackfill ||
                    needsMultiplierBackfill ||
                    needsProfBackfill ||
                    needsDailyUseBackfill ||
                    needsValueBackfill ||
                    needsAbilityRemap
                ) {
                    feat.copy(
                        isPassive = if (needsProfBackfill || needsDailyUseBackfill) target.isPassive else feat.isPassive,
                        unlimitedUses = if (needsProfBackfill || needsDailyUseBackfill) target.unlimitedUses else feat.unlimitedUses,
                        useScaling = if (needsThresholdBackfill || needsMultiplierBackfill || needsProfBackfill || needsDailyUseBackfill || needsAbilityRemap) {
                            target.useScaling
                        } else {
                            feat.useScaling
                        },
                        baseUses = if (needsMultiplierBackfill || needsProfBackfill || needsDailyUseBackfill) target.baseUses else feat.baseUses,
                        usesByLevel = when {
                            needsProfBackfill -> target.usesByLevel
                            needsThresholdBackfill -> target.usesByLevel
                            else -> feat.usesByLevel
                        },
                        recharge = if (needsProfBackfill || needsDailyUseBackfill) target.recharge else feat.recharge,
                        rechargeByLevel = if (needsRechargeBackfill) target.rechargeByLevel else feat.rechargeByLevel,
                        valueByLevel = if (needsValueBackfill) target.valueByLevel else feat.valueByLevel
                    )
                } else {
                    feat
                }
            } else if (feat.sourceTag.trim().startsWith("opt:") && !feat.customText) {
                val mappedOptScaling = optScalingByTag[feat.sourceTag.trim().lowercase(Locale.ROOT)]
                if (mappedOptScaling != null && mappedOptScaling in DnDConstants.ABILITY_KEYS &&
                    feat.useScaling in DnDConstants.ABILITY_KEYS && feat.useScaling != mappedOptScaling
                ) {
                    feat.copy(useScaling = mappedOptScaling)
                } else {
                    feat
                }
            } else {
                feat
            }
        }.toMutableList()

        val keptTags = kept.mapNotNull { it.sourceTag.takeIf(String::isNotBlank) }.toSet()
        val keptSignatures = kept.map {
            Triple(it.category, it.classId, it.name.trim().lowercase(Locale.ROOT))
        }.toSet()

        desired.forEach { candidate ->
            val sig = Triple(candidate.category, candidate.classId, candidate.name.trim().lowercase(Locale.ROOT))
            if (candidate.sourceTag !in keptTags && sig !in keptSignatures) {
                kept.add(candidate)
            }
        }

        return kept
    }

    /**
     * Localizes compendium-sourced profile fields (race, background, class & subclass names)
     * and compendium-sourced features (name, description, and canonical sourceTag) into the
     * merged catalog built from [targetCompendiums] (built-in + custom compendiums in target language).
     * Manually created entries (blank sourceTag) and manually edited entries (customText) are left untouched.
     */
    fun localizeSheet(
        sheet: CharacterSheet,
        targetCompendiums: List<CharacterCompendium>,
        referenceCompendiums: List<CharacterCompendium>,
        targetLanguage: AppLanguage = AppLanguage.ENGLISH
    ): CharacterSheet {
        if (targetCompendiums.isEmpty()) return sheet
        val targetCatalog = mergeCatalog(targetCompendiums)
        val targetRacesById = targetCatalog.races.associateBy { it.id.lowercase(Locale.ROOT) }
        val targetBgsById = targetCatalog.backgrounds.associateBy { it.id.lowercase(Locale.ROOT) }
        val targetClassesById = targetCatalog.classes.associateBy { it.id.lowercase(Locale.ROOT) }

        val targetFeatures = mutableMapOf<Triple<String, String, String>, CompendiumFeatureTemplate>()
        val targetPoolOptions = mutableMapOf<Pair<String, String>, CompendiumFeatureOption>()
        targetCatalog.races.forEach { r ->
            val rid = r.id.lowercase(Locale.ROOT)
            r.traits.forEach { t -> targetFeatures[Triple("race", rid, featureKey(t))] = t }
        }
        targetCatalog.backgrounds.forEach { bg ->
            val bid = bg.id.lowercase(Locale.ROOT)
            bg.features.forEach { f -> targetFeatures[Triple("bg", bid, featureKey(f))] = f }
        }
        targetCatalog.classes.forEach { cls ->
            val cid = cls.id.lowercase(Locale.ROOT)
            cls.features.forEach { f -> targetFeatures[Triple("cls", cid, featureKey(f))] = f }
            cls.featurePools.forEach { pool ->
                val pid = pool.id.lowercase(Locale.ROOT)
                pool.options.forEach { opt ->
                    targetPoolOptions[pid to opt.id.lowercase(Locale.ROOT)] = opt
                }
            }
            cls.subclasses.forEach { sub ->
                val sid = sub.id.lowercase(Locale.ROOT)
                sub.features.forEach { f -> targetFeatures[Triple("sub", sid, featureKey(f))] = f }
                sub.variants.forEach { v ->
                    val vid = v.id.lowercase(Locale.ROOT)
                    v.features.forEach { f ->
                        targetFeatures[Triple("subvar", "$sid:$vid", featureKey(f))] = f
                    }
                }
                sub.featurePools.forEach { pool ->
                    val pid = pool.id.lowercase(Locale.ROOT)
                    pool.options.forEach { opt ->
                        targetPoolOptions[pid to opt.id.lowercase(Locale.ROOT)] = opt
                    }
                }
            }
        }

        // Cross-language lookup tables so legacy localized tags and localized profile names resolve cleanly.
        val raceNameToId = mutableMapOf<String, String>()
        val bgNameToId = mutableMapOf<String, String>()
        val classNameToId = mutableMapOf<String, String>()
        val subclassNameToId = mutableMapOf<Pair<String, String>, String>()
        val legacyTagKeyToCanonical = mutableMapOf<Triple<String, String, String>, String>()

        referenceCompendiums.forEach { ref ->
            ref.races.forEach { r ->
                val rid = r.id.lowercase(Locale.ROOT)
                raceNameToId[r.name.trim().lowercase(Locale.ROOT)] = rid
                raceNameToId[rid] = rid
                r.traits.forEach { t ->
                    val canonical = featureKey(t)
                    legacyTagKeyToCanonical[Triple("race", rid, canonical)] = canonical
                    legacyTagKeyToCanonical[Triple("race", rid, slug(t.name))] = canonical
                }
            }
            ref.backgrounds.forEach { bg ->
                val bid = bg.id.lowercase(Locale.ROOT)
                bgNameToId[bg.name.trim().lowercase(Locale.ROOT)] = bid
                bgNameToId[bid] = bid
                bg.features.forEach { f ->
                    val canonical = featureKey(f)
                    legacyTagKeyToCanonical[Triple("bg", bid, canonical)] = canonical
                    legacyTagKeyToCanonical[Triple("bg", bid, slug(f.name))] = canonical
                }
            }
            ref.classes.forEach { cls ->
                val cid = cls.id.lowercase(Locale.ROOT)
                classNameToId[cls.name.trim().lowercase(Locale.ROOT)] = cid
                classNameToId[cid] = cid
                cls.features.forEach { f ->
                    val canonical = featureKey(f)
                    legacyTagKeyToCanonical[Triple("cls", cid, canonical)] = canonical
                    legacyTagKeyToCanonical[Triple("cls", cid, slug(f.name))] = canonical
                }
                cls.subclasses.forEach { sub ->
                    val sid = sub.id.lowercase(Locale.ROOT)
                    subclassNameToId[cid to sub.name.trim().lowercase(Locale.ROOT)] = sid
                    subclassNameToId[cid to sid] = sid
                    sub.features.forEach { f ->
                        val canonical = featureKey(f)
                        legacyTagKeyToCanonical[Triple("sub", sid, canonical)] = canonical
                        legacyTagKeyToCanonical[Triple("sub", sid, slug(f.name))] = canonical
                    }
                    sub.variants.forEach { v ->
                        val vid = v.id.lowercase(Locale.ROOT)
                        legacyTagKeyToCanonical[Triple("subvar_name", "$cid:$sid", v.name.trim().lowercase(Locale.ROOT))] = vid
                        legacyTagKeyToCanonical[Triple("subvar_name", "$cid:$sid", vid)] = vid
                        v.features.forEach { f ->
                            val canonical = featureKey(f)
                            legacyTagKeyToCanonical[Triple("subvar", "$sid:$vid", canonical)] = canonical
                            legacyTagKeyToCanonical[Triple("subvar", "$sid:$vid", slug(f.name))] = canonical
                        }
                    }
                }
            }
        }

        val localizedRace = raceNameToId[sheet.race.trim().lowercase(Locale.ROOT)]
            ?.let { targetRacesById[it]?.name }
            ?: sheet.race

        val localizedBg = bgNameToId[sheet.background.trim().lowercase(Locale.ROOT)]
            ?.let { targetBgsById[it]?.name }
            ?: sheet.background

        val localizedHitDice = sheet.hitDice.map { entry ->
            if (entry.isCustomClass) return@map entry
            val clsId = classNameToId[entry.className.trim().lowercase(Locale.ROOT)]
            val targetCls = clsId?.let { targetClassesById[it] }
            val nextClassName = targetCls?.name ?: entry.className
            val subId = if (clsId != null && targetCls != null && entry.subclassName.isNotBlank()) {
                subclassNameToId[clsId to entry.subclassName.trim().lowercase(Locale.ROOT)]
            } else {
                null
            }
            val targetSub = subId?.let { id -> targetCls?.subclasses?.firstOrNull { it.id.equals(id, ignoreCase = true) } }
            val nextSubName = targetSub?.name ?: entry.subclassName
            val nextVariantName = if (clsId != null && subId != null && targetSub != null && entry.subclassVariant.isNotBlank()) {
                val vid = legacyTagKeyToCanonical[Triple("subvar_name", "$clsId:$subId", entry.subclassVariant.trim().lowercase(Locale.ROOT))]
                vid?.let { id -> targetSub.variants.firstOrNull { it.id.equals(id, ignoreCase = true) }?.name }
                    ?: entry.subclassVariant
            } else {
                entry.subclassVariant
            }
            if (nextClassName != entry.className || nextSubName != entry.subclassName || nextVariantName != entry.subclassVariant) {
                entry.copy(className = nextClassName, subclassName = nextSubName, subclassVariant = nextVariantName)
            } else {
                entry
            }
        }

        val localizedFeatures = sheet.features.map { feat ->
            val tag = feat.sourceTag.trim()
            if (tag.isEmpty() || feat.customText) return@map feat
            val parts = tag.split(':')
            when (parts.firstOrNull()) {
                "race", "bg" -> {
                    if (parts.size < 3) return@map feat
                    val kind = parts[0]
                    val ownerId = parts[1].lowercase(Locale.ROOT)
                    val rawKey = parts.drop(2).joinToString(":").lowercase(Locale.ROOT)
                    val canonicalKey = legacyTagKeyToCanonical[Triple(kind, ownerId, rawKey)] ?: rawKey
                    val target = targetFeatures[Triple(kind, ownerId, canonicalKey)] ?: return@map feat
                    val newTag = "$kind:$ownerId:$canonicalKey"
                    val newName = target.name.trim()
                    val newDesc = target.description.trim()
                    val needsProfBackfill = target.useScaling in setOf("proficiency", "proficiency_x2") &&
                        feat.useScaling != target.useScaling
                    val needsValueBackfill = target.valueByLevel.isNotEmpty() && feat.valueByLevel != target.valueByLevel
                    if (feat.name != newName || feat.description != newDesc || feat.sourceTag != newTag || needsProfBackfill || needsValueBackfill) {
                        feat.copy(
                            name = newName,
                            description = newDesc,
                            sourceTag = newTag,
                            isPassive = if (needsProfBackfill) target.isPassive else feat.isPassive,
                            unlimitedUses = if (needsProfBackfill) target.unlimitedUses else feat.unlimitedUses,
                            useScaling = if (needsProfBackfill) target.useScaling else feat.useScaling,
                            baseUses = if (needsProfBackfill) target.baseUses else feat.baseUses,
                            usesByLevel = if (needsProfBackfill) target.usesByLevel else feat.usesByLevel,
                            recharge = if (needsProfBackfill) target.recharge else feat.recharge,
                            valueByLevel = if (needsValueBackfill) target.valueByLevel else feat.valueByLevel
                        )
                    } else {
                        feat
                    }
                }
                "cls", "sub" -> {
                    if (parts.size < 4) return@map feat
                    val kind = parts[0]
                    val entryId = parts[1]
                    val ownerId = parts[2].lowercase(Locale.ROOT)
                    val rawKey = parts.drop(3).joinToString(":").lowercase(Locale.ROOT)
                    val canonicalKey = legacyTagKeyToCanonical[Triple(kind, ownerId, rawKey)] ?: rawKey
                    val target = targetFeatures[Triple(kind, ownerId, canonicalKey)] ?: return@map feat
                    val newTag = "$kind:$entryId:$ownerId:$canonicalKey"
                    val newName = target.name.trim()
                    val newDesc = target.description.trim()
                    val needsThresholdBackfill = target.usesByLevel.isNotEmpty() && feat.usesByLevel.isEmpty()
                    val needsRechargeBackfill = target.rechargeByLevel.isNotEmpty() && feat.rechargeByLevel.isEmpty()
                    val needsMultiplierBackfill = target.useScaling == "level_x5" && feat.useScaling == "none"
                    val needsProfBackfill = target.useScaling in setOf("proficiency", "proficiency_x2") &&
                        feat.useScaling != target.useScaling
                    val needsValueBackfill = target.valueByLevel.isNotEmpty() && feat.valueByLevel != target.valueByLevel
                    if (
                        feat.name != newName ||
                        feat.description != newDesc ||
                        feat.sourceTag != newTag ||
                        needsThresholdBackfill ||
                        needsRechargeBackfill ||
                        needsMultiplierBackfill ||
                        needsProfBackfill ||
                        needsValueBackfill
                    ) {
                        feat.copy(
                            name = newName,
                            description = newDesc,
                            sourceTag = newTag,
                            isPassive = if (needsProfBackfill) target.isPassive else feat.isPassive,
                            unlimitedUses = if (needsProfBackfill) target.unlimitedUses else feat.unlimitedUses,
                            useScaling = if (needsThresholdBackfill || needsMultiplierBackfill || needsProfBackfill) target.useScaling else feat.useScaling,
                            baseUses = if (needsMultiplierBackfill || needsProfBackfill) target.baseUses else feat.baseUses,
                            usesByLevel = if (needsThresholdBackfill || needsProfBackfill) target.usesByLevel else feat.usesByLevel,
                            recharge = if (needsProfBackfill) target.recharge else feat.recharge,
                            rechargeByLevel = if (needsRechargeBackfill) target.rechargeByLevel else feat.rechargeByLevel,
                            valueByLevel = if (needsValueBackfill) target.valueByLevel else feat.valueByLevel
                        )
                    } else {
                        feat
                    }
                }
                "subvar" -> {
                    if (parts.size < 5) return@map feat
                    val entryId = parts[1]
                    val subId = parts[2].lowercase(Locale.ROOT)
                    val varId = parts[3].lowercase(Locale.ROOT)
                    val rawKey = parts.drop(4).joinToString(":").lowercase(Locale.ROOT)
                    val canonicalKey = legacyTagKeyToCanonical[Triple("subvar", "$subId:$varId", rawKey)] ?: rawKey
                    val target = targetFeatures[Triple("subvar", "$subId:$varId", canonicalKey)] ?: return@map feat
                    val newTag = "subvar:$entryId:$subId:$varId:$canonicalKey"
                    val newName = target.name.trim()
                    val newDesc = target.description.trim()
                    val needsValueBackfill = target.valueByLevel.isNotEmpty() && feat.valueByLevel != target.valueByLevel
                    if (feat.name != newName || feat.description != newDesc || feat.sourceTag != newTag || needsValueBackfill) {
                        feat.copy(
                            name = newName,
                            description = newDesc,
                            sourceTag = newTag,
                            valueByLevel = if (needsValueBackfill) target.valueByLevel else feat.valueByLevel
                        )
                    } else {
                        feat
                    }
                }
                "sub_ph" -> {
                    if (parts.size < 4) return@map feat
                    val entryId = parts[1]
                    val subLvl = parts[3].toIntOrNull() ?: return@map feat
                    val subName = localizedHitDice.firstOrNull { it.id == entryId }?.subclassName?.trim().orEmpty()
                    if (subName.isEmpty()) return@map feat
                    val newName = subclassPlaceholderName(subName, subLvl, targetLanguage)
                    val newDesc = subclassPlaceholderDescription(subName, subLvl, targetLanguage)
                    if (feat.name != newName || feat.description != newDesc) {
                        feat.copy(name = newName, description = newDesc)
                    } else {
                        feat
                    }
                }
                "opt" -> {
                    if (parts.size < 4) return@map feat
                    val poolId = parts[2].lowercase(Locale.ROOT)
                    val optId = parts.drop(3).joinToString(":").lowercase(Locale.ROOT)
                    val targetOpt = targetPoolOptions[poolId to optId] ?: return@map feat
                    val newName = targetOpt.name.trim()
                    val newDesc = buildString {
                        if (targetOpt.prerequisite.isNotBlank()) {
                            append(targetOpt.prerequisite.trim())
                            if (targetOpt.description.isNotBlank()) append("\n\n")
                        }
                        append(targetOpt.description.trim())
                    }
                    if (feat.name != newName || feat.description != newDesc) {
                        feat.copy(name = newName, description = newDesc)
                    } else {
                        feat
                    }
                }
                else -> feat
            }
        }

        var nextOtherWeapons = sheet.otherWeaponProficiencies
        var nextAutoOtherWeapons = sheet.autoOtherWeaponProficiencies
        var nextToolEntries = sheet.toolEntries
        var nextToolNames = sheet.toolProficiencies
        if (sheet.autoSyncCompendium && localizedHitDice.isNotEmpty()) {
            val weaponLookup = mutableMapOf<String, String>()
            val toolRulesByPrefix = mutableMapOf<String, Pair<List<String>, List<Set<String>>>>()

            fun registerWeaponPairs(enList: List<String>, itList: List<String>, targetList: List<String>) {
                val maxSize = maxOf(enList.size, itList.size, targetList.size)
                for (i in 0 until maxSize) {
                    val tgt = targetList.getOrElse(i) {
                        if (targetLanguage == AppLanguage.ITALIAN) itList.getOrNull(i) else enList.getOrNull(i)
                    } ?: continue
                    enList.getOrNull(i)?.trim()?.lowercase(Locale.ROOT)?.let { weaponLookup[it] = tgt }
                    itList.getOrNull(i)?.trim()?.lowercase(Locale.ROOT)?.let { weaponLookup[it] = tgt }
                }
            }

            fun registerToolPrefix(prefix: String, enList: List<String>, itList: List<String>, targetList: List<String>) {
                val knownByIdx = targetList.indices.map { idx ->
                    setOfNotNull(
                        enList.getOrNull(idx)?.trim()?.lowercase(Locale.ROOT),
                        itList.getOrNull(idx)?.trim()?.lowercase(Locale.ROOT),
                        targetList.getOrNull(idx)?.trim()?.lowercase(Locale.ROOT)
                    )
                }
                toolRulesByPrefix[prefix] = targetList to knownByIdx
            }

            localizedHitDice.forEachIndexed { classIdx, entry ->
                if (entry.isCustomClass) return@forEachIndexed
                val rawClsId = classNameToId[entry.className.trim().lowercase(Locale.ROOT)]
                    ?: SpellcastingProgression.canonicalClassId(entry.className)
                val canonicalId = SpellcastingProgression.canonicalClassId(rawClsId)
                val targetCls = targetClassesById[rawClsId] ?: targetClassesById[canonicalId]

                if (classIdx == 0) {
                    val fb = STANDARD_CLASS_PROFICIENCIES[canonicalId]
                    val tgtW = targetCls?.specificWeaponProficiencies?.takeIf { it.isNotEmpty() }
                        ?: if (targetLanguage == AppLanguage.ITALIAN) fb?.specificWeaponsIt.orEmpty() else fb?.specificWeaponsEn.orEmpty()
                    registerWeaponPairs(fb?.specificWeaponsEn.orEmpty(), fb?.specificWeaponsIt.orEmpty(), tgtW)
                    val tgtT = targetCls?.toolProficiencies?.takeIf { it.isNotEmpty() }
                        ?: if (targetLanguage == AppLanguage.ITALIAN) fb?.toolsIt.orEmpty() else fb?.toolsEn.orEmpty()
                    registerToolPrefix("cls_tool:$canonicalId:", fb?.toolsEn.orEmpty(), fb?.toolsIt.orEmpty(), tgtT)
                } else {
                    val fb = STANDARD_MULTICLASS_PROFICIENCIES[canonicalId]
                    if (fb != null) {
                        val tgtW = if (targetLanguage == AppLanguage.ITALIAN) fb.specificWeaponsIt else fb.specificWeaponsEn
                        registerWeaponPairs(fb.specificWeaponsEn, fb.specificWeaponsIt, tgtW)
                        val tgtT = if (targetLanguage == AppLanguage.ITALIAN) fb.toolsIt else fb.toolsEn
                        registerToolPrefix("mc_tool:$canonicalId:", fb.toolsEn, fb.toolsIt, tgtT)
                    }
                }

                if (entry.subclassName.isNotBlank()) {
                    val subId = subclassNameToId[rawClsId to entry.subclassName.trim().lowercase(Locale.ROOT)]
                        ?: targetCls?.subclasses?.firstOrNull { it.name.equals(entry.subclassName.trim(), ignoreCase = true) }?.id
                        ?: slug(entry.subclassName)
                    val normSubId = subId.lowercase(Locale.ROOT)
                    val subFb = STANDARD_SUBCLASS_PROFICIENCIES[canonicalId to normSubId]
                    val targetSub = targetCls?.subclasses?.firstOrNull {
                        it.id.equals(normSubId, ignoreCase = true) || it.name.equals(entry.subclassName.trim(), ignoreCase = true)
                    }
                    val targetSubBps = targetSub?.bonusProficiencies?.filter { it.minLevel <= entry.count }.orEmpty()
                    val tgtSubW = targetSubBps.flatMap { it.specificWeaponProficiencies }.ifEmpty {
                        subFb?.filter { it.minLevel <= entry.count }?.flatMap {
                            if (targetLanguage == AppLanguage.ITALIAN) it.specificWeaponsIt else it.specificWeaponsEn
                        }.orEmpty()
                    }
                    val fbSubWEn = subFb?.filter { it.minLevel <= entry.count }?.flatMap { it.specificWeaponsEn }.orEmpty()
                    val fbSubWIt = subFb?.filter { it.minLevel <= entry.count }?.flatMap { it.specificWeaponsIt }.orEmpty()
                    registerWeaponPairs(fbSubWEn, fbSubWIt, tgtSubW)

                    val tgtSubT = targetSubBps.flatMap { it.toolProficiencies }.ifEmpty {
                        subFb?.filter { it.minLevel <= entry.count }?.flatMap {
                            if (targetLanguage == AppLanguage.ITALIAN) it.toolsIt else it.toolsEn
                        }.orEmpty()
                    }
                    val fbSubTEn = subFb?.filter { it.minLevel <= entry.count }?.flatMap { it.toolsEn }.orEmpty()
                    val fbSubTIt = subFb?.filter { it.minLevel <= entry.count }?.flatMap { it.toolsIt }.orEmpty()
                    registerToolPrefix("sub_tool:$canonicalId:$normSubId:", fbSubTEn, fbSubTIt, tgtSubT)
                }
            }

            if (sheet.autoOtherWeaponProficiencies.isNotEmpty() && weaponLookup.isNotEmpty()) {
                val mappedAuto = sheet.autoOtherWeaponProficiencies.map { w -> weaponLookup[w.trim().lowercase(Locale.ROOT)] ?: w }
                val autoSet = sheet.autoOtherWeaponProficiencies.map { it.trim().lowercase(Locale.ROOT) }.toSet()
                val mappedAll = sheet.otherWeaponProficiencies.map { w ->
                    val low = w.trim().lowercase(Locale.ROOT)
                    if (low in autoSet) weaponLookup[low] ?: w else w
                }.distinctBy { it.trim().lowercase(Locale.ROOT) }
                if (mappedAuto != sheet.autoOtherWeaponProficiencies || mappedAll != sheet.otherWeaponProficiencies) {
                    nextAutoOtherWeapons = mappedAuto
                    nextOtherWeapons = mappedAll
                }
            }

            val localizedTools = sheet.toolEntries.map { tool ->
                val matchingRule = toolRulesByPrefix.entries.firstOrNull { (pfx, _) -> tool.sourceTag.startsWith(pfx) }
                    ?: return@map tool
                val idx = tool.sourceTag.removePrefix(matchingRule.key).toIntOrNull() ?: return@map tool
                val (targetList, knownByIdx) = matchingRule.value
                val knownSet = knownByIdx.getOrNull(idx) ?: return@map tool
                val targetName = targetList.getOrNull(idx) ?: return@map tool
                // Only localize if the user hasn't renamed a placeholder to a custom tool choice
                if (tool.name.trim().lowercase(Locale.ROOT) in knownSet && tool.name != targetName) {
                    tool.copy(name = targetName)
                } else {
                    tool
                }
            }
            if (localizedTools != sheet.toolEntries) {
                nextToolEntries = localizedTools
                nextToolNames = localizedTools.map { it.name }
            }
        }

        return if (
            localizedRace != sheet.race ||
            localizedBg != sheet.background ||
            localizedHitDice != sheet.hitDice ||
            localizedFeatures != sheet.features ||
            nextOtherWeapons != sheet.otherWeaponProficiencies ||
            nextAutoOtherWeapons != sheet.autoOtherWeaponProficiencies ||
            nextToolEntries != sheet.toolEntries
        ) {
            sheet.copy(
                race = localizedRace,
                background = localizedBg,
                hitDice = localizedHitDice,
                features = localizedFeatures,
                otherWeaponProficiencies = nextOtherWeapons,
                autoOtherWeaponProficiencies = nextAutoOtherWeapons,
                toolEntries = nextToolEntries,
                toolProficiencies = nextToolNames
            )
        } else {
            sheet
        }
    }

    fun localizeEquipment(
        sheet: CharacterSheet,
        targetCompendiums: List<EquipmentCompendium>,
        referenceCompendiums: List<EquipmentCompendium> = targetCompendiums
    ): CharacterSheet {
        if (targetCompendiums.isEmpty()) return sheet
        val byId = linkedMapOf<String, it.dnd.scheda.domain.model.CompendiumEquipment>()
        targetCompendiums.forEach { comp ->
            comp.items.forEach { item ->
                val key = item.id.trim().lowercase(Locale.ROOT)
                if (key.isNotEmpty()) byId[key] = item
            }
        }
        if (byId.isEmpty()) return sheet

        val nameToId = mutableMapOf<String, String>()
        referenceCompendiums.forEach { comp ->
            comp.items.forEach { item ->
                val key = item.id.trim().lowercase(Locale.ROOT)
                val nameKey = item.name.trim().lowercase(Locale.ROOT)
                if (key.isNotEmpty() && nameKey.isNotEmpty()) {
                    nameToId.putIfAbsent(nameKey, key)
                }
            }
        }

        val localizedItems = sheet.equipment.map { item ->
            if (item.customText) return@map item
            val tag = item.sourceTag.trim()
            val eqMarkerIdx = tag.indexOf("eq:")
            val key = when {
                eqMarkerIdx >= 0 -> tag.substring(eqMarkerIdx + 3).trim().lowercase(Locale.ROOT)
                tag.isEmpty() || tag.startsWith("start_bg:") || tag.startsWith("start_cls:") ->
                    nameToId[item.name.trim().lowercase(Locale.ROOT)] ?: return@map item
                else -> return@map item
            }
            val target = byId[key] ?: return@map item
            val nextTag = if (eqMarkerIdx > 0) {
                "${tag.substring(0, eqMarkerIdx)}eq:${target.id.trim()}"
            } else if (tag.isEmpty() || tag.startsWith("eq:")) {
                "eq:${target.id.trim()}"
            } else {
                tag
            }
            val nextName = target.name.trim()
            val nextDesc = target.description.trim()
            val nextProps = if (item.type == "Weapon") target.properties.trim() else item.properties
            val nextType = if (target.type == "Wearable" && item.type == "Other") "Wearable" else item.type
            val nextCat = if (nextType == "Wearable" || target.category != item.category && nextType == target.type) {
                target.category
            } else {
                item.category
            }
            val bonusesChanged = item.acBonus != target.acBonus ||
                item.acBonusRequiresUnarmored != target.acBonusRequiresUnarmored ||
                item.unarmoredAcBase != target.unarmoredAcBase ||
                item.allSavesBonus != target.allSavesBonus ||
                item.allChecksBonus != target.allChecksBonus ||
                item.skillBonuses != target.skillBonuses ||
                item.abilityScoreMinimums != target.abilityScoreMinimums ||
                item.abilityScoreBonuses != target.abilityScoreBonuses ||
                item.senseGrants != target.senseGrants ||
                item.defenseGrants != target.defenseGrants ||
                item.speedModifiers != target.speedModifiers ||
                item.maxCharges != target.maxCharges ||
                item.chargeRecharge != target.chargeRecharge ||
                item.chargeRechargeFormula != target.chargeRechargeFormula
            if (item.name != nextName || item.description != nextDesc || item.properties != nextProps ||
                item.sourceTag != nextTag || item.type != nextType || item.category != nextCat || bonusesChanged
            ) {
                item.copy(
                    name = nextName,
                    description = nextDesc,
                    properties = nextProps,
                    sourceTag = nextTag,
                    type = nextType,
                    category = nextCat,
                    acBonus = target.acBonus,
                    acBonusRequiresUnarmored = target.acBonusRequiresUnarmored,
                    unarmoredAcBase = target.unarmoredAcBase,
                    allSavesBonus = target.allSavesBonus,
                    allChecksBonus = target.allChecksBonus,
                    skillBonuses = target.skillBonuses,
                    abilityScoreMinimums = target.abilityScoreMinimums,
                    abilityScoreBonuses = target.abilityScoreBonuses,
                    senseGrants = target.senseGrants,
                    defenseGrants = target.defenseGrants,
                    speedModifiers = target.speedModifiers,
                    maxCharges = target.maxCharges,
                    chargeRecharge = target.chargeRecharge,
                    chargeRechargeFormula = target.chargeRechargeFormula
                )
            } else {
                item
            }
        }
        return if (localizedItems != sheet.equipment) sheet.copy(equipment = localizedItems) else sheet
    }

    private val NAMED_SPELL_ALIAS_GROUPS: List<Set<String>> = listOf(
        setOf("srd_acid_arrow", "acid_arrow", "melf_s_acid_arrow"),
        setOf("srd_arcanist_s_magic_aura", "arcanist_s_magic_aura", "nystul_s_magic_aura"),
        setOf("srd_black_tentacles", "black_tentacles", "evard_s_black_tentacles"),
        setOf("srd_arcane_hand", "arcane_hand", "bigby_s_hand"),
        setOf("srd_secret_chest", "secret_chest", "leomund_s_secret_chest"),
        setOf("srd_tiny_hut", "tiny_hut", "leomund_s_tiny_hut"),
        setOf("srd_resilient_sphere", "resilient_sphere", "otiluke_s_resilient_sphere"),
        setOf("srd_telepathic_bond", "telepathic_bond", "rary_s_telepathic_bond"),
        setOf("srd_hideous_laughter", "hideous_laughter", "tasha_s_hideous_laughter"),
        setOf("srd_private_sanctum", "private_sanctum", "mordenkainen_s_private_sanctum"),
        setOf("srd_instant_summons", "instant_summons", "drawmij_s_instant_summons"),
        setOf("srd_irresistible_dance", "irresistible_dance", "otto_s_irresistible_dance")
    )

    private val NAMED_SPELL_ALIASES: Map<String, Set<String>> = buildMap {
        NAMED_SPELL_ALIAS_GROUPS.forEach { group ->
            group.forEach { key -> put(key, group) }
        }
    }

    fun canonicalSpellKeys(id: String, name: String = ""): Set<String> {
        val seeds = linkedSetOf<String>()
        val cleanId = id.trim().lowercase(Locale.ROOT)
        if (cleanId.isNotEmpty()) {
            seeds.add(cleanId)
            if (cleanId.startsWith("srd_")) {
                val stripped = cleanId.removePrefix("srd_")
                if (stripped.isNotEmpty()) seeds.add(stripped)
            }
            val idSlug = slug(cleanId)
            if (idSlug.isNotEmpty()) seeds.add(idSlug)
        }
        val cleanName = name.trim().lowercase(Locale.ROOT)
        if (cleanName.isNotEmpty()) {
            seeds.add(cleanName)
            val nameSlug = slug(cleanName)
            if (nameSlug.isNotEmpty()) {
                seeds.add(nameSlug)
                seeds.add("srd_$nameSlug")
            }
        }
        val out = linkedSetOf<String>()
        seeds.forEach { key ->
            out.add(key)
            NAMED_SPELL_ALIASES[key]?.let(out::addAll)
        }
        return out
    }

    fun expandSpellKeySet(rawKeys: List<String>): Set<String> {
        if (rawKeys.isEmpty()) return emptySet()
        return buildSet {
            rawKeys.forEach { raw -> addAll(canonicalSpellKeys(raw, raw)) }
        }
    }

    fun matchesExpandedSpell(spell: CompendiumSpell, expandedKeys: Set<String>): Boolean {
        if (expandedKeys.isEmpty()) return false
        return canonicalSpellKeys(spell.id, spell.name).any { it in expandedKeys }
    }

    /**
     * Synchronizes subclass-granted always-prepared / always-known spells up to each class's
     * current level, without touching manually added spells or duplicating existing spells.
     */
    fun syncSubclassSpells(
        existingSpells: List<SpellItem>,
        classEntries: List<HitDieEntry>,
        catalog: MergedCharacterCatalog,
        spellCompendiums: List<SpellCompendium>
    ): List<SpellItem> {
        val spellLookup = linkedMapOf<String, CompendiumSpell>()
        spellCompendiums.forEach { comp ->
            comp.spells.forEach { sp ->
                val exactId = sp.id.trim().lowercase(Locale.ROOT)
                if (exactId.isNotEmpty()) spellLookup.putIfAbsent(exactId, sp)
            }
        }
        spellCompendiums.forEach { comp ->
            comp.spells.forEach { sp ->
                canonicalSpellKeys(sp.id, sp.name).forEach { key ->
                    spellLookup.putIfAbsent(key, sp)
                }
            }
        }

        val desired = mutableListOf<Pair<SpellItem, CompendiumSubclassSpellGrant>>()
        classEntries.forEach { entry ->
            if (entry.isCustomClass) return@forEach
            val level = entry.count.coerceIn(1, 20)
            val compClass = catalog.findClassByName(entry.className) ?: return@forEach
            val compSub = catalog.findSubclass(compClass, entry.subclassName) ?: return@forEach
            val compVariant = catalog.findSubclassVariant(compSub, entry.subclassVariant)

            fun addGrant(tagOwner: String, grant: CompendiumSubclassSpellGrant) {
                val spellKey = grant.spellId.trim().lowercase(Locale.ROOT).ifBlank { slug(grant.spellName) }
                if (spellKey.isEmpty()) return
                val tag = "subsp:${entry.id}:$tagOwner:$spellKey"
                val matched = canonicalSpellKeys(grant.spellId, grant.spellName)
                    .firstNotNullOfOrNull { spellLookup[it] }
                val candidate = if (matched != null) {
                    matched.toSpellItem(casterClassId = entry.id).copy(
                        alwaysPrepared = true,
                        prepared = false,
                        cantripKnown = false,
                        sourceTag = tag
                    )
                } else {
                    SpellItem(
                        id = UUID.randomUUID().toString(),
                        name = grant.spellName.trim().ifBlank { grant.spellId },
                        level = if (grant.spellLevel in 0..9) grant.spellLevel else 1,
                        school = DnDConstants.SPELL_SCHOOLS.first(),
                        alwaysPrepared = true,
                        prepared = false,
                        cantripKnown = false,
                        casterClassId = entry.id,
                        sourceTag = tag
                    )
                }
                desired.add(candidate to grant)
            }

            compSub.alwaysPreparedSpells
                .filter { it.minLevel <= level }
                .forEach { grant -> addGrant(compSub.id.lowercase(Locale.ROOT), grant) }

            if (compVariant != null && level >= compSub.variantLevel) {
                compVariant.alwaysPreparedSpells
                    .filter { it.minLevel <= level }
                    .forEach { grant -> addGrant("${compSub.id.lowercase(Locale.ROOT)}_${compVariant.id.lowercase(Locale.ROOT)}", grant) }
            }
        }

        val desiredTags = desired.map { it.first.sourceTag }.toSet()
        val kept = existingSpells.filter { sp ->
            val tag = sp.sourceTag.trim()
            !tag.startsWith("subsp:") || tag in desiredTags
        }.toMutableList()

        val keptTags = kept.mapNotNull { it.sourceTag.trim().takeIf(String::isNotEmpty) }.toMutableSet()

        desired.forEach { (candidate, grant) ->
            if (candidate.sourceTag in keptTags) return@forEach
            val candidateKeys = canonicalSpellKeys(grant.spellId, grant.spellName) +
                canonicalSpellKeys("", candidate.name)

            val existingIdx = kept.indexOfFirst { existing ->
                if (existing.casterClassId != candidate.casterClassId) return@indexOfFirst false
                val existingTag = existing.sourceTag.trim()
                val spId = if (existingTag.startsWith("sp:")) existingTag.removePrefix("sp:").trim() else ""
                val existingKeys = canonicalSpellKeys(spId, existing.name)
                existingKeys.any { it in candidateKeys }
            }

            if (existingIdx >= 0) {
                val existing = kept[existingIdx]
                if (!existing.alwaysPrepared) {
                    kept[existingIdx] = existing.copy(
                        alwaysPrepared = true,
                        prepared = false,
                        cantripKnown = false
                    )
                }
            } else {
                kept.add(candidate)
                keptTags.add(candidate.sourceTag)
            }
        }

        return kept
    }

    fun localizeSpells(
        sheet: CharacterSheet,
        targetCompendiums: List<SpellCompendium>,
        referenceCompendiums: List<SpellCompendium> = targetCompendiums
    ): CharacterSheet {
        if (targetCompendiums.isEmpty()) return sheet
        val byKey = linkedMapOf<String, CompendiumSpell>()
        targetCompendiums.forEach { comp ->
            comp.spells.forEach { spell ->
                val exactId = spell.id.trim().lowercase(Locale.ROOT)
                if (exactId.isNotEmpty()) byKey.putIfAbsent(exactId, spell)
            }
        }
        targetCompendiums.forEach { comp ->
            comp.spells.forEach { spell ->
                canonicalSpellKeys(spell.id, spell.name).forEach { key ->
                    byKey.putIfAbsent(key, spell)
                }
            }
        }
        if (byKey.isEmpty()) return sheet

        val nameToId = mutableMapOf<String, String>()
        referenceCompendiums.forEach { comp ->
            comp.spells.forEach { spell ->
                val key = spell.id.trim().lowercase(Locale.ROOT)
                val nameKey = spell.name.trim().lowercase(Locale.ROOT)
                if (key.isNotEmpty() && nameKey.isNotEmpty()) {
                    nameToId.putIfAbsent(nameKey, key)
                }
            }
        }

        val localizedSpells = sheet.spells.map { spell ->
            if (spell.customText) return@map spell
            val tag = spell.sourceTag.trim()
            val isSubclassSpell = tag.startsWith("subsp:")
            val target = when {
                isSubclassSpell -> {
                    val parts = tag.split(':')
                    val rawKey = if (parts.size >= 4) parts.drop(3).joinToString(":").trim() else ""
                    canonicalSpellKeys(rawKey, spell.name).firstNotNullOfOrNull { byKey[it] }
                }
                tag.startsWith("sp:") -> {
                    val rawKey = tag.removePrefix("sp:").trim()
                    canonicalSpellKeys(rawKey, spell.name).firstNotNullOfOrNull { byKey[it] }
                }
                tag.isEmpty() -> {
                    val idKey = nameToId[spell.name.trim().lowercase(Locale.ROOT)] ?: ""
                    if (idKey.isNotEmpty()) {
                        byKey[idKey]
                    } else {
                        canonicalSpellKeys("", spell.name).firstNotNullOfOrNull { byKey[it] }
                    }
                }
                else -> null
            } ?: return@map spell

            val nextTag = if (isSubclassSpell) tag else "sp:${target.id.trim()}"
            val nextName = target.name.trim()
            val nextDesc = target.description.trim()
            val shouldBackfillDetails = isSubclassSpell && spell.description.isBlank() && nextDesc.isNotBlank()
            if (
                spell.name != nextName ||
                spell.description != nextDesc ||
                spell.sourceTag != nextTag ||
                shouldBackfillDetails
            ) {
                spell.copy(
                    name = nextName,
                    description = nextDesc,
                    sourceTag = nextTag,
                    level = if (shouldBackfillDetails) target.level.coerceIn(0, 9) else spell.level,
                    school = if (shouldBackfillDetails) target.school else spell.school,
                    concentration = if (shouldBackfillDetails) target.concentration else spell.concentration,
                    ritual = if (shouldBackfillDetails) target.ritual else spell.ritual
                )
            } else {
                spell
            }
        }
        return if (localizedSpells != sheet.spells) sheet.copy(spells = localizedSpells) else sheet
    }

    /**
     * Computes effective walking, swimming, and flying speeds in cells from the character's
     * compendium race, class/subclass/feature-pool speed modifiers, equipped armor/shield
     * restrictions, and manual bonus adjustments.
     */
    fun computeEffectiveSpeeds(
        sheet: CharacterSheet,
        catalog: MergedCharacterCatalog,
        applyExhaustion: Boolean = true,
        applyArmorPenalty: Boolean = true
    ): EffectiveSpeeds {
        val underStrengthArmors = if (applyArmorPenalty) {
            CharacterRules.underStrengthEquippedArmor(sheet)
        } else {
            emptyList()
        }
        val armorStrPenalty = if (
            underStrengthArmors.isNotEmpty() && !CharacterRules.isDwarfHeavyArmorSpeedExempt(sheet)
        ) {
            2
        } else {
            0
        }

        fun applyExh(walk: Int, swim: Int, climb: Int, fly: Int): List<Int> {
            if (!applyExhaustion) return listOf(walk, swim, climb, fly)
            return when {
                sheet.exhaustionLevel >= 5 -> listOf(0, 0, 0, 0)
                sheet.exhaustionLevel >= 2 -> listOf(walk / 2, swim / 2, climb / 2, fly / 2)
                else -> listOf(walk, swim, climb, fly)
            }
        }

        val itemSpeedMods = sheet.equipment
            .filter { CharacterRules.areItemMagicBonusesActive(it) && it.speedModifiers.isNotEmpty() }
            .flatMap { eq -> eq.speedModifiers.map { mod -> (mod.label.ifBlank { eq.name }) to mod } }

        if ((!sheet.autoSyncCompendium || (catalog.races.isEmpty() && catalog.classes.isEmpty())) && itemSpeedMods.isEmpty()) {
            val baseWalkPenalized = maxOf(0, sheet.speed - armorStrPenalty)
            val (ew, es, ec, ef) = applyExh(baseWalkPenalized, sheet.swimSpeed, sheet.climbSpeed, sheet.flySpeed)
            return EffectiveSpeeds(
                walkCells = ew,
                swimCells = es,
                climbCells = ec,
                flyCells = ef,
                autoWalkCells = sheet.speed,
                autoSwimCells = sheet.swimSpeed,
                autoClimbCells = sheet.climbSpeed,
                autoFlyCells = sheet.flySpeed,
                hasCompendiumRace = false,
                isAutoCalculated = false,
                exhaustionHalved = applyExhaustion && sheet.exhaustionLevel in 2..4,
                exhaustionZeroed = applyExhaustion && sheet.exhaustionLevel >= 5,
                armorStrengthPenaltyCells = armorStrPenalty
            )
        }

        val wearingHeavyArmor = sheet.equipment.any {
            it.equipped && it.type == "Armor" && it.category == "Heavy"
        }
        val wearingMediumOrHeavy = sheet.equipment.any {
            it.equipped && it.type == "Armor" && (it.category == "Medium" || it.category == "Heavy")
        }
        val wearingPhysicalArmor = sheet.equipment.any {
            it.equipped && it.type == "Armor" && it.category != "Special"
        }
        val wieldingShield = sheet.equipment.any {
            it.equipped && it.type == "Shield"
        }

        fun satisfies(restriction: String): Boolean = when (restriction.trim().lowercase(Locale.ROOT)) {
            "unarmored" -> !wearingPhysicalArmor && !wieldingShield
            "no_heavy" -> !wearingHeavyArmor
            "no_medium_heavy" -> !wearingMediumOrHeavy
            else -> true
        }

        val matchedRace = catalog.findRaceByName(sheet.race)
        val breakdown = mutableListOf<SpeedBreakdownEntry>()

        val baseWalk = matchedRace?.speedCells ?: sheet.speed
        val baseSwimFixed = if (matchedRace != null) matchedRace.swimSpeedCells.coerceAtLeast(0) else sheet.swimSpeed
        val baseSwimEqWalk = matchedRace != null && matchedRace.swimSpeedCells < 0
        val raceClimbAllowed = matchedRace != null && satisfies(matchedRace.climbArmorRestriction)
        val baseClimbFixed = if (matchedRace != null) {
            if (raceClimbAllowed) matchedRace.climbSpeedCells.coerceAtLeast(0) else 0
        } else {
            sheet.climbSpeed
        }
        val baseClimbEqWalk = matchedRace != null && raceClimbAllowed && matchedRace.climbSpeedCells < 0
        val raceFlyAllowed = matchedRace != null && satisfies(matchedRace.flyArmorRestriction)
        val baseFlyFixed = if (matchedRace != null) {
            if (raceFlyAllowed) matchedRace.flySpeedCells.coerceAtLeast(0) else 0
        } else {
            sheet.flySpeed
        }
        val baseFlyEqWalk = matchedRace != null && raceFlyAllowed && matchedRace.flySpeedCells < 0

        if (matchedRace != null) {
            val activeClimb = if (raceClimbAllowed) matchedRace.climbSpeedCells else 0
            val activeFly = if (raceFlyAllowed) matchedRace.flySpeedCells else 0
            breakdown.add(
                SpeedBreakdownEntry(
                    source = matchedRace.name,
                    baseWalkCells = matchedRace.speedCells,
                    swimCells = matchedRace.swimSpeedCells,
                    climbCells = activeClimb,
                    flyCells = activeFly
                )
            )
            if (matchedRace.climbSpeedCells != 0 && !raceClimbAllowed) {
                breakdown.add(
                    SpeedBreakdownEntry(
                        source = matchedRace.name,
                        climbCells = matchedRace.climbSpeedCells,
                        blockedByRestriction = matchedRace.climbArmorRestriction
                    )
                )
            }
            if (matchedRace.flySpeedCells != 0 && !raceFlyAllowed) {
                breakdown.add(
                    SpeedBreakdownEntry(
                        source = matchedRace.name,
                        flyCells = matchedRace.flySpeedCells,
                        blockedByRestriction = matchedRace.flyArmorRestriction
                    )
                )
            }
        }

        val selectedOptTags = sheet.features
            .mapNotNull { it.sourceTag.trim().lowercase(Locale.ROOT).takeIf { t -> t.startsWith("opt:") } }
            .toSet()

        var totalWalkBonus = 0
        var totalAllModesBonus = 0
        var grantedSwimFixed = 0
        var grantedSwimEqWalk = false
        var grantedClimbFixed = 0
        var grantedClimbEqWalk = false
        var grantedFlyFixed = 0
        var grantedFlyEqWalk = false
        var anyModifierApplied = false

        sheet.effectiveHitDice.forEach { entry ->
            if (entry.isCustomClass) return@forEach
            val lvl = entry.count.coerceIn(1, 20)
            val compClass = catalog.findClassByName(entry.className)
            val compSub = catalog.findSubclass(compClass, entry.subclassName)
            val compVariant = catalog.findSubclassVariant(compSub, entry.subclassVariant)

            val modifiers = buildList {
                compClass?.speedModifiers?.forEach { mod ->
                    add((mod.label.ifBlank { compClass.name }) to mod)
                }
                compSub?.speedModifiers?.forEach { mod ->
                    add((mod.label.ifBlank { compSub.name }) to mod)
                }
                if (compSub != null && compVariant != null && lvl >= compSub.variantLevel) {
                    compVariant.speedModifiers.forEach { mod ->
                        add((mod.label.ifBlank { compVariant.name }) to mod)
                    }
                }
                val pools = compClass?.featurePools.orEmpty() + compSub?.featurePools.orEmpty()
                pools.forEach { pool ->
                    pool.options.forEach { opt ->
                        val exactTag = "opt:${entry.id}:${pool.id}:${opt.id}".lowercase(Locale.ROOT)
                        if (exactTag in selectedOptTags) {
                            opt.speedModifiers.forEach { mod ->
                                add((mod.label.ifBlank { opt.name }) to mod)
                            }
                        }
                    }
                }
            }

            modifiers.forEach { (sourceLabel, mod) ->
                if (mod.minLevel > lvl) return@forEach
                val walkDelta = mod.walkBonusForLevel(lvl)
                if (walkDelta == 0 && mod.swimSpeedCells == 0 && mod.climbSpeedCells == 0 && mod.flySpeedCells == 0) {
                    return@forEach
                }

                if (!satisfies(mod.armorRestriction)) {
                    breakdown.add(
                        SpeedBreakdownEntry(
                            source = sourceLabel,
                            walkDeltaCells = walkDelta,
                            swimCells = mod.swimSpeedCells,
                            climbCells = mod.climbSpeedCells,
                            flyCells = mod.flySpeedCells,
                            blockedByRestriction = mod.armorRestriction
                        )
                    )
                    return@forEach
                }

                anyModifierApplied = true
                totalWalkBonus += walkDelta
                if (mod.applyWalkBonusToAll) {
                    totalAllModesBonus += walkDelta
                }
                if (mod.swimSpeedCells > 0) {
                    grantedSwimFixed = maxOf(grantedSwimFixed, mod.swimSpeedCells)
                } else if (mod.swimSpeedCells < 0) {
                    grantedSwimEqWalk = true
                }
                if (mod.climbSpeedCells > 0) {
                    grantedClimbFixed = maxOf(grantedClimbFixed, mod.climbSpeedCells)
                } else if (mod.climbSpeedCells < 0) {
                    grantedClimbEqWalk = true
                }
                if (mod.flySpeedCells > 0) {
                    grantedFlyFixed = maxOf(grantedFlyFixed, mod.flySpeedCells)
                } else if (mod.flySpeedCells < 0) {
                    grantedFlyEqWalk = true
                }
                breakdown.add(
                    SpeedBreakdownEntry(
                        source = sourceLabel,
                        walkDeltaCells = walkDelta,
                        swimCells = mod.swimSpeedCells,
                        climbCells = mod.climbSpeedCells,
                        flyCells = mod.flySpeedCells
                    )
                )
            }
        }

        itemSpeedMods.forEach { (sourceLabel, mod) ->
            val walkDelta = mod.walkBonusCells
            if (walkDelta == 0 && mod.swimSpeedCells == 0 && mod.climbSpeedCells == 0 && mod.flySpeedCells == 0) {
                return@forEach
            }
            anyModifierApplied = true
            totalWalkBonus += walkDelta
            if (mod.applyWalkBonusToAll) {
                totalAllModesBonus += walkDelta
            }
            if (mod.swimSpeedCells > 0) grantedSwimFixed = maxOf(grantedSwimFixed, mod.swimSpeedCells)
            else if (mod.swimSpeedCells < 0) grantedSwimEqWalk = true
            if (mod.climbSpeedCells > 0) grantedClimbFixed = maxOf(grantedClimbFixed, mod.climbSpeedCells)
            else if (mod.climbSpeedCells < 0) grantedClimbEqWalk = true
            if (mod.flySpeedCells > 0) grantedFlyFixed = maxOf(grantedFlyFixed, mod.flySpeedCells)
            else if (mod.flySpeedCells < 0) grantedFlyEqWalk = true
            breakdown.add(
                SpeedBreakdownEntry(
                    source = sourceLabel,
                    walkDeltaCells = walkDelta,
                    swimCells = mod.swimSpeedCells,
                    climbCells = mod.climbSpeedCells,
                    flyCells = mod.flySpeedCells
                )
            )
        }

        val autoWalk = maxOf(0, baseWalk + totalWalkBonus)
        val rawSwimFixed = maxOf(baseSwimFixed, grantedSwimFixed)
        val autoSwim = maxOf(
            if (rawSwimFixed > 0) rawSwimFixed + totalAllModesBonus else 0,
            if (baseSwimEqWalk || grantedSwimEqWalk) autoWalk else 0
        )
        val rawClimbFixed = maxOf(baseClimbFixed, grantedClimbFixed)
        val autoClimb = maxOf(
            if (rawClimbFixed > 0) rawClimbFixed + totalAllModesBonus else 0,
            if (baseClimbEqWalk || grantedClimbEqWalk) autoWalk else 0
        )
        val rawFlyFixed = maxOf(baseFlyFixed, grantedFlyFixed)
        val autoFly = maxOf(
            if (rawFlyFixed > 0) rawFlyFixed + totalAllModesBonus else 0,
            if (baseFlyEqWalk || grantedFlyEqWalk) autoWalk else 0
        )

        val hasAutoEffect = matchedRace != null || anyModifierApplied
        val baseWalkTotal = if (hasAutoEffect) (autoWalk + sheet.speedBonus).coerceIn(0, 200) else sheet.speed
        val preExhWalk = maxOf(0, baseWalkTotal - armorStrPenalty)
        if (armorStrPenalty > 0) {
            breakdown.add(
                SpeedBreakdownEntry(
                    source = underStrengthArmors.joinToString(", ") { it.name },
                    walkDeltaCells = -armorStrPenalty
                )
            )
        }
        val preExhSwim = if (hasAutoEffect) (autoSwim + sheet.swimSpeedBonus).coerceIn(0, 200) else sheet.swimSpeed
        val preExhClimb = if (hasAutoEffect) (autoClimb + sheet.climbSpeedBonus).coerceIn(0, 200) else sheet.climbSpeed
        val preExhFly = if (hasAutoEffect) (autoFly + sheet.flySpeedBonus).coerceIn(0, 200) else sheet.flySpeed
        val (finalWalk, finalSwim, finalClimb, finalFly) = applyExh(preExhWalk, preExhSwim, preExhClimb, preExhFly)

        return EffectiveSpeeds(
            walkCells = finalWalk,
            swimCells = finalSwim,
            climbCells = finalClimb,
            flyCells = finalFly,
            autoWalkCells = autoWalk,
            autoSwimCells = autoSwim,
            autoClimbCells = autoClimb,
            autoFlyCells = autoFly,
            hasCompendiumRace = matchedRace != null,
            isAutoCalculated = matchedRace != null || breakdown.isNotEmpty(),
            exhaustionHalved = applyExhaustion && sheet.exhaustionLevel in 2..4,
            exhaustionZeroed = applyExhaustion && sheet.exhaustionLevel >= 5,
            armorStrengthPenaltyCells = armorStrPenalty,
            breakdown = breakdown
        )
    }

    /**
     * Persists computed speeds (before transient Exhaustion penalties) onto [sheet] when using a
     * compendium race, avoiding double-counting class modifiers on custom races.
     */
    fun syncComputedSpeeds(
        sheet: CharacterSheet,
        catalog: MergedCharacterCatalog
    ): CharacterSheet {
        if (!sheet.autoSyncCompendium || catalog.findRaceByName(sheet.race) == null) return sheet
        val eff = computeEffectiveSpeeds(sheet, catalog, applyExhaustion = false, applyArmorPenalty = false)
        return if (
            sheet.speed != eff.walkCells ||
            sheet.swimSpeed != eff.swimCells ||
            sheet.climbSpeed != eff.climbCells ||
            sheet.flySpeed != eff.flyCells
        ) {
            sheet.copy(
                speed = eff.walkCells,
                swimSpeed = eff.swimCells,
                climbSpeed = eff.climbCells,
                flySpeed = eff.flyCells
            )
        } else {
            sheet
        }
    }

    fun computeEffectiveInitiative(
        sheet: CharacterSheet,
        catalog: MergedCharacterCatalog
    ): EffectiveInitiative {
        val baseTotal = CharacterRules.initiativeTotal(sheet)
        if (!sheet.autoSyncCompendium || (catalog.races.isEmpty() && catalog.classes.isEmpty())) {
            return EffectiveInitiative(total = baseTotal, autoBonus = 0)
        }

        val breakdown = mutableListOf<Pair<String, Int>>()
        var bestProfEntry: Pair<String, Int>? = null

        fun considerBonus(sourceFallback: String, b: CompendiumInitiativeBonus) {
            val label = b.label.ifBlank { sourceFallback }
            val profContrib = when (b.proficiencyMode) {
                "full" -> sheet.proficiency
                "half_up" -> (sheet.proficiency + 1) / 2
                "half_down" -> sheet.proficiency / 2
                else -> 0
            }
            if (profContrib > 0) {
                if (bestProfEntry == null || profContrib > bestProfEntry!!.second) {
                    bestProfEntry = label to profContrib
                }
            }
            val abilContrib = if (b.abilityKey in DnDConstants.ABILITY_KEYS) {
                CharacterRules.abilityModifier(sheet, b.abilityKey)
            } else {
                0
            }
            val nonProfContrib = abilContrib + b.flatBonus
            if (nonProfContrib != 0) {
                breakdown.add(label to nonProfContrib)
            }
        }

        catalog.findRaceByName(sheet.race)?.let { race ->
            race.initiativeBonuses.forEach { b -> considerBonus(race.name, b) }
        }

        sheet.effectiveHitDice.forEach { entry ->
            if (entry.isCustomClass) return@forEach
            val lvl = entry.count.coerceIn(1, 20)
            val compClass = catalog.findClassByName(entry.className) ?: return@forEach
            val compSub = catalog.findSubclass(compClass, entry.subclassName)
            compClass.initiativeBonuses.filter { it.minLevel <= lvl }.forEach { b ->
                considerBonus(compClass.name, b.copy(abilityKey = remapClassAbility(b.abilityKey, compClass, entry)))
            }
            compSub?.initiativeBonuses?.filter { it.minLevel <= lvl }?.forEach { b ->
                considerBonus(compSub.name, b.copy(abilityKey = remapClassAbility(b.abilityKey, compClass, entry)))
            }
        }

        bestProfEntry?.let { (lbl, value) ->
            val existingIdx = breakdown.indexOfFirst { it.first == lbl }
            if (existingIdx >= 0) {
                breakdown[existingIdx] = lbl to (breakdown[existingIdx].second + value)
            } else {
                breakdown.add(0, lbl to value)
            }
        }

        val autoBonus = breakdown.sumOf { it.second }
        return EffectiveInitiative(
            total = baseTotal + autoBonus,
            autoBonus = autoBonus,
            breakdown = breakdown
        )
    }

    fun computeEffectiveArmorClass(
        sheet: CharacterSheet,
        catalog: MergedCharacterCatalog
    ): EffectiveArmorClass {
        val armorAndShieldBase = CharacterRules.armorClassBaseWithoutPassiveItems(sheet)
        val wearingArmor = sheet.equipment.any { it.equipped && it.type == "Armor" }
        val wieldingShield = sheet.equipment.any { it.equipped && it.type == "Shield" }
        val shieldBonus = sheet.equipment
            .filter { it.equipped && it.type == "Shield" }
            .sumOf { CharacterRules.effectiveShieldAcBonus(it) }

        val collected = mutableListOf<Pair<String, CompendiumArmorFormula>>()
        if (sheet.autoSyncCompendium && (catalog.races.isNotEmpty() || catalog.classes.isNotEmpty())) {
            catalog.findRaceByName(sheet.race)?.let { race ->
                race.armorFormulas
                    .filter { it.minLevel <= sheet.totalLevel }
                    .forEach { f -> collected.add((f.label.ifBlank { race.name }) to f) }
            }
            sheet.effectiveHitDice.forEach { entry ->
                if (entry.isCustomClass) return@forEach
                val lvl = entry.count.coerceIn(1, 20)
                val compClass = catalog.findClassByName(entry.className) ?: return@forEach
                val compSub = catalog.findSubclass(compClass, entry.subclassName)
                val compVariant = catalog.findSubclassVariant(compSub, entry.subclassVariant)
                compClass.armorFormulas
                    .filter { it.minLevel <= lvl }
                    .forEach { f -> collected.add((f.label.ifBlank { compClass.name }) to f) }
                compSub?.armorFormulas
                    ?.filter { it.minLevel <= lvl }
                    ?.forEach { f -> collected.add((f.label.ifBlank { compSub.name }) to f) }
                if (compSub != null && compVariant != null && lvl >= compSub.variantLevel) {
                    compVariant.armorFormulas
                        .filter { it.minLevel <= lvl }
                        .forEach { f -> collected.add((f.label.ifBlank { compVariant.name }) to f) }
                }
            }
        }

        val breakdown = mutableListOf<ArmorClassSourceEntry>()
        var totalFlatBonus = 0

        // Equipped items granting passive AC bonuses or unarmored AC formulas require attunement when flagged
        sheet.equipment.filter { it.equipped }.forEach { eq ->
            val attunementOk = CharacterRules.isItemAttunementSatisfied(eq)
            if (eq.type == "Armor" && !attunementOk && eq.armorClass != 0) {
                breakdown.add(
                    ArmorClassSourceEntry(
                        source = eq.name,
                        flatBonus = eq.armorClass,
                        blockedReason = "attunement"
                    )
                )
            } else if (eq.type == "Shield" && !attunementOk && eq.armorClass > 2) {
                breakdown.add(
                    ArmorClassSourceEntry(
                        source = eq.name,
                        flatBonus = eq.armorClass - 2,
                        blockedReason = "attunement"
                    )
                )
            }
            if (eq.unarmoredAcBase > 0) {
                if (!attunementOk) {
                    breakdown.add(
                        ArmorClassSourceEntry(
                            source = eq.name,
                            formulaText = "${eq.unarmoredAcBase} + DEX",
                            blockedReason = "attunement"
                        )
                    )
                } else {
                    collected.add(
                        eq.name to CompendiumArmorFormula(
                            minLevel = 1,
                            label = eq.name,
                            baseAc = eq.unarmoredAcBase,
                            abilityKeys = listOf("dex"),
                            allowShield = true,
                            flatBonus = 0
                        )
                    )
                }
            }
            if (eq.acBonus != 0) {
                if (!attunementOk) {
                    breakdown.add(
                        ArmorClassSourceEntry(
                            source = eq.name,
                            flatBonus = eq.acBonus,
                            blockedReason = "attunement"
                        )
                    )
                } else if (eq.acBonusRequiresUnarmored && wearingArmor) {
                    breakdown.add(
                        ArmorClassSourceEntry(
                            source = eq.name,
                            flatBonus = eq.acBonus,
                            blockedReason = "armor"
                        )
                    )
                } else if (eq.acBonusRequiresUnarmored && wieldingShield) {
                    breakdown.add(
                        ArmorClassSourceEntry(
                            source = eq.name,
                            flatBonus = eq.acBonus,
                            blockedReason = "shield"
                        )
                    )
                } else {
                    totalFlatBonus += eq.acBonus
                    breakdown.add(
                        ArmorClassSourceEntry(
                            source = eq.name,
                            flatBonus = eq.acBonus
                        )
                    )
                }
            }
        }

        val activeStyles = CharacterRules.activeFightingStyleIds(sheet)
        if ("defense" in activeStyles) {
            if (wearingArmor) {
                totalFlatBonus += 1
                breakdown.add(
                    ArmorClassSourceEntry(
                        source = "FightingStyle:defense",
                        flatBonus = 1
                    )
                )
            } else {
                breakdown.add(
                    ArmorClassSourceEntry(
                        source = "FightingStyle:defense",
                        flatBonus = 1,
                        blockedReason = "no_armor"
                    )
                )
            }
        }
        if ("mariner" in activeStyles) {
            if (!sheet.equipment.any { it.equipped && it.type == "Armor" && it.category == "Heavy" } && !wieldingShield) {
                totalFlatBonus += 1
                breakdown.add(
                    ArmorClassSourceEntry(
                        source = "FightingStyle:mariner",
                        flatBonus = 1
                    )
                )
            } else {
                breakdown.add(
                    ArmorClassSourceEntry(
                        source = "FightingStyle:mariner",
                        flatBonus = 1,
                        blockedReason = "heavy_or_shield"
                    )
                )
            }
        }

        if (collected.isEmpty() && breakdown.isEmpty()) {
            return EffectiveArmorClass(baseAc = armorAndShieldBase, totalAc = armorAndShieldBase + sheet.tempAcBonus)
        }

        val defaultUnarmored = 10 + CharacterRules.abilityModifier(sheet, "dex")
        var bestLabel = ""
        var bestFormulaText = ""
        var bestValue = defaultUnarmored
        var foundBetterFormula = false

        fun formatFormulaText(f: CompendiumArmorFormula): String = buildString {
            append(f.baseAc)
            f.abilityKeys.forEach { key ->
                append(" + ").append(key.uppercase(Locale.ROOT))
            }
        }

        collected.forEach { (sourceLabel, f) ->
            if (f.baseAc == 0 && f.flatBonus != 0) {
                totalFlatBonus += f.flatBonus
                breakdown.add(
                    ArmorClassSourceEntry(
                        source = sourceLabel,
                        flatBonus = f.flatBonus
                    )
                )
            } else if (f.baseAc > 0) {
                val fText = formatFormulaText(f)
                when {
                    wearingArmor -> {
                        breakdown.add(
                            ArmorClassSourceEntry(
                                source = sourceLabel,
                                formulaText = fText,
                                blockedReason = "armor"
                            )
                        )
                    }
                    wieldingShield && !f.allowShield -> {
                        breakdown.add(
                            ArmorClassSourceEntry(
                                source = sourceLabel,
                                formulaText = fText,
                                blockedReason = "shield"
                            )
                        )
                    }
                    else -> {
                        val candidate = f.baseAc + f.abilityKeys.sumOf { CharacterRules.abilityModifier(sheet, it) }
                        if (candidate > bestValue) {
                            bestValue = candidate
                            bestLabel = sourceLabel
                            bestFormulaText = fText
                            foundBetterFormula = true
                        }
                    }
                }
            }
        }

        val effectiveBase = if (!wearingArmor && foundBetterFormula) {
            breakdown.add(
                0,
                ArmorClassSourceEntry(
                    source = bestLabel,
                    formulaText = bestFormulaText,
                    value = bestValue
                )
            )
            if (shieldBonus != 0) {
                breakdown.add(
                    1,
                    ArmorClassSourceEntry(
                        source = "Shield",
                        flatBonus = shieldBonus
                    )
                )
            }
            bestValue + shieldBonus + totalFlatBonus
        } else {
            armorAndShieldBase + totalFlatBonus
        }

        return EffectiveArmorClass(
            baseAc = effectiveBase,
            totalAc = effectiveBase + sheet.tempAcBonus,
            activeFormulaLabel = if (!wearingArmor && foundBetterFormula) "$bestLabel ($bestFormulaText)" else "",
            usesNaturalOrUnarmored = !wearingArmor && foundBetterFormula,
            breakdown = breakdown
        )
    }

    fun computeEffectiveSaveModifiers(
        sheet: CharacterSheet,
        catalog: MergedCharacterCatalog
    ): EffectiveSaveModifiers {
        var grantAll = false
        var allBonus = 0
        val sources = mutableListOf<String>()

        if (sheet.autoSyncCompendium && catalog.classes.isNotEmpty()) {
            sheet.effectiveHitDice.forEach { entry ->
                if (entry.isCustomClass) return@forEach
                val lvl = entry.count.coerceIn(1, 20)
                val compClass = catalog.findClassByName(entry.className) ?: return@forEach
                val compSub = catalog.findSubclass(compClass, entry.subclassName)
                val allMods = compClass.saveModifiers + compSub?.saveModifiers.orEmpty()
                allMods.filter { it.minLevel <= lvl }.forEach { mod ->
                    val lbl = mod.label.ifBlank { compSub?.name ?: compClass.name }
                    if (mod.grantAllProficiencies) {
                        grantAll = true
                        if (lbl !in sources) sources.add(lbl)
                    }
                    val mappedKey = remapClassAbility(mod.bonusAbilityKey, compClass, entry)
                    if (mappedKey in DnDConstants.ABILITY_KEYS) {
                        val delta = maxOf(mod.minBonus, CharacterRules.abilityModifier(sheet, mappedKey))
                        if (delta != 0) {
                            allBonus += delta
                            sources.add("$lbl (${CharacterRules.formatModifier(delta)})")
                        }
                    }
                }
            }
        }

        sheet.equipment.filter { CharacterRules.areItemMagicBonusesActive(it) && it.allSavesBonus != 0 }.forEach { eq ->
            allBonus += eq.allSavesBonus
            sources.add("${eq.name} (${CharacterRules.formatModifier(eq.allSavesBonus)})")
        }

        return EffectiveSaveModifiers(
            grantAllProficiencies = grantAll,
            allSavesBonus = allBonus,
            sources = sources
        )
    }

    fun computeEffectiveStatus(
        sheet: CharacterSheet,
        catalog: MergedCharacterCatalog
    ): EffectiveCharacterStatus {
        val baseSenseRange = linkedMapOf<String, Int>()
        val senseBonusGrants = mutableListOf<Triple<String, CompendiumSenseGrant, String>>()
        val senseSources = linkedMapOf<String, MutableList<String>>()
        val senseManual = mutableSetOf<String>()

        val resistanceSources = linkedMapOf<String, MutableList<String>>()
        val resistanceManual = mutableSetOf<String>()
        val immunitySources = linkedMapOf<String, MutableList<String>>()
        val immunityManual = mutableSetOf<String>()
        val vulnerabilitySources = linkedMapOf<String, MutableList<String>>()
        val vulnerabilityManual = mutableSetOf<String>()
        val condImmSources = linkedMapOf<String, MutableList<String>>()
        val condImmManual = mutableSetOf<String>()

        fun addSource(map: LinkedHashMap<String, MutableList<String>>, key: String, source: String) {
            if (key.isBlank()) return
            val list = map.getOrPut(key) { mutableListOf() }
            if (source.isNotBlank() && source !in list) list.add(source)
        }

        fun collectGrants(
            sourceFallback: String,
            classLevel: Int,
            senses: List<CompendiumSenseGrant>,
            defenses: List<CompendiumDefenseGrant>
        ) {
            senses.filter { it.minLevel <= classLevel }.forEach { grant ->
                val sKey = grant.sense.trim().lowercase(Locale.ROOT)
                if (sKey !in DnDConstants.SENSE_KEYS) return@forEach
                val src = grant.label.ifBlank { sourceFallback }
                if (grant.bonusCells > 0) {
                    senseBonusGrants.add(Triple(sKey, grant, src))
                } else if (grant.rangeCells > 0) {
                    val prev = baseSenseRange[sKey] ?: 0
                    if (grant.rangeCells > prev) baseSenseRange[sKey] = grant.rangeCells
                    addSource(senseSources, sKey, src)
                }
            }
            defenses.filter { it.minLevel <= classLevel }.forEach { grant ->
                val src = grant.label.ifBlank { sourceFallback }
                val value = grant.value.trim()
                if (value.isEmpty()) return@forEach
                when (grant.kind.trim().lowercase(Locale.ROOT)) {
                    "resistance" -> addSource(resistanceSources, value, src)
                    "immunity" -> addSource(immunitySources, value, src)
                    "vulnerability" -> addSource(vulnerabilitySources, value, src)
                    "condition_immunity" -> addSource(condImmSources, value, src)
                }
            }
        }

        if (sheet.autoSyncCompendium && (catalog.races.isNotEmpty() || catalog.classes.isNotEmpty())) {
            val matchedRace = catalog.findRaceByName(sheet.race)
            if (matchedRace != null) {
                collectGrants(matchedRace.name, sheet.totalLevel, matchedRace.senses, matchedRace.defenses)
            }
            val selectedOptTags = sheet.features
                .mapNotNull { it.sourceTag.trim().lowercase(Locale.ROOT).takeIf { t -> t.startsWith("opt:") } }
                .toSet()

            sheet.effectiveHitDice.forEach { entry ->
                if (entry.isCustomClass) return@forEach
                val lvl = entry.count.coerceIn(1, 20)
                val compClass = catalog.findClassByName(entry.className) ?: return@forEach
                collectGrants(compClass.name, lvl, compClass.senses, compClass.defenses)

                val compSub = catalog.findSubclass(compClass, entry.subclassName)
                if (compSub != null) {
                    collectGrants(compSub.name, lvl, compSub.senses, compSub.defenses)
                    val compVariant = catalog.findSubclassVariant(compSub, entry.subclassVariant)
                    if (compVariant != null && lvl >= compSub.variantLevel) {
                        collectGrants(compVariant.name, lvl, compVariant.senses, compVariant.defenses)
                    }
                }

                val pools = compClass.featurePools + compSub?.featurePools.orEmpty()
                pools.forEach { pool ->
                    pool.options.forEach { opt ->
                        val exactTag = "opt:${entry.id}:${pool.id}:${opt.id}".lowercase(Locale.ROOT)
                        if (exactTag in selectedOptTags) {
                            collectGrants(opt.name, lvl, opt.senses, opt.defenses)
                        }
                    }
                }
            }
        }

        sheet.equipment.filter { CharacterRules.areItemMagicBonusesActive(it) && (it.senseGrants.isNotEmpty() || it.defenseGrants.isNotEmpty()) }.forEach { eq ->
            collectGrants(eq.name, sheet.totalLevel, eq.senseGrants, eq.defenseGrants)
        }

        if ("blind_fighting" in CharacterRules.activeFightingStyleIds(sheet)) {
            collectGrants(
                "Blind Fighting",
                sheet.totalLevel,
                listOf(CompendiumSenseGrant(sense = "blindsight", rangeCells = 2, label = "Blind Fighting")),
                emptyList()
            )
        }

        senseBonusGrants.forEach { (sKey, grant, src) ->
            val current = baseSenseRange[sKey] ?: 0
            val nextRange = if (current > 0) {
                current + grant.bonusCells
            } else {
                maxOf(current, grant.rangeCells)
            }
            if (nextRange > current) {
                baseSenseRange[sKey] = nextRange
                addSource(senseSources, sKey, src)
            }
        }

        sheet.customSenses.forEach { (rawKey, rawRange) ->
            val sKey = rawKey.trim().lowercase(Locale.ROOT)
            if (sKey in DnDConstants.SENSE_KEYS && rawRange > 0) {
                val prev = baseSenseRange[sKey] ?: 0
                if (rawRange > prev) {
                    baseSenseRange[sKey] = rawRange
                }
                senseManual.add(sKey)
            }
        }

        sheet.damageResistances.forEach { v ->
            val clean = v.trim()
            if (clean.isNotEmpty()) {
                resistanceSources.getOrPut(clean) { mutableListOf() }
                resistanceManual.add(clean)
            }
        }
        sheet.damageImmunities.forEach { v ->
            val clean = v.trim()
            if (clean.isNotEmpty()) {
                immunitySources.getOrPut(clean) { mutableListOf() }
                immunityManual.add(clean)
            }
        }
        sheet.damageVulnerabilities.forEach { v ->
            val clean = v.trim()
            if (clean.isNotEmpty()) {
                vulnerabilitySources.getOrPut(clean) { mutableListOf() }
                vulnerabilityManual.add(clean)
            }
        }
        sheet.conditionImmunities.forEach { v ->
            val clean = v.trim()
            if (clean.isNotEmpty()) {
                condImmSources.getOrPut(clean) { mutableListOf() }
                condImmManual.add(clean)
            }
        }

        val finalSenses = DnDConstants.SENSE_KEYS.mapNotNull { key ->
            val range = baseSenseRange[key] ?: 0
            if (range > 0) {
                EffectiveSenseEntry(
                    senseKey = key,
                    rangeCells = range,
                    sources = senseSources[key].orEmpty(),
                    isManual = key in senseManual
                )
            } else {
                null
            }
        }

        val immuneSetLower = immunitySources.keys.map { it.lowercase(Locale.ROOT) }.toSet()
        val finalResistances = resistanceSources.entries
            .filterNot { (k, _) -> k.lowercase(Locale.ROOT) in immuneSetLower }
            .map { (k, srcs) -> EffectiveDefenseEntry(k, srcs.toList(), k in resistanceManual) }
            .sortedBy { it.value.lowercase(Locale.ROOT) }
        val finalImmunities = immunitySources.entries
            .map { (k, srcs) -> EffectiveDefenseEntry(k, srcs.toList(), k in immunityManual) }
            .sortedBy { it.value.lowercase(Locale.ROOT) }
        val finalVulnerabilities = vulnerabilitySources.entries
            .map { (k, srcs) -> EffectiveDefenseEntry(k, srcs.toList(), k in vulnerabilityManual) }
            .sortedBy { it.value.lowercase(Locale.ROOT) }
        val finalCondImmunities = condImmSources.entries
            .map { (k, srcs) -> EffectiveDefenseEntry(k, srcs.toList(), k in condImmManual) }
            .sortedBy { it.value.lowercase(Locale.ROOT) }

        return EffectiveCharacterStatus(
            senses = finalSenses,
            resistances = finalResistances,
            immunities = finalImmunities,
            vulnerabilities = finalVulnerabilities,
            conditionImmunities = finalCondImmunities
        )
    }

    private fun mergeSubclassVariants(
        existing: List<CompendiumSubclassVariant>,
        incoming: List<CompendiumSubclassVariant>
    ): List<CompendiumSubclassVariant> {
        if (existing.isEmpty()) return incoming
        if (incoming.isEmpty()) return existing
        val byId = linkedMapOf<String, CompendiumSubclassVariant>()
        existing.forEach { v -> byId[v.id.lowercase(Locale.ROOT)] = v }
        incoming.forEach { v ->
            val key = v.id.lowercase(Locale.ROOT)
            val prev = byId[key]
            byId[key] = if (prev == null) {
                v
            } else {
                prev.copy(
                    name = v.name.ifBlank { prev.name },
                    description = v.description.ifBlank { prev.description },
                    features = if (v.features.isNotEmpty()) v.features else prev.features,
                    alwaysPreparedSpells = if (v.alwaysPreparedSpells.isNotEmpty()) v.alwaysPreparedSpells else prev.alwaysPreparedSpells,
                    expandedSpellList = (prev.expandedSpellList + v.expandedSpellList).distinctBy { it.trim().lowercase(Locale.ROOT) },
                    speedModifiers = if (v.speedModifiers.isNotEmpty()) v.speedModifiers else prev.speedModifiers,
                    senses = if (v.senses.isNotEmpty()) v.senses else prev.senses,
                    defenses = if (v.defenses.isNotEmpty()) v.defenses else prev.defenses,
                    armorFormulas = if (v.armorFormulas.isNotEmpty()) v.armorFormulas else prev.armorFormulas
                )
            }
        }
        return byId.values.toList()
    }

    private fun mergePools(
        existing: List<CompendiumFeaturePool>,
        incoming: List<CompendiumFeaturePool>
    ): List<CompendiumFeaturePool> {
        if (existing.isEmpty()) return incoming
        if (incoming.isEmpty()) return existing
        val byId = linkedMapOf<String, CompendiumFeaturePool>()
        existing.forEach { p -> byId[p.id.lowercase(Locale.ROOT)] = p }
        incoming.forEach { p ->
            val key = p.id.lowercase(Locale.ROOT)
            val prev = byId[key]
            if (prev == null) {
                byId[key] = p
            } else {
                val mergedOpts = linkedMapOf<String, CompendiumFeatureOption>()
                prev.options.forEach { o -> mergedOpts[o.id.lowercase(Locale.ROOT)] = o }
                p.options.forEach { o ->
                    val oKey = o.id.lowercase(Locale.ROOT)
                    val prevOpt = mergedOpts[oKey]
                    mergedOpts[oKey] = if (prevOpt != null) {
                        o.copy(
                            speedModifiers = if (o.speedModifiers.isNotEmpty()) o.speedModifiers else prevOpt.speedModifiers,
                            senses = if (o.senses.isNotEmpty()) o.senses else prevOpt.senses,
                            defenses = if (o.defenses.isNotEmpty()) o.defenses else prevOpt.defenses
                        )
                    } else {
                        o
                    }
                }
                byId[key] = prev.copy(
                    name = p.name.ifBlank { prev.name },
                    minLevel = minOf(prev.minLevel, p.minLevel),
                    choicesByLevel = if (p.choicesByLevel.isNotEmpty()) p.choicesByLevel else prev.choicesByLevel,
                    options = mergedOpts.values.toList()
                )
            }
        }
        return byId.values.toList()
    }

    private val STANDARD_CLASS_SAVING_THROWS: Map<String, List<String>> = mapOf(
        "artificer" to listOf("con", "int"),
        "barbarian" to listOf("str", "con"),
        "bard" to listOf("dex", "cha"),
        "cleric" to listOf("wis", "cha"),
        "druid" to listOf("int", "wis"),
        "fighter" to listOf("str", "con"),
        "monk" to listOf("str", "dex"),
        "paladin" to listOf("wis", "cha"),
        "ranger" to listOf("str", "dex"),
        "rogue" to listOf("dex", "int"),
        "sorcerer" to listOf("con", "cha"),
        "warlock" to listOf("wis", "cha"),
        "wizard" to listOf("int", "wis")
    )

    private data class StartingItemSpec(
        val equipmentId: String = "",
        val fallbackNameEn: String,
        val fallbackNameIt: String = fallbackNameEn,
        val quantity: Int = 1,
        val type: String = "Other"
    )

    private val STANDARD_CLASS_STARTING_EQUIPMENT: Map<String, List<StartingItemSpec>> = mapOf(
        "artificer" to listOf(
            StartingItemSpec("studded_leather", "Studded leather", "Cuoio borchiato", 1, "Armor"),
            StartingItemSpec("crossbow_light", "Crossbow, light", "Balestra leggera", 1, "Weapon"),
            StartingItemSpec("crossbow_bolts_20", "Crossbow bolts (20)", "Quadrelli da balestra (20)", 1, "Consumable"),
            StartingItemSpec("thieves_tools", "Thieves' tools", "Arnesi da scasso", 1, "Other"),
            StartingItemSpec("dungeoneers_pack", "Dungeoneer's Pack", "Dotazione da avventuriero", 1, "Other")
        ),
        "barbarian" to listOf(
            StartingItemSpec("greataxe", "Greataxe", "Ascia bipenne", 1, "Weapon"),
            StartingItemSpec("handaxe", "Handaxe", "Ascia", 2, "Weapon"),
            StartingItemSpec("javelin", "Javelin", "Giavellotto", 4, "Weapon"),
            StartingItemSpec("explorers_pack", "Explorer's Pack", "Dotazione da esploratore", 1, "Other")
        ),
        "bard" to listOf(
            StartingItemSpec("leather", "Leather", "Cuoio", 1, "Armor"),
            StartingItemSpec("rapier", "Rapier", "Stocco", 1, "Weapon"),
            StartingItemSpec("dagger", "Dagger", "Pugnale", 1, "Weapon"),
            StartingItemSpec("lute", "Musical Instrument: Lute", "Strumento musicale: Liuto", 1, "Other"),
            StartingItemSpec("diplomats_pack", "Diplomat's Pack", "Dotazione da diplomatico", 1, "Other")
        ),
        "cleric" to listOf(
            StartingItemSpec("scale_mail", "Scale mail", "Corazza a scaglie", 1, "Armor"),
            StartingItemSpec("shield", "Shield", "Scudo", 1, "Shield"),
            StartingItemSpec("mace", "Mace", "Mazza", 1, "Weapon"),
            StartingItemSpec("crossbow_light", "Crossbow, light", "Balestra leggera", 1, "Weapon"),
            StartingItemSpec("crossbow_bolts_20", "Crossbow bolts (20)", "Quadrelli da balestra (20)", 1, "Consumable"),
            StartingItemSpec("amulet", "Holy Symbol: Amulet", "Simbolo sacro: Amuleto", 1, "Other"),
            StartingItemSpec("priests_pack", "Priest's Pack", "Dotazione da sacerdote", 1, "Other")
        ),
        "druid" to listOf(
            StartingItemSpec("leather", "Leather", "Cuoio", 1, "Armor"),
            StartingItemSpec("shield", "Shield", "Scudo", 1, "Shield"),
            StartingItemSpec("scimitar", "Scimitar", "Scimitarra", 1, "Weapon"),
            StartingItemSpec("wooden_staff", "Druidic Focus: Wooden Staff", "Focus druidico: Bastone di legno", 1, "Other"),
            StartingItemSpec("explorers_pack", "Explorer's Pack", "Dotazione da esploratore", 1, "Other")
        ),
        "fighter" to listOf(
            StartingItemSpec("chain_mail", "Chain mail", "Cotta di maglia", 1, "Armor"),
            StartingItemSpec("shield", "Shield", "Scudo", 1, "Shield"),
            StartingItemSpec("longsword", "Longsword", "Spada lunga", 1, "Weapon"),
            StartingItemSpec("crossbow_light", "Crossbow, light", "Balestra leggera", 1, "Weapon"),
            StartingItemSpec("crossbow_bolts_20", "Crossbow bolts (20)", "Quadrelli da balestra (20)", 1, "Consumable"),
            StartingItemSpec("dungeoneers_pack", "Dungeoneer's Pack", "Dotazione da avventuriero", 1, "Other")
        ),
        "monk" to listOf(
            StartingItemSpec("shortsword", "Shortsword", "Spada corta", 1, "Weapon"),
            StartingItemSpec("dart", "Dart", "Dardo", 10, "Weapon"),
            StartingItemSpec("explorers_pack", "Explorer's Pack", "Dotazione da esploratore", 1, "Other")
        ),
        "paladin" to listOf(
            StartingItemSpec("chain_mail", "Chain mail", "Cotta di maglia", 1, "Armor"),
            StartingItemSpec("shield", "Shield", "Scudo", 1, "Shield"),
            StartingItemSpec("longsword", "Longsword", "Spada lunga", 1, "Weapon"),
            StartingItemSpec("javelin", "Javelin", "Giavellotto", 5, "Weapon"),
            StartingItemSpec("amulet", "Holy Symbol: Amulet", "Simbolo sacro: Amuleto", 1, "Other"),
            StartingItemSpec("explorers_pack", "Explorer's Pack", "Dotazione da esploratore", 1, "Other")
        ),
        "ranger" to listOf(
            StartingItemSpec("scale_mail", "Scale mail", "Corazza a scaglie", 1, "Armor"),
            StartingItemSpec("shortsword", "Shortsword", "Spada corta", 2, "Weapon"),
            StartingItemSpec("longbow", "Longbow", "Arco lungo", 1, "Weapon"),
            StartingItemSpec("arrows_20", "Arrows (20)", "Frecce (20)", 1, "Consumable"),
            StartingItemSpec("explorers_pack", "Explorer's Pack", "Dotazione da esploratore", 1, "Other")
        ),
        "rogue" to listOf(
            StartingItemSpec("leather", "Leather", "Cuoio", 1, "Armor"),
            StartingItemSpec("rapier", "Rapier", "Stocco", 1, "Weapon"),
            StartingItemSpec("shortbow", "Shortbow", "Arco corto", 1, "Weapon"),
            StartingItemSpec("arrows_20", "Arrows (20)", "Frecce (20)", 1, "Consumable"),
            StartingItemSpec("dagger", "Dagger", "Pugnale", 2, "Weapon"),
            StartingItemSpec("thieves_tools", "Thieves' tools", "Arnesi da scasso", 1, "Other"),
            StartingItemSpec("burglars_pack", "Burglar's Pack", "Dotazione da scassinatore", 1, "Other")
        ),
        "sorcerer" to listOf(
            StartingItemSpec("crossbow_light", "Crossbow, light", "Balestra leggera", 1, "Weapon"),
            StartingItemSpec("crossbow_bolts_20", "Crossbow bolts (20)", "Quadrelli da balestra (20)", 1, "Consumable"),
            StartingItemSpec("dagger", "Dagger", "Pugnale", 2, "Weapon"),
            StartingItemSpec("component_pouch", "Component pouch", "Borsa per componenti", 1, "Other"),
            StartingItemSpec("dungeoneers_pack", "Dungeoneer's Pack", "Dotazione da avventuriero", 1, "Other")
        ),
        "warlock" to listOf(
            StartingItemSpec("leather", "Leather", "Cuoio", 1, "Armor"),
            StartingItemSpec("crossbow_light", "Crossbow, light", "Balestra leggera", 1, "Weapon"),
            StartingItemSpec("crossbow_bolts_20", "Crossbow bolts (20)", "Quadrelli da balestra (20)", 1, "Consumable"),
            StartingItemSpec("dagger", "Dagger", "Pugnale", 2, "Weapon"),
            StartingItemSpec("component_pouch", "Component pouch", "Borsa per componenti", 1, "Other"),
            StartingItemSpec("scholars_pack", "Scholar's Pack", "Dotazione da studioso", 1, "Other")
        ),
        "wizard" to listOf(
            StartingItemSpec("quarterstaff", "Quarterstaff", "Bastone ferrato", 1, "Weapon"),
            StartingItemSpec("component_pouch", "Component pouch", "Borsa per componenti", 1, "Other"),
            StartingItemSpec("spellbook", "Spellbook", "Libro degli incantesimi", 1, "Other"),
            StartingItemSpec("scholars_pack", "Scholar's Pack", "Dotazione da studioso", 1, "Other")
        )
    )

    private val SKILL_NAME_TO_INDEX: Map<String, Int> = mapOf(
        "acrobatics" to 0, "acrobazia" to 0,
        "animal handling" to 1, "addestrare animali" to 1,
        "arcana" to 2, "arcano" to 2,
        "athletics" to 3, "atletica" to 3,
        "stealth" to 4, "furtività" to 4, "furtivita" to 4,
        "investigation" to 5, "indagare" to 5,
        "deception" to 6, "inganno" to 6,
        "intimidation" to 7, "intimidire" to 7,
        "performance" to 8, "intrattenere" to 8,
        "insight" to 9, "intuizione" to 9,
        "medicine" to 10, "medicina" to 10,
        "nature" to 11, "natura" to 11,
        "perception" to 12, "percezione" to 12,
        "persuasion" to 13, "persuasione" to 13,
        "sleight of hand" to 14, "rapidità di mano" to 14, "rapidita di mano" to 14,
        "religion" to 15, "religione" to 15,
        "survival" to 16, "sopravvivenza" to 16,
        "history" to 17, "storia" to 17
    )

    private val TOOL_NAME_ALIAS_TO_EQ_ID: Map<String, String> = mapOf(
        "dagger" to "dagger", "daggers" to "dagger", "pugnale" to "dagger", "pugnali" to "dagger",
        "quarterstaff" to "quarterstaff", "bastone ferrato" to "quarterstaff",
        "club" to "club", "randello" to "club",
        "sickle" to "sickle", "falcetto" to "sickle",
        "shortbow" to "shortbow", "arco corto" to "shortbow",
        "longbow" to "longbow", "arco lungo" to "longbow",
        "shortsword" to "shortsword", "spada corta" to "shortsword",
        "longsword" to "longsword", "spada lunga" to "longsword",
        "rapier" to "rapier", "stocco" to "rapier",
        "scimitar" to "scimitar", "scimitarra" to "scimitar",
        "mace" to "mace", "mazza" to "mace",
        "javelin" to "javelin", "javelins" to "javelin", "giavellotto" to "javelin", "giavellotti" to "javelin",
        "handaxe" to "handaxe", "handaxes" to "handaxe", "ascia" to "handaxe",
        "greataxe" to "greataxe", "ascia bipenne" to "greataxe",
        "shield" to "shield", "scudo" to "shield",
        "leather armor" to "leather", "leather" to "leather", "cuoio" to "leather", "armatura di cuoio" to "leather",
        "studded leather" to "studded_leather", "cuoio borchiato" to "studded_leather",
        "chain mail" to "chain_mail", "cotta di maglia" to "chain_mail",
        "scale mail" to "scale_mail", "corazza a scaglie" to "scale_mail",
        "pouch" to "pouch", "belt pouch" to "pouch", "borsa" to "pouch", "scarsella" to "pouch",
        "component pouch" to "component_pouch", "borsa per componenti" to "component_pouch",
        "backpack" to "backpack", "zaino" to "backpack",
        "crowbar" to "crowbar", "piede di porco" to "crowbar",
        "torch" to "torch", "torches" to "torch", "torcia" to "torch", "torce" to "torch",
        "lantern" to "lantern_hooded", "bullseye lantern" to "lantern_bullseye",
        "bedroll" to "bedroll", "giaciglio" to "bedroll",
        "ink" to "ink_1_ounce_bottle", "bottle of ink" to "ink_1_ounce_bottle", "boccetta d'inchiostro" to "ink_1_ounce_bottle",
        "ink pen" to "ink_pen", "pennino" to "ink_pen",
        "parchment" to "parchment_one_sheet", "pergamena" to "parchment_one_sheet",
        "traveler's clothes" to "clothes_travelers", "set of traveler's clothes" to "clothes_travelers",
        "abito da viaggio" to "clothes_travelers", "vesti da viaggio" to "clothes_travelers",
        "common clothes" to "clothes_common", "set of common clothes" to "clothes_common",
        "abiti comuni" to "clothes_common", "abito comune" to "clothes_common",
        "fine clothes" to "clothes_fine", "set of fine clothes" to "clothes_fine",
        "abiti eleganti" to "clothes_fine", "abito elegante" to "clothes_fine",
        "costume" to "clothes_costume", "costume clothes" to "clothes_costume",
        "holy symbol" to "amulet", "simbolo sacro" to "amulet",
        "prayer book" to "book", "libro di preghiere" to "book", "book" to "book", "libro" to "book",
        "spellbook" to "spellbook", "libro degli incantesimi" to "spellbook",
        "shovel" to "shovel", "pala" to "shovel",
        "iron pot" to "pot_iron", "pentola di ferro" to "pot_iron",
        "rope" to "rope_hempen_50_feet", "hempen rope" to "rope_hempen_50_feet", "corda" to "rope_hempen_50_feet",
        "thieves' tools" to "thieves_tools", "arnesi da scasso" to "thieves_tools",
        "disguise kit" to "disguise_kit", "kit da camuffamento" to "disguise_kit", "trucco per camuffamento" to "disguise_kit",
        "forgery kit" to "forgery_kit", "kit da falsificazione" to "forgery_kit", "kit da falsario" to "forgery_kit",
        "herbalism kit" to "herbalism_kit", "borsa da erborista" to "herbalism_kit",
        "healer's kit" to "healers_kit", "borsa del guaritore" to "healers_kit",
        "alchemist's supplies" to "alchemists_supplies", "scorte da alchimista" to "alchemists_supplies",
        "smith's tools" to "smiths_tools", "strumenti da fabbro" to "smiths_tools",
        "tinker's tools" to "tinkers_tools", "strumenti da riparatore" to "tinkers_tools",
        "cartographer's tools" to "cartographers_tools", "strumenti da cartografo" to "cartographers_tools",
        "navigator's tools" to "navigators_tools", "strumenti da navigatore" to "navigators_tools",
        "signet ring" to "signet_ring", "anello con sigillo" to "signet_ring",
        "trinket" to "trinket", "gingillo" to "trinket",
        "stick of incense" to "incense", "sticks of incense" to "incense", "bastoncino d'incenso" to "incense"
    )

    private data class StandardClassProficiencies(
        val armors: List<String> = emptyList(),
        val weapons: List<String> = emptyList(),
        val specificWeaponsEn: List<String> = emptyList(),
        val specificWeaponsIt: List<String> = emptyList(),
        val toolsEn: List<String> = emptyList(),
        val toolsIt: List<String> = emptyList()
    )

    private val STANDARD_CLASS_PROFICIENCIES: Map<String, StandardClassProficiencies> = mapOf(
        "artificer" to StandardClassProficiencies(
            armors = listOf("Light", "Medium", "Shields"),
            weapons = listOf("Simple"),
            toolsEn = listOf("Thieves' tools", "Tinker's tools", "Artisan's tools (your choice)"),
            toolsIt = listOf("Arnesi da scasso", "Strumenti da riparatore", "Set da artigiano a tua scelta")
        ),
        "barbarian" to StandardClassProficiencies(
            armors = listOf("Light", "Medium", "Shields"),
            weapons = listOf("Simple", "Martial")
        ),
        "bard" to StandardClassProficiencies(
            armors = listOf("Light"),
            weapons = listOf("Simple"),
            specificWeaponsEn = listOf("Crossbow, hand", "Longsword", "Rapier", "Shortsword"),
            specificWeaponsIt = listOf("Balestra a mano", "Spada lunga", "Stocco", "Spada corta"),
            toolsEn = listOf("Set of 3 musical instruments (your choice)"),
            toolsIt = listOf("Set di 3 strumenti musicali a tua scelta")
        ),
        "cleric" to StandardClassProficiencies(
            armors = listOf("Light", "Medium", "Shields"),
            weapons = listOf("Simple")
        ),
        "druid" to StandardClassProficiencies(
            armors = listOf("Light", "Medium", "Shields"),
            specificWeaponsEn = listOf("Club", "Dagger", "Dart", "Javelin", "Mace", "Quarterstaff", "Scimitar", "Sickle", "Sling", "Spear"),
            specificWeaponsIt = listOf("Randello", "Pugnale", "Dardo", "Giavellotto", "Mazza", "Bastone ferrato", "Scimitarra", "Falcetto", "Fionda", "Lancia"),
            toolsEn = listOf("Herbalism kit"),
            toolsIt = listOf("Borsa da erborista")
        ),
        "fighter" to StandardClassProficiencies(
            armors = listOf("Light", "Medium", "Heavy", "Shields"),
            weapons = listOf("Simple", "Martial")
        ),
        "monk" to StandardClassProficiencies(
            weapons = listOf("Simple"),
            specificWeaponsEn = listOf("Shortsword"),
            specificWeaponsIt = listOf("Spada corta"),
            toolsEn = listOf("Artisan's tools or musical instrument (your choice)"),
            toolsIt = listOf("Set da artigiano o strumento musicale a tua scelta")
        ),
        "paladin" to StandardClassProficiencies(
            armors = listOf("Light", "Medium", "Heavy", "Shields"),
            weapons = listOf("Simple", "Martial")
        ),
        "ranger" to StandardClassProficiencies(
            armors = listOf("Light", "Medium", "Shields"),
            weapons = listOf("Simple", "Martial")
        ),
        "rogue" to StandardClassProficiencies(
            armors = listOf("Light"),
            weapons = listOf("Simple"),
            specificWeaponsEn = listOf("Crossbow, hand", "Longsword", "Rapier", "Shortsword"),
            specificWeaponsIt = listOf("Balestra a mano", "Spada lunga", "Stocco", "Spada corta"),
            toolsEn = listOf("Thieves' tools"),
            toolsIt = listOf("Arnesi da scasso")
        ),
        "sorcerer" to StandardClassProficiencies(
            specificWeaponsEn = listOf("Dagger", "Dart", "Sling", "Quarterstaff", "Crossbow, light"),
            specificWeaponsIt = listOf("Pugnale", "Dardo", "Fionda", "Bastone ferrato", "Balestra leggera")
        ),
        "warlock" to StandardClassProficiencies(
            armors = listOf("Light"),
            weapons = listOf("Simple")
        ),
        "wizard" to StandardClassProficiencies(
            specificWeaponsEn = listOf("Dagger", "Dart", "Sling", "Quarterstaff", "Crossbow, light"),
            specificWeaponsIt = listOf("Pugnale", "Dardo", "Fionda", "Bastone ferrato", "Balestra leggera")
        )
    )

    private data class StandardBonusProficiencyGrant(
        val minLevel: Int = 1,
        val armors: List<String> = emptyList(),
        val weapons: List<String> = emptyList(),
        val specificWeaponsEn: List<String> = emptyList(),
        val specificWeaponsIt: List<String> = emptyList(),
        val toolsEn: List<String> = emptyList(),
        val toolsIt: List<String> = emptyList(),
        val skills: List<String> = emptyList()
    )

    // Matches the official 5e SRD Multiclassing Proficiencies table (+ Artificer)
    private val STANDARD_MULTICLASS_PROFICIENCIES: Map<String, StandardClassProficiencies> = mapOf(
        "artificer" to StandardClassProficiencies(
            armors = listOf("Light", "Medium", "Shields"),
            toolsEn = listOf("Thieves' tools", "Tinker's tools"),
            toolsIt = listOf("Arnesi da scasso", "Strumenti da riparatore")
        ),
        "barbarian" to StandardClassProficiencies(
            armors = listOf("Shields"),
            weapons = listOf("Simple", "Martial")
        ),
        "bard" to StandardClassProficiencies(
            armors = listOf("Light"),
            toolsEn = listOf("1 musical instrument (your choice)"),
            toolsIt = listOf("1 strumento musicale a tua scelta")
        ),
        "cleric" to StandardClassProficiencies(
            armors = listOf("Light", "Medium", "Shields")
        ),
        "druid" to StandardClassProficiencies(
            armors = listOf("Light", "Medium", "Shields")
        ),
        "fighter" to StandardClassProficiencies(
            armors = listOf("Light", "Medium", "Shields"),
            weapons = listOf("Simple", "Martial")
        ),
        "monk" to StandardClassProficiencies(
            weapons = listOf("Simple"),
            specificWeaponsEn = listOf("Shortsword"),
            specificWeaponsIt = listOf("Spada corta")
        ),
        "paladin" to StandardClassProficiencies(
            armors = listOf("Light", "Medium", "Shields"),
            weapons = listOf("Simple", "Martial")
        ),
        "ranger" to StandardClassProficiencies(
            armors = listOf("Light", "Medium", "Shields"),
            weapons = listOf("Simple", "Martial")
        ),
        "rogue" to StandardClassProficiencies(
            armors = listOf("Light"),
            toolsEn = listOf("Thieves' tools"),
            toolsIt = listOf("Arnesi da scasso")
        ),
        "sorcerer" to StandardClassProficiencies(),
        "warlock" to StandardClassProficiencies(
            armors = listOf("Light"),
            weapons = listOf("Simple")
        ),
        "wizard" to StandardClassProficiencies()
    )

    private val STANDARD_SUBCLASS_PROFICIENCIES: Map<Pair<String, String>, List<StandardBonusProficiencyGrant>> = mapOf(
        ("artificer" to "alchemist") to listOf(
            StandardBonusProficiencyGrant(3, toolsEn = listOf("Alchemist's supplies"), toolsIt = listOf("Scorte da alchimista"))
        ),
        ("artificer" to "armorer") to listOf(
            StandardBonusProficiencyGrant(3, armors = listOf("Heavy"), toolsEn = listOf("Smith's tools"), toolsIt = listOf("Strumenti da fabbro"))
        ),
        ("artificer" to "artillerist") to listOf(
            StandardBonusProficiencyGrant(3, toolsEn = listOf("Woodcarver's tools"), toolsIt = listOf("Strumenti da intagliatore"))
        ),
        ("artificer" to "battle_smith") to listOf(
            StandardBonusProficiencyGrant(3, weapons = listOf("Martial"), toolsEn = listOf("Smith's tools"), toolsIt = listOf("Strumenti da fabbro"))
        ),
        ("bard" to "college_of_swords") to listOf(
            StandardBonusProficiencyGrant(3, armors = listOf("Medium"), specificWeaponsEn = listOf("Scimitar"), specificWeaponsIt = listOf("Scimitarra"))
        ),
        ("bard" to "college_of_valor") to listOf(
            StandardBonusProficiencyGrant(3, armors = listOf("Medium", "Shields"), weapons = listOf("Martial"))
        ),
        ("cleric" to "life") to listOf(
            StandardBonusProficiencyGrant(1, armors = listOf("Heavy"))
        ),
        ("cleric" to "death_domain") to listOf(
            StandardBonusProficiencyGrant(1, weapons = listOf("Martial"))
        ),
        ("cleric" to "forge_domain") to listOf(
            StandardBonusProficiencyGrant(1, armors = listOf("Heavy"), toolsEn = listOf("Smith's tools"), toolsIt = listOf("Strumenti da fabbro"))
        ),
        ("cleric" to "nature_domain") to listOf(
            StandardBonusProficiencyGrant(1, armors = listOf("Heavy"))
        ),
        ("cleric" to "order_domain") to listOf(
            StandardBonusProficiencyGrant(1, armors = listOf("Heavy"))
        ),
        ("cleric" to "tempest_domain") to listOf(
            StandardBonusProficiencyGrant(1, armors = listOf("Heavy"), weapons = listOf("Martial"))
        ),
        ("cleric" to "twilight_domain") to listOf(
            StandardBonusProficiencyGrant(1, armors = listOf("Heavy"), weapons = listOf("Martial"))
        ),
        ("cleric" to "war_domain") to listOf(
            StandardBonusProficiencyGrant(1, armors = listOf("Heavy"), weapons = listOf("Martial"))
        ),
        ("fighter" to "battle_master") to listOf(
            StandardBonusProficiencyGrant(3, toolsEn = listOf("Artisan's tools (your choice)"), toolsIt = listOf("Set da artigiano a tua scelta"))
        ),
        ("fighter" to "rune_knight") to listOf(
            StandardBonusProficiencyGrant(3, toolsEn = listOf("Smith's tools"), toolsIt = listOf("Strumenti da fabbro"))
        ),
        ("monk" to "way_of_mercy") to listOf(
            StandardBonusProficiencyGrant(
                3,
                toolsEn = listOf("Herbalism kit"),
                toolsIt = listOf("Borsa da erborista"),
                skills = listOf("Insight", "Medicine")
            )
        ),
        ("monk" to "way_of_the_drunken_master") to listOf(
            StandardBonusProficiencyGrant(
                3,
                toolsEn = listOf("Brewer's supplies"),
                toolsIt = listOf("Scorte da birraio"),
                skills = listOf("Performance")
            )
        ),
        ("rogue" to "assassin") to listOf(
            StandardBonusProficiencyGrant(
                3,
                toolsEn = listOf("Disguise kit", "Poisoner's kit"),
                toolsIt = listOf("Kit da camuffamento", "Kit da avvelenatore")
            )
        ),
        ("rogue" to "mastermind") to listOf(
            StandardBonusProficiencyGrant(
                3,
                toolsEn = listOf("Disguise kit", "Forgery kit", "Gaming set (your choice)"),
                toolsIt = listOf("Kit da camuffamento", "Kit da falsario", "Set da gioco a tua scelta")
            )
        ),
        ("warlock" to "the_hexblade") to listOf(
            StandardBonusProficiencyGrant(1, armors = listOf("Medium", "Shields"), weapons = listOf("Martial"))
        ),
        ("wizard" to "bladesinging") to listOf(
            StandardBonusProficiencyGrant(
                2,
                armors = listOf("Light"),
                toolsEn = listOf("1 one-handed melee weapon (your choice)"),
                toolsIt = listOf("1 arma da mischia a una mano a tua scelta"),
                skills = listOf("Performance")
            )
        )
    )

    private fun isClassAutoToolTag(tag: String): Boolean =
        tag.startsWith("cls_tool:") || tag.startsWith("mc_tool:") || tag.startsWith("sub_tool:")

    fun syncAllClassProficiencies(
        sheet: CharacterSheet,
        catalog: MergedCharacterCatalog,
        language: AppLanguage
    ): CharacterSheet {
        val entries = sheet.effectiveHitDice
        val desiredArmorsSet = linkedSetOf<String>()
        val desiredWeaponsSet = linkedSetOf<String>()
        val desiredOtherWeapons = mutableListOf<String>()
        val desiredOtherWeaponsLower = linkedSetOf<String>()
        val desiredSkillIndicesSet = linkedSetOf<Int>()
        val desiredTaggedTools = linkedMapOf<String, String>() // tag -> default display name

        fun addOtherWeapon(raw: String) {
            val clean = raw.trim()
            val low = clean.lowercase(Locale.ROOT)
            if (clean.isNotEmpty() && low !in desiredOtherWeaponsLower) {
                desiredOtherWeaponsLower.add(low)
                desiredOtherWeapons.add(clean)
            }
        }

        entries.forEachIndexed { classIdx, entry ->
            if (entry.isCustomClass) return@forEachIndexed
            val rawName = entry.className.trim()
            if (rawName.isEmpty()) return@forEachIndexed
            val compClass = catalog.findClassByName(rawName)
            val canonicalId = SpellcastingProgression.canonicalClassId(compClass?.id?.ifBlank { compClass.name } ?: rawName)
            val classLevel = entry.count.coerceIn(1, 20)

            // 1. Class proficiencies (full for first class, SRD multiclass table for subsequent classes)
            if (classIdx == 0) {
                val fb = STANDARD_CLASS_PROFICIENCIES[canonicalId]
                val armors = compClass?.armorProficiencies?.takeIf { it.isNotEmpty() } ?: fb?.armors.orEmpty()
                val weapons = compClass?.weaponProficiencies?.takeIf { it.isNotEmpty() } ?: fb?.weapons.orEmpty()
                val specWeapons = compClass?.specificWeaponProficiencies?.takeIf { it.isNotEmpty() }
                    ?: if (language == AppLanguage.ITALIAN) fb?.specificWeaponsIt.orEmpty() else fb?.specificWeaponsEn.orEmpty()
                val tools = compClass?.toolProficiencies?.takeIf { it.isNotEmpty() }
                    ?: if (language == AppLanguage.ITALIAN) fb?.toolsIt.orEmpty() else fb?.toolsEn.orEmpty()

                desiredArmorsSet.addAll(armors)
                desiredWeaponsSet.addAll(weapons)
                specWeapons.forEach(::addOtherWeapon)
                tools.forEachIndexed { idx, t ->
                    val clean = t.trim()
                    if (clean.isNotEmpty()) desiredTaggedTools["cls_tool:$canonicalId:$idx"] = clean
                }
            } else {
                val mc = STANDARD_MULTICLASS_PROFICIENCIES[canonicalId]
                if (mc != null) {
                    desiredArmorsSet.addAll(mc.armors)
                    desiredWeaponsSet.addAll(mc.weapons)
                    val specWeapons = if (language == AppLanguage.ITALIAN) mc.specificWeaponsIt else mc.specificWeaponsEn
                    val tools = if (language == AppLanguage.ITALIAN) mc.toolsIt else mc.toolsEn
                    specWeapons.forEach(::addOtherWeapon)
                    tools.forEachIndexed { idx, t ->
                        val clean = t.trim()
                        if (clean.isNotEmpty()) desiredTaggedTools["mc_tool:$canonicalId:$idx"] = clean
                    }
                }
            }

            // 2. Subclass bonus proficiencies (respecting minLevel)
            if (entry.subclassName.isNotBlank()) {
                val compSub = catalog.findSubclass(compClass, entry.subclassName)
                val normSubId = (compSub?.id?.ifBlank { slug(compSub.name) } ?: slug(entry.subclassName)).lowercase(Locale.ROOT)
                val compBps = compSub?.bonusProficiencies?.filter { it.minLevel <= classLevel }.orEmpty()
                val fbBps = STANDARD_SUBCLASS_PROFICIENCIES[canonicalId to normSubId]
                    ?.filter { it.minLevel <= classLevel }
                    .orEmpty()

                var subToolIdx = 0
                if (compBps.isNotEmpty()) {
                    compBps.forEach { bp ->
                        desiredArmorsSet.addAll(bp.armorProficiencies)
                        desiredWeaponsSet.addAll(bp.weaponProficiencies)
                        bp.specificWeaponProficiencies.forEach(::addOtherWeapon)
                        bp.skillProficiencies.forEach { sk ->
                            SKILL_NAME_TO_INDEX[sk.trim().lowercase(Locale.ROOT)]?.let(desiredSkillIndicesSet::add)
                        }
                        bp.toolProficiencies.forEach { t ->
                            val clean = t.trim()
                            if (clean.isNotEmpty()) {
                                desiredTaggedTools["sub_tool:$canonicalId:$normSubId:$subToolIdx"] = clean
                                subToolIdx += 1
                            }
                        }
                    }
                } else {
                    fbBps.forEach { bp ->
                        desiredArmorsSet.addAll(bp.armors)
                        desiredWeaponsSet.addAll(bp.weapons)
                        val specWeapons = if (language == AppLanguage.ITALIAN) bp.specificWeaponsIt else bp.specificWeaponsEn
                        val tools = if (language == AppLanguage.ITALIAN) bp.toolsIt else bp.toolsEn
                        specWeapons.forEach(::addOtherWeapon)
                        bp.skills.forEach { sk ->
                            SKILL_NAME_TO_INDEX[sk.trim().lowercase(Locale.ROOT)]?.let(desiredSkillIndicesSet::add)
                        }
                        tools.forEach { t ->
                            val clean = t.trim()
                            if (clean.isNotEmpty()) {
                                desiredTaggedTools["sub_tool:$canonicalId:$normSubId:$subToolIdx"] = clean
                                subToolIdx += 1
                            }
                        }
                    }
                }
            }
        }

        val targetArmors = desiredArmorsSet.toList()
        val targetWeapons = desiredWeaponsSet.toList()
        val targetOtherWeapons = desiredOtherWeapons
        val targetSkills = desiredSkillIndicesSet.toList()

        // Diff armor proficiencies
        val updatedArmors = sheet.armorProficiencies.toMutableMap()
        sheet.autoArmorProficiencies.forEach { oldKey ->
            if (oldKey !in desiredArmorsSet) updatedArmors[oldKey] = false
        }
        desiredArmorsSet.forEach { key -> updatedArmors[key] = true }

        // Diff weapon category proficiencies
        val updatedWeapons = sheet.weaponProficiencies.toMutableMap()
        sheet.autoWeaponProficiencies.forEach { oldKey ->
            if (oldKey !in desiredWeaponsSet) updatedWeapons[oldKey] = false
        }
        desiredWeaponsSet.forEach { key -> updatedWeapons[key] = true }

        // Diff specific weapon proficiencies (preserving manual ones)
        val oldAutoWeaponsLower = sheet.autoOtherWeaponProficiencies.map { it.trim().lowercase(Locale.ROOT) }.toSet()
        val keptManualWeapons = sheet.otherWeaponProficiencies.filterNot { w ->
            val low = w.trim().lowercase(Locale.ROOT)
            low in oldAutoWeaponsLower && low !in desiredOtherWeaponsLower
        }
        val updatedOtherWeapons = (keptManualWeapons + targetOtherWeapons).distinctBy { it.trim().lowercase(Locale.ROOT) }

        // Diff subclass skill proficiencies (preserving manual & background ones)
        val updatedSkills = sheet.skills.toMutableMap()
        sheet.autoSubclassSkills.forEach { oldIdx ->
            if (oldIdx !in desiredSkillIndicesSet && oldIdx !in sheet.autoBackgroundSkills) {
                if ((updatedSkills[oldIdx.toString()] ?: 0) == 2) {
                    updatedSkills[oldIdx.toString()] = 0
                }
            }
        }
        desiredSkillIndicesSet.forEach { newIdx ->
            if ((updatedSkills[newIdx.toString()] ?: 0) < 2) {
                updatedSkills[newIdx.toString()] = 2
            }
        }

        // Diff tagged class/multiclass/subclass tools (preserving renamed placeholders for active tags & all non-class tools)
        val existingTools = sheet.effectiveToolProficiencies
        val nonClassTools = existingTools.filterNot { isClassAutoToolTag(it.sourceTag) }
        val existingAutoByTag = existingTools
            .filter { isClassAutoToolTag(it.sourceTag) }
            .associateBy { it.sourceTag }
        val seenToolNamesLower = nonClassTools.map { it.name.trim().lowercase(Locale.ROOT) }.toMutableSet()

        val desiredToolEntries = desiredTaggedTools.mapNotNull { (tag, defaultName) ->
            existingAutoByTag[tag]?.also {
                seenToolNamesLower.add(it.name.trim().lowercase(Locale.ROOT))
            } ?: run {
                val low = defaultName.lowercase(Locale.ROOT)
                val isChoicePlaceholder = low.contains("choice") || low.contains("scelta")
                if (!isChoicePlaceholder && low in seenToolNamesLower) {
                    return@mapNotNull null
                }
                seenToolNamesLower.add(low)
                ToolProficiency(
                    name = defaultName,
                    proficiencyLevel = 2,
                    abilityKey = "",
                    sourceTag = tag
                )
            }
        }
        val combinedTools = (nonClassTools + desiredToolEntries).distinctBy {
            it.sourceTag.ifBlank { it.name.trim().lowercase(Locale.ROOT) }
        }
        val combinedToolNames = combinedTools.map { it.name }

        return if (
            updatedArmors != sheet.armorProficiencies ||
            targetArmors != sheet.autoArmorProficiencies ||
            updatedWeapons != sheet.weaponProficiencies ||
            targetWeapons != sheet.autoWeaponProficiencies ||
            updatedOtherWeapons != sheet.otherWeaponProficiencies ||
            targetOtherWeapons != sheet.autoOtherWeaponProficiencies ||
            updatedSkills != sheet.skills ||
            targetSkills != sheet.autoSubclassSkills ||
            combinedTools != sheet.toolEntries
        ) {
            sheet.copy(
                armorProficiencies = updatedArmors,
                autoArmorProficiencies = targetArmors,
                weaponProficiencies = updatedWeapons,
                autoWeaponProficiencies = targetWeapons,
                otherWeaponProficiencies = updatedOtherWeapons,
                autoOtherWeaponProficiencies = targetOtherWeapons,
                skills = updatedSkills,
                autoSubclassSkills = targetSkills,
                toolEntries = combinedTools,
                toolProficiencies = combinedToolNames
            )
        } else {
            sheet
        }
    }

    fun syncFirstClassProficiencies(
        sheet: CharacterSheet,
        catalog: MergedCharacterCatalog,
        language: AppLanguage
    ): CharacterSheet = syncAllClassProficiencies(sheet, catalog, language)

    fun syncFirstClassSavingThrows(
        sheet: CharacterSheet,
        catalog: MergedCharacterCatalog
    ): CharacterSheet {
        val firstClass = sheet.effectiveHitDice.firstOrNull() ?: return sheet
        if (firstClass.isCustomClass) return sheet
        val rawName = firstClass.className.trim()
        if (rawName.isEmpty()) return sheet
        val compClass = catalog.findClassByName(rawName)
        val canonicalId = SpellcastingProgression.canonicalClassId(compClass?.id?.ifBlank { compClass.name } ?: rawName)
        val targetSaves = compClass?.savingThrows?.takeIf { it.isNotEmpty() }
            ?: STANDARD_CLASS_SAVING_THROWS[canonicalId].orEmpty()
        if (targetSaves.isEmpty()) return sheet
        if (targetSaves == sheet.autoSaveProficiencies) return sheet

        val updatedSaves = sheet.saves.toMutableMap()
        sheet.autoSaveProficiencies.forEach { oldKey ->
            if (oldKey !in targetSaves) {
                updatedSaves[oldKey] = false
            }
        }
        targetSaves.forEach { key ->
            updatedSaves[key] = true
        }
        return sheet.copy(
            saves = updatedSaves,
            autoSaveProficiencies = targetSaves
        )
    }

    fun syncBackgroundProficiencies(
        sheet: CharacterSheet,
        catalog: MergedCharacterCatalog
    ): CharacterSheet {
        val bg = catalog.findBackgroundByName(sheet.background)
        if (bg == null) {
            if (sheet.autoBackgroundSkills.isEmpty() && sheet.toolEntries.none { it.sourceTag.startsWith("bg_tool:") }) {
                return sheet
            }
            val cleanedSkills = sheet.skills.toMutableMap()
            sheet.autoBackgroundSkills.forEach { idx ->
                val cur = cleanedSkills[idx.toString()] ?: 0
                if (cur == 2) cleanedSkills[idx.toString()] = 0
            }
            val cleanedTools = sheet.effectiveToolProficiencies.filterNot { it.sourceTag.startsWith("bg_tool:") }
            return sheet.copy(
                skills = cleanedSkills,
                autoBackgroundSkills = emptyList(),
                toolEntries = cleanedTools,
                toolProficiencies = cleanedTools.map { it.name }
            )
        }

        // 1. Parse background skill proficiencies
        val skillNames = bg.skillProficiencies.ifEmpty {
            val featDesc = bg.features.firstOrNull {
                it.id.equals("skill_proficiencies", ignoreCase = true)
            }?.description.orEmpty()
            extractSkillNamesFromDescription(featDesc)
        }
        val targetSkillIndices = skillNames
            .mapNotNull { SKILL_NAME_TO_INDEX[it.trim().lowercase(Locale.ROOT)] }
            .distinct()

        val updatedSkills = sheet.skills.toMutableMap()
        var nextAutoSkills = sheet.autoBackgroundSkills
        if (targetSkillIndices != sheet.autoBackgroundSkills) {
            sheet.autoBackgroundSkills.forEach { oldIdx ->
                if (oldIdx !in targetSkillIndices) {
                    val cur = updatedSkills[oldIdx.toString()] ?: 0
                    if (cur == 2) updatedSkills[oldIdx.toString()] = 0
                }
            }
            targetSkillIndices.forEach { newIdx ->
                val cur = updatedSkills[newIdx.toString()] ?: 0
                if (cur < 2) updatedSkills[newIdx.toString()] = 2
            }
            nextAutoSkills = targetSkillIndices
        }

        // 2. Parse background tool proficiencies
        val rawToolNames = bg.toolProficiencies.ifEmpty {
            val featDesc = bg.features.firstOrNull {
                it.id.equals("tool_proficiencies", ignoreCase = true)
            }?.description.orEmpty()
            extractToolNamesFromDescription(featDesc)
        }
        val prefix = "bg_tool:${bg.id}:"
        val existingTools = sheet.effectiveToolProficiencies
        val manualAndOtherTools = existingTools.filterNot { it.sourceTag.startsWith("bg_tool:") }
        val existingSameBgByTag = existingTools
            .filter { it.sourceTag.startsWith(prefix) }
            .associateBy { it.sourceTag }

        val desiredBgTools = rawToolNames.mapNotNull { rawTool ->
            val clean = rawTool.trim().replace(Regex("^(?:one|two|a|an|un|una|due)\\s+", RegexOption.IGNORE_CASE), "")
                .trim().trimEnd('.')
            if (clean.isBlank()) return@mapNotNull null
            val tag = "$prefix${slug(clean)}"
            existingSameBgByTag[tag]?.copy(name = clean) ?: ToolProficiency(
                name = clean,
                proficiencyLevel = 2,
                abilityKey = "",
                sourceTag = tag
            )
        }

        val combinedTools = (manualAndOtherTools + desiredBgTools).distinctBy {
            it.sourceTag.ifBlank { it.name.trim().lowercase(Locale.ROOT) }
        }
        val toolNamesList = combinedTools.map { it.name }

        return if (
            updatedSkills != sheet.skills ||
            nextAutoSkills != sheet.autoBackgroundSkills ||
            combinedTools != sheet.toolEntries
        ) {
            sheet.copy(
                skills = updatedSkills,
                autoBackgroundSkills = nextAutoSkills,
                toolEntries = combinedTools,
                toolProficiencies = toolNamesList
            )
        } else {
            sheet
        }
    }

    private fun extractSkillNamesFromDescription(desc: String): List<String> {
        if (desc.isBlank()) return emptyList()
        val lower = desc.lowercase(Locale.ROOT)
        return SKILL_NAME_TO_INDEX.keys
            .filter { key ->
                Regex("(?<![\\p{L}])${Regex.escape(key)}(?![\\p{L}])").containsMatchIn(lower)
            }
            .distinctBy { SKILL_NAME_TO_INDEX[it] }
    }

    private fun extractToolNamesFromDescription(desc: String): List<String> {
        val clean = desc.trim()
        if (clean.isBlank()) return emptyList()
        val lower = clean.lowercase(Locale.ROOT)
        if (lower in setOf("none", "nessuna", "nessuno", "—", "-")) return emptyList()
        // If it lists "X or Y" / "one type of ..." / "un tipo di ...", take the first concrete choice or clean phrase
        val firstClause = clean
            .split(Regex("\\s+(?:or|oppure)\\s+", RegexOption.IGNORE_CASE))
            .firstOrNull()
            .orEmpty()
        return firstClause
            .split(Regex(",|\\s+(?:and|e)\\s+", RegexOption.IGNORE_CASE))
            .map { it.trim().trimEnd('.', ';') }
            .filter { token ->
                val tLow = token.lowercase(Locale.ROOT)
                token.isNotBlank() &&
                    !tLow.contains("your choice") &&
                    !tLow.contains("a tua scelta") &&
                    !tLow.startsWith("one ") &&
                    !tLow.startsWith("two ") &&
                    !tLow.startsWith("any ")
            }
    }

    fun syncStartingEquipment(
        sheet: CharacterSheet,
        catalog: MergedCharacterCatalog,
        equipmentCompendiums: List<EquipmentCompendium>,
        includeClass: Boolean = true,
        includeBackground: Boolean = true,
        language: AppLanguage = AppLanguage.ENGLISH
    ): CharacterSheet {
        val byId = linkedMapOf<String, it.dnd.scheda.domain.model.CompendiumEquipment>()
        val byName = linkedMapOf<String, it.dnd.scheda.domain.model.CompendiumEquipment>()
        equipmentCompendiums.forEach { comp ->
            comp.items.forEach { eq ->
                val idLow = eq.id.trim().lowercase(Locale.ROOT)
                val nameLow = eq.name.trim().lowercase(Locale.ROOT)
                if (idLow.isNotEmpty()) byId.putIfAbsent(idLow, eq)
                if (nameLow.isNotEmpty()) byName.putIfAbsent(nameLow, eq)
            }
        }

        var workingEquipment = sheet.equipment.toMutableList()
        var workingGold = sheet.gold
        val grantedTags = sheet.grantedStartingEquipmentTags.toMutableList()

        // 1. Starting equipment for First Class
        if (includeClass) {
            val firstClass = sheet.effectiveHitDice.firstOrNull()
            if (firstClass != null && !firstClass.isCustomClass) {
            val className = firstClass.className.trim()
            val compClass = catalog.findClassByName(className)
            val classId = compClass?.id?.ifBlank { slug(compClass.name) }
                ?: SpellcastingProgression.canonicalClassId(className).takeIf { className.isNotEmpty() }
                ?: ""
            if (classId.isNotEmpty()) {
                val clsGrantKey = "cls:$classId"
                if (clsGrantKey !in grantedTags) {
                    // Remove old auto-granted starting class gear when swapping starting class
                    val oldClsGrant = grantedTags.firstOrNull { it.startsWith("cls:") && it != clsGrantKey }
                    if (oldClsGrant != null) {
                        val oldId = oldClsGrant.removePrefix("cls:")
                        workingEquipment.removeAll { it.sourceTag.startsWith("start_cls:$oldId:") }
                        grantedTags.remove(oldClsGrant)
                    }

                    val canonicalId = SpellcastingProgression.canonicalClassId(compClass?.id?.ifBlank { compClass.name } ?: className)
                    val classItems: List<StartingItemSpec> = if (compClass != null && compClass.startingEquipment.isNotEmpty()) {
                        parseEquipmentTextItems(compClass.startingEquipment.joinToString(", ")).first
                    } else {
                        STANDARD_CLASS_STARTING_EQUIPMENT[canonicalId].orEmpty()
                    }
                    classItems.forEach { spec ->
                        val item = resolveStartingEquipmentItem(
                            spec = spec,
                            tagPrefix = "start_cls:$classId:",
                            byId = byId,
                            byName = byName,
                            language = language
                        )
                        mergeStartingItemIntoList(workingEquipment, item)
                    }
                    grantedTags.add(clsGrantKey)
                }
            }
            }
        }

        // 2. Starting equipment for Background
        if (includeBackground) {
            val bg = catalog.findBackgroundByName(sheet.background)
            if (bg != null) {
                val bgGrantKey = "bg:${bg.id}"
                if (bgGrantKey !in grantedTags) {
                    val oldBgGrant = grantedTags.firstOrNull { it.startsWith("bg:") && it != bgGrantKey }
                    if (oldBgGrant != null) {
                        val oldId = oldBgGrant.removePrefix("bg:")
                        workingEquipment.removeAll { it.sourceTag.startsWith("start_bg:$oldId:") }
                        grantedTags.remove(oldBgGrant)
                    }

                    val rawText = if (bg.startingEquipment.isNotEmpty()) {
                        bg.startingEquipment.joinToString(", ")
                    } else {
                        bg.features.firstOrNull { it.id.equals("equipment", ignoreCase = true) }?.description.orEmpty()
                    }
                    val (bgItems, parsedGold) = parseEquipmentTextItems(rawText)
                    bgItems.forEach { spec ->
                        val item = resolveStartingEquipmentItem(
                            spec = spec,
                            tagPrefix = "start_bg:${bg.id}:",
                            byId = byId,
                            byName = byName,
                            language = language
                        )
                        mergeStartingItemIntoList(workingEquipment, item)
                    }
                    if (parsedGold > 0) {
                        workingGold += parsedGold
                    }
                    grantedTags.add(bgGrantKey)
                }
            }
        }

        return if (
            workingEquipment != sheet.equipment ||
            workingGold != sheet.gold ||
            grantedTags != sheet.grantedStartingEquipmentTags
        ) {
            sheet.copy(
                equipment = workingEquipment,
                gold = workingGold,
                grantedStartingEquipmentTags = grantedTags
            )
        } else {
            sheet
        }
    }

    private fun resolveStartingEquipmentItem(
        spec: StartingItemSpec,
        tagPrefix: String,
        byId: Map<String, it.dnd.scheda.domain.model.CompendiumEquipment>,
        byName: Map<String, it.dnd.scheda.domain.model.CompendiumEquipment>,
        language: AppLanguage
    ): EquipmentItem {
        val eqMatch = byId[spec.equipmentId.lowercase(Locale.ROOT)]
            ?: byName[spec.fallbackNameEn.lowercase(Locale.ROOT)]
            ?: byName[spec.fallbackNameIt.lowercase(Locale.ROOT)]
            ?: TOOL_NAME_ALIAS_TO_EQ_ID[spec.fallbackNameEn.lowercase(Locale.ROOT)]?.let { byId[it] }
        if (eqMatch != null) {
            val base = eqMatch.toEquipmentItem(isBuiltIn = true)
            val qty = maxOf(1, spec.quantity)
            return base.copy(
                quantity = if (base.type == "Consumable" || base.type == "Other") maxOf(base.quantity, qty) else qty,
                sourceTag = "${tagPrefix}eq:${eqMatch.id.trim()}"
            )
        }
        val displayName = if (language == AppLanguage.ITALIAN) spec.fallbackNameIt else spec.fallbackNameEn
        return EquipmentItem(
            name = displayName,
            type = spec.type,
            quantity = maxOf(1, spec.quantity),
            sourceTag = "$tagPrefix${slug(spec.fallbackNameEn)}"
        )
    }

    private fun mergeStartingItemIntoList(
        list: MutableList<EquipmentItem>,
        item: EquipmentItem
    ) {
        val isStackable = item.type == "Consumable" || item.type == "Other"
        if (isStackable) {
            val matchIdx = list.indexOfFirst { existing ->
                existing.type == item.type &&
                    existing.name.trim().equals(item.name.trim(), ignoreCase = true) &&
                    existing.usesPerUnit == item.usesPerUnit
            }
            if (matchIdx >= 0) {
                val existing = list[matchIdx]
                list[matchIdx] = existing.copy(
                    quantity = maxOf(0, existing.quantity) + maxOf(1, item.quantity)
                )
                return
            }
        }
        list.add(item)
    }

    private fun parseEquipmentTextItems(rawText: String): Pair<List<StartingItemSpec>, Int> {
        if (rawText.isBlank()) return emptyList<StartingItemSpec>() to 0
        // Trim trailing background feature blurbs if concatenated (e.g. "Longevity ..." in Astral Drifter)
        val clean = rawText
            .replace(Regex("\\s*\\([^)]*\\)"), "")
            .trim()

        var gold = 0
        val specs = mutableListOf<StartingItemSpec>()

        val tokens = clean
            .split(Regex(",|\\s+(?:and|e)\\s+(?=[a-zA-Z0-9])", RegexOption.IGNORE_CASE))
            .map { it.trim().trimEnd('.', ';') }
            .filter { it.isNotBlank() }

        for (rawToken in tokens) {
            var token = rawToken
            // Extract gold coins like "containing 15 gp" or "con 15 mo" or "15 gp"
            val coinMatch = Regex("(\\d+)\\s*(?:gp|mo)\\b", RegexOption.IGNORE_CASE).find(token)
            if (coinMatch != null) {
                gold += coinMatch.groupValues[1].toIntOrNull() ?: 0
                token = token
                    .replace(Regex("(?:containing|with|con)?\\s*\\d+\\s*(?:gp|mo)\\b", RegexOption.IGNORE_CASE), "")
                    .trim()
                if (token.isBlank()) continue
            }

            // Pick first option if "X or Y" / "X o Y" / "X oppure Y"
            token = token
                .split(Regex("\\s+(?:or|o|oppure)\\s+", RegexOption.IGNORE_CASE))
                .firstOrNull()
                .orEmpty()
                .trim()
            if (token.isBlank()) continue

            // Parse leading quantity or article ("a ", "an ", "un ", "una ", "5 ", "two ", etc.)
            var qty = 1
            val numMatch = Regex("^(\\d+)\\s+(.+)$").find(token)
            if (numMatch != null) {
                qty = (numMatch.groupValues[1].toIntOrNull() ?: 1).coerceIn(1, 999)
                token = numMatch.groupValues[2].trim()
            } else {
                token = token.replace(
                    Regex("^(?:a|an|one|un['’]?|una|uno|some|del|della|dei|delle)\\s+", RegexOption.IGNORE_CASE),
                    ""
                ).trim()
            }
            if (token.isBlank()) continue

            val cleanName = token.replaceFirstChar { it.titlecase(Locale.ROOT) }
            val eqId = TOOL_NAME_ALIAS_TO_EQ_ID[token.lowercase(Locale.ROOT)].orEmpty()
            specs.add(
                StartingItemSpec(
                    equipmentId = eqId,
                    fallbackNameEn = cleanName,
                    fallbackNameIt = cleanName,
                    quantity = qty,
                    type = "Other"
                )
            )
        }
        return specs to gold
    }

    private fun featureKey(feat: CompendiumFeatureTemplate): String =
        feat.id.trim().lowercase(Locale.ROOT).ifBlank { slug(feat.name) }

    private fun slug(raw: String): String =
        raw.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").trim('_')
}
