package it.dnd.scheda.domain.rules

import it.dnd.scheda.domain.model.AppLanguage
import it.dnd.scheda.domain.model.CharacterCompendium
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.CompendiumBackground
import it.dnd.scheda.domain.model.CompendiumClass
import it.dnd.scheda.domain.model.CompendiumFeatureTemplate
import it.dnd.scheda.domain.model.CompendiumRace
import it.dnd.scheda.domain.model.CompendiumSpell
import it.dnd.scheda.domain.model.CompendiumSubclass
import it.dnd.scheda.domain.model.EquipmentCompendium
import it.dnd.scheda.domain.model.FeatureItem
import it.dnd.scheda.domain.model.HitDieEntry
import it.dnd.scheda.domain.model.SpellCompendium
import java.util.Locale
import java.util.UUID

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
                        // Never overwrite a subclass that already has detailed features with an empty placeholder stub
                        if (prevSub == null || s.features.isNotEmpty() || prevSub.features.isEmpty()) {
                            mergedSubclasses[skey] = s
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
                        subclasses = mergedSubclasses.values.toList()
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
                }
            }
        }

        val desiredByTag = desired.associateBy { it.sourceTag }
        val desiredTags = desiredByTag.keys

        // Keep all manual features (blank sourceTag) and any still-valid auto-generated features.
        // Backfill newly added threshold/level_x5 scaling rules onto existing unedited compendium features.
        val kept = existingFeatures.filter { feat ->
            feat.sourceTag.isBlank() || feat.sourceTag in desiredTags
        }.map { feat ->
            val target = desiredByTag[feat.sourceTag]
            if (target != null && !feat.customText) {
                val needsThresholdBackfill = target.usesByLevel.isNotEmpty() && feat.usesByLevel.isEmpty()
                val needsRechargeBackfill = target.rechargeByLevel.isNotEmpty() && feat.rechargeByLevel.isEmpty()
                val needsMultiplierBackfill = target.useScaling == "level_x5" && feat.useScaling == "none"
                if (needsThresholdBackfill || needsRechargeBackfill || needsMultiplierBackfill) {
                    feat.copy(
                        useScaling = if (needsThresholdBackfill || needsMultiplierBackfill) target.useScaling else feat.useScaling,
                        baseUses = if (needsMultiplierBackfill) target.baseUses else feat.baseUses,
                        usesByLevel = if (needsThresholdBackfill) target.usesByLevel else feat.usesByLevel,
                        rechargeByLevel = if (needsRechargeBackfill) target.rechargeByLevel else feat.rechargeByLevel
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
            cls.subclasses.forEach { sub ->
                val sid = sub.id.lowercase(Locale.ROOT)
                sub.features.forEach { f -> targetFeatures[Triple("sub", sid, featureKey(f))] = f }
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
            val nextSubName = if (clsId != null && targetCls != null && entry.subclassName.isNotBlank()) {
                val subId = subclassNameToId[clsId to entry.subclassName.trim().lowercase(Locale.ROOT)]
                subId?.let { id -> targetCls.subclasses.firstOrNull { it.id.equals(id, ignoreCase = true) }?.name }
                    ?: entry.subclassName
            } else {
                entry.subclassName
            }
            if (nextClassName != entry.className || nextSubName != entry.subclassName) {
                entry.copy(className = nextClassName, subclassName = nextSubName)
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
                    if (feat.name != newName || feat.description != newDesc || feat.sourceTag != newTag) {
                        feat.copy(name = newName, description = newDesc, sourceTag = newTag)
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
                    if (
                        feat.name != newName ||
                        feat.description != newDesc ||
                        feat.sourceTag != newTag ||
                        needsThresholdBackfill ||
                        needsRechargeBackfill ||
                        needsMultiplierBackfill
                    ) {
                        feat.copy(
                            name = newName,
                            description = newDesc,
                            sourceTag = newTag,
                            useScaling = if (needsThresholdBackfill || needsMultiplierBackfill) target.useScaling else feat.useScaling,
                            baseUses = if (needsMultiplierBackfill) target.baseUses else feat.baseUses,
                            usesByLevel = if (needsThresholdBackfill) target.usesByLevel else feat.usesByLevel,
                            rechargeByLevel = if (needsRechargeBackfill) target.rechargeByLevel else feat.rechargeByLevel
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

    fun localizeSpells(
        sheet: CharacterSheet,
        targetCompendiums: List<SpellCompendium>,
        referenceCompendiums: List<SpellCompendium> = targetCompendiums
    ): CharacterSheet {
        if (targetCompendiums.isEmpty()) return sheet
        val byId = linkedMapOf<String, CompendiumSpell>()
        targetCompendiums.forEach { comp ->
            comp.spells.forEach { spell ->
                val key = spell.id.trim().lowercase(Locale.ROOT)
                if (key.isNotEmpty()) byId[key] = spell
            }
        }
        if (byId.isEmpty()) return sheet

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
            val key = when {
                tag.startsWith("sp:") -> tag.removePrefix("sp:").trim().lowercase(Locale.ROOT)
                tag.isEmpty() -> nameToId[spell.name.trim().lowercase(Locale.ROOT)] ?: return@map spell
                else -> return@map spell
            }
            val target = byId[key] ?: return@map spell
            val nextTag = "sp:${target.id.trim()}"
            val nextName = target.name.trim()
            val nextDesc = target.description.trim()
            if (spell.name != nextName || spell.description != nextDesc || spell.sourceTag != nextTag) {
                spell.copy(name = nextName, description = nextDesc, sourceTag = nextTag)
            } else {
                spell
            }
        }
        return if (localizedSpells != sheet.spells) sheet.copy(spells = localizedSpells) else sheet
    }

    private fun featureKey(feat: CompendiumFeatureTemplate): String =
        feat.id.trim().lowercase(Locale.ROOT).ifBlank { slug(feat.name) }

    private fun slug(raw: String): String =
        raw.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").trim('_')
}
