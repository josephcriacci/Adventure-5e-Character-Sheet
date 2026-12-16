package it.dnd.scheda.domain.rules

import it.dnd.scheda.domain.model.AppLanguage
import it.dnd.scheda.domain.model.CharacterCompendium
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.CompendiumBackground
import it.dnd.scheda.domain.model.CompendiumClass
import it.dnd.scheda.domain.model.CompendiumFeatureOption
import it.dnd.scheda.domain.model.CompendiumFeaturePool
import it.dnd.scheda.domain.model.CompendiumFeatureTemplate
import it.dnd.scheda.domain.model.CompendiumInitiativeBonus
import it.dnd.scheda.domain.model.CompendiumRace
import it.dnd.scheda.domain.model.CompendiumSaveModifier
import it.dnd.scheda.domain.model.CompendiumSpeedModifier
import it.dnd.scheda.domain.model.CompendiumSpell
import it.dnd.scheda.domain.model.CompendiumSubclass
import it.dnd.scheda.domain.model.CompendiumSubclassSpellGrant
import it.dnd.scheda.domain.model.CompendiumSubclassVariant
import it.dnd.scheda.domain.model.EquipmentCompendium
import it.dnd.scheda.domain.model.FeatureItem
import it.dnd.scheda.domain.model.HitDieEntry
import it.dnd.scheda.domain.model.SpellCompendium
import it.dnd.scheda.domain.model.SpellItem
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
    val breakdown: List<SpeedBreakdownEntry> = emptyList()
)

data class EffectiveInitiative(
    val total: Int,
    val autoBonus: Int,
    val breakdown: List<Pair<String, Int>> = emptyList()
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
                racesByKey[key] = race
            }
            comp.backgrounds.forEach { bg ->
                val key = bg.id.ifBlank { bg.name }.lowercase(Locale.ROOT)
                backgroundsByKey[key] = bg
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
                        }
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

        catalog.findRaceByName(raceName)?.let { race ->
            race.traits.forEach { trait ->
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
            val level = entry.count.coerceIn(1, 20)
            val compClass = catalog.findClassByName(entry.className)
            if (compClass != null) {
                compClass.features
                    .filter { it.minLevel <= level }
                    .forEach { feat ->
                        val tag = "cls:${entry.id}:${compClass.id}:${featureKey(feat)}"
                        desired.add(
                            feat.toFeatureItem(
                                category = "Class Feature",
                                classId = entry.id,
                                sourceTag = tag
                            )
                        )
                    }
                val compSub = catalog.findSubclass(compClass, entry.subclassName)
                if (compSub != null) {
                    if (compSub.features.isNotEmpty()) {
                        compSub.features
                            .filter { it.minLevel <= level }
                            .forEach { feat ->
                                val tag = "sub:${entry.id}:${compSub.id}:${featureKey(feat)}"
                                desired.add(
                                    feat.toFeatureItem(
                                        category = "Class Feature",
                                        classId = entry.id,
                                        sourceTag = tag
                                    )
                                )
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
                                desired.add(
                                    feat.toFeatureItem(
                                        category = "Class Feature",
                                        classId = entry.id,
                                        sourceTag = tag
                                    )
                                )
                            }
                    }
                }
            }
        }

        val validPoolKeys = mutableSetOf<Pair<String, String>>()
        classEntries.forEach { entry ->
            val level = entry.count.coerceIn(1, 20)
            val compClass = catalog.findClassByName(entry.className)
            if (compClass != null) {
                compClass.featurePools
                    .filter { it.maxChoicesForLevel(level) > 0 }
                    .forEach { pool -> validPoolKeys.add(entry.id to pool.id.lowercase(Locale.ROOT)) }
                val compSub = catalog.findSubclass(compClass, entry.subclassName)
                compSub?.featurePools
                    ?.filter { it.maxChoicesForLevel(level) > 0 }
                    ?.forEach { pool -> validPoolKeys.add(entry.id to pool.id.lowercase(Locale.ROOT)) }
            }
        }

        val desiredByTag = desired.associateBy { it.sourceTag }
        val desiredTags = desiredByTag.keys

        // Keep all manual features (blank sourceTag), still-valid auto-generated features,
        // and user-chosen pool options (opt:<entryId>:<poolId>:<optId>) whose pool is still active.
        // Backfill newly added threshold/level_x5 scaling rules onto existing unedited compendium features.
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
                val needsValueBackfill = target.valueByLevel.isNotEmpty() && feat.valueByLevel != target.valueByLevel
                if (
                    needsThresholdBackfill ||
                    needsRechargeBackfill ||
                    needsMultiplierBackfill ||
                    needsProfBackfill ||
                    needsValueBackfill
                ) {
                    feat.copy(
                        isPassive = if (needsProfBackfill) target.isPassive else feat.isPassive,
                        unlimitedUses = if (needsProfBackfill) target.unlimitedUses else feat.unlimitedUses,
                        useScaling = if (needsThresholdBackfill || needsMultiplierBackfill || needsProfBackfill) {
                            target.useScaling
                        } else {
                            feat.useScaling
                        },
                        baseUses = if (needsMultiplierBackfill || needsProfBackfill) target.baseUses else feat.baseUses,
                        usesByLevel = when {
                            needsProfBackfill -> target.usesByLevel
                            needsThresholdBackfill -> target.usesByLevel
                            else -> feat.usesByLevel
                        },
                        recharge = if (needsProfBackfill) target.recharge else feat.recharge,
                        rechargeByLevel = if (needsRechargeBackfill) target.rechargeByLevel else feat.rechargeByLevel,
                        valueByLevel = if (needsValueBackfill) target.valueByLevel else feat.valueByLevel
                    )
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

        return if (
            localizedRace != sheet.race ||
            localizedBg != sheet.background ||
            localizedHitDice != sheet.hitDice ||
            localizedFeatures != sheet.features
        ) {
            sheet.copy(
                race = localizedRace,
                background = localizedBg,
                hitDice = localizedHitDice,
                features = localizedFeatures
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
            val key = when {
                tag.startsWith("eq:") -> tag.removePrefix("eq:").trim().lowercase(Locale.ROOT)
                tag.isEmpty() -> nameToId[item.name.trim().lowercase(Locale.ROOT)] ?: return@map item
                else -> return@map item
            }
            val target = byId[key] ?: return@map item
            val nextTag = "eq:${target.id.trim()}"
            val nextName = target.name.trim()
            val nextDesc = target.description.trim()
            val nextProps = if (item.type == "Weapon") target.properties.trim() else item.properties
            if (item.name != nextName || item.description != nextDesc || item.properties != nextProps || item.sourceTag != nextTag) {
                item.copy(name = nextName, description = nextDesc, properties = nextProps, sourceTag = nextTag)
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
        applyExhaustion: Boolean = true
    ): EffectiveSpeeds {
        fun applyExh(walk: Int, swim: Int, climb: Int, fly: Int): List<Int> {
            if (!applyExhaustion) return listOf(walk, swim, climb, fly)
            return when {
                sheet.exhaustionLevel >= 5 -> listOf(0, 0, 0, 0)
                sheet.exhaustionLevel >= 2 -> listOf(walk / 2, swim / 2, climb / 2, fly / 2)
                else -> listOf(walk, swim, climb, fly)
            }
        }

        if (catalog.races.isEmpty() && catalog.classes.isEmpty()) {
            val (ew, es, ec, ef) = applyExh(sheet.speed, sheet.swimSpeed, sheet.climbSpeed, sheet.flySpeed)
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
                exhaustionZeroed = applyExhaustion && sheet.exhaustionLevel >= 5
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
        val preExhWalk = if (hasAutoEffect) (autoWalk + sheet.speedBonus).coerceIn(0, 200) else sheet.speed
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
        if (catalog.findRaceByName(sheet.race) == null) return sheet
        val eff = computeEffectiveSpeeds(sheet, catalog, applyExhaustion = false)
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
        if (catalog.races.isEmpty() && catalog.classes.isEmpty()) {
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
            val lvl = entry.count.coerceIn(1, 20)
            val compClass = catalog.findClassByName(entry.className)
            val compSub = catalog.findSubclass(compClass, entry.subclassName)
            compClass?.initiativeBonuses?.filter { it.minLevel <= lvl }?.forEach { b ->
                considerBonus(compClass.name, b)
            }
            compSub?.initiativeBonuses?.filter { it.minLevel <= lvl }?.forEach { b ->
                considerBonus(compSub.name, b)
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

    fun computeEffectiveSaveModifiers(
        sheet: CharacterSheet,
        catalog: MergedCharacterCatalog
    ): EffectiveSaveModifiers {
        if (catalog.classes.isEmpty()) return EffectiveSaveModifiers()
        var grantAll = false
        var allBonus = 0
        val sources = mutableListOf<String>()

        sheet.effectiveHitDice.forEach { entry ->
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
                if (mod.bonusAbilityKey in DnDConstants.ABILITY_KEYS) {
                    val delta = maxOf(mod.minBonus, CharacterRules.abilityModifier(sheet, mod.bonusAbilityKey))
                    if (delta != 0) {
                        allBonus += delta
                        sources.add("$lbl (${CharacterRules.formatModifier(delta)})")
                    }
                }
            }
        }

        return EffectiveSaveModifiers(
            grantAllProficiencies = grantAll,
            allSavesBonus = allBonus,
            sources = sources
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
                    speedModifiers = if (v.speedModifiers.isNotEmpty()) v.speedModifiers else prev.speedModifiers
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
                    mergedOpts[oKey] = if (prevOpt != null && o.speedModifiers.isEmpty() && prevOpt.speedModifiers.isNotEmpty()) {
                        o.copy(speedModifiers = prevOpt.speedModifiers)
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

    private fun featureKey(feat: CompendiumFeatureTemplate): String =
        feat.id.trim().lowercase(Locale.ROOT).ifBlank { slug(feat.name) }

    private fun slug(raw: String): String =
        raw.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").trim('_')
}
