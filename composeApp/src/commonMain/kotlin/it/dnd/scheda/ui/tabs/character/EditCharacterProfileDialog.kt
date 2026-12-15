package it.dnd.scheda.ui.tabs.character

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import it.dnd.scheda.domain.model.HitDieEntry
import it.dnd.scheda.domain.rules.CharacterCompendiumSync
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.domain.rules.MergedCharacterCatalog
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
import java.util.UUID

private data class HitDieDraft(
    val id: String = UUID.randomUUID().toString(),
    val className: String = "",
    val subclassName: String = "",
    val useCustomClass: Boolean = true,
    val useCustomSubclass: Boolean = false,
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
    val flySpeedText: String,
    val portraitUri: String,
    val hasCompanions: Boolean,
    val autoSyncCompendiumFeatures: Boolean = true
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
            useCustomClass = matchedClass == null,
            useCustomSubclass = entry.subclassName.isNotBlank() && matchedSubclass == null,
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
        flySpeedText = distanceUnit.format(flySpeed, includeUnit = false, strings = strings),
        portraitUri = portraitUri,
        hasCompanions = effectiveHasCompanions,
        autoSyncCompendiumFeatures = true
    )
}

private fun CharacterSheet.applyProfileDraft(
    draft: CharacterProfileDraft,
    distanceUnit: DistanceUnit,
    strings: AppStrings,
    catalog: MergedCharacterCatalog
): CharacterSheet {
    val rawEntries = draft.hitDice
        .map { item ->
            HitDieEntry(
                id = item.id.ifBlank { UUID.randomUUID().toString() },
                className = item.className.trim(),
                subclassName = item.subclassName.trim(),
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
    val hasEmptySlotsForCaster = normalizedEntries.any { it.isSpellcaster } && slots.values.all { it.max == 0 }
    val finalSlots = if (shouldAutoSync && (casterConfigChanged || hasEmptySlotsForCaster)) {
        SpellcastingProgression.computeSpellSlots(normalizedEntries, slots, catalog)
    } else {
        slots
    }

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
    val flyCells = (distanceUnit.parseToCells(draft.flySpeedText) ?: flySpeed).coerceIn(0, 200)

    val primaryEntry = normalizedEntries.first()
    val firstCaster = normalizedEntries.firstOrNull { it.isSpellcaster }

    val updatedSpells = if (firstCaster != null && spells.any { it.casterClassId.isBlank() }) {
        spells.map { spell ->
            if (spell.casterClassId.isBlank()) spell.copy(casterClassId = firstCaster.id) else spell
        }
    } else {
        spells
    }

    val anchoredFeatures = if (features.any { it.category == "Class Feature" && it.classId.isBlank() }) {
        features.map { feature ->
            if (feature.category == "Class Feature" && feature.classId.isBlank()) {
                feature.copy(classId = primaryEntry.id)
            } else {
                feature
            }
        }
    } else {
        features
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

    return copy(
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
        flySpeed = flyCells,
        portraitUri = draft.portraitUri,
        isSpellcaster = firstCaster != null,
        castingAbility = firstCaster?.castingAbility ?: castingAbility,
        preparedSpellLimit = firstCaster?.preparedSpellLimit ?: preparedSpellLimit,
        cantripLimit = firstCaster?.cantripLimit ?: cantripLimit,
        slots = finalSlots,
        spells = updatedSpells,
        features = finalFeatures,
        hasCompanions = draft.hasCompanions
    )
}

@Composable
fun EditCharacterProfileDialog(
    sheet: CharacterSheet,
    bridge: PlatformBridge,
    distanceUnit: DistanceUnit,
    characterCompendiums: List<CharacterCompendium> = emptyList(),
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

    var showRacePicker by remember { mutableStateOf(false) }
    val matchedRace = if (!draft.useCustomRace) catalog.findRaceByName(draft.race) else null

    val backgroundOptions = remember(catalog.backgrounds, strings.language) {
        listOf(strings.noneOptionLabel) + catalog.backgrounds.map { it.name } + strings.customOptionLabel
    }
    val selectedBgIdx = when {
        draft.useCustomBackground -> backgroundOptions.lastIndex
        draft.background.isBlank() -> 0
        else -> {
            val found = catalog.backgrounds.indexOfFirst { it.name.equals(draft.background, ignoreCase = true) }
            if (found >= 0) found + 1 else backgroundOptions.lastIndex
        }
    }
    val matchedBg = if (!draft.useCustomBackground) catalog.findBackgroundByName(draft.background) else null

    FormDialog(
        title = strings.editProfileDialogTitle,
        onDismiss = onDismiss,
        onSave = { onSave(sheet.applyProfileDraft(draft, distanceUnit, strings, catalog)) }
    ) {
        CharacterPortraitPickerRow(
            portraitUri = draft.portraitUri,
            bridge = bridge,
            onPortraitChange = { draft = draft.copy(portraitUri = it) }
        )

        AppTextField(strings.characterNameLabel, draft.name, { draft = draft.copy(name = it) })

        if (catalog.races.isNotEmpty()) {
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

        if (catalog.backgrounds.isNotEmpty()) {
            DropdownSelector(
                label = strings.backgroundLabel,
                options = backgroundOptions,
                selectedIndex = selectedBgIdx.coerceIn(0, backgroundOptions.lastIndex),
                onSelect = { idx ->
                    when (idx) {
                        0 -> draft = draft.copy(background = "", useCustomBackground = false)
                        backgroundOptions.lastIndex -> draft = draft.copy(useCustomBackground = true)
                        else -> {
                            val picked = catalog.backgrounds[idx - 1]
                            draft = draft.copy(background = picked.name, useCustomBackground = false)
                        }
                    }
                }
            )
            if (draft.useCustomBackground) {
                AppTextField(strings.backgroundPlaceholderLabel, draft.background, { draft = draft.copy(background = it) })
            } else if (matchedBg != null && matchedBg.features.isNotEmpty()) {
                Text(
                    text = strings.compendiumBackgroundFeaturesPreview(matchedBg.features.joinToString(", ") { it.name }),
                    color = AppColors.Teal,
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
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
            catalog = catalog,
            onChange = { updated -> draft = draft.copy(hitDice = updated) }
        )

        AppIntField(strings.maxHpLabel, draft.hpMax, { draft = draft.copy(hpMax = it) })
        AppTextField(strings.groundSpeedLabel(unitShort), draft.speedText, { draft = draft.copy(speedText = it) })
        AppTextField(strings.swimSpeedLabel(unitShort), draft.swimSpeedText, { draft = draft.copy(swimSpeedText = it) })
        AppTextField(strings.flySpeedLabel(unitShort), draft.flySpeedText, { draft = draft.copy(flySpeedText = it) })

        if (catalog.races.isNotEmpty() || catalog.backgrounds.isNotEmpty() || catalog.classes.isNotEmpty()) {
            HorizontalDivider(color = AppColors.CardLight, modifier = Modifier.padding(vertical = 8.dp))
            AppCheckRow(
                label = strings.autoAddCompendiumFeaturesLabel,
                checked = draft.autoSyncCompendiumFeatures,
                onCheckedChange = { draft = draft.copy(autoSyncCompendiumFeatures = it) }
            )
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
}

@Composable
private fun HitDiceClassesEditor(
    entries: List<HitDieDraft>,
    totalLevel: Int,
    catalog: MergedCharacterCatalog,
    onChange: (List<HitDieDraft>) -> Unit
) {
    val strings = LocalStrings.current
    val castingAbilityLabels = remember(strings.language) {
        DnDConstants.CASTING_ABILITY_KEYS.map { strings.abilityName(it) }
    }
    val classOptions = remember(catalog.classes, strings.language) {
        catalog.classes.map { it.name } + strings.customOptionLabel
    }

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
                val matchedClass = if (!entry.useCustomClass) catalog.findClassByName(entry.className) else null
                val selectedClassIdx = if (entry.useCustomClass) {
                    classOptions.lastIndex
                } else {
                    catalog.classes.indexOfFirst { it.name.equals(entry.className, ignoreCase = true) }
                        .let { if (it >= 0) it else classOptions.lastIndex }
                }

                val availableSubclasses = matchedClass?.subclasses.orEmpty()
                val subclassOptions = listOf(strings.noneOptionLabel) +
                    availableSubclasses.map { it.name } +
                    strings.customOptionLabel
                val selectedSubIdx = when {
                    entry.useCustomSubclass -> subclassOptions.lastIndex
                    entry.subclassName.isBlank() -> 0
                    else -> {
                        val found = availableSubclasses.indexOfFirst { it.name.equals(entry.subclassName, ignoreCase = true) }
                        if (found >= 0) found + 1 else subclassOptions.lastIndex
                    }
                }
                val matchedSub = if (!entry.useCustomSubclass) catalog.findSubclass(matchedClass, entry.subclassName) else null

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
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.classIndexHeader(idx),
                            color = AppColors.Gold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.weight(1f)
                        )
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

                    if (catalog.classes.isNotEmpty()) {
                        DropdownSelector(
                            label = strings.classFieldLabel,
                            options = classOptions,
                            selectedIndex = selectedClassIdx.coerceIn(0, classOptions.lastIndex),
                            onSelect = { selIdx ->
                                onChange(entries.toMutableList().apply {
                                    if (selIdx == classOptions.lastIndex) {
                                        this[idx] = entry.copy(useCustomClass = true)
                                    } else {
                                        val picked = catalog.classes[selIdx]
                                        val nextDieIdx = DnDConstants.HIT_DIE_SIZES.indexOf(picked.hitDie)
                                            .let { if (it >= 0) it else entry.dieSizeIdx }
                                        val nextCasterType = when {
                                            !picked.isSpellcaster -> 0
                                            picked.isPreparedCaster -> 1
                                            else -> 2
                                        }
                                        val nextCastAbilIdx = DnDConstants.CASTING_ABILITY_KEYS.indexOf(picked.castingAbility)
                                            .let { if (it >= 0) it else entry.castingAbilityIdx }
                                        val keepSub = picked.subclasses.any { it.name.equals(entry.subclassName, ignoreCase = true) }
                                        this[idx] = entry.copy(
                                            className = picked.name,
                                            useCustomClass = false,
                                            subclassName = if (keepSub) entry.subclassName else "",
                                            useCustomSubclass = false,
                                            dieSizeIdx = nextDieIdx,
                                            casterTypeIdx = nextCasterType,
                                            isHalfCaster = picked.isHalfCaster,
                                            castingAbilityIdx = nextCastAbilIdx
                                        )
                                    }
                                })
                            }
                        )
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
                    }

                    if (catalog.classes.isNotEmpty()) {
                        DropdownSelector(
                            label = strings.subclassLabel,
                            options = subclassOptions,
                            selectedIndex = selectedSubIdx.coerceIn(0, subclassOptions.lastIndex),
                            onSelect = { selSub ->
                                onChange(entries.toMutableList().apply {
                                    val nextSubName = when (selSub) {
                                        0 -> ""
                                        subclassOptions.lastIndex -> entry.subclassName
                                        else -> availableSubclasses[selSub - 1].name
                                    }
                                    val isThirdCaster = selSub != subclassOptions.lastIndex &&
                                        SpellcastingProgression.isThirdCasterSubclass(nextSubName)
                                    val wasThirdCaster = SpellcastingProgression.isThirdCasterSubclass(entry.subclassName)
                                    val intIdx = DnDConstants.CASTING_ABILITY_KEYS.indexOf("int").coerceAtLeast(0)
                                    val updatedCasterType = when {
                                        isThirdCaster -> 2 // Known / Innate
                                        wasThirdCaster && matchedClass != null && !matchedClass.isSpellcaster -> 0
                                        else -> entry.casterTypeIdx
                                    }
                                    val updatedCastAbil = if (isThirdCaster) intIdx else entry.castingAbilityIdx

                                    when (selSub) {
                                        0 -> this[idx] = entry.copy(
                                            subclassName = "",
                                            useCustomSubclass = false,
                                            casterTypeIdx = updatedCasterType,
                                            castingAbilityIdx = updatedCastAbil
                                        )
                                        subclassOptions.lastIndex -> this[idx] = entry.copy(useCustomSubclass = true)
                                        else -> {
                                            this[idx] = entry.copy(
                                                subclassName = nextSubName,
                                                useCustomSubclass = false,
                                                casterTypeIdx = updatedCasterType,
                                                castingAbilityIdx = updatedCastAbil
                                            )
                                        }
                                    }
                                })
                            }
                        )
                        if (entry.useCustomSubclass) {
                            AppTextField(
                                label = strings.subclassPlaceholderLabel,
                                value = entry.subclassName,
                                onValueChange = { newSub ->
                                    onChange(entries.toMutableList().apply {
                                        this[idx] = entry.copy(subclassName = newSub)
                                    })
                                }
                            )
                        }
                    } else if (entry.subclassName.isNotBlank()) {
                        AppTextField(
                            label = strings.subclassPlaceholderLabel,
                            value = entry.subclassName,
                            onValueChange = { newSub ->
                                onChange(entries.toMutableList().apply {
                                    this[idx] = entry.copy(subclassName = newSub)
                                })
                            }
                        )
                    }

                    if (matchedClass != null) {
                        val lvl = entry.count.coerceIn(1, 20)
                        val clsCount = matchedClass.features.count { it.minLevel <= lvl }
                        val subCount = CharacterCompendiumSync.effectiveSubclassFeatureCount(matchedClass, matchedSub, lvl)
                        Text(
                            text = strings.compendiumClassFeaturesPreview(lvl, clsCount, subCount),
                            color = AppColors.Teal,
                            fontSize = 11.5.sp
                        )
                    }

                    DropdownSelector(
                        label = strings.hitDieTypeLabel,
                        options = DnDConstants.HIT_DIE_LABELS,
                        selectedIndex = entry.dieSizeIdx,
                        onSelect = { selectedIdx ->
                            onChange(entries.toMutableList().apply {
                                this[idx] = entry.copy(dieSizeIdx = selectedIdx)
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

                    DropdownSelector(
                        label = strings.casterTypeLabel,
                        options = strings.casterTypeLabels,
                        selectedIndex = entry.casterTypeIdx,
                        onSelect = { selectedIdx ->
                            onChange(entries.toMutableList().apply {
                                this[idx] = entry.copy(casterTypeIdx = selectedIdx)
                            })
                        }
                    )

                    if (entry.isSpellcaster) {
                        DropdownSelector(
                            label = strings.castingAbilityLabel,
                            options = castingAbilityLabels,
                            selectedIndex = entry.castingAbilityIdx,
                            onSelect = { selectedIdx ->
                                onChange(entries.toMutableList().apply {
                                    this[idx] = entry.copy(castingAbilityIdx = selectedIdx)
                                })
                            }
                        )

                        if (entry.isPreparedCaster) {
                            DropdownSelector(
                                label = strings.casterProgressionLabel,
                                options = strings.preparedCasterProgressionLabels,
                                selectedIndex = if (entry.isHalfCaster) 1 else 0,
                                onSelect = { selectedIdx ->
                                    onChange(entries.toMutableList().apply {
                                        this[idx] = entry.copy(isHalfCaster = selectedIdx == 1)
                                    })
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    SmallActionButton(
        label = strings.addClassButton,
        color = AppColors.Teal,
        onClick = {
            onChange(entries + HitDieDraft())
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        height = 40.dp
    )
    HorizontalDivider(color = AppColors.CardLight, modifier = Modifier.padding(vertical = 8.dp))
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
