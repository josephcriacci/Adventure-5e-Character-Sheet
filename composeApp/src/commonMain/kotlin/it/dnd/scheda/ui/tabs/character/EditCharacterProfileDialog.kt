package it.dnd.scheda.ui.tabs.character

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.domain.model.CharacterCompendium
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.EquipmentCompendium
import it.dnd.scheda.domain.model.HitDieEntry
import it.dnd.scheda.domain.model.SpellCompendium
import it.dnd.scheda.domain.rules.CharacterCompendiumSync
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.domain.rules.EffectiveSpeeds
import it.dnd.scheda.domain.rules.MergedCharacterCatalog
import it.dnd.scheda.domain.rules.SpeedBreakdownEntry
import it.dnd.scheda.domain.rules.SpellcastingProgression
import it.dnd.scheda.platform.PlatformBridge
import it.dnd.scheda.ui.components.AppCheckRow
import it.dnd.scheda.ui.components.AppIntField
import it.dnd.scheda.ui.components.AppTextField
import it.dnd.scheda.ui.components.CharacterPortrait
import it.dnd.scheda.ui.components.DropdownSelector
import it.dnd.scheda.ui.components.FormDialog
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.i18n.AppStrings
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors
import java.util.Locale
import java.util.UUID

private data class HitDieDraft(
    val id: String = UUID.randomUUID().toString(),
    val className: String = "",
    val subclassName: String = "",
    val subclassVariant: String = "",
    val useCustomClass: Boolean = true,
    val useCustomSubclass: Boolean = false,
    val showCustomizeFields: Boolean = false,
    val dieSizeIdx: Int = 1, // default d8
    val count: Int = 1,
    val casterTypeIdx: Int = 0, // 0 = None, 1 = Prepared Caster, 2 = Innate Caster
    val isHalfCaster: Boolean = false,
    val castingAbilityIdx: Int = 0, // default Intelligence
    val preparedSpellLimit: Int = 0,
    val preparedSpellBonus: Int = 0,
    val cantripLimit: Int = 0
) {
    val isSpellcaster: Boolean get() = casterTypeIdx != 0
    val isPreparedCaster: Boolean get() = casterTypeIdx == 1
}

private data class CharacterProfileDraft(
    val name: String,
    val race: String,
    val useCustomRace: Boolean,
    val background: String,
    val useCustomBackground: Boolean,
    val sizeIdx: Int,
    val hitDice: List<HitDieDraft>,
    val hpMax: Int,
    val speedText: String,
    val swimSpeedText: String,
    val climbSpeedText: String,
    val flySpeedText: String,
    val speedBonusText: String,
    val swimSpeedBonusText: String,
    val climbSpeedBonusText: String,
    val flySpeedBonusText: String,
    val portraitUri: String,
    val hasCompanions: Boolean,
    val autoSyncCompendiumFeatures: Boolean = true,
    val applyStartingEquipment: Boolean = true
) {
    val totalLevel: Int
        get() = hitDice.sumOf { maxOf(1, it.count) }.coerceAtLeast(1)
}

private fun CharacterSheet.toProfileDraft(
    distanceUnit: DistanceUnit,
    strings: AppStrings,
    catalog: MergedCharacterCatalog
): CharacterProfileDraft {
    val initialEntries = effectiveHitDice.map { entry ->
        val matchedClass = catalog.findClassByName(entry.className)
        val matchedSubclass = catalog.findSubclass(matchedClass, entry.subclassName)
        HitDieDraft(
            id = entry.id.ifBlank { UUID.randomUUID().toString() },
            className = entry.className,
            subclassName = entry.subclassName,
            subclassVariant = entry.subclassVariant,
            useCustomClass = entry.isCustomClass || (entry.className.isNotBlank() && matchedClass == null),
            useCustomSubclass = entry.subclassName.isNotBlank() && matchedSubclass == null,
            showCustomizeFields = false,
            dieSizeIdx = DnDConstants.HIT_DIE_SIZES.indexOf(entry.dieSize).coerceAtLeast(0),
            count = entry.count.coerceAtLeast(1),
            casterTypeIdx = when {
                !entry.isSpellcaster -> 0
                entry.isPreparedCaster -> 1
                else -> 2
            },
            isHalfCaster = entry.isHalfCaster,
            castingAbilityIdx = DnDConstants.CASTING_ABILITY_KEYS.indexOf(entry.castingAbility).coerceAtLeast(0),
            preparedSpellLimit = entry.preparedSpellLimit,
            preparedSpellBonus = entry.preparedSpellBonus,
            cantripLimit = entry.cantripLimit
        )
    }

    val defaultMediumIdx = DnDConstants.CREATURE_SIZES.indexOf("Medium").coerceAtLeast(0)
    val resolvedSizeIdx = DnDConstants.CREATURE_SIZES.indexOf(size).let {
        if (it >= 0) it else defaultMediumIdx
    }
    val matchedRace = catalog.findRaceByName(race)
    val matchedBg = catalog.findBackgroundByName(background)

    return CharacterProfileDraft(
        name = name,
        race = race,
        useCustomRace = matchedRace == null,
        background = background,
        useCustomBackground = background.isNotBlank() && matchedBg == null,
        sizeIdx = resolvedSizeIdx,
        hitDice = initialEntries,
        hpMax = hpMax,
        speedText = distanceUnit.format(speed, includeUnit = false, strings = strings),
        swimSpeedText = distanceUnit.format(swimSpeed, includeUnit = false, strings = strings),
        climbSpeedText = distanceUnit.format(climbSpeed, includeUnit = false, strings = strings),
        flySpeedText = distanceUnit.format(flySpeed, includeUnit = false, strings = strings),
        speedBonusText = if (speedBonus != 0) distanceUnit.formatSigned(speedBonus, includeUnit = false, strings = strings) else "0",
        swimSpeedBonusText = if (swimSpeedBonus != 0) distanceUnit.formatSigned(swimSpeedBonus, includeUnit = false, strings = strings) else "0",
        climbSpeedBonusText = if (climbSpeedBonus != 0) distanceUnit.formatSigned(climbSpeedBonus, includeUnit = false, strings = strings) else "0",
        flySpeedBonusText = if (flySpeedBonus != 0) distanceUnit.formatSigned(flySpeedBonus, includeUnit = false, strings = strings) else "0",
        portraitUri = portraitUri,
        hasCompanions = effectiveHasCompanions,
        autoSyncCompendiumFeatures = autoSyncCompendium,
        applyStartingEquipment = true
    )
}

private fun CharacterSheet.applyProfileDraft(
    draft: CharacterProfileDraft,
    distanceUnit: DistanceUnit,
    strings: AppStrings,
    catalog: MergedCharacterCatalog,
    spellCompendiums: List<SpellCompendium>,
    equipmentCompendiums: List<EquipmentCompendium>
): CharacterSheet {
    val rawEntries = draft.hitDice
        .map { item ->
            HitDieEntry(
                id = item.id.ifBlank { UUID.randomUUID().toString() },
                className = item.className.trim(),
                subclassName = item.subclassName.trim(),
                subclassVariant = item.subclassVariant.trim(),
                dieSize = DnDConstants.HIT_DIE_SIZES[item.dieSizeIdx],
                count = item.count.coerceIn(1, 20),
                isSpellcaster = item.isSpellcaster,
                isPreparedCaster = item.isPreparedCaster,
                isHalfCaster = item.isHalfCaster,
                castingAbility = DnDConstants.CASTING_ABILITY_KEYS[item.castingAbilityIdx],
                preparedSpellLimit = item.preparedSpellLimit.coerceIn(0, 99),
                preparedSpellBonus = item.preparedSpellBonus.coerceIn(-99, 99),
                cantripLimit = item.cantripLimit.coerceIn(0, 99),
                isCustomClass = item.useCustomClass
            )
        }
        .ifEmpty {
            listOf(HitDieEntry(className = "", dieSize = 8, count = 1))
        }

    val hasCompendiums = catalog.races.isNotEmpty() || catalog.backgrounds.isNotEmpty() || catalog.classes.isNotEmpty()
    val shouldAutoSync = draft.autoSyncCompendiumFeatures && hasCompendiums

    val prevById = effectiveHitDice.associateBy { it.id }
    val normalizedEntries = if (shouldAutoSync) {
        rawEntries.map { entry ->
            if (!entry.isSpellcaster) {
                entry
            } else {
                val prev = prevById[entry.id]
                val classConfigChanged = prev == null ||
                    !prev.className.trim().equals(entry.className, ignoreCase = true) ||
                    !prev.subclassName.trim().equals(entry.subclassName, ignoreCase = true) ||
                    prev.count != entry.count ||
                    prev.isSpellcaster != entry.isSpellcaster ||
                    prev.isPreparedCaster != entry.isPreparedCaster ||
                    prev.isHalfCaster != entry.isHalfCaster
                val hasUnsetLimits = entry.cantripLimit == 0 && (entry.isPreparedCaster || entry.preparedSpellLimit == 0)
                if (classConfigChanged || hasUnsetLimits) {
                    val limits = SpellcastingProgression.computeClassSpellLimits(entry, catalog)
                    if (limits != null) {
                        entry.copy(
                            cantripLimit = limits.cantrips.coerceIn(0, 99),
                            preparedSpellLimit = (limits.knownSpells ?: entry.preparedSpellLimit).coerceIn(0, 99)
                        )
                    } else {
                        entry
                    }
                } else {
                    entry
                }
            }
        }
    } else {
        rawEntries
    }

    val casterConfigChanged = effectiveHitDice.size != normalizedEntries.size ||
        normalizedEntries.any { entry ->
            val prev = prevById[entry.id]
            prev == null ||
                !prev.className.trim().equals(entry.className, ignoreCase = true) ||
                !prev.subclassName.trim().equals(entry.subclassName, ignoreCase = true) ||
                prev.count != entry.count ||
                prev.isSpellcaster != entry.isSpellcaster ||
                prev.isPreparedCaster != entry.isPreparedCaster ||
                prev.isHalfCaster != entry.isHalfCaster
        }
    val hasAutoSlots = SpellcastingProgression.hasAutoTrackedSpellSlots(normalizedEntries, catalog, shouldAutoSync)
    val finalSlotMaxBonuses = if (normalizedEntries.none { it.isSpellcaster }) emptyMap() else slotMaxBonuses
    val hasEmptySlotsForCaster = normalizedEntries.any { it.isSpellcaster } && slots.values.all { it.max == 0 }
    val finalSlots = if (hasAutoSlots && (casterConfigChanged || hasEmptySlotsForCaster)) {
        SpellcastingProgression.computeSpellSlots(normalizedEntries, slots, catalog, finalSlotMaxBonuses)
    } else {
        slots
    }
    val prevBasePact = SpellcastingProgression.pactMagicInfo(effectiveHitDice, catalog)
    val nextBasePact = SpellcastingProgression.pactMagicInfo(normalizedEntries, catalog)
    val finalPactMaxBonus = when {
        nextBasePact == null -> 0
        hasAutoSlots && pactSlotMaxBonus == 0 && pactSlotMaxOverride != null && prevBasePact != null ->
            pactSlotMaxOverride - prevBasePact.maxSlots
        else -> pactSlotMaxBonus
    }
    val finalPactMaxOverride = when {
        nextBasePact == null -> null
        hasAutoSlots -> null
        else -> pactSlotMaxOverride
    }
    val effectivePactMax = when {
        nextBasePact == null -> 0
        hasAutoSlots -> (nextBasePact.maxSlots + finalPactMaxBonus).coerceIn(0, 99)
        finalPactMaxOverride != null -> finalPactMaxOverride.coerceIn(0, 99)
        else -> nextBasePact.maxSlots
    }
    val finalPactSlotUsed = pactSlotUsed.coerceIn(0, maxOf(0, effectivePactMax))

    val newTotalLevel = normalizedEntries.sumOf { it.count }.coerceAtLeast(1)
    val finalProficiency = if (shouldAutoSync && (newTotalLevel != totalLevel || proficiency == 2)) {
        CharacterRules.proficiencyBonusForLevel(newTotalLevel)
    } else {
        proficiency
    }
    val totalsBySize = normalizedEntries
        .groupBy { it.dieSize }
        .mapValues { (_, items) -> items.sumOf { it.count } }

    val previousTotalsBySize = effectiveHitDice
        .groupBy { it.dieSize }
        .mapValues { (_, items) -> items.sumOf { it.count } }

    val effectivePreviousUsedBySize =
        if (hitDiceUsedBySize.isEmpty() && hitDiceUsed > 0 && previousTotalsBySize.size == 1) {
            mapOf(previousTotalsBySize.keys.first() to hitDiceUsed)
        } else {
            hitDiceUsedBySize
        }

    val clampedUsedBySize = totalsBySize.mapValues { (dieSize, maxForDie) ->
        (effectivePreviousUsedBySize[dieSize] ?: 0).coerceIn(0, maxForDie)
    }

    val safeHpMax = draft.hpMax.coerceIn(1, 9999)
    val safeHpCurrent = if (hpCurrent >= hpMax) safeHpMax else hpCurrent.coerceIn(0, safeHpMax)
    val walkCells = (distanceUnit.parseToCells(draft.speedText) ?: speed).coerceIn(0, 200)
    val swimCells = (distanceUnit.parseToCells(draft.swimSpeedText) ?: swimSpeed).coerceIn(0, 200)
    val climbCells = (distanceUnit.parseToCells(draft.climbSpeedText) ?: climbSpeed).coerceIn(0, 200)
    val flyCells = (distanceUnit.parseToCells(draft.flySpeedText) ?: flySpeed).coerceIn(0, 200)
    val walkBonusCells = (distanceUnit.parseSignedToCells(draft.speedBonusText) ?: speedBonus).coerceIn(-50, 100)
    val swimBonusCells = (distanceUnit.parseSignedToCells(draft.swimSpeedBonusText) ?: swimSpeedBonus).coerceIn(-50, 100)
    val climbBonusCells = (distanceUnit.parseSignedToCells(draft.climbSpeedBonusText) ?: climbSpeedBonus).coerceIn(-50, 100)
    val flyBonusCells = (distanceUnit.parseSignedToCells(draft.flySpeedBonusText) ?: flySpeedBonus).coerceIn(-50, 100)

    val primaryEntry = normalizedEntries.first()
    val firstCaster = normalizedEntries.firstOrNull { it.isSpellcaster }

    val previousClassIds = effectiveHitDice.map { it.id }.filter { it.isNotBlank() }.toSet()
    val remainingClassIds = normalizedEntries.map { it.id }.filter { it.isNotBlank() }.toSet()
    val removedClassIds = previousClassIds - remainingClassIds

    val removedSpells = if (removedClassIds.isEmpty()) {
        emptyList()
    } else {
        spells.filter { it.casterClassId.isNotBlank() && it.casterClassId in removedClassIds }
    }
    val retainedSpells = if (removedClassIds.isEmpty()) {
        spells
    } else {
        spells.filterNot { it.casterClassId.isNotBlank() && it.casterClassId in removedClassIds }
    }

    val anchoredSpells = if (firstCaster != null && retainedSpells.any { it.casterClassId.isBlank() }) {
        retainedSpells.map { spell ->
            if (spell.casterClassId.isBlank()) spell.copy(casterClassId = firstCaster.id) else spell
        }
    } else {
        retainedSpells
    }
    val finalSpells = if (shouldAutoSync) {
        CharacterCompendiumSync.syncSubclassSpells(
            existingSpells = anchoredSpells,
            classEntries = normalizedEntries,
            catalog = catalog,
            spellCompendiums = spellCompendiums
        )
    } else {
        anchoredSpells
    }

    val finalActiveSpells = if (removedSpells.isEmpty()) {
        activeSpells
    } else {
        val remainingSpellIds = finalSpells.mapNotNull { it.id.takeIf(String::isNotBlank) }.toSet()
        val remainingSpellNames = finalSpells.map { it.name.trim().lowercase(Locale.ROOT) }.toSet()
        val removedSpellIds = removedSpells.mapNotNull { it.id.takeIf(String::isNotBlank) }.toSet()
        val removedSpellNames = removedSpells.map { it.name.trim().lowercase(Locale.ROOT) }.toSet()
        activeSpells.filterNot { eff ->
            val matchesRemoved = (eff.spellId.isNotBlank() && eff.spellId in removedSpellIds) ||
                eff.spellName.trim().lowercase(Locale.ROOT) in removedSpellNames
            val stillPresent = (eff.spellId.isNotBlank() && eff.spellId in remainingSpellIds) ||
                eff.spellName.trim().lowercase(Locale.ROOT) in remainingSpellNames
            matchesRemoved && !stillPresent
        }
    }

    val retainedFeatures = if (removedClassIds.isEmpty()) {
        features
    } else {
        features.filterNot {
            it.category == "Class Feature" && it.classId.isNotBlank() && it.classId in removedClassIds
        }
    }

    val anchoredFeatures = if (retainedFeatures.any { it.category == "Class Feature" && it.classId.isBlank() }) {
        retainedFeatures.map { feature ->
            if (feature.category == "Class Feature" && feature.classId.isBlank()) {
                feature.copy(classId = primaryEntry.id)
            } else {
                feature
            }
        }
    } else {
        retainedFeatures
    }

    val cleanRace = draft.race.trim()
    val cleanBackground = draft.background.trim()
    val finalFeatures = if (shouldAutoSync) {
        CharacterCompendiumSync.syncFeatures(
            existingFeatures = anchoredFeatures,
            raceName = cleanRace,
            backgroundName = cleanBackground,
            classEntries = normalizedEntries,
            catalog = catalog,
            language = strings.language
        )
    } else {
        anchoredFeatures
    }

    val draftAppliedSheet = copy(
        name = draft.name.trim().ifBlank { strings.defaultCharacterFallbackName },
        race = cleanRace,
        background = cleanBackground,
        size = DnDConstants.CREATURE_SIZES.getOrElse(draft.sizeIdx) { "Medium" },
        hitDice = normalizedEntries,
        hitDiceUsedBySize = clampedUsedBySize,
        shortRestsUsed = shortRestsUsed.coerceIn(0, newTotalLevel),
        className = normalizedEntries
            .mapNotNull { it.className.takeIf(String::isNotBlank) }
            .joinToString(" / "),
        level = newTotalLevel,
        proficiency = finalProficiency,
        hitDie = primaryEntry.dieSize,
        hitDiceUsed = clampedUsedBySize.values.sum().coerceIn(0, newTotalLevel),
        hpMax = safeHpMax,
        hpCurrent = safeHpCurrent,
        speed = walkCells,
        swimSpeed = swimCells,
        climbSpeed = climbCells,
        flySpeed = flyCells,
        speedBonus = walkBonusCells,
        swimSpeedBonus = swimBonusCells,
        climbSpeedBonus = climbBonusCells,
        flySpeedBonus = flyBonusCells,
        portraitUri = draft.portraitUri,
        isSpellcaster = firstCaster != null,
        castingAbility = firstCaster?.castingAbility ?: castingAbility,
        preparedSpellLimit = firstCaster?.preparedSpellLimit ?: preparedSpellLimit,
        cantripLimit = firstCaster?.cantripLimit ?: cantripLimit,
        slots = finalSlots,
        slotMaxBonuses = finalSlotMaxBonuses,
        pactSlotUsed = finalPactSlotUsed,
        pactSlotMaxBonus = finalPactMaxBonus,
        pactSlotMaxOverride = finalPactMaxOverride,
        spells = finalSpells,
        activeSpells = finalActiveSpells,
        features = finalFeatures,
        hasCompanions = draft.hasCompanions,
        autoSyncCompendium = draft.autoSyncCompendiumFeatures
    )
    val withProficiencies = if (shouldAutoSync) {
        val withSaves = CharacterCompendiumSync.syncFirstClassSavingThrows(draftAppliedSheet, catalog)
        val withClassProfs = CharacterCompendiumSync.syncFirstClassProficiencies(withSaves, catalog, strings.language)
        val withBgProfs = CharacterCompendiumSync.syncBackgroundProficiencies(withClassProfs, catalog)
        if (draft.applyStartingEquipment) {
            CharacterCompendiumSync.syncStartingEquipment(
                sheet = withBgProfs,
                catalog = catalog,
                equipmentCompendiums = equipmentCompendiums,
                includeClass = true,
                includeBackground = true,
                language = strings.language
            )
        } else {
            withBgProfs
        }
    } else {
        draftAppliedSheet
    }
    return if (shouldAutoSync && catalog.findRaceByName(cleanRace) != null) {
        CharacterCompendiumSync.syncComputedSpeeds(withProficiencies, catalog)
    } else {
        withProficiencies
    }
}

@Composable
fun EditCharacterProfileDialog(
    sheet: CharacterSheet,
    bridge: PlatformBridge,
    distanceUnit: DistanceUnit,
    characterCompendiums: List<CharacterCompendium> = emptyList(),
    spellCompendiums: List<SpellCompendium> = emptyList(),
    equipmentCompendiums: List<EquipmentCompendium> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (CharacterSheet) -> Unit
) {
    val strings = LocalStrings.current
    val catalog = remember(characterCompendiums) {
        CharacterCompendiumSync.mergeCatalog(characterCompendiums)
    }
    var draft by remember(sheet, distanceUnit, strings.language, catalog) {
        mutableStateOf(sheet.toProfileDraft(distanceUnit, strings, catalog))
    }
    val sizeLabels = remember(strings.language) {
        DnDConstants.CREATURE_SIZES.map { strings.creatureSizeName(it) }
    }
    val unitShort = strings.distanceUnitShort(distanceUnit)

    val hasCompendiums = catalog.races.isNotEmpty() || catalog.backgrounds.isNotEmpty() || catalog.classes.isNotEmpty()
    val effectiveAutoSync = draft.autoSyncCompendiumFeatures && hasCompendiums

    var showRacePicker by remember { mutableStateOf(false) }
    val matchedRace = if (effectiveAutoSync && !draft.useCustomRace) catalog.findRaceByName(draft.race) else null

    var showBackgroundPicker by remember { mutableStateOf(false) }
    val matchedBg = if (effectiveAutoSync && !draft.useCustomBackground) catalog.findBackgroundByName(draft.background) else null

    FormDialog(
        title = strings.editProfileDialogTitle,
        onDismiss = onDismiss,
        onSave = {
            onSave(
                sheet.applyProfileDraft(
                    draft = draft,
                    distanceUnit = distanceUnit,
                    strings = strings,
                    catalog = catalog,
                    spellCompendiums = spellCompendiums,
                    equipmentCompendiums = equipmentCompendiums
                )
            )
        }
    ) {
        CharacterPortraitPickerRow(
            portraitUri = draft.portraitUri,
            bridge = bridge,
            onPortraitChange = { draft = draft.copy(portraitUri = it) }
        )

        AppTextField(strings.characterNameLabel, draft.name, { draft = draft.copy(name = it) })

        if (hasCompendiums) {
            val syncAccent = if (draft.autoSyncCompendiumFeatures) AppColors.Teal else AppColors.Muted
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (draft.autoSyncCompendiumFeatures) AppColors.CardEquipped else AppColors.CardLight,
                border = BorderStroke(1.dp, syncAccent.copy(alpha = if (draft.autoSyncCompendiumFeatures) 0.55f else 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    AppCheckRow(
                        label = strings.autoAddCompendiumFeaturesLabel,
                        checked = draft.autoSyncCompendiumFeatures,
                        onCheckedChange = { checked ->
                            draft = draft.copy(autoSyncCompendiumFeatures = checked)
                        }
                    )
                    Text(
                        text = if (draft.autoSyncCompendiumFeatures) {
                            strings.autoEvolutionSubtitleOn
                        } else {
                            strings.autoEvolutionSubtitleOff
                        },
                        color = if (draft.autoSyncCompendiumFeatures) AppColors.Teal else AppColors.Muted,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(start = 12.dp, end = 6.dp, bottom = 4.dp)
                    )
                    if (draft.autoSyncCompendiumFeatures) {
                        AppCheckRow(
                            label = strings.applyStartingEquipmentCheckLabel,
                            checked = draft.applyStartingEquipment,
                            onCheckedChange = { draft = draft.copy(applyStartingEquipment = it) }
                        )
                        Text(
                            text = strings.autoProficienciesHint,
                            color = AppColors.Muted,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(start = 12.dp, end = 6.dp, bottom = 2.dp)
                        )
                    }
                }
            }
        }

        if (effectiveAutoSync && catalog.races.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                Text(
                    text = strings.raceLabel,
                    color = AppColors.Muted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Surface(
                    onClick = { showRacePicker = true },
                    shape = RoundedCornerShape(10.dp),
                    color = AppColors.CardLight,
                    border = BorderStroke(
                        1.dp,
                        if (matchedRace != null) AppColors.Teal.copy(alpha = 0.45f) else AppColors.CardLight
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    draft.useCustomRace -> draft.race.ifBlank { strings.customOptionLabel }
                                    matchedRace != null -> matchedRace.name
                                    else -> draft.race.ifBlank { strings.racePickerTitle }
                                },
                                color = AppColors.Text,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!draft.useCustomRace && matchedRace != null && matchedRace.traits.isNotEmpty()) {
                                val spd = distanceUnit.format(matchedRace.speedCells, includeUnit = true, strings = strings)
                                val sz = strings.creatureSizeName(matchedRace.size)
                                Text(
                                    text = "$sz · $spd · ${strings.compendiumRaceTraitsPreview(matchedRace.traits.size)}",
                                    color = AppColors.Teal,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else if (draft.useCustomRace) {
                                Text(
                                    text = strings.customOptionLabel,
                                    color = AppColors.Gold,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = AppColors.Teal.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = strings.racePickerChangeUpper,
                                color = AppColors.Teal,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
            if (draft.useCustomRace) {
                AppTextField(strings.racePlaceholderLabel, draft.race, { draft = draft.copy(race = it) })
            }
        } else {
            AppTextField(strings.racePlaceholderLabel, draft.race, { draft = draft.copy(race = it) })
        }

        if (effectiveAutoSync && catalog.backgrounds.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                Text(
                    text = strings.backgroundLabel,
                    color = AppColors.Muted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Surface(
                    onClick = { showBackgroundPicker = true },
                    shape = RoundedCornerShape(10.dp),
                    color = AppColors.CardLight,
                    border = BorderStroke(
                        1.dp,
                        if (matchedBg != null) AppColors.Teal.copy(alpha = 0.45f) else AppColors.CardLight
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    draft.useCustomBackground -> draft.background.ifBlank { strings.customOptionLabel }
                                    matchedBg != null -> matchedBg.name
                                    draft.background.isBlank() -> strings.noneOptionLabel
                                    else -> draft.background
                                },
                                color = if (!draft.useCustomBackground && draft.background.isBlank()) AppColors.Muted else AppColors.Text,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!draft.useCustomBackground && matchedBg != null && matchedBg.features.isNotEmpty()) {
                                val boilerplate = setOf("skill_proficiencies", "tool_proficiencies", "languages", "equipment")
                                val sigFeatures = matchedBg.features.filter { it.id.lowercase() !in boilerplate }
                                val displayFeatures = if (sigFeatures.isNotEmpty()) sigFeatures else matchedBg.features
                                Text(
                                    text = strings.compendiumBackgroundFeaturesPreview(
                                        displayFeatures.joinToString(", ") { it.name }
                                    ),
                                    color = AppColors.Teal,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else if (draft.useCustomBackground) {
                                Text(
                                    text = strings.customOptionLabel,
                                    color = AppColors.Gold,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = AppColors.Teal.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = strings.racePickerChangeUpper,
                                color = AppColors.Teal,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
            if (draft.useCustomBackground) {
                AppTextField(strings.backgroundPlaceholderLabel, draft.background, { draft = draft.copy(background = it) })
            }
        } else {
            AppTextField(strings.backgroundPlaceholderLabel, draft.background, { draft = draft.copy(background = it) })
        }

        DropdownSelector(
            label = strings.sizeLabel,
            options = sizeLabels,
            selectedIndex = draft.sizeIdx,
            onSelect = { draft = draft.copy(sizeIdx = it) }
        )

        HitDiceClassesEditor(
            entries = draft.hitDice,
            totalLevel = draft.totalLevel,
            distanceUnit = distanceUnit,
            catalog = catalog,
            effectiveAutoSync = effectiveAutoSync,
            compendiumsEnabled = hasCompendiums,
            onChange = { updated -> draft = draft.copy(hitDice = updated) }
        )

        AppIntField(strings.maxHpLabel, draft.hpMax, { draft = draft.copy(hpMax = it) })
        val isAutoSpeeds = effectiveAutoSync &&
            catalog.races.isNotEmpty() &&
            !draft.useCustomRace &&
            matchedRace != null
        if (isAutoSpeeds) {
            val previewEntries = draft.hitDice.map { item ->
                HitDieEntry(
                    id = item.id,
                    className = item.className.trim(),
                    subclassName = item.subclassName.trim(),
                    subclassVariant = item.subclassVariant.trim(),
                    dieSize = DnDConstants.HIT_DIE_SIZES[item.dieSizeIdx],
                    count = item.count.coerceIn(1, 20),
                    isSpellcaster = item.isSpellcaster,
                    isPreparedCaster = item.isPreparedCaster,
                    isHalfCaster = item.isHalfCaster,
                    castingAbility = DnDConstants.CASTING_ABILITY_KEYS[item.castingAbilityIdx],
                    preparedSpellLimit = item.preparedSpellLimit.coerceIn(0, 99),
                    preparedSpellBonus = item.preparedSpellBonus.coerceIn(-99, 99),
                    cantripLimit = item.cantripLimit.coerceIn(0, 99)
                )
            }
            val previewSpeeds = CharacterCompendiumSync.computeEffectiveSpeeds(
                sheet = sheet.copy(
                    race = draft.race,
                    hitDice = previewEntries,
                    speed = (distanceUnit.parseToCells(draft.speedText) ?: sheet.speed).coerceIn(0, 200),
                    swimSpeed = (distanceUnit.parseToCells(draft.swimSpeedText) ?: sheet.swimSpeed).coerceIn(0, 200),
                    climbSpeed = (distanceUnit.parseToCells(draft.climbSpeedText) ?: sheet.climbSpeed).coerceIn(0, 200),
                    flySpeed = (distanceUnit.parseToCells(draft.flySpeedText) ?: sheet.flySpeed).coerceIn(0, 200),
                    speedBonus = (distanceUnit.parseSignedToCells(draft.speedBonusText) ?: sheet.speedBonus).coerceIn(-50, 100),
                    swimSpeedBonus = (distanceUnit.parseSignedToCells(draft.swimSpeedBonusText) ?: sheet.swimSpeedBonus).coerceIn(-50, 100),
                    climbSpeedBonus = (distanceUnit.parseSignedToCells(draft.climbSpeedBonusText) ?: sheet.climbSpeedBonus).coerceIn(-50, 100),
                    flySpeedBonus = (distanceUnit.parseSignedToCells(draft.flySpeedBonusText) ?: sheet.flySpeedBonus).coerceIn(-50, 100)
                ),
                catalog = catalog
            )
            AutoSpeedsSummaryCard(
                speeds = previewSpeeds,
                distanceUnit = distanceUnit,
                speedBonusText = draft.speedBonusText,
                swimSpeedBonusText = draft.swimSpeedBonusText,
                climbSpeedBonusText = draft.climbSpeedBonusText,
                flySpeedBonusText = draft.flySpeedBonusText,
                onSpeedBonusChange = { draft = draft.copy(speedBonusText = it) },
                onSwimBonusChange = { draft = draft.copy(swimSpeedBonusText = it) },
                onClimbBonusChange = { draft = draft.copy(climbSpeedBonusText = it) },
                onFlyBonusChange = { draft = draft.copy(flySpeedBonusText = it) },
                strings = strings
            )
        } else {
            AppTextField(strings.groundSpeedLabel(unitShort), draft.speedText, { draft = draft.copy(speedText = it) })
            AppTextField(strings.swimSpeedLabel(unitShort), draft.swimSpeedText, { draft = draft.copy(swimSpeedText = it) })
            AppTextField(strings.climbSpeedLabel(unitShort), draft.climbSpeedText, { draft = draft.copy(climbSpeedText = it) })
            AppTextField(strings.flySpeedLabel(unitShort), draft.flySpeedText, { draft = draft.copy(flySpeedText = it) })
        }

        HorizontalDivider(color = AppColors.CardLight, modifier = Modifier.padding(vertical = 8.dp))
        AppCheckRow(
            label = strings.hasCompanionsCheckLabel,
            checked = draft.hasCompanions,
            onCheckedChange = { draft = draft.copy(hasCompanions = it) }
        )
    }

    if (showRacePicker && catalog.races.isNotEmpty()) {
        RacePickerDialog(
            races = catalog.races,
            selectedRaceName = draft.race,
            isCustomRace = draft.useCustomRace,
            distanceUnit = distanceUnit,
            onSelectRace = { picked ->
                val nextSizeIdx = DnDConstants.CREATURE_SIZES.indexOf(picked.size)
                    .let { if (it >= 0) it else draft.sizeIdx }
                draft = draft.copy(
                    race = picked.name,
                    useCustomRace = false,
                    sizeIdx = nextSizeIdx,
                    speedText = distanceUnit.format(picked.speedCells, includeUnit = false, strings = strings)
                )
                showRacePicker = false
            },
            onSelectCustom = {
                draft = draft.copy(useCustomRace = true)
                showRacePicker = false
            },
            onDismiss = { showRacePicker = false }
        )
    }

    if (showBackgroundPicker && catalog.backgrounds.isNotEmpty()) {
        BackgroundPickerDialog(
            backgrounds = catalog.backgrounds,
            selectedBackgroundName = draft.background,
            isCustomBackground = draft.useCustomBackground,
            distanceUnit = distanceUnit,
            onSelectBackground = { picked ->
                draft = draft.copy(background = picked.name, useCustomBackground = false)
                showBackgroundPicker = false
            },
            onSelectNone = {
                draft = draft.copy(background = "", useCustomBackground = false)
                showBackgroundPicker = false
            },
            onSelectCustom = {
                draft = draft.copy(useCustomBackground = true)
                showBackgroundPicker = false
            },
            onDismiss = { showBackgroundPicker = false }
        )
    }
}

@Composable
private fun HitDiceClassesEditor(
    entries: List<HitDieDraft>,
    totalLevel: Int,
    distanceUnit: DistanceUnit,
    catalog: MergedCharacterCatalog,
    effectiveAutoSync: Boolean,
    compendiumsEnabled: Boolean,
    onChange: (List<HitDieDraft>) -> Unit
) {
    val strings = LocalStrings.current
    val castingAbilityLabels = remember(strings.language) {
        DnDConstants.CASTING_ABILITY_KEYS.map { strings.abilityName(it) }
    }
    var classPickerEntryIdx by remember { mutableStateOf<Int?>(null) }

    HorizontalDivider(color = AppColors.CardLight, modifier = Modifier.padding(vertical = 8.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
    ) {
        Text(
            text = strings.hitDiceAndClassesUpper,
            color = AppColors.Gold,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = strings.totalLevelLabel(totalLevel),
            color = AppColors.Teal,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        entries.forEachIndexed { idx, entry ->
            key(entry.id) {
                val usePickerMode = effectiveAutoSync && catalog.classes.isNotEmpty()
                val matchedClass = if (usePickerMode && !entry.useCustomClass) catalog.findClassByName(entry.className) else null
                val matchedSub = if (matchedClass != null && !entry.useCustomSubclass) catalog.findSubclass(matchedClass, entry.subclassName) else null
                val defaultDieIdx = matchedClass?.let { cls ->
                    DnDConstants.HIT_DIE_SIZES.indexOf(cls.hitDie).takeIf { it >= 0 }
                } ?: entry.dieSizeIdx
                val defaultCasterTypeIdx = matchedClass?.let { cls ->
                    when {
                        !CharacterCompendiumSync.defaultIsSpellcasterFor(cls, entry.subclassName) -> 0
                        CharacterCompendiumSync.defaultIsPreparedCasterFor(cls, entry.subclassName) -> 1
                        else -> 2
                    }
                } ?: entry.casterTypeIdx
                val defaultHalfCaster = matchedClass?.let { cls ->
                    CharacterCompendiumSync.defaultIsHalfCasterFor(cls, entry.subclassName)
                } ?: entry.isHalfCaster
                val defaultCastAbilityKey = matchedClass?.let { cls ->
                    CharacterCompendiumSync.defaultCastingAbilityFor(cls, entry.subclassName)
                }.orEmpty()
                val defaultCastAbilityIdx = if (defaultCastAbilityKey.isNotBlank()) {
                    DnDConstants.CASTING_ABILITY_KEYS.indexOf(defaultCastAbilityKey).coerceAtLeast(0)
                } else {
                    entry.castingAbilityIdx
                }
                val isCustomized = matchedClass != null && (
                    entry.dieSizeIdx != defaultDieIdx ||
                        entry.casterTypeIdx != defaultCasterTypeIdx ||
                        (entry.isPreparedCaster && entry.isHalfCaster != defaultHalfCaster) ||
                        (entry.isSpellcaster && defaultCastAbilityKey.isNotBlank() && entry.castingAbilityIdx != defaultCastAbilityIdx)
                    )
                val showCustomHeaderBadge = (usePickerMode && entry.useCustomClass) || (!usePickerMode && compendiumsEnabled)

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppColors.Bg.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .border(
                            width = 1.dp,
                            color = AppColors.Gold.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.classIndexHeader(idx),
                            color = AppColors.Gold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        if (isCustomized || showCustomHeaderBadge) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = AppColors.Gold.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, AppColors.Gold.copy(alpha = 0.50f))
                            ) {
                                Text(
                                    text = if (isCustomized) strings.customizedBadgeUpper else strings.customClassUpper,
                                    color = AppColors.Gold,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        if (entries.size > 1) {
                            SmallActionButton(
                                label = strings.removeLabel,
                                color = AppColors.RedAccent,
                                onClick = {
                                    onChange(entries.toMutableList().apply { removeAt(idx) })
                                },
                                height = 30.dp
                            )
                        }
                    }

                    if (usePickerMode) {
                        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
                            Text(
                                text = strings.classFieldLabel,
                                color = AppColors.Muted,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = AppColors.CardLight,
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isCustomized -> AppColors.Gold.copy(alpha = 0.65f)
                                        matchedClass != null -> AppColors.Teal.copy(alpha = 0.45f)
                                        else -> AppColors.CardLight
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { classPickerEntryIdx = idx }
                                    ) {
                                        Text(
                                            text = when {
                                                entry.useCustomClass -> entry.className.ifBlank { strings.customClassUpper }
                                                matchedClass != null -> matchedClass.name
                                                else -> entry.className.ifBlank { strings.classPickerTitle }
                                            },
                                            color = AppColors.Text,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!entry.useCustomClass && matchedClass != null) {
                                            val dieLabel = DnDConstants.HIT_DIE_LABELS.getOrElse(entry.dieSizeIdx) { "d8" }
                                            val casterSummary = if (entry.isSpellcaster) {
                                                val castKey = DnDConstants.CASTING_ABILITY_KEYS.getOrElse(entry.castingAbilityIdx) { "int" }
                                                "${strings.casterTypeLabels.getOrElse(entry.casterTypeIdx) { "" }} · ${strings.abilityShort(castKey)}"
                                            } else {
                                                strings.casterTypeLabels.firstOrNull().orEmpty()
                                            }
                                            Text(
                                                text = "$dieLabel · $casterSummary",
                                                color = if (isCustomized) AppColors.Gold else AppColors.Muted,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val lvl = entry.count.coerceIn(1, 20)
                                            val clsCount = matchedClass.features.count { it.minLevel <= lvl }
                                            val subCount = CharacterCompendiumSync.effectiveSubclassFeatureCount(matchedClass, matchedSub, lvl)
                                            val subPrefix = if (entry.subclassName.isNotBlank()) "${entry.subclassName} · " else ""
                                            Text(
                                                text = "$subPrefix${strings.compendiumClassFeaturesPreview(lvl, clsCount, subCount)}",
                                                color = AppColors.Teal,
                                                fontSize = 11.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        } else if (entry.useCustomClass) {
                                            Text(
                                                text = strings.customClassNotTrackedHint,
                                                color = AppColors.Gold,
                                                fontSize = 11.5.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (!entry.useCustomClass && matchedClass != null) {
                                            val activeCustomize = entry.showCustomizeFields || isCustomized
                                            Surface(
                                                onClick = {
                                                    onChange(entries.toMutableList().apply {
                                                        this[idx] = entry.copy(showCustomizeFields = !entry.showCustomizeFields)
                                                    })
                                                },
                                                shape = RoundedCornerShape(7.dp),
                                                color = if (activeCustomize) AppColors.Gold.copy(alpha = 0.22f) else AppColors.Gold.copy(alpha = 0.12f),
                                                border = BorderStroke(
                                                    1.dp,
                                                    AppColors.Gold.copy(alpha = if (activeCustomize) 0.85f else 0.50f)
                                                )
                                            ) {
                                                Text(
                                                    text = strings.customizeClassUpper,
                                                    color = AppColors.Gold,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            onClick = { classPickerEntryIdx = idx },
                                            shape = RoundedCornerShape(7.dp),
                                            color = AppColors.Teal.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.55f))
                                        ) {
                                            Text(
                                                text = strings.racePickerChangeUpper,
                                                color = AppColors.Teal,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (entry.useCustomClass) {
                            AppTextField(
                                label = strings.associatedClassLabel,
                                value = entry.className,
                                onValueChange = { newClass ->
                                    onChange(entries.toMutableList().apply {
                                        this[idx] = entry.copy(className = newClass)
                                    })
                                }
                            )
                            AppTextField(
                                label = strings.subclassPlaceholderLabel,
                                value = entry.subclassName,
                                onValueChange = { newSub ->
                                    onChange(entries.toMutableList().apply {
                                        this[idx] = entry.copy(subclassName = newSub)
                                    })
                                }
                            )
                            AppIntField(
                                label = strings.hitDieCountLabel,
                                value = entry.count,
                                onValueChange = { newCount ->
                                    onChange(entries.toMutableList().apply {
                                        this[idx] = entry.copy(count = maxOf(1, newCount))
                                    })
                                }
                            )
                            ManualClassStatsFields(
                                entry = entry,
                                castingAbilityLabels = castingAbilityLabels,
                                onUpdate = { updated ->
                                    onChange(entries.toMutableList().apply { this[idx] = updated })
                                }
                            )
                        } else {
                            AppIntField(
                                label = strings.hitDieCountLabel,
                                value = entry.count,
                                onValueChange = { newCount ->
                                    onChange(entries.toMutableList().apply {
                                        this[idx] = entry.copy(count = maxOf(1, newCount))
                                    })
                                }
                            )
                            if (matchedClass != null && entry.showCustomizeFields) {
                                val effAbility = DnDConstants.CASTING_ABILITY_KEYS.getOrElse(entry.castingAbilityIdx) { "int" }
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(AppColors.Card.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                        .border(1.dp, AppColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = strings.classCustomizeSectionTitle,
                                            color = AppColors.Gold,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isCustomized) {
                                            SmallActionButton(
                                                label = strings.resetDefaultsUpper,
                                                color = AppColors.Teal,
                                                onClick = {
                                                    onChange(entries.toMutableList().apply {
                                                        this[idx] = entry.copy(
                                                            dieSizeIdx = defaultDieIdx,
                                                            casterTypeIdx = defaultCasterTypeIdx,
                                                            isHalfCaster = defaultHalfCaster,
                                                            castingAbilityIdx = defaultCastAbilityIdx
                                                        )
                                                    })
                                                },
                                                height = 28.dp
                                            )
                                        }
                                    }
                                    ManualClassStatsFields(
                                        entry = entry,
                                        castingAbilityLabels = castingAbilityLabels,
                                        onUpdate = { updated ->
                                            onChange(entries.toMutableList().apply { this[idx] = updated })
                                        }
                                    )
                                    if (entry.isSpellcaster && defaultCastAbilityKey in DnDConstants.ABILITY_KEYS && effAbility != defaultCastAbilityKey) {
                                        Text(
                                            text = strings.castingAbilityRemapHint(
                                                fromAbility = strings.abilityName(defaultCastAbilityKey),
                                                toAbility = strings.abilityName(effAbility)
                                            ),
                                            color = AppColors.Teal,
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        AppTextField(
                            label = strings.associatedClassLabel,
                            value = entry.className,
                            onValueChange = { newClass ->
                                onChange(entries.toMutableList().apply {
                                    this[idx] = entry.copy(className = newClass)
                                })
                            }
                        )
                        AppTextField(
                            label = strings.subclassPlaceholderLabel,
                            value = entry.subclassName,
                            onValueChange = { newSub ->
                                onChange(entries.toMutableList().apply {
                                    this[idx] = entry.copy(subclassName = newSub)
                                })
                            }
                        )
                        AppIntField(
                            label = strings.hitDieCountLabel,
                            value = entry.count,
                            onValueChange = { newCount ->
                                onChange(entries.toMutableList().apply {
                                    this[idx] = entry.copy(count = maxOf(1, newCount))
                                })
                            }
                        )
                        ManualClassStatsFields(
                            entry = entry,
                            castingAbilityLabels = castingAbilityLabels,
                            onUpdate = { updated ->
                                onChange(entries.toMutableList().apply { this[idx] = updated })
                            }
                        )
                    }
                }
            }
        }
    }

    SmallActionButton(
        label = strings.addClassButton,
        color = AppColors.Teal,
        onClick = {
            val defaultCustom = !(effectiveAutoSync && catalog.classes.isNotEmpty())
            onChange(entries + HitDieDraft(useCustomClass = defaultCustom))
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        height = 40.dp
    )
    HorizontalDivider(color = AppColors.CardLight, modifier = Modifier.padding(vertical = 8.dp))

    val activePickerIdx = classPickerEntryIdx
    if (effectiveAutoSync && activePickerIdx != null && activePickerIdx in entries.indices && catalog.classes.isNotEmpty()) {
        val currentEntry = entries[activePickerIdx]
        ClassPickerDialog(
            classes = catalog.classes,
            selectedClassName = currentEntry.className,
            isCustomClass = currentEntry.useCustomClass,
            distanceUnit = distanceUnit,
            onSelectClass = { picked ->
                val nextDieIdx = DnDConstants.HIT_DIE_SIZES.indexOf(picked.hitDie)
                    .let { if (it >= 0) it else currentEntry.dieSizeIdx }
                val nextCasterType = when {
                    !picked.isSpellcaster -> 0
                    picked.isPreparedCaster -> 1
                    else -> 2
                }
                val nextCastAbilIdx = DnDConstants.CASTING_ABILITY_KEYS.indexOf(picked.castingAbility)
                    .let { if (it >= 0) it else currentEntry.castingAbilityIdx }
                val keepSub = picked.subclasses.any { it.name.equals(currentEntry.subclassName, ignoreCase = true) }
                onChange(entries.toMutableList().apply {
                    this[activePickerIdx] = currentEntry.copy(
                        className = picked.name,
                        useCustomClass = false,
                        showCustomizeFields = false,
                        subclassName = if (keepSub) currentEntry.subclassName else "",
                        subclassVariant = if (keepSub) currentEntry.subclassVariant else "",
                        useCustomSubclass = false,
                        dieSizeIdx = nextDieIdx,
                        casterTypeIdx = nextCasterType,
                        isHalfCaster = picked.isHalfCaster,
                        castingAbilityIdx = nextCastAbilIdx
                    )
                })
                classPickerEntryIdx = null
            },
            onSelectCustom = {
                onChange(entries.toMutableList().apply {
                    this[activePickerIdx] = currentEntry.copy(
                        useCustomClass = true,
                        showCustomizeFields = false
                    )
                })
                classPickerEntryIdx = null
            },
            onDismiss = { classPickerEntryIdx = null }
        )
    }
}

@Composable
private fun ManualClassStatsFields(
    entry: HitDieDraft,
    castingAbilityLabels: List<String>,
    onUpdate: (HitDieDraft) -> Unit
) {
    val strings = LocalStrings.current
    DropdownSelector(
        label = strings.hitDieTypeLabel,
        options = DnDConstants.HIT_DIE_LABELS,
        selectedIndex = entry.dieSizeIdx,
        onSelect = { selectedIdx -> onUpdate(entry.copy(dieSizeIdx = selectedIdx)) }
    )
    DropdownSelector(
        label = strings.casterTypeLabel,
        options = strings.casterTypeLabels,
        selectedIndex = entry.casterTypeIdx,
        onSelect = { selectedIdx -> onUpdate(entry.copy(casterTypeIdx = selectedIdx)) }
    )
    if (entry.isSpellcaster) {
        DropdownSelector(
            label = strings.castingAbilityLabel,
            options = castingAbilityLabels,
            selectedIndex = entry.castingAbilityIdx,
            onSelect = { selectedIdx -> onUpdate(entry.copy(castingAbilityIdx = selectedIdx)) }
        )
        if (entry.isPreparedCaster) {
            DropdownSelector(
                label = strings.casterProgressionLabel,
                options = strings.preparedCasterProgressionLabels,
                selectedIndex = if (entry.isHalfCaster) 1 else 0,
                onSelect = { selectedIdx -> onUpdate(entry.copy(isHalfCaster = selectedIdx == 1)) }
            )
        }
    }
}

@Composable
private fun CharacterPortraitPickerRow(
    portraitUri: String,
    bridge: PlatformBridge,
    onPortraitChange: (String) -> Unit
) {
    val strings = LocalStrings.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
    ) {
        CharacterPortrait(uriOrPath = portraitUri, bridge = bridge, size = 64.dp)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SmallActionButton(
                label = strings.choosePhotoUpper,
                color = AppColors.Teal,
                onClick = { bridge.pickPortraitImage { selected -> onPortraitChange(selected) } },
                height = 42.dp
            )
            if (portraitUri.isNotBlank()) {
                SmallActionButton(
                    label = strings.removePhotoUpper,
                    color = AppColors.RedAccent,
                    onClick = { onPortraitChange("") },
                    height = 36.dp
                )
            }
        }
    }
}

@Composable
private fun AutoSpeedsSummaryCard(
    speeds: EffectiveSpeeds,
    distanceUnit: DistanceUnit,
    speedBonusText: String,
    swimSpeedBonusText: String,
    climbSpeedBonusText: String,
    flySpeedBonusText: String,
    onSpeedBonusChange: (String) -> Unit,
    onSwimBonusChange: (String) -> Unit,
    onClimbBonusChange: (String) -> Unit,
    onFlyBonusChange: (String) -> Unit,
    strings: AppStrings
) {
    val hasAnyBonus = listOf(speedBonusText, swimSpeedBonusText, climbSpeedBonusText, flySpeedBonusText).any { raw ->
        val clean = raw.trim()
        clean.isNotEmpty() && clean != "0" && clean != "+0" && clean != "-0"
    }
    var showBonuses by remember { mutableStateOf(hasAnyBonus) }
    val unitShort = strings.distanceUnitShort(distanceUnit)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AppColors.CardLight,
        border = BorderStroke(1.dp, AppColors.Teal.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.autoSpeedsCardTitle,
                    color = AppColors.Teal,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = { showBonuses = !showBonuses },
                    shape = RoundedCornerShape(7.dp),
                    color = if (showBonuses) AppColors.CardEquipped else AppColors.Card,
                    border = BorderStroke(1.dp, AppColors.Gold.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = if (showBonuses) strings.speedBonusesHideUpper else strings.speedBonusesButtonUpper,
                        color = AppColors.Gold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SpeedStatPill(
                        label = strings.speedLabel(0),
                        value = distanceUnit.format(speeds.walkCells, includeUnit = true, strings = strings),
                        accent = AppColors.Teal,
                        modifier = Modifier.weight(1f)
                    )
                    SpeedStatPill(
                        label = strings.speedLabel(1),
                        value = distanceUnit.format(speeds.swimCells, includeUnit = true, strings = strings),
                        accent = if (speeds.swimCells > 0) AppColors.Gold else AppColors.Muted,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SpeedStatPill(
                        label = strings.speedLabel(2),
                        value = distanceUnit.format(speeds.climbCells, includeUnit = true, strings = strings),
                        accent = if (speeds.climbCells > 0) AppColors.Gold else AppColors.Muted,
                        modifier = Modifier.weight(1f)
                    )
                    SpeedStatPill(
                        label = strings.speedLabel(3),
                        value = distanceUnit.format(speeds.flyCells, includeUnit = true, strings = strings),
                        accent = if (speeds.flyCells > 0) AppColors.Gold else AppColors.Muted,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (speeds.breakdown.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    speeds.breakdown.forEach { item ->
                        SpeedBreakdownRow(item = item, distanceUnit = distanceUnit, strings = strings)
                    }
                }
            }

            if (showBonuses) {
                Spacer(Modifier.height(8.dp))
                AppTextField(strings.extraWalkBonusLabel(unitShort), speedBonusText, onSpeedBonusChange)
                AppTextField(strings.extraSwimBonusLabel(unitShort), swimSpeedBonusText, onSwimBonusChange)
                AppTextField(strings.extraClimbBonusLabel(unitShort), climbSpeedBonusText, onClimbBonusChange)
                AppTextField(strings.extraFlyBonusLabel(unitShort), flySpeedBonusText, onFlyBonusChange)
            }
        }
    }
}

@Composable
private fun SpeedStatPill(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = AppColors.Card,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                color = AppColors.Muted,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                color = accent,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SpeedBreakdownRow(
    item: SpeedBreakdownEntry,
    distanceUnit: DistanceUnit,
    strings: AppStrings
) {
    val detailText: String
    val textColor: androidx.compose.ui.graphics.Color
    if (item.blockedByRestriction.isNotEmpty()) {
        detailText = strings.speedBlockedByArmor(item.blockedByRestriction)
        textColor = AppColors.RedAccent
    } else {
        val parts = buildList {
            if (item.baseWalkCells > 0) {
                add("${strings.speedLabel(0)} ${distanceUnit.format(item.baseWalkCells, includeUnit = true, strings = strings)}")
            }
            if (item.walkDeltaCells != 0) {
                add(distanceUnit.formatSigned(item.walkDeltaCells, includeUnit = true, strings = strings))
            }
            if (item.swimCells != 0) {
                val v = if (item.swimCells < 0) strings.speedEqualWalkShort else distanceUnit.format(item.swimCells, includeUnit = true, strings = strings)
                add("${strings.speedLabel(1)} $v")
            }
            if (item.climbCells != 0) {
                val v = if (item.climbCells < 0) strings.speedEqualWalkShort else distanceUnit.format(item.climbCells, includeUnit = true, strings = strings)
                add("${strings.speedLabel(2)} $v")
            }
            if (item.flyCells != 0) {
                val v = if (item.flyCells < 0) strings.speedEqualWalkShort else distanceUnit.format(item.flyCells, includeUnit = true, strings = strings)
                add("${strings.speedLabel(3)} $v")
            }
        }
        detailText = parts.joinToString(", ")
        textColor = if (item.walkDeltaCells < 0) AppColors.RedAccent else AppColors.Muted
    }
    if (detailText.isNotBlank()) {
        Text(
            text = "• ${item.source}: $detailText",
            color = textColor,
            fontSize = 11.5.sp,
            lineHeight = 15.sp
        )
    }
}
