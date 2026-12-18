package it.dnd.scheda.ui.tabs.spells

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import it.dnd.scheda.platform.touchVerticalScroll
import it.dnd.scheda.ui.components.AppCheckRow
import it.dnd.scheda.ui.components.AppTextField
import it.dnd.scheda.ui.components.DetailsOverlayDialog
import it.dnd.scheda.ui.components.DropdownSelector
import it.dnd.scheda.ui.components.FormDialog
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

@Composable
internal fun SpellDetailsDialog(
    spell: SpellItem,
    casterClassName: String?,
    isPreparedCaster: Boolean,
    distanceUnit: DistanceUnit = DistanceUnit.FEET,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val lvlLabel = strings.spellLevelLabel(spell.level)
    val meta = buildList {
        if (!casterClassName.isNullOrBlank()) add(strings.classFieldLabel to casterClassName)
        if (spell.concentration) add(strings.concentrationMetaLabel to strings.yes)
        val resolvedDur = spell.duration.ifBlank {
            it.dnd.scheda.domain.rules.SpellDurationRules.extractDurationLine(spell.description)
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

    DetailsOverlayDialog(
        title = spell.name,
        subtitle = subtitle,
        metadata = meta,
        description = distanceUnit.formatTextDistances(spell.description, strings),
        onDismiss = onDismiss
    )
}

@Composable
internal fun CastSpellDialog(
    sheet: CharacterSheet,
    spell: SpellItem,
    characterCatalog: MergedCharacterCatalog,
    ritualOnly: Boolean = false,
    onCast: (SpellCastMethod) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val pactInfo = remember(sheet.effectiveHitDice, characterCatalog) {
        SpellcastingProgression.pactMagicInfo(sheet.effectiveHitDice, characterCatalog)
    }
    val arcanumLevels = remember(sheet.effectiveHitDice, characterCatalog) {
        SpellcastingProgression.mysticArcanumLevels(sheet.effectiveHitDice, characterCatalog)
    }
    val nonProficientArmor = CharacterRules.nonProficientEquippedArmor(sheet)
    val existingConc = sheet.activeConcentration
    val willReplaceConc = spell.concentration && existingConc != null &&
        !existingConc.spellName.equals(spell.name.trim(), ignoreCase = true)
    val parsedDuration = remember(spell.duration, spell.description) {
        SpellDurationRules.parseDuration(spell.duration, spell.description)
    }

    val standardSlotLevels = (spell.level.coerceIn(1, 9)..9).filter { lvl ->
        (sheet.slots[lvl.toString()]?.max ?: 0) > 0
    }
    val hasEligiblePact = pactInfo != null && pactInfo.slotLevel >= spell.level
    val hasEligibleArcanum = spell.level in arcanumLevels
    val anySlotAvailable = (hasEligiblePact && (pactInfo!!.maxSlots - sheet.pactSlotUsed.coerceIn(0, pactInfo.maxSlots)) > 0) ||
        (hasEligibleArcanum && sheet.mysticArcanumUsed[spell.level] != true) ||
        standardSlotLevels.any { lvl ->
            val slot = sheet.slots[lvl.toString()] ?: SpellSlot()
            (slot.max - slot.used.coerceIn(0, maxOf(0, slot.max))) > 0
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Card,
        title = {
            Column {
                Text(
                    text = strings.castSpellDialogTitle(spell.name),
                    color = AppColors.Text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                val sub = buildString {
                    append(strings.spellLevelLabel(spell.level))
                    if (spell.school.isNotBlank()) append(" · ").append(strings.spellSchoolName(spell.school))
                    if (parsedDuration.label.isNotBlank() && !parsedDuration.isInstantaneous) {
                        append(" · ").append(parsedDuration.label)
                    }
                }
                Text(
                    text = sub,
                    color = AppColors.Teal,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        },
        text = {
            val scrollState = rememberScrollState()
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .touchVerticalScroll(scrollState)
            ) {
                if (nonProficientArmor.isNotEmpty()) {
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
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }

                if (willReplaceConc) {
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
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }

                if (ritualOnly) {
                    Text(
                        text = strings.castSpellRitualOnlyHint,
                        color = AppColors.Muted,
                        fontSize = 12.sp
                    )
                    CastOptionRow(
                        label = strings.castSpellRitualOption,
                        accent = AppColors.Teal,
                        enabled = true,
                        onClick = { onCast(SpellCastMethod.Ritual) }
                    )
                } else {
                    Text(
                        text = strings.castSpellSelectSlotHint,
                        color = AppColors.Muted,
                        fontSize = 12.sp
                    )

                    if (pactInfo != null && pactInfo.slotLevel >= spell.level) {
                        val pactUsed = sheet.pactSlotUsed.coerceIn(0, pactInfo.maxSlots)
                        val pactRem = (pactInfo.maxSlots - pactUsed).coerceAtLeast(0)
                        CastOptionRow(
                            label = strings.castSpellPactSlotOption(pactInfo.slotLevel, pactRem, pactInfo.maxSlots),
                            accent = AppColors.Gold,
                            enabled = pactRem > 0,
                            onClick = { onCast(SpellCastMethod.PactSlot) }
                        )
                    }

                    if (hasEligibleArcanum) {
                        val isUsed = sheet.mysticArcanumUsed[spell.level] == true
                        CastOptionRow(
                            label = strings.castSpellArcanumOption(spell.level),
                            accent = AppColors.Teal,
                            enabled = !isUsed,
                            onClick = { onCast(SpellCastMethod.MysticArcanum(spell.level)) }
                        )
                    }

                    standardSlotLevels.forEach { lvl ->
                        val slot = sheet.slots[lvl.toString()] ?: SpellSlot()
                        val max = maxOf(0, slot.max)
                        val rem = (max - slot.used.coerceIn(0, max)).coerceAtLeast(0)
                        val isUpcast = lvl > spell.level
                        CastOptionRow(
                            label = strings.castSpellStandardSlotOption(lvl, rem, max, isUpcast),
                            accent = if (isUpcast) AppColors.Gold else AppColors.Teal,
                            enabled = rem > 0,
                            onClick = { onCast(SpellCastMethod.StandardSlot(lvl)) }
                        )
                    }

                    if (!anySlotAvailable) {
                        Text(
                            text = strings.castSpellNoSlotsAvailable,
                            color = AppColors.Muted,
                            fontSize = 12.sp
                        )
                    }

                    if (spell.ritual) {
                        CastOptionRow(
                            label = strings.castSpellRitualOption,
                            accent = AppColors.Teal,
                            enabled = true,
                            onClick = { onCast(SpellCastMethod.Ritual) }
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelUpper, color = AppColors.Muted)
            }
        }
    )
}

@Composable
private fun CastOptionRow(
    label: String,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val effectiveColor = if (enabled) accent else AppColors.Muted.copy(alpha = 0.55f)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = if (enabled) AppColors.CardLight else AppColors.Card,
        border = BorderStroke(1.dp, effectiveColor.copy(alpha = if (enabled) 0.55f else 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                color = if (enabled) (if (accent == AppColors.Muted) AppColors.Text else accent) else effectiveColor,
                fontSize = 13.sp,
                fontWeight = if (enabled) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}
