package it.dnd.scheda.ui.tabs.spells

import androidx.compose.runtime.*
import it.dnd.scheda.domain.model.HitDieEntry
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.SpellItem
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.ui.components.AppCheckRow
import it.dnd.scheda.ui.components.AppTextField
import it.dnd.scheda.ui.components.DetailsOverlayDialog
import it.dnd.scheda.ui.components.DropdownSelector
import it.dnd.scheda.ui.components.FormDialog
import it.dnd.scheda.ui.i18n.LocalStrings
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
