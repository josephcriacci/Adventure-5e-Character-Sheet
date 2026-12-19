package it.dnd.scheda.ui.tabs.spells

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.HitDieEntry
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.SpellItem
import it.dnd.scheda.domain.model.SpellSlot
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.domain.rules.MergedCharacterCatalog
import it.dnd.scheda.domain.rules.SpellCastMethod
import it.dnd.scheda.domain.rules.SpellDurationRules
import it.dnd.scheda.domain.rules.SpellcastingProgression
import it.dnd.scheda.platform.DesktopVerticalScrollbar
import it.dnd.scheda.platform.touchVerticalScroll
import it.dnd.scheda.ui.components.AppCheckRow
import it.dnd.scheda.ui.components.AppTextField
import it.dnd.scheda.ui.components.DropdownSelector
import it.dnd.scheda.ui.components.FormDialog
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors
import java.util.UUID

@Composable
internal fun SpellFormDialog(
    initialSpell: SpellItem,
    spellcastingClasses: List<HitDieEntry>,
    defaultCasterClassId: String,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (SpellItem) -> Unit
) {
    val strings = LocalStrings.current
    var name by remember { mutableStateOf(initialSpell.name) }
    var levelIdx by remember { mutableIntStateOf(initialSpell.level.coerceIn(0, 9)) }
    var schoolIdx by remember {
        mutableIntStateOf(DnDConstants.SPELL_SCHOOLS.indexOf(initialSpell.school).coerceAtLeast(0))
    }
    var casterIdx by remember {
        val targetId = initialSpell.casterClassId.ifBlank { defaultCasterClassId }
        val found = spellcastingClasses.indexOfFirst { it.id == targetId }
        mutableIntStateOf(if (found >= 0) found else 0)
    }
    var concentration by remember { mutableStateOf(initialSpell.concentration) }
    var ritual by remember { mutableStateOf(initialSpell.ritual) }
    var alwaysPrepared by remember { mutableStateOf(initialSpell.alwaysPrepared) }
    var duration by remember {
        mutableStateOf(
            initialSpell.duration.ifBlank {
                it.dnd.scheda.domain.rules.SpellDurationRules.extractDurationLine(initialSpell.description)
            }
        )
    }
    var description by remember { mutableStateOf(initialSpell.description) }

    val casterOptions = remember(spellcastingClasses, strings.language) {
        spellcastingClasses.mapIndexed { idx, entry ->
            val label = CharacterRules.casterClassDisplayName(entry, idx, strings)
            val abil = strings.abilityName(entry.castingAbility.ifBlank { "int" })
            "$label ($abil)"
        }
    }
    val levelLabels = remember(strings.language) { (0..9).map { strings.spellLevelLabel(it) } }
    val schoolLabels = remember(strings.language) {
        DnDConstants.SPELL_SCHOOLS.map { strings.spellSchoolName(it) }
    }

    val selectedCaster = spellcastingClasses.getOrNull(casterIdx)
    val usesPreparedTerminology = levelIdx > 0 && selectedCaster?.isPreparedCaster == true
    val wasSelected = if (initialSpell.level == 0) initialSpell.cantripKnown else initialSpell.prepared

    FormDialog(
        title = if (isNew) strings.newSpellTitle else strings.editSpellTitle,
        onDismiss = onDismiss,
        onSave = {
            val chosenCaster = spellcastingClasses.getOrNull(casterIdx)
            val chosenCasterId = chosenCaster?.id ?: defaultCasterClassId
            val isAlwaysPrepared = alwaysPrepared
            val finalName = name.trim().ifBlank { strings.defaultSpellName }
            val finalDesc = description.trim()
            val textEditedManually = !isNew && (
                initialSpell.customText ||
                    finalName != initialSpell.name.trim() ||
                    finalDesc != initialSpell.description.trim()
                )
            onSave(
                initialSpell.copy(
                    id = initialSpell.id.ifBlank { UUID.randomUUID().toString() },
                    name = finalName,
                    level = levelIdx,
                    school = DnDConstants.SPELL_SCHOOLS[schoolIdx],
                    concentration = concentration,
                    ritual = ritual,
                    duration = duration.trim(),
                    cantripKnown = levelIdx == 0 && wasSelected && !isAlwaysPrepared,
                    prepared = levelIdx > 0 && wasSelected && !isAlwaysPrepared,
                    alwaysPrepared = isAlwaysPrepared,
                    description = finalDesc,
                    casterClassId = chosenCasterId,
                    customText = textEditedManually
                )
            )
        }
    ) {
        AppTextField(strings.name, name, { name = it })
        if (spellcastingClasses.size > 1) {
            DropdownSelector(
                label = strings.casterClassLabel,
                options = casterOptions,
                selectedIndex = casterIdx.coerceIn(0, casterOptions.lastIndex),
                onSelect = { casterIdx = it }
            )
        }
        DropdownSelector(strings.levelFieldLabel, levelLabels, levelIdx, { levelIdx = it })
        DropdownSelector(strings.spellSchoolLabel, schoolLabels, schoolIdx, { schoolIdx = it })
        AppCheckRow(strings.concentrationCheckLabel, concentration, { concentration = it })
        AppCheckRow(strings.ritualCheckLabel, ritual, { ritual = it })
        AppCheckRow(
            label = if (usesPreparedTerminology) strings.alwaysPreparedCheckLabel else strings.alwaysKnownCheckLabel,
            checked = alwaysPrepared,
            onCheckedChange = { alwaysPrepared = it }
        )
        AppTextField(strings.spellDurationLabel, duration, { duration = it })
        AppTextField(strings.description, description, { description = it }, singleLine = false, minLines = 3)
    }
}

private data class CastSlotChoice(
    val method: SpellCastMethod,
    val effectiveLevel: Int,
    val label: String,
    val remaining: Int,
    val remainingLabel: String,
    val accent: Color,
    val sortPriority: Int
)

@Composable
internal fun SpellDetailsDialog(
    sheet: CharacterSheet,
    spell: SpellItem,
    characterCatalog: MergedCharacterCatalog,
    casterClassName: String?,
    isPreparedCaster: Boolean,
    canCastNormal: Boolean,
    ritualOnlyCast: Boolean,
    isTrackedActive: Boolean,
    distanceUnit: DistanceUnit = DistanceUnit.FEET,
    onCast: (SpellCastMethod) -> Unit,
    onToggleTrack: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val lvlLabel = strings.spellLevelLabel(spell.level)
    val meta = buildList {
        if (!casterClassName.isNullOrBlank()) add(strings.classFieldLabel to casterClassName)
        if (spell.concentration) add(strings.concentrationMetaLabel to strings.yes)
        val resolvedDur = spell.duration.ifBlank {
            SpellDurationRules.extractDurationLine(spell.description)
        }
        if (resolvedDur.isNotBlank()) add(strings.spellDurationLabel.substringBefore(" (") to resolvedDur)
        when {
            spell.alwaysPrepared -> {
                val status = if (isPreparedCaster && spell.level > 0) {
                    strings.statusAlwaysPrepared
                } else {
                    strings.statusAlwaysKnown
                }
                add(strings.statusMetaLabel to status)
            }
            isPreparedCaster && spell.level == 0 && spell.cantripKnown -> {
                add(strings.statusMetaLabel to strings.statusKnown)
            }
            isPreparedCaster && spell.level > 0 && spell.prepared -> {
                add(strings.statusMetaLabel to strings.statusPrepared)
            }
        }
    }
    val subtitle = buildString {
        append(lvlLabel)
        if (spell.school.isNotBlank()) append(" · ").append(strings.spellSchoolName(spell.school))
        if (spell.ritual) append(" (${strings.ritualSuffix})")
    }

    val isTrackable = remember(spell) { SpellDurationRules.isTrackableSpell(spell) }
    val pactInfo = remember(
        sheet.effectiveHitDice,
        sheet.pactSlotMaxBonus,
        sheet.pactSlotMaxOverride,
        sheet.autoSyncCompendium,
        characterCatalog
    ) {
        SpellcastingProgression.effectivePactMagicInfo(sheet, characterCatalog)
    }
    val arcanumLevels = remember(sheet.effectiveHitDice, characterCatalog) {
        SpellcastingProgression.mysticArcanumLevels(sheet.effectiveHitDice, characterCatalog)
    }

    val slotChoices = remember(
        spell.level,
        canCastNormal,
        sheet.slots,
        sheet.pactSlotUsed,
        sheet.mysticArcanumUsed,
        pactInfo,
        arcanumLevels,
        strings.language
    ) {
        if (!canCastNormal || spell.level <= 0) {
            emptyList()
        } else {
            buildList {
                (spell.level.coerceIn(1, 9)..9).forEach { lvl ->
                    val slot = sheet.slots[lvl.toString()] ?: SpellSlot()
                    val max = maxOf(0, slot.max)
                    if (max > 0) {
                        val rem = (max - slot.used.coerceIn(0, max)).coerceAtLeast(0)
                        add(
                            CastSlotChoice(
                                method = SpellCastMethod.StandardSlot(lvl),
                                effectiveLevel = lvl,
                                label = strings.castSlotShortLabel(lvl),
                                remaining = rem,
                                remainingLabel = strings.castSlotsRemainingLabel(rem),
                                accent = if (lvl > spell.level) AppColors.Gold else AppColors.Teal,
                                sortPriority = 2
                            )
                        )
                    }
                }
                if (pactInfo != null && pactInfo.slotLevel >= spell.level && pactInfo.maxSlots > 0) {
                    val used = sheet.pactSlotUsed.coerceIn(0, pactInfo.maxSlots)
                    val rem = (pactInfo.maxSlots - used).coerceAtLeast(0)
                    add(
                        CastSlotChoice(
                            method = SpellCastMethod.PactSlot,
                            effectiveLevel = pactInfo.slotLevel,
                            label = strings.castPactSlotShortLabel(pactInfo.slotLevel),
                            remaining = rem,
                            remainingLabel = strings.castSlotsRemainingLabel(rem),
                            accent = AppColors.Gold,
                            sortPriority = 1
                        )
                    )
                }
                if (spell.level in arcanumLevels) {
                    val used = sheet.mysticArcanumUsed[spell.level] == true
                    val rem = if (used) 0 else 1
                    add(
                        CastSlotChoice(
                            method = SpellCastMethod.MysticArcanum(spell.level),
                            effectiveLevel = spell.level,
                            label = strings.castArcanumShortLabel(spell.level),
                            remaining = rem,
                            remainingLabel = strings.castSlotsRemainingLabel(rem),
                            accent = AppColors.Teal,
                            sortPriority = 0
                        )
                    )
                }
            }.sortedWith(compareBy<CastSlotChoice>({ it.effectiveLevel }, { it.sortPriority }))
        }
    }

    var selectedSlotIndex by remember(spell.id, slotChoices.size) {
        val firstAvailable = slotChoices.indexOfFirst { it.remaining > 0 }
        mutableIntStateOf(if (firstAvailable >= 0) firstAvailable else 0)
    }
    val safeSelectedIndex = if (slotChoices.isNotEmpty()) {
        selectedSlotIndex.coerceIn(0, slotChoices.lastIndex)
    } else {
        0
    }
    val selectedChoice = slotChoices.getOrNull(safeSelectedIndex)

    val nonProficientArmor = CharacterRules.nonProficientEquippedArmor(sheet)
    val existingConc = sheet.activeConcentration
    val willReplaceConc = spell.concentration && existingConc != null &&
        !existingConc.spellName.equals(spell.name.trim(), ignoreCase = true)
    val showCastWarnings = canCastNormal || ritualOnlyCast || (spell.level == 0 && isTrackable && !isTrackedActive)
    val formattedDescription = remember(spell.description, distanceUnit, strings.language) {
        distanceUnit.formatTextDistances(spell.description, strings)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = AppColors.Card,
            border = BorderStroke(1.dp, AppColors.CardLight),
            modifier = Modifier.fillMaxWidth().heightIn(max = 660.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(AppColors.Muted)
                        .align(Alignment.CenterHorizontally)
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = spell.name,
                    color = AppColors.Text,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = AppColors.Teal,
                        fontSize = 13.sp,
                        fontStyle = FontStyle.Italic,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                HorizontalDivider(
                    color = AppColors.CardLight,
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                val detailsScrollState = rememberScrollState()
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .touchVerticalScroll(detailsScrollState)
                            .padding(end = 6.dp)
                    ) {
                        meta.filter { it.second.isNotBlank() }.forEach { (label, value) ->
                            Row(modifier = Modifier.padding(bottom = 6.dp)) {
                                Text(
                                    text = "$label: ",
                                    color = AppColors.Text,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = value,
                                    color = AppColors.Muted,
                                    fontSize = 14.sp
                                )
                            }
                        }
                        if (formattedDescription.isNotBlank()) {
                            if (meta.isNotEmpty()) Spacer(Modifier.height(8.dp))
                            Text(
                                text = formattedDescription.trim(),
                                color = AppColors.Text,
                                fontSize = 15.sp,
                                lineHeight = 21.sp
                            )
                        }
                    }
                    DesktopVerticalScrollbar(
                        scrollState = detailsScrollState,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .matchParentSize()
                            .wrapContentWidth(Alignment.End)
                    )
                }

                HorizontalDivider(
                    color = AppColors.CardLight,
                    modifier = Modifier.padding(top = 12.dp, bottom = 10.dp)
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (showCastWarnings && nonProficientArmor.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = AppColors.RedAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, AppColors.RedAccent.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "⚠ ${strings.armorPenaltySpellsBanner(nonProficientArmor.joinToString(", ") { it.name })}",
                                color = AppColors.RedAccent,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (showCastWarnings && willReplaceConc) {
                        val concName = existingConc!!.spellName
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = AppColors.Gold.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, AppColors.Gold.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "⚠ ${strings.castSpellWillReplaceConcentration(concName)}",
                                color = AppColors.Gold,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    when {
                        spell.level > 0 && canCastNormal -> {
                            if (selectedChoice != null) {
                                val selectorBorderColor = if (selectedChoice.remaining > 0) {
                                    selectedChoice.accent.copy(alpha = 0.45f)
                                } else {
                                    AppColors.RedAccent.copy(alpha = 0.50f)
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AppColors.CardLight,
                                    border = BorderStroke(1.dp, selectorBorderColor),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        SlotStepButton(
                                            symbol = "−",
                                            accent = selectedChoice.accent,
                                            enabled = safeSelectedIndex > 0,
                                            onClick = {
                                                if (safeSelectedIndex > 0) {
                                                    selectedSlotIndex = safeSelectedIndex - 1
                                                }
                                            }
                                        )
                                        Text(
                                            text = selectedChoice.label,
                                            color = if (selectedChoice.remaining > 0) selectedChoice.accent else AppColors.Muted,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = CenteredTagTextStyle,
                                            modifier = Modifier.widthIn(min = 64.dp)
                                        )
                                        SlotStepButton(
                                            symbol = "+",
                                            accent = selectedChoice.accent,
                                            enabled = safeSelectedIndex < slotChoices.lastIndex,
                                            onClick = {
                                                if (safeSelectedIndex < slotChoices.lastIndex) {
                                                    selectedSlotIndex = safeSelectedIndex + 1
                                                }
                                            }
                                        )
                                        Spacer(Modifier.weight(1f))
                                        Text(
                                            text = selectedChoice.remainingLabel,
                                            color = if (selectedChoice.remaining > 0) selectedChoice.accent else AppColors.RedAccent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = CenteredTagTextStyle
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = strings.castSpellNoSlotsAvailable,
                                    color = AppColors.Muted,
                                    fontSize = 12.5.sp
                                )
                            }

                            val canSpendSelectedSlot = selectedChoice != null && selectedChoice.remaining > 0
                            if (spell.ritual) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    CastDialogButton(
                                        label = strings.castSpellUpper,
                                        containerColor = if (canSpendSelectedSlot) AppColors.Teal else AppColors.CardLight,
                                        contentColor = if (canSpendSelectedSlot) AppColors.Bg else AppColors.Muted.copy(alpha = 0.5f),
                                        enabled = canSpendSelectedSlot,
                                        onClick = { selectedChoice?.let { onCast(it.method) } },
                                        modifier = Modifier.weight(1f)
                                    )
                                    CastDialogButton(
                                        label = strings.castAsRitualUpper,
                                        containerColor = AppColors.CardLight,
                                        contentColor = AppColors.Teal,
                                        borderColor = AppColors.Teal.copy(alpha = 0.55f),
                                        onClick = { onCast(SpellCastMethod.Ritual) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                SmallActionButton(
                                    label = strings.closeUpper,
                                    color = AppColors.Muted,
                                    onClick = onDismiss,
                                    modifier = Modifier.fillMaxWidth(),
                                    height = 40.dp
                                )
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    SmallActionButton(
                                        label = strings.closeUpper,
                                        color = AppColors.Muted,
                                        onClick = onDismiss,
                                        modifier = Modifier.weight(0.40f),
                                        height = 44.dp
                                    )
                                    CastDialogButton(
                                        label = strings.castSpellUpper,
                                        containerColor = if (canSpendSelectedSlot) AppColors.Teal else AppColors.CardLight,
                                        contentColor = if (canSpendSelectedSlot) AppColors.Bg else AppColors.Muted.copy(alpha = 0.5f),
                                        enabled = canSpendSelectedSlot,
                                        onClick = { selectedChoice?.let { onCast(it.method) } },
                                        modifier = Modifier.weight(0.60f)
                                    )
                                }
                            }
                        }

                        spell.level > 0 && ritualOnlyCast -> {
                            Text(
                                text = strings.castSpellRitualOnlyHint,
                                color = AppColors.Muted,
                                fontSize = 12.5.sp
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                SmallActionButton(
                                    label = strings.closeUpper,
                                    color = AppColors.Muted,
                                    onClick = onDismiss,
                                    modifier = Modifier.weight(0.38f),
                                    height = 44.dp
                                )
                                CastDialogButton(
                                    label = strings.castAsRitualUpper,
                                    containerColor = AppColors.Teal,
                                    contentColor = AppColors.Bg,
                                    onClick = { onCast(SpellCastMethod.Ritual) },
                                    modifier = Modifier.weight(0.62f)
                                )
                            }
                        }

                        spell.level > 0 -> {
                            Text(
                                text = strings.spellNotPreparedCannotCast,
                                color = AppColors.Muted,
                                fontSize = 12.5.sp
                            )
                            SmallActionButton(
                                label = strings.closeUpper,
                                color = AppColors.Teal,
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth(),
                                height = 44.dp
                            )
                        }

                        spell.level == 0 && isTrackable -> {
                            val trackAccent = if (spell.concentration) AppColors.Gold else AppColors.Teal
                            val trackLabel = when {
                                isTrackedActive -> strings.activeSpellUpper
                                spell.concentration -> strings.concentrateUpper
                                else -> strings.trackSpellUpper
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                SmallActionButton(
                                    label = strings.closeUpper,
                                    color = AppColors.Muted,
                                    onClick = onDismiss,
                                    modifier = Modifier.weight(0.40f),
                                    height = 44.dp
                                )
                                CastDialogButton(
                                    label = trackLabel,
                                    containerColor = if (isTrackedActive) trackAccent.copy(alpha = 0.22f) else trackAccent,
                                    contentColor = if (isTrackedActive) trackAccent else AppColors.Bg,
                                    borderColor = if (isTrackedActive) trackAccent.copy(alpha = 0.7f) else null,
                                    onClick = onToggleTrack,
                                    modifier = Modifier.weight(0.60f)
                                )
                            }
                        }

                        else -> {
                            SmallActionButton(
                                label = strings.closeUpper,
                                color = AppColors.Teal,
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth(),
                                height = 44.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlotStepButton(
    symbol: String,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        color = AppColors.Card,
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) accent.copy(alpha = 0.55f) else AppColors.Muted.copy(alpha = 0.20f)
        ),
        modifier = Modifier.size(34.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = symbol,
                color = if (enabled) accent else AppColors.Muted.copy(alpha = 0.35f),
                fontSize = 16.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                style = CenteredTagTextStyle
            )
        }
    }
}

@Composable
private fun CastDialogButton(
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderColor: Color? = null,
    height: Dp = 44.dp
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = borderColor?.let { BorderStroke(1.dp, it) },
        modifier = modifier.heightIn(min = height)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .defaultMinSize(minHeight = height)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                color = contentColor,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = CenteredTagTextStyle
            )
        }
    }
}
